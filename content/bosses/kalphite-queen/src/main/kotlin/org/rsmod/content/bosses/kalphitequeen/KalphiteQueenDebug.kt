package org.rsmod.content.bosses.kalphitequeen

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.or2.central.account.Rights
import jakarta.inject.Inject
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.encounter
import org.rsmod.api.bosses.runtime.interrupt
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.repo.loc.LocRepository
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
    private val locRepo: LocRepository,
    private val protectedAccess: ProtectedAccessLauncher,
    private val deps: BossDeps,
    private val instance: KalphiteQueenInstance,
    private val lairState: KalphiteQueenLairState,
    private val braziers: KalphiteQueenBraziers,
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
        onCommand("kqinstance") {
            desc = "Enter or leave the ironman Kalphite Queen instance"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::toggleInstance)
        }
        onCommand("kqrope") {
            desc = "Attach a rope to the chamber entrance for instance testing"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::attachRope)
        }
        onCommand("kqlair") {
            desc = "Teleport to the upper Kalphite Lair landing"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::teleportUpperLair)
        }
        onCommand("kqtunnel") {
            desc = "Teleport to the Dorgesh-Kaan tunnel entrance in the lair"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::teleportTunnel)
        }
        onCommand("kqcrevice") {
            desc = "Teleport to the agility crevice near the chamber entrance"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::teleportCrevice)
        }
        onCommand("kqlairinfo") {
            desc = "Print lair occupancy and brazier state"
            requiredRights = Rights.ADMINISTRATOR
            cheat(::printLairInfo)
        }
    }

    private fun attachRope(cheat: Cheat) =
        with(cheat) {
            val coords = CoordGrid(3509, 9497, 2)
            val entrance =
                ServerCacheManager.getObject(CHAMBER_ENTRANCE.asRSCM(RSCMType.LOC))
                    ?: return@with
            val withRope =
                ServerCacheManager.getObject(CHAMBER_ENTRANCE_WITH_ROPE.asRSCM(RSCMType.LOC))
                    ?: return@with
            val locs = locRepo.findAll(coords).toList()
            if (locs.any { it.id == withRope.id }) {
                player.mes("The chamber entrance already has a rope.")
                return@with
            }
            val loc = locs.firstOrNull { it.id == entrance.id } ?: return@with
            locRepo.del(loc, ROPE_DURATION)
            locRepo.add(loc.coords, CHAMBER_ENTRANCE_WITH_ROPE, ROPE_DURATION, loc.angle, loc.shape)
            VarPlayerIntMapSetter.set(player, CHAMBER_ROPE_VARBIT, 1)
            VarPlayerIntMapSetter.set(player, CHAMBER_ENTRANCE_VARBIT, 2)
            player.mes("Attached a rope to the chamber entrance.")
        }

    private fun toggleInstance(cheat: Cheat) =
        with(cheat) {
            protectedAccess.launch(player) {
                if (instance.session(player) != null) {
                    instance.leave(this)
                } else {
                    instance.enter(this)
                }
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

    private fun teleportUpperLair(cheat: Cheat) =
        with(cheat) {
            protectedAccess.launch(player) {
                player.mes("Teleported to the upper Kalphite Lair.")
                telejump(UPPER_LAIR_LANDING, TeleportType.Exempt)
            }
        }

    private fun teleportTunnel(cheat: Cheat) =
        with(cheat) {
            protectedAccess.launch(player) {
                player.mes("Teleported to the Dorgesh-Kaan tunnel.")
                telejump(TUNNEL_LANDING, TeleportType.Exempt)
            }
        }

    private fun teleportCrevice(cheat: Cheat) =
        with(cheat) {
            protectedAccess.launch(player) {
                player.mes("Teleported to the agility crevice.")
                telejump(CREVICE_LANDING, TeleportType.Exempt)
            }
        }

    private fun printLairInfo(cheat: Cheat) =
        with(cheat) {
            player.mes(lairState.debugSummary())
            player.mes(braziers.debugState())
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
        private const val CHAMBER_ENTRANCE = "loc.kalphite_chamber_entrance_update"
        private const val CHAMBER_ENTRANCE_WITH_ROPE = "loc.kalphite_chamber_entrance_withrope"
        private const val CHAMBER_ROPE_VARBIT = "varbit.kalphite_rope_2"
        private const val CHAMBER_ENTRANCE_VARBIT = "varbit.kalphite_chamber_entrance"
        private const val ROPE_DURATION = 5000
        private val KQ_LANDING = CoordGrid(3508, 9493, 0)
        private val UPPER_LAIR_LANDING = CoordGrid(3483, 9510, 2)
        private val TUNNEL_LANDING = CoordGrid(3514, 9520, 2)
        private val CREVICE_LANDING = CoordGrid(3500, 9510, 2)
    }
}
