package org.rsmod.content.bosses.kalphitequeen

import dev.openrune.ServerCacheManager
import dev.or2.central.account.Rights
import jakarta.inject.Inject
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.encounter
import org.rsmod.api.bosses.runtime.interrupt
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.script.onCommand
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.Npc
import org.rsmod.map.CoordGrid
import org.rsmod.map.zone.ZoneKey
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class KalphiteQueenDebug
@Inject
constructor(
    private val npcRepo: NpcRepository,
    private val protectedAccess: ProtectedAccessLauncher,
    private val deps: BossDeps,
) : PluginScript() {

    override fun ScriptContext.startup() {
        onCommand("kq") {
            desc = "Teleport to the Kalphite Queen chamber"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::teleport)
        }
        onCommand("kqspawns") {
            desc = "List nearby Kalphite NPC spawns"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::listSpawns)
        }
        onCommand("kqhp") {
            desc = "Set the nearest Kalphite Queen hitpoints"
            requiredRights = Rights.ADMINISTRATOR
            invalidArgs = "Use as ::kqhp <hitpoints>"
            cheat(::setHitpoints)
        }
        onCommand("kqinfo") {
            desc = "Print the nearest Kalphite Queen encounter state"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::printInfo)
        }
        onCommand("kqreset") {
            desc = "Respawn the nearest Kalphite Queen and reset the fight"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::resetQueen)
        }
        onCommand("kqkc") {
            desc = "Set the Kalphite Queen kill count"
            requiredRights = Rights.ADMINISTRATOR
            invalidArgs = "Use as ::kqkc <kills>"
            cheat(::setKillcount)
        }
    }

    private fun setKillcount(cheat: Cheat) =
        with(cheat) {
            val kills = args.firstOrNull()?.toIntOrNull() ?: return@with
            val varp = ServerCacheManager.getVarp(KQ_KILLCOUNT_VARP_ID) ?: return@with
            VarPlayerIntMapSetter.set(player, varp, kills)
            player.mes("Set Kalphite Queen kill count to $kills.")
        }

    private fun printInfo(cheat: Cheat) =
        with(cheat) {
            val queen = findQueen(player.coords)
                ?: return@with player.mes("No Kalphite Queen nearby.")
            val encounter = deps.encounter(queen)
            player.mes(
                "phase=${encounter.currentPhaseName} hp=${queen.hitpoints}/${queen.baseHitpointsLvl} " +
                    "vis=${queen.visType.internalName} transmog=${queen.transmog?.internalName} " +
                    "respawns=${queen.respawns} delay=${queen.delay} " +
                    "tick=${deps.mapClock.cycle} respawnAt=${queen.lifecycleRespawnCycle}",
            )
            val kills = ServerCacheManager.getVarp(KQ_KILLCOUNT_VARP_ID)?.let { player.vars[it] }
            player.mes("kills=$kills queues=${queen.queueList}")
        }

    private fun resetQueen(cheat: Cheat) =
        with(cheat) {
            val queen = findQueen(player.coords)
                ?: return@with player.mes("No Kalphite Queen nearby.")
            deps.interrupt(queen)
            npcRepo.despawn(queen, 1)
            player.mes("Respawned the Kalphite Queen.")
        }

    private fun findQueen(origin: CoordGrid): Npc? =
        npcRepo
            .findAll(ZoneKey.from(origin), SPAWN_ZONE_RADIUS)
            .filter { it.isType("npc.kalphite_queen") }
            .minByOrNull { it.coords.chebyshevDistance(origin) }

    private fun setHitpoints(cheat: Cheat) =
        with(cheat) {
            val hitpoints = args.firstOrNull()?.toIntOrNull() ?: return@with
            val queen = findQueen(player.coords)
                ?: return@with player.mes("No Kalphite Queen nearby.")
            queen.hitpoints = hitpoints.coerceIn(0, queen.baseHitpointsLvl)
            player.mes("Set ${queen.visType.name} hitpoints to ${queen.hitpoints}.")
        }

    private fun teleport(cheat: Cheat) =
        with(cheat) {
            protectedAccess.launch(player) {
                player.mes("Teleported to the Kalphite Queen chamber.")
                telejump(KQ_LANDING, TeleportType.Exempt)
            }
        }

    private fun listSpawns(cheat: Cheat) =
        with(cheat) {
            val origin = player.coords
            val nearby =
                npcRepo
                    .findAll(ZoneKey.from(origin), SPAWN_ZONE_RADIUS)
                    .filter { it.coords.level == origin.level }
                    .filter { it.coords.chebyshevDistance(origin) <= SPAWN_RADIUS }
                    .sortedBy { it.coords.chebyshevDistance(origin) }
                    .toList()
            if (nearby.isEmpty()) {
                player.mes("No NPCs within $SPAWN_RADIUS tiles.")
                return@with
            }
            for (npc in nearby) {
                val type = npc.type
                player.mes(
                    "${type.internalName} (${type.id}) vis=${npc.visType.internalName} " +
                        "at ${npc.coords} face=${npc.respawnDir} wander=${type.wanderRange} " +
                        "hp=${npc.hitpoints}/${npc.baseHitpointsLvl}",
                )
            }
        }

    private companion object {
        private const val SPAWN_RADIUS = 15
        private const val SPAWN_ZONE_RADIUS = 2
        private val KQ_LANDING = CoordGrid(3508, 9493, 0)
    }
}
