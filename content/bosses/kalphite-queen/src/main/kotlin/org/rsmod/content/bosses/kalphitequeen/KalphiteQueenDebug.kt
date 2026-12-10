package org.rsmod.content.bosses.kalphitequeen

import dev.or2.central.account.Rights
import jakarta.inject.Inject
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccessLauncher
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.script.onCommand
import org.rsmod.game.cheat.Cheat
import org.rsmod.map.CoordGrid
import org.rsmod.map.zone.ZoneKey
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class KalphiteQueenDebug
@Inject
constructor(
    private val npcRepo: NpcRepository,
    private val protectedAccess: ProtectedAccessLauncher,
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
                    "${type.internalName} (${type.id}) at ${npc.coords} " +
                        "face=${npc.respawnDir} wander=${type.wanderRange}",
                )
            }
        }

    private companion object {
        private const val SPAWN_RADIUS = 15
        private const val SPAWN_ZONE_RADIUS = 2
        private val KQ_LANDING = CoordGrid(3508, 9493, 0)
    }
}
