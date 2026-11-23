package org.rsmod.content.bosses.skotizo

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import dev.openrune.types.NpcMode
import dev.openrune.types.aconverted.SpotanimType
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.instances.InstanceId
import org.rsmod.api.instances.InstanceManager
import org.rsmod.api.player.output.ChatType
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.ui.ifCloseSub
import org.rsmod.api.player.ui.ifOpenOverlay
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.hit.HitBuilder
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.loc.LocInfo
import org.rsmod.game.loc.LocShape
import org.rsmod.game.map.Direction
import org.rsmod.map.CoordGrid

@Singleton
class SkotizoArena
@Inject
constructor(
    private val deps: BossDeps,
    private val manager: InstanceManager,
    private val eventBus: EventBus,
) {
    private val states = mutableMapOf<InstanceId, ArenaState>()

    fun register(
        sessionId: InstanceId,
        boss: Npc,
        bossTile: CoordGrid,
        altars: List<Altar>,
    ) {
        val state = ArenaState(sessionId, boss, bossTile, altars.toMutableList())
        states[sessionId] = state
        altars.forEach { altar ->
            scheduleAltarWake(sessionId, altar, deps.random.of(ALTAR_TIMER_MIN, ALTAR_TIMER_MAX))
        }
    }

    fun unregister(sessionId: InstanceId) {
        states.remove(sessionId)
    }

    fun stateOf(npc: Npc): ArenaState? {
        val instanceId = manager.instanceForNpc(npc)
        if (instanceId != null) return states[instanceId]
        return states.values.firstOrNull {
            it.boss.slotId == npc.slotId || it.altars.any { altar -> altar.npc.slotId == npc.slotId }
        }
    }

    fun stateOf(player: Player): Pair<InstanceId, ArenaState>? {
        val session = manager.sessionForPlayer(player) ?: return null
        val state = states[session.id] ?: return null
        return session.id to state
    }

    fun damageReduction(state: ArenaState, hit: HitBuilder): Int {
        val active = state.altars.count { it.active }
        if (active == 0) return 100
        val demonbane = isArclightOrEmberlight(hit.righthandType())
        return reductionPercent(active, demonbane)
    }

    private fun isArclightOrEmberlight(weapon: ItemServerType?): Boolean =
        weapon?.isAnyType("obj.arclight", "obj.emberlight") == true

    fun activateAltar(state: ArenaState, altar: Altar, player: Player) {
        if (altar.active || altar.cooldownUntil > currentTick()) return
        altar.active = true
        altar.activeUntil = 0
        altar.cooldownUntil = currentTick() + ALTAR_COOLDOWN_TICKS
        swapAltar(altar, open = true)
        updateHud(state, player)
        scheduleAnkou(state)
    }

    private fun scheduleAnkou(state: ArenaState) {
        deps.worldQueues.add(deps.random.of(ANKOU_DELAY_MIN, ANKOU_DELAY_MAX)) {
            if (state.destroyed || state.ankouAlive) return@add
            if (!state.altars.any { it.active }) return@add
            spawnAnkou(state)
        }
    }

    fun deactivateAltar(state: ArenaState, altar: Altar) {
        altar.active = false
        altar.activeUntil = 0
        swapAltar(altar, open = false)
        state.players().forEach { updateHud(state, it) }
    }

    fun damageAltar(state: ArenaState, altar: Altar, player: Player, amount: Int) {
        if (!altar.active) return
        altar.hitpoints -= amount.coerceAtLeast(0)
        if (altar.hitpoints > 0) return
        altar.hitpoints = ALTAR_HITPOINTS
        deactivateAltar(state, altar)
        altar.cooldownUntil = currentTick() + ALTAR_COOLDOWN_TICKS
        player.mes("The altar is deactivated for a minute.", ChatType.Spam)
        updateHud(state, player)
    }

    private fun swapAltar(altar: Altar, open: Boolean) {
        val old = altar.npc
        if (old.isSlotAssigned) deps.npcRepo.del(old, 0)
        val target = if (open) openType(altar.direction) else closedType(altar.direction)
        val type = ServerCacheManager.getNpc(target.asRSCM(RSCMType.NPC)) ?: return
        val replacement = Npc(type, old.coords)
        replacement.respawnDir = Direction.South
        deps.npcRepo.add(replacement, Int.MAX_VALUE)
        val session = manager.sessionForId(stateSessionId(altar)) ?: return
        manager.attachNpc(session.id, replacement)
        altar.npc = replacement

        deps.locRepo.del(altar.loc, 0)
        altar.loc =
            deps.locRepo.add(
                old.coords,
                if (open) OPEN_ALTAR_LOC else CLOSED_ALTAR_LOC,
                Int.MAX_VALUE,
                altarAngle(altar.direction),
                LocShape.CentrepieceStraight,
            )
    }

    private fun altarAngle(direction: AltarDirection): LocAngle =
        when (direction) {
            AltarDirection.NORTH -> LocAngle[2]
            AltarDirection.EAST -> LocAngle[3]
            AltarDirection.SOUTH -> LocAngle[0]
            AltarDirection.WEST -> LocAngle[1]
        }

    private fun stateSessionId(altar: Altar): InstanceId =
        states.entries.first { altar in it.value.altars }.key

    private fun openType(direction: AltarDirection): String =
        when (direction) {
            AltarDirection.NORTH -> "npc.cata_boss_altar_open_n"
            AltarDirection.EAST -> "npc.cata_boss_altar_open_e"
            AltarDirection.SOUTH -> "npc.cata_boss_altar_open_s"
            AltarDirection.WEST -> "npc.cata_boss_altar_open_w"
        }

    private fun closedType(direction: AltarDirection): String =
        when (direction) {
            AltarDirection.NORTH -> "npc.cata_boss_altar_closed_n"
            AltarDirection.EAST -> "npc.cata_boss_altar_closed_e"
            AltarDirection.SOUTH -> "npc.cata_boss_altar_closed_s"
            AltarDirection.WEST -> "npc.cata_boss_altar_closed_w"
        }

    private fun updateHud(state: ArenaState, player: Player) {
        val flags = IntArray(ALTAR_COUNT) { index -> if (state.altars[index].active) 1 else 0 }
        player.runClientScript(
            ALTAR_UPDATE_SCRIPT.asRSCM(RSCMType.CLIENTSCRIPT),
            flags[0],
            flags[1],
            flags[2],
            flags[3],
        )
        player.ifOpenOverlay(INTERFACE_HUD, OVERLAY_HUD, eventBus)
    }

    fun updateHudFor(npc: Npc, player: Player) {
        val state = stateOf(npc) ?: return
        updateHud(state, player)
    }

    fun closeHud(state: ArenaState) {
        state.players().forEach { it.ifCloseSub(INTERFACE_HUD, eventBus) }
    }

    private fun scheduleAltarWake(
        sessionId: InstanceId,
        altar: Altar,
        delay: Int,
    ) {
        deps.worldQueues.add(delay) {
            val state = states[sessionId] ?: return@add
            if (state.destroyed || altar.active) return@add
            if (!state.boss.isSlotAssigned || state.boss.hitpoints <= 0) return@add
            if (altar.cooldownUntil <= currentTick()) {
                val player = state.players().firstOrNull()
                if (player != null) activateAltar(state, altar, player)
            }
            scheduleAltarWake(sessionId, altar, deps.random.of(ALTAR_TIMER_MIN, ALTAR_TIMER_MAX))
        }
    }

    fun spawnAdds(state: ArenaState) {
        if (state.destroyed || state.addsSpawned) return
        state.addsSpawned = true
        state.addsSpawnedOnce = true
        MINION_OFFSETS.forEachIndexed { index, offset ->
            val tile = state.bossTile.translate(offset.first, offset.second)
            spawnAdd(state, "npc.cata_boss_minion", tile, MINION_FACINGS[index])
        }
        state.minionsAlive = MINION_COUNT
    }

    fun spawnAnkou(state: ArenaState) {
        if (state.destroyed || state.ankouAlive || !state.addsSpawned) return
        state.ankouAlive = true
        val tile = state.bossTile.translate(ANKOU_OFFSET.first, ANKOU_OFFSET.second)
        spawnAdd(state, "npc.cata_boss_ankou", tile, Direction.South)
    }

    private fun spawnAdd(
        state: ArenaState,
        type: String,
        tile: CoordGrid,
        facing: Direction,
    ) {
        val session = manager.sessionForId(state.sessionId) ?: return
        val resolved = manager.resolveCoord(session, tile) ?: return
        val npcType = ServerCacheManager.getNpc(type.asRSCM(RSCMType.NPC)) ?: return
        val npc = Npc(npcType, resolved)
        npc.respawnDir = facing
        npc.mode = NpcMode.Wander
        deps.npcRepo.add(npc, Int.MAX_VALUE)
        manager.attachNpc(session.id, npc)
        state.ownedNpcs += npc
        deps.worldRepo.spotanimMap(
            SpotanimType(SUMMON_GRAPHIC.asRSCM(RSCMType.SPOTANIM)),
            resolved,
        )
        deps.worldRepo.soundArea(resolved, SUMMON_SOUND, radius = SUMMON_SOUND_RADIUS)
    }

    fun onAddKilled(state: ArenaState, npc: Npc) {
        state.ownedNpcs.removeAll { it.slotId == npc.slotId }
        if (state.destroyed) return
        if (npc.isVisType("npc.cata_boss_minion")) state.minionsAlive--
        if (npc.isVisType("npc.cata_boss_ankou")) state.ankouAlive = false
        if (state.minionsAlive <= 0 && state.boss.isSlotAssigned && state.boss.hitpoints > 0) {
            state.addsSpawned = false
        }
    }

    fun destroy(state: ArenaState) {
        state.destroyed = true
        val adds = state.ownedNpcs.toList()
        state.ownedNpcs.clear()
        adds.forEach { if (it.isSlotAssigned) deps.npcRepo.del(it, 0) }
        closeHud(state)
    }

    private fun playersOf(sessionId: InstanceId): List<Player> =
        deps.playerList.filter { manager.sessionForPlayer(it)?.id == sessionId }

    private fun ArenaState.players(): List<Player> = playersOf(sessionId)

    private fun currentTick(): Int = deps.mapClock.cycle

    enum class AltarDirection {
        NORTH,
        EAST,
        SOUTH,
        WEST,
    }

    class Altar(
        var npc: Npc,
        val direction: AltarDirection,
        var loc: LocInfo,
        var active: Boolean = false,
        var activeUntil: Int = 0,
        var cooldownUntil: Int = 0,
        var hitpoints: Int = ALTAR_HITPOINTS,
    )

    class ArenaState(
        val sessionId: InstanceId,
        val boss: Npc,
        val bossTile: CoordGrid,
        val altars: MutableList<Altar>,
    ) {
        var destroyed: Boolean = false
        var addsSpawned: Boolean = false
        var addsSpawnedOnce: Boolean = false
        var minionsAlive: Int = 0
        var ankouAlive: Boolean = false
        val ownedNpcs: MutableList<Npc> = mutableListOf()
    }

    companion object {
        fun reductionPercent(
            activeAltars: Int,
            demonbane: Boolean,
        ): Int {
            val perAltar =
                if (demonbane) ALTAR_REDUCTION_DEMONBANE else ALTAR_REDUCTION_OTHER
            return (100 - activeAltars * perAltar).coerceAtLeast(0)
        }

        const val ALTAR_COUNT = 4
        const val ALTAR_HITPOINTS = 100
        const val ALTAR_REDUCTION_DEMONBANE = 15
        const val ALTAR_REDUCTION_OTHER = 25
        const val ALTAR_COOLDOWN_TICKS = 100
        const val ALTAR_TIMER_MIN = 50
        const val ALTAR_TIMER_MAX = 129
        const val MINION_COUNT = 3
        const val ANKOU_DELAY_MIN = 25
        const val ANKOU_DELAY_MAX = 75
        const val SUMMON_GRAPHIC = "spotanim.smokepuff_large"
        const val SUMMON_SOUND = "synth.smokepuff"
        const val SUMMON_SOUND_RADIUS = 5
        val ANKOU_OFFSET = Pair(4, 4)
        val MINION_OFFSETS =
            listOf(Pair(-3, 2), Pair(-2, -4), Pair(-1, -5))
        val MINION_FACINGS =
            listOf(Direction.SouthEast, Direction.NorthEast, Direction.NorthEast)
        const val CLOSED_ALTAR_LOC = "loc.cata_boss_altar_closed"
        const val OPEN_ALTAR_LOC = "loc.cata_boss_altar_open"
        const val ALTAR_UPDATE_SCRIPT = "clientscript.cata_altar_update"
        const val INTERFACE_HUD = "interface.cata_boss"
        const val OVERLAY_HUD = "component.toplevel_osrs_stretch:overlay_hud"
    }
}
