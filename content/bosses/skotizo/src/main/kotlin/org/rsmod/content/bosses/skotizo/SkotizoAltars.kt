package org.rsmod.content.bosses.skotizo

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import org.rsmod.api.script.onModifyNpcHit
import org.rsmod.api.script.onNpcHit
import org.rsmod.game.entity.Npc
import org.rsmod.game.hit.HitBuilder
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class SkotizoAltars
@Inject
constructor(private val arena: SkotizoArena) : PluginScript() {

    override fun ScriptContext.startup() {
        for (type in ALTAR_TYPES) {
            onModifyNpcHit(type) { applyDemonbaneOneShot(npc, hit) }
            onNpcHit(type) { onAltarImpact(npc) }
        }
    }

    private fun applyDemonbaneOneShot(npc: Npc, hit: HitBuilder) {
        if (!hit.isFromPlayer) return
        if (!hit.righthandType().isDemonbane()) return
        val state = arena.stateOf(npc) ?: return
        val altar = state.altars.firstOrNull { it.npc.slotId == npc.slotId } ?: return
        if (!altar.active) return
        hit.damage = npc.hitpoints
    }

    private fun onAltarImpact(npc: Npc) {
        if (npc.hitpoints > 0) return
        val state = arena.stateOf(npc) ?: return
        val altar = state.altars.firstOrNull { it.npc.slotId == npc.slotId } ?: return
        npc.clearQueue("queue.death")
        arena.deactivateAltar(state, altar)
    }

    private fun ItemServerType?.isDemonbane(): Boolean =
        this?.isAnyType("obj.arclight", "obj.emberlight") == true

    private companion object {
        val ALTAR_TYPES =
            listOf(
                    "npc.cata_boss_altar_open_n",
                    "npc.cata_boss_altar_open_e",
                    "npc.cata_boss_altar_open_s",
                    "npc.cata_boss_altar_open_w",
                )
                .map { name ->
                    ServerCacheManager.getNpc(name.asRSCM(RSCMType.NPC))
                        ?: error("Altar npc not found: $name")
                }
    }
}
