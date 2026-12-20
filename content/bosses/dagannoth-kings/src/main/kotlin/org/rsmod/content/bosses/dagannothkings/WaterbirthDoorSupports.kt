package org.rsmod.content.bosses.dagannothkings

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.npc.access.StandardNpcAccess
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.script.onNpcQueue
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class WaterbirthDoorSupports
@Inject
constructor(
    private val npcs: NpcRepository,
    private val locs: LocRepository,
    private val world: WorldRepository,
) : PluginScript() {

    override fun ScriptContext.startup() {
        for (support in SUPPORTS) {
            val base =
                ServerCacheManager.getNpc(support.base.asRSCM(RSCMType.NPC)) ?: continue
            onNpcQueue(base, "queue.death") { collapse(support) }
        }
    }

    private suspend fun StandardNpcAccess.collapse(support: Support) {
        val falling =
            checkNotNull(ServerCacheManager.getNpc(support.falling.asRSCM(RSCMType.NPC)))
        val fallen = checkNotNull(ServerCacheManager.getNpc(support.fallen.asRSCM(RSCMType.NPC)))
        val supportNpc = npc
        changeType(falling, Int.MAX_VALUE)
        world.soundArea(supportNpc.coords, "synth.dagganoth_support_door", radius = 5)
        delay(3)
        changeType(fallen, Int.MAX_VALUE)
        val respawnTicks = supportNpc.type.respawnRate.takeIf { it > 0 } ?: DOOR_RESPAWN_TICKS
        locs.findAll(supportNpc.coords)
            .firstOrNull { it.id == DOOR_LOC }
            ?.let { locs.del(it, respawnTicks) }
        delay(1)
        supportNpc.resetFaceEntity()
        hideAllOps()
        delay(3)
        npcs.despawn(supportNpc, respawnTicks)
    }

    private data class Support(val base: String, val falling: String, val fallen: String)

    private companion object {
        const val DOOR_LOC = 8967
        const val DOOR_RESPAWN_TICKS = 50

        val SUPPORTS =
            listOf(
                Support(
                    "npc.dagannoth_weak_door_north",
                    "npc.dagannoth_weak_door_falling_north",
                    "npc.dagannoth_weak_door_fallen_north",
                ),
                Support(
                    "npc.dagannoth_weak_door_south",
                    "npc.dagannoth_weak_door_falling_south",
                    "npc.dagannoth_weak_door_fallen_south",
                ),
                Support(
                    "npc.dagannoth_weak_door_west",
                    "npc.dagannoth_weak_door_falling_west",
                    "npc.dagannoth_weak_door_fallen_west",
                ),
            )
    }
}
