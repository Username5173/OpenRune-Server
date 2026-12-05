package org.rsmod.content.bosses.skotizo

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.NpcMode
import jakarta.inject.Inject
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.instances.BossInstanceRegistry
import org.rsmod.api.instances.InstanceAccess
import org.rsmod.api.instances.InstanceArea
import org.rsmod.api.instances.InstanceManager
import org.rsmod.api.instances.InstanceScript
import org.rsmod.api.player.hook.ItemTeleportCaster
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.midiSong
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLocU
import org.rsmod.api.table.MusicRow
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.loc.LocShape
import org.rsmod.game.map.Direction
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.ScriptContext

class SkotizoInstance
@Inject
constructor(
    registry: BossInstanceRegistry,
    private val deps: BossDeps,
    private val arena: SkotizoArena,
    private val teleports: ItemTeleportCaster,
) : InstanceScript(registry) {

    override fun settingsRow(): String = "dbrow.instance_skotizo"

    override fun area(): InstanceArea = INSTANCE

    override fun destroyWhenEmpty(): Boolean = true

    override fun recordsKillTime(player: Player): Boolean = false

    override fun ScriptContext.configure() {
        onEnterObject { catacombsAltarTeleport() }
        onExitObject { defaultLeaveFlow() }
        onInstancePlayerLeave { arena.closeHudFor(player) }
        onOpLocU(CATACOMBS_ALTAR, DARK_TOTEM) { enterLair(it.loc) }
    }

    private suspend fun ProtectedAccess.catacombsAltarTeleport() {
        if (inv.count(ANCIENT_SHARD) < 1) {
            mes(NO_SHARD)
            return
        }
        val choice =
            choice4(
                "Demons' Run",
                0,
                "Dragons' Den",
                1,
                "Reeking Cove",
                2,
                "The Shallows",
                3,
                title = TELEPORT_TITLE,
            )
        val destination = TELEPORT_DESTINATIONS[choice] ?: return
        with(teleports) {
            cast(TeleportType.Standard, destination) {
                if (inv.count(ANCIENT_SHARD) < 1) {
                    mes(NO_SHARD)
                    false
                } else {
                    !invDel(inv, ANCIENT_SHARD, 1).failure
                }
            }
        }
    }

    private suspend fun ProtectedAccess.enterLair(altar: BoundLocInfo) {
        if (manager.sessionForPlayer(player) != null) {
            mes("You are already in an instance.")
            return
        }
        if (inv.count(DARK_TOTEM) < 1) {
            mes("You need a dark totem to enter.")
            return
        }
        val result = manager.create(player, key, buildSpec(), InstanceAccess.Private, worldClock.cycle)
        val session =
            when (result) {
                is InstanceManager.Result.Created -> result.session
                is InstanceManager.Result.Joined -> result.session
                is InstanceManager.Result.Failed -> {
                    mes(result.reason)
                    return
                }
            }
        val entry = ENTRY_TILES[deps.random.of(ENTRY_TILES.size)]
        val destination = manager.resolveCoord(session, entry)
        if (destination == null) {
            mes("The lair is not available.")
            return
        }
        if (invDel(inv, DARK_TOTEM, 1).failure) {
            mes("You need a dark totem to enter.")
            return
        }
        deps.worldRepo.locAnim(altar, ALTAR_ACTIVATE_ANIM)
        delay(1)
        player.anim(TELEPORT_ANIM)
        player.spotanim(TELEPORT_SPOTANIM)
        deps.worldRepo.soundArea(player.coords, TELEPORT_SOUND, radius = TELEPORT_SOUND_RADIUS)
        delay(2)
        fadeOverlay(0, 255, 0, 0, FADE_DURATION)
        delay(3)
        telejump(destination, TeleportType.Exempt)
        manager.finalizeEntry(player, session, worldClock.cycle)

        val bossTile = BOSS_TILES[deps.random.of(BOSS_TILES.size)]
        val boss = spawn(session, player, BOSS_NPC, bossTile, Direction.South)
        if (boss == null) {
            mes("The lair is not available.")
            defaultLeaveFlow()
            return
        }
        boss.facePlayer(player)
        boss.vars["varn.skip_killcount"] = 1
        val altars =
            ALTAR_TILES.mapIndexed { index, tile ->
                val direction = ALTAR_DIRECTIONS[index]
                val npc = spawn(session, player, closedAltar(direction), tile, Direction.South)
                val loc =
                    if (npc != null) {
                        deps.locRepo.add(
                            npc.coords,
                            CLOSED_ALTAR_LOC,
                            Int.MAX_VALUE,
                            altarAngle(direction),
                            LocShape.CentrepieceStraight,
                        )
                    } else {
                        null
                    }
                Triple(npc, direction, loc)
            }
        val validAltars =
            altars
                .filter { it.first != null && it.third != null }
                .map { SkotizoArena.Altar(it.first!!, it.second, it.third!!) }
        arena.register(session.id, boss, bossTile, validAltars)
        delay(1)
        fadeOverlay(0, 0, 0, 255, FADE_DURATION)
        closeFadeOverlay(cycles = FADE_CLOSE_CYCLES)
        val music =
            MusicRow.all().firstOrNull { it.displayname.equals(MUSIC_NAME, ignoreCase = true) }
        if (music != null) {
            musicPlay(music)
        } else {
            player.midiSong(MUSIC, fadeOutDelay = 0, fadeOutSpeed = 60, fadeInDelay = 60, fadeInSpeed = 0)
        }
        delay(2)
        arena.updateHudFor(boss, player)
        arena.startBossCombat(arena.stateOf(boss) ?: return, player)
    }

    private fun spawn(
        session: org.rsmod.api.instances.InstanceSession,
        player: org.rsmod.game.entity.Player,
        type: String,
        tile: CoordGrid,
        facing: Direction,
    ): Npc? {
        val resolved = manager.resolveCoord(session, tile) ?: return null
        val npcType = ServerCacheManager.getNpc(type.asRSCM(RSCMType.NPC)) ?: return null
        val npc = Npc(npcType, resolved)
        npc.respawnDir = facing
        npc.mode = NpcMode.None
        npc.movementLocked = true
        deps.npcRepo.add(npc, Int.MAX_VALUE)
        npc.respawns = false
        if (!manager.registerSessionNpc(player, npc)) manager.attachNpc(session.id, npc)
        return npc
    }

    private fun altarAngle(direction: SkotizoArena.AltarDirection): LocAngle =
        when (direction) {
            SkotizoArena.AltarDirection.NORTH -> LocAngle[2]
            SkotizoArena.AltarDirection.EAST -> LocAngle[3]
            SkotizoArena.AltarDirection.SOUTH -> LocAngle[0]
            SkotizoArena.AltarDirection.WEST -> LocAngle[1]
        }

    private fun closedAltar(direction: SkotizoArena.AltarDirection): String =
        when (direction) {
            SkotizoArena.AltarDirection.NORTH -> "npc.cata_boss_altar_closed_n"
            SkotizoArena.AltarDirection.EAST -> "npc.cata_boss_altar_closed_e"
            SkotizoArena.AltarDirection.SOUTH -> "npc.cata_boss_altar_closed_s"
            SkotizoArena.AltarDirection.WEST -> "npc.cata_boss_altar_closed_w"
        }

    private companion object {
        const val CATACOMBS_ALTAR = "loc.cata_altar"
        const val DARK_TOTEM = "obj.cata_totem"
        const val ANCIENT_SHARD = "obj.cata_shard"
        const val BOSS_NPC = "npc.cata_boss"
        const val CLOSED_ALTAR_LOC = "loc.cata_boss_altar_closed"
        const val OPEN_ALTAR_LOC = "loc.cata_boss_altar_open"
        const val TELEPORT_ANIM = "seq.arceuus_necromancy_anim"
        const val TELEPORT_SPOTANIM = "spotanim.arceuus_teleport_spotanim"
        const val ALTAR_ACTIVATE_ANIM = "seq.atar_spawn_and_die"
        const val TELEPORT_SOUND = "synth.teleport_all"
        const val MUSIC = "midi.darkly_altared"
        const val MUSIC_NAME = "Darkly Altared"
        const val TELEPORT_TITLE = "Where do you want to go? (1 shard)"
        const val NO_SHARD =
            "You need at least 1 ancient shard to use the altar's teleportation powers."
        const val TELEPORT_SOUND_RADIUS = 10
        const val FADE_DURATION = 50
        const val FADE_CLOSE_CYCLES = 2

        val TELEPORT_DESTINATIONS =
            arrayOf(
                CoordGrid(1719, 10069, 0),
                CoordGrid(1627, 10087, 0),
                CoordGrid(1603, 10008, 0),
                CoordGrid(1697, 9997, 0),
            )

        const val ARENA_REGION = 9048

        val ENTRY_TILES =
            listOf(CoordGrid(2259, 5661, 0), CoordGrid(2277, 5671, 0))

        val BOSS_TILES =
            listOf(
                CoordGrid(2261, 5664, 0),
                CoordGrid(2268, 5652, 0),
                CoordGrid(2274, 5652, 0),
                CoordGrid(2272, 5660, 0),
                CoordGrid(2278, 5657, 0),
                CoordGrid(2270, 5664, 0),
                CoordGrid(2262, 5671, 0),
            )

        val ALTAR_TILES =
            listOf(
                CoordGrid(2270, 5678, 0),
                CoordGrid(2288, 5664, 0),
                CoordGrid(2272, 5649, 0),
                CoordGrid(2256, 5664, 0),
            )

        val ALTAR_DIRECTIONS =
            listOf(
                SkotizoArena.AltarDirection.NORTH,
                SkotizoArena.AltarDirection.EAST,
                SkotizoArena.AltarDirection.SOUTH,
                SkotizoArena.AltarDirection.WEST,
            )

        val INSTANCE = InstanceArea.copyRegions(regionIds = listOf(ARENA_REGION))
    }
}
