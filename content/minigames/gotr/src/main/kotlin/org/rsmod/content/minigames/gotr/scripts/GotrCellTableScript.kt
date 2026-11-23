package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrCellTableScript @Inject constructor(private val game: GotrGame) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(UNCHARGED_TABLE) { takeUncharged(10) }
        onOpLoc2(UNCHARGED_TABLE) { takeUncharged(1) }
        onOpLoc1(WEAK_TABLE) { takeWeak() }
        onOpLoc2(WEAK_TABLE) { takeChisel() }
    }

    private fun ProtectedAccess.takeUncharged(amount: Int) {
        if (!game.isMember(player)) {
            return
        }
        val held = inv.count(UNCHARGED)
        val count = minOf(amount, MAX_UNCHARGED - held, inv.freeSpace())
        if (count <= 0) {
            if (held >= MAX_UNCHARGED) {
                mes("You can't carry any more uncharged cells.")
            } else {
                mes("You don't have enough inventory space.")
            }
            return
        }
        invAdd(inv, UNCHARGED, count)
    }

    private fun ProtectedAccess.takeWeak() {
        if (!game.isMember(player)) {
            return
        }
        if (CELLS.any { inv.contains(it) }) {
            mes("You can only carry one charged cell at a time.")
            return
        }
        if (invAdd(inv, CELLS.first(), 1).failure) {
            mes("You don't have enough inventory space.")
        }
    }

    private fun ProtectedAccess.takeChisel() {
        if (!game.isMember(player)) {
            return
        }
        if (inv.contains(CHISEL)) {
            return
        }
        if (invAdd(inv, CHISEL, 1).failure) {
            mes("You don't have enough inventory space.")
        }
    }

    private companion object {
        const val UNCHARGED_TABLE = "loc.gotr_uncharged_cells"
        const val WEAK_TABLE = "loc.gotr_weak_cells"
        const val UNCHARGED = "obj.gotr_cell_uncharged"
        const val CHISEL = "obj.chisel"
        const val MAX_UNCHARGED = 10

        val CELLS =
            listOf(
                "obj.gotr_cell_tier1",
                "obj.gotr_cell_tier2",
                "obj.gotr_cell_tier3",
                "obj.gotr_cell_tier4",
            )
    }
}
