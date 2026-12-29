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
import org.rsmod.api.instances.InstanceSession
import org.rsmod.api.npc.apPlayer2
import org.rsmod.api.npc.interact.AiPlayerInteractions
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.ui.ifCloseSub
import org.rsmod.api.player.ui.ifOpenOverlay
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.hit.HitBuilder
import org.rsmod.game.interact.InteractionNpc
import org.rsmod.game.interact.InteractionPlayer
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.loc.LocInfo
import org.rsmod.game.loc.LocShape
import org.rsmod.map.CoordGrid

@Singleton
class SkotizoArena
@Inject
constructor(
    private val deps: BossDeps,
    private val manager: InstanceManager,
    private val eventBus: EventBus,
    private val aiInteractions: AiPlayerInteractions,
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
        watchBossTarget(state)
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

    fun onCombatTick(npc: Npc, player: Player) {
        val state = stateOf(npc) ?: return
        if (state.deathHandled || state.addsSpawned) return
        if (npc.hitpoints > ADD_SPAWN_HP) return
        val encounter = deps.encounterRegistry.of(npc)
        val tick = currentTick()
        val nextAttack = encounter.nextAttackTick ?: (encounter.lastAbilityTick + ATTACK_RATE)
        if (tick < nextAttack) return
        if (state.addsSpawnedOnce && deps.random.of(RESUMMON_CHANCE_DENOM) != 0) return
        if (!spawnAdds(state, player)) return
        npc.say(MINION_CHANT)
        encounter.lastAbilityTick = tick
        encounter.nextAttackTick = null
        encounter.busyUntil = tick + 1
    }

    fun startBossCombat(state: ArenaState, player: Player) {
        val boss = state.boss
        if (!boss.isSlotAssigned || boss.hitpoints <= 0) return
        state.combatStarted = true
        boss.apRangeOverride = BOSS_ATTACK_RANGE
        boss.facePlayer(player)
        boss.apPlayer2(player, aiInteractions)
    }

    private fun watchBossTarget(state: ArenaState) {
        if (states[state.sessionId] !== state || state.destroyed || state.deathHandled) return
        val boss = state.boss
        if (!boss.isSlotAssigned || boss.hitpoints <= 0) return
        val player = state.players().firstOrNull() ?: return
        if (state.combatStarted) {
            val session = manager.sessionForId(state.sessionId) ?: return
            if (inArena(session, player)) {
                val interaction = boss.interaction
                val targeted = interaction is InteractionPlayer && interaction.target.uid == player.uid
                val inRange =
                    boss.spawnCoords.chebyshevDistance(player.coords) <= boss.type.maxRange
                if (!inRange) {
                    if (!targeted) boss.noneMode()
                } else if (!targeted) {
                    startBossCombat(state, player)
                }
            }
        }
        watchAdds(state, player)
        deps.worldQueues.add(1) { watchBossTarget(state) }
    }

    private fun watchAdds(state: ArenaState, player: Player) {
        for (npc in state.ownedNpcs.toList()) {
            if (!npc.isVisType("npc.cata_boss_minion")) continue
            if (!npc.isSlotAssigned || npc.hitpoints <= 0) continue
            val interaction = npc.interaction
            val targeted = interaction is InteractionPlayer && interaction.target.uid == player.uid
            val inRange = npc.spawnCoords.chebyshevDistance(player.coords) <= npc.type.maxRange
            if (inRange) {
                if (!targeted) npc.apPlayer2(player, aiInteractions)
            } else if (!targeted) {
                npc.noneMode()
            }
        }
    }

    private fun watchAnkou(state: ArenaState) {
        if (states[state.sessionId] !== state || state.destroyed || state.deathHandled) return
        if (!state.ankouAlive) return
        val ankou = state.ankou ?: return
        if (!ankou.isSlotAssigned || ankou.hitpoints <= 0) return
        val player = state.players().firstOrNull() ?: return
        val interaction = ankou.interaction
        val targeted = interaction is InteractionPlayer && interaction.target.uid == player.uid
        if (playerAttackingAltar(state, player)) {
            if (targeted) ankou.defaultMode()
        } else if (!targeted) {
            val inAggroRange =
                ankou.coords.chebyshevDistance(player.coords) <= state.ankouAggroRange
            val retaliates = playerAttackingNpc(player, ankou)
            val huntsBoss = playerAttackingBoss(state, player) && inAggroRange
            if (retaliates || huntsBoss) {
                ankou.apPlayer2(player, aiInteractions)
                ankou.facePlayer(player)
            }
        }
        deps.worldQueues.add(1) { watchAnkou(state) }
    }

    private fun playerAttackingAltar(state: ArenaState, player: Player): Boolean {
        val interaction = player.interaction
        return interaction is InteractionNpc &&
            state.altars.any { it.npc.uid == interaction.target.uid }
    }

    private fun playerAttackingBoss(state: ArenaState, player: Player): Boolean =
        playerAttackingNpc(player, state.boss)

    private fun playerAttackingNpc(player: Player, npc: Npc): Boolean {
        val interaction = player.interaction
        return interaction is InteractionNpc && interaction.target.uid == npc.uid
    }

    private fun isOppositeSide(
        session: InstanceSession,
        state: ArenaState,
        player: Player,
        tile: CoordGrid,
    ): Boolean {
        val boss = sourceCoord(session, state.boss.coords)
        val center = boss.translate(state.boss.size / 2, state.boss.size / 2)
        val playerCoord = sourceCoord(session, player.coords)
        val ankouX = tile.x - center.x
        val ankouZ = tile.z - center.z
        val playerX = playerCoord.x - center.x
        val playerZ = playerCoord.z - center.z
        return ankouX * playerX + ankouZ * playerZ < 0
    }

    private fun inArena(session: InstanceSession, player: Player): Boolean {
        val source = sourceCoord(session, player.coords)
        return source.level == 0 &&
            source.x in ARENA_MIN_X..ARENA_MAX_X &&
            source.z in ARENA_MIN_Z..ARENA_MAX_Z
    }

    fun onBossDeath(state: ArenaState) {
        if (state.deathHandled) return
        state.deathHandled = true
        state.altars.forEach { altar ->
            if (altar.active) {
                altar.active = false
                swapAltar(altar, open = false)
            }
        }
        sendHudZeros(state)
        closeHud(state)
    }

    fun activateAltar(state: ArenaState, altar: Altar, player: Player) {
        if (altar.active || altar.cooldownUntil > currentTick()) return
        altar.active = true
        swapAltar(altar, open = true)
        updateHud(state, player)
        scheduleAnkou(state)
    }

    fun deactivateAltar(state: ArenaState, altar: Altar) {
        if (!altar.active) return
        altar.active = false
        altar.cooldownUntil = currentTick() + ALTAR_COOLDOWN_TICKS
        swapAltar(altar, open = false)
        state.players().forEach { updateHud(state, it) }
    }

    private fun swapAltar(altar: Altar, open: Boolean) {
        val old = altar.npc
        if (old.isSlotAssigned) deps.npcRepo.del(old, 0)
        val target = if (open) openType(altar.direction) else closedType(altar.direction)
        val type = ServerCacheManager.getNpc(target.asRSCM(RSCMType.NPC)) ?: return
        val replacement = Npc(type, old.coords)
        replacement.mode = NpcMode.None
        replacement.movementLocked = true
        replacement.ignoreCombatInteractions = true
        deps.npcRepo.add(replacement, Int.MAX_VALUE)
        replacement.respawns = false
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
        player.ifOpenOverlay(INTERFACE_HUD, OVERLAY_HUD, eventBus)
        sendHudFlags(state, player)
    }

    private fun sendHudFlags(state: ArenaState, player: Player) {
        val flags = hudFlags(state.altars.filter { it.active }.map { it.direction }.toSet())
        player.runClientScript(
            ALTAR_UPDATE_SCRIPT.asRSCM(RSCMType.CLIENTSCRIPT),
            flags[0],
            flags[1],
            flags[2],
            flags[3],
        )
    }

    fun sendHudZeros(state: ArenaState) {
        state.players().forEach { player ->
            player.runClientScript(ALTAR_UPDATE_SCRIPT.asRSCM(RSCMType.CLIENTSCRIPT), 0, 0, 0, 0)
        }
    }

    fun updateHudFor(npc: Npc, player: Player) {
        val state = stateOf(npc) ?: return
        updateHud(state, player)
    }

    fun closeHud(state: ArenaState) {
        state.players().forEach(::closeHudFor)
    }

    fun closeHudFor(player: Player) {
        player.ifCloseSub(INTERFACE_HUD, eventBus)
    }

    private fun scheduleAltarWake(
        sessionId: InstanceId,
        altar: Altar,
        delay: Int,
    ) {
        deps.worldQueues.add(delay) {
            val state = states[sessionId] ?: return@add
            if (state.destroyed || state.deathHandled) return@add
            if (!state.boss.isSlotAssigned || state.boss.hitpoints <= 0) return@add
            if (!altar.active && altar.cooldownUntil <= currentTick()) {
                val player = state.players().firstOrNull()
                if (player != null) activateAltar(state, altar, player)
            }
            scheduleAltarWake(sessionId, altar, deps.random.of(ALTAR_TIMER_MIN, ALTAR_TIMER_MAX))
        }
    }

    private fun spawnAdds(state: ArenaState, player: Player): Boolean {
        if (state.destroyed || state.deathHandled || state.addsSpawned) return false
        val session = manager.sessionForId(state.sessionId) ?: return false
        val playerSource = sourceCoord(session, player.coords)
        val bossCoords = manager.resolveCoord(session, state.bossTile)
        var spawned = 0
        repeat(MINION_COUNT) {
            val tile =
                randomArenaTile(
                    session,
                    near = playerSource,
                    radius = MINION_SPAWN_RADIUS,
                    avoid = player.coords,
                )
                    ?: return@repeat
            if (spawnAdd(state, session, "npc.cata_boss_minion", tile, player) == null) return@repeat
            deps.worldRepo.soundArea(
                bossCoords ?: player.coords,
                SUMMON_SOUND,
                radius = SUMMON_SOUND_RADIUS,
            )
            spawned++
        }
        if (spawned == 0) return false
        state.addsSpawned = true
        state.addsSpawnedOnce = true
        state.minionsAlive = spawned
        return true
    }

    private fun spawnAnkou(state: ArenaState, player: Player) {
        if (state.destroyed || state.deathHandled || state.ankouAlive) return
        val session = manager.sessionForId(state.sessionId) ?: return
        val tile = randomArenaTile(session, avoid = player.coords) ?: return
        val wander = playerAttackingAltar(state, player) || isOppositeSide(session, state, player, tile)
        val ankou =
            spawnAdd(
                state,
                session,
                "npc.cata_boss_ankou",
                tile,
                player,
                aggressive = !wander,
            ) ?: return
        state.ankou = ankou
        state.ankouAlive = true
        state.ankouAggroRange = ankou.type.huntRange.coerceAtLeast(1)
        watchAnkou(state)
    }

    private fun scheduleAnkou(state: ArenaState) {
        if (state.ankouScheduled || state.ankouAlive || state.deathHandled || state.destroyed) {
            return
        }
        if (state.altars.none { it.active }) return
        state.ankouScheduled = true
        deps.worldQueues.add(deps.random.of(ANKOU_DELAY_MIN, ANKOU_DELAY_MAX)) {
            state.ankouScheduled = false
            if (state.deathHandled || state.destroyed || state.ankouAlive) return@add
            if (state.altars.none { it.active }) return@add
            val player = state.players().firstOrNull() ?: return@add
            spawnAnkou(state, player)
        }
    }

    private fun spawnAdd(
        state: ArenaState,
        session: InstanceSession,
        type: String,
        tile: CoordGrid,
        player: Player,
        aggressive: Boolean = true,
    ): Npc? {
        val resolved = manager.resolveCoord(session, tile) ?: return null
        val npcType = ServerCacheManager.getNpc(type.asRSCM(RSCMType.NPC)) ?: return null
        val npc = Npc(npcType, resolved)
        npc.mode = if (aggressive) NpcMode.ApPlayer2 else NpcMode.Wander
        deps.npcRepo.add(npc, Int.MAX_VALUE)
        npc.respawns = false
        manager.attachNpc(session.id, npc)
        state.ownedNpcs += npc
        if (aggressive) {
            npc.facePlayer(player)
            npc.apPlayer2(player, aiInteractions)
        } else {
            npc.setHunt(0)
        }
        deps.worldRepo.spotanimMap(
            SpotanimType(SUMMON_GRAPHIC.asRSCM(RSCMType.SPOTANIM)),
            resolved,
        )
        return npc
    }

    fun randomSpawnTile(session: InstanceSession, size: Int): CoordGrid? {
        repeat(RANDOM_TILE_ATTEMPTS) {
            val x = deps.random.of(ARENA_MIN_X, ARENA_MAX_X - size + 1)
            val z = deps.random.of(ARENA_MIN_Z, ARENA_MAX_Z - size + 1)
            val tile = CoordGrid(x, z, 0)
            if (isFootprintWalkable(session, tile, size)) return tile
        }
        return null
    }

    private fun isFootprintWalkable(
        session: InstanceSession,
        tile: CoordGrid,
        size: Int,
    ): Boolean {
        for (dx in 0 until size) {
            for (dz in 0 until size) {
                val coord = CoordGrid(tile.x + dx, tile.z + dz, tile.level)
                val resolved = manager.resolveCoord(session, coord) ?: return false
                if (manager.isWalkBlocked(session, resolved)) return false
            }
        }
        return true
    }

    private fun randomArenaTile(
        session: InstanceSession,
        near: CoordGrid? = null,
        radius: Int = 0,
        avoid: CoordGrid? = null,
    ): CoordGrid? {
        val minX = near?.let { maxOf(ARENA_MIN_X, it.x - radius) } ?: ARENA_MIN_X
        val maxX = near?.let { minOf(ARENA_MAX_X, it.x + radius) } ?: ARENA_MAX_X
        val minZ = near?.let { maxOf(ARENA_MIN_Z, it.z - radius) } ?: ARENA_MIN_Z
        val maxZ = near?.let { minOf(ARENA_MAX_Z, it.z + radius) } ?: ARENA_MAX_Z
        val state = states[session.id]
        repeat(RANDOM_TILE_ATTEMPTS) {
            val x = deps.random.of(minX, maxX)
            val z = deps.random.of(minZ, maxZ)
            val tile = CoordGrid(x, z, 0)
            val resolved = manager.resolveCoord(session, tile) ?: return@repeat
            if (manager.isWalkBlocked(session, resolved)) return@repeat
            if (resolved == avoid) return@repeat
            if (isOccupiedByNpc(state, resolved)) return@repeat
            return tile
        }
        return null
    }

    private fun isOccupiedByNpc(state: ArenaState?, tile: CoordGrid): Boolean {
        if (state == null) return false
        return state.boss.occupies(tile) ||
            state.altars.any { it.npc.occupies(tile) } ||
            state.ownedNpcs.any { it.occupies(tile) }
    }

    private fun Npc.occupies(tile: CoordGrid): Boolean =
        tile.x in coords.x until coords.x + size &&
            tile.z in coords.z until coords.z + size

    private fun sourceCoord(session: InstanceSession, dest: CoordGrid): CoordGrid {
        val source = CoordGrid(ARENA_MIN_X, ARENA_MIN_Z, 0)
        val resolved = manager.resolveCoord(session, source) ?: return dest
        val offsetX = resolved.x - source.x
        val offsetZ = resolved.z - source.z
        return CoordGrid(dest.x - offsetX, dest.z - offsetZ, 0)
    }

    fun onAddKilled(state: ArenaState, npc: Npc) {
        state.ownedNpcs.removeAll { it.slotId == npc.slotId }
        if (state.destroyed || state.deathHandled) return
        if (npc.isVisType("npc.cata_boss_minion")) {
            state.minionsAlive--
            if (state.minionsAlive <= 0 && state.boss.isSlotAssigned && state.boss.hitpoints > 0) {
                state.addsSpawned = false
            }
        }
        if (npc.isVisType("npc.cata_boss_ankou")) {
            state.ankouAlive = false
            state.ankou = null
            scheduleAnkou(state)
        }
    }

    fun destroy(state: ArenaState) {
        if (state.destroyed) return
        state.destroyed = true
        if (state.deathHandled) {
            deps.worldQueues.add(HELPER_DESPAWN_TICKS) { removeOwnedNpcs(state) }
        } else {
            removeOwnedNpcs(state)
        }
        closeHud(state)
    }

    private fun removeOwnedNpcs(state: ArenaState) {
        state.ankouAlive = false
        state.ankou = null
        val adds = state.ownedNpcs.toList()
        state.ownedNpcs.clear()
        adds.forEach { if (it.isSlotAssigned) deps.npcRepo.del(it, 0) }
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
    )

    class ArenaState(
        val sessionId: InstanceId,
        val boss: Npc,
        val bossTile: CoordGrid,
        val altars: MutableList<Altar>,
    ) {
        var destroyed: Boolean = false
        var deathHandled: Boolean = false
        var combatStarted: Boolean = false
        var addsSpawned: Boolean = false
        var addsSpawnedOnce: Boolean = false
        var minionsAlive: Int = 0
        var ankouAlive: Boolean = false
        var ankou: Npc? = null
        var ankouAggroRange: Int = 5
        var ankouScheduled: Boolean = false
        val ownedNpcs: MutableList<Npc> = mutableListOf()
    }

    companion object {
        fun hudFlags(active: Set<AltarDirection>): IntArray =
            intArrayOf(
                if (AltarDirection.WEST in active) 1 else 0,
                if (AltarDirection.EAST in active) 1 else 0,
                if (AltarDirection.SOUTH in active) 1 else 0,
                if (AltarDirection.NORTH in active) 1 else 0,
            )

        fun reductionPercent(
            activeAltars: Int,
            demonbane: Boolean,
        ): Int {
            val perAltar =
                if (demonbane) ALTAR_REDUCTION_DEMONBANE else ALTAR_REDUCTION_OTHER
            return (100 - activeAltars * perAltar).coerceAtLeast(0)
        }

        const val ALTAR_REDUCTION_DEMONBANE = 15
        const val ALTAR_REDUCTION_OTHER = 25
        const val ALTAR_COOLDOWN_TICKS = 100
        const val ALTAR_TIMER_MIN = 50
        const val ALTAR_TIMER_MAX = 129
        const val MINION_COUNT = 3
        const val MINION_SPAWN_RADIUS = 9
        const val ADD_SPAWN_HP = 150
        const val ATTACK_RATE = 6
        const val BOSS_ATTACK_RANGE = 10
        const val RESUMMON_CHANCE_DENOM = 4
        const val MINION_CHANT = "Gar mulno ful taglo!"
        const val HELPER_DESPAWN_TICKS = 5
        const val ANKOU_DELAY_MIN = 25
        const val ANKOU_DELAY_MAX = 75
        const val SUMMON_GRAPHIC = "spotanim.smokepuff_large"
        const val SUMMON_SOUND = "synth.smokepuff"
        const val SUMMON_SOUND_RADIUS = 5
        const val CLOSED_ALTAR_LOC = "loc.cata_boss_altar_closed"
        const val OPEN_ALTAR_LOC = "loc.cata_boss_altar_open"
        const val ALTAR_UPDATE_SCRIPT = "clientscript.cata_altar_update"
        const val INTERFACE_HUD = "interface.cata_boss"
        const val OVERLAY_HUD = "component.toplevel_osrs_stretch:overlay_hud"
        const val ARENA_MIN_X = 2257
        const val ARENA_MAX_X = 2287
        const val ARENA_MIN_Z = 5650
        const val ARENA_MAX_Z = 5677
        const val RANDOM_TILE_ATTEMPTS = 200
    }
}
