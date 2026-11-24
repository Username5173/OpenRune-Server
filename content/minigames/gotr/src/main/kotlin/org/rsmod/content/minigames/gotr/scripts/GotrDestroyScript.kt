package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.SynthType
import org.rsmod.api.player.output.soundSynth
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpHeld5
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrDestroyScript : PluginScript() {
    override fun ScriptContext.startup() {
        for (item in DROP_DESTROYS) {
            onOpHeld5(item) { destroy(item, it.slot) }
        }
    }

    private fun ProtectedAccess.destroy(item: String, slot: Int) {
        val obj = inv[slot] ?: return
        if (obj.id != item.asRSCM(RSCMType.OBJ)) {
            return
        }
        val count = if (item == GUARDIAN_ESSENCE) 1 else obj.count
        if (invDel(inv, item, count, slot = slot).failure) {
            return
        }
        val name = ServerCacheManager.getItem(item.asRSCM(RSCMType.OBJ))?.name ?: item
        spam("The $name is destroyed as you drop it.")
        soundSynth(SynthType(DROP_SOUND))
    }

    private companion object {
        const val DROP_SOUND = 2739
        const val GUARDIAN_ESSENCE = "obj.gotr_guardian_essence"

        val DROP_DESTROYS =
            listOf(
                "obj.gotr_guardian_essence",
                "obj.gotr_cell_uncharged",
                "obj.gotr_cell_tier1",
                "obj.gotr_cell_tier2",
                "obj.gotr_cell_tier3",
                "obj.gotr_cell_tier4",
                "obj.gotr_portal_talisman_air",
                "obj.gotr_portal_talisman_water",
                "obj.gotr_portal_talisman_earth",
                "obj.gotr_portal_talisman_fire",
                "obj.gotr_portal_talisman_mind",
                "obj.gotr_portal_talisman_body",
                "obj.gotr_portal_talisman_cosmic",
                "obj.gotr_portal_talisman_chaos",
                "obj.gotr_portal_talisman_nature",
                "obj.gotr_portal_talisman_law",
                "obj.gotr_portal_talisman_death",
                "obj.gotr_portal_talisman_blood",
            )
    }
}
