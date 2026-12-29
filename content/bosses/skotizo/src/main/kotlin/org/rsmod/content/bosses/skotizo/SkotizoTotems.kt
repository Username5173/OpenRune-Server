package org.rsmod.content.bosses.skotizo

import dev.openrune.types.aconverted.SynthType
import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpHeldU
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class SkotizoTotems @Inject constructor() : PluginScript() {

    override fun ScriptContext.startup() {
        onOpHeldU(TOTEM_BASE, TOTEM_MIDDLE) { joinTotem() }
        onOpHeldU(TOTEM_BASE, TOTEM_TOP) { joinTotem() }
        onOpHeldU(TOTEM_MIDDLE, TOTEM_TOP) { joinTotem() }
    }

    private suspend fun ProtectedAccess.joinTotem() {
        if (!TOTEM_PIECES.all { inv.contains(it) }) return
        for (piece in TOTEM_PIECES) {
            if (invDel(inv, piece, 1).failure) return
        }
        invAdd(inv, DARK_TOTEM, 1)
        soundSynth(SynthType(TOTEM_JOIN_SOUND))
        objbox(DARK_TOTEM, JOINED)
    }

    private companion object {
        const val TOTEM_BASE = "obj.cata_totem1"
        const val TOTEM_MIDDLE = "obj.cata_totem2"
        const val TOTEM_TOP = "obj.cata_totem3"
        const val DARK_TOTEM = "obj.cata_totem"
        const val TOTEM_JOIN_SOUND = 3316
        const val JOINED =
            "You bring the totem pieces together with a click. It looks kind of like an " +
                "arcane key and pulses with dark power in your hand."
        val TOTEM_PIECES = listOf(TOTEM_BASE, TOTEM_MIDDLE, TOTEM_TOP)
    }
}
