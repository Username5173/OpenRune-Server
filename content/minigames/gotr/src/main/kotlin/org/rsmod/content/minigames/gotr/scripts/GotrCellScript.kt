package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.statAdvance
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.api.script.onOpLocU
import org.rsmod.content.minigames.gotr.GotrDefence
import org.rsmod.content.minigames.gotr.GotrDefenceRules
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.minigames.gotr.GotrPhase
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrCellScript
@Inject
constructor(private val game: GotrGame, private val defence: GotrDefence) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(UNCHARGED_TABLE) { takeUncharged(10) }
        onOpLoc2(UNCHARGED_TABLE) { takeUncharged(1) }
        onOpLoc1(WEAK_TABLE) { takeWeak() }
        onOpLoc2(WEAK_TABLE) { takeChisel() }

        for (tile in TILES) {
            onOpLoc1(tile) { useTile(it.loc.coords) }
            for (cell in GotrDefenceRules.CELLS + UNCHARGED) {
                onOpLocU(tile, cell) { useTile(it.loc.coords, cell) }
            }
            onOpLocU(tile, FRAGMENT) { useTile(it.loc.coords) }
        }
        for ((station, catalytic) in GUARDIAN_STATIONS) {
            onOpLoc1(station) { assemble(catalytic) }
            onOpLocU(station, CHISEL) { assemble(catalytic) }
            for (cell in GotrDefenceRules.CELLS + UNCHARGED) {
                onOpLocU(station, cell) { assemble(catalytic, cell) }
            }
        }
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
        if (GotrDefenceRules.CELLS.any { inv.contains(it) }) {
            mes("You can only carry one charged cell at a time.")
            return
        }
        if (invAdd(inv, GotrDefenceRules.CELLS.first(), 1).failure) {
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

    private suspend fun ProtectedAccess.useTile(coords: CoordGrid, selected: String? = null) {
        if (!game.isMember(player) || !defence.isCellTile(coords)) {
            return
        }
        if (game.phase() == GotrPhase.ENDED) {
            return
        }
        if (defence.needsRepair(coords)) {
            if (inv.count(FRAGMENT) < GotrDefenceRules.REPAIR_FRAGMENTS) {
                mes("You need 12 guardian fragments to repair this cell tile.")
                return
            }
            if (invDel(inv, FRAGMENT, GotrDefenceRules.REPAIR_FRAGMENTS).failure) {
                return
            }
            if (!defence.repair(coords)) {
                invAdd(inv, FRAGMENT, GotrDefenceRules.REPAIR_FRAGMENTS)
                return
            }
            anim("seq.gotr_chisel_essence")
            game.rewardCell(
                player,
                GotrDefenceRules.REPAIR_ENERGY,
                GotrDefenceRules.REPAIR_ENERGY,
                0.0,
            )
            mes("You repair the cell tile.")
            return
        }
        val selection = selectCell(selected) ?: return
        if (invDel(inv, selection.first, 1).failure) {
            return
        }
        val use = defence.placeCell(coords, selection.second)
        if (use == null) {
            invAdd(inv, selection.first, 1)
            return
        }
        anim("seq.human_pickupfloor")
        if (selection.first != UNCHARGED && game.phase() == GotrPhase.ACTIVE) {
            val xp = GotrDefenceRules.BARRIER_XP[selection.second - 1]
            game.rewardCell(player, use.energy, use.energy, xp)
        }
        mes(
            "The ${TIER_NAMES[selection.second - 1]} cell is consumed as it " +
                "<col=ff0000>${use.verb}</col> the barrier.",
        )
    }

    private suspend fun ProtectedAccess.assemble(catalytic: Boolean, selected: String? = null) {
        if (!game.isMember(player) || game.phase() == GotrPhase.ENDED) {
            return
        }
        if (!inv.contains(CHISEL)) {
            mes("You need a chisel to assemble a guardian.")
            return
        }
        if (defence.guardianCount() >= defence.guardianLimit()) {
            mes("There are already too many guardians active.")
            return
        }
        val selection = selectCell(selected) ?: return
        anim("seq.gotr_chisel_guardian")
        delay(2)
        if (!game.isMember(player) || game.phase() == GotrPhase.ENDED) {
            return
        }
        if (!inv.contains(CHISEL)) {
            return
        }
        if (selection.first == UNCHARGED && !canUseUncharged()) {
            return
        }
        if (defence.guardianCount() >= defence.guardianLimit()) {
            mes("There are already too many guardians active.")
            return
        }
        if (invDel(inv, selection.first, 1).failure) {
            return
        }
        if (!defence.assemble(selection.second, catalytic)) {
            invAdd(inv, selection.first, 1)
            return
        }
        if (selection.first != UNCHARGED && game.phase() == GotrPhase.ACTIVE) {
            val energy = GotrDefenceRules.GUARDIAN_ENERGY[selection.second - 1]
            game.rewardCell(
                player,
                if (catalytic) 0 else energy,
                if (catalytic) energy else 0,
                GotrDefenceRules.BARRIER_XP[selection.second - 1],
            )
            player.statAdvance("stat.crafting", 80.0)
        }
    }

    private fun ProtectedAccess.selectCell(selected: String?): Pair<String, Int>? {
        val cell =
            selected
                ?: GotrDefenceRules.CELLS.firstOrNull { inv.contains(it) }
                ?: UNCHARGED.takeIf { canUseUncharged() && inv.contains(it) }
        if (cell == null || !inv.contains(cell)) {
            mes("You need a charged cell to do this.")
            return null
        }
        if (cell == UNCHARGED) {
            if (!canUseUncharged()) {
                mes("You need a charged cell to do this.")
                return null
            }
            return UNCHARGED to 1
        }
        return cell to (GotrDefenceRules.CELLS.indexOf(cell) + 1)
    }

    private fun canUseUncharged(): Boolean =
        game.phase() == GotrPhase.LOBBY || game.phase() == GotrPhase.PREPARATION

    private companion object {
        const val UNCHARGED_TABLE = "loc.gotr_uncharged_cells"
        const val WEAK_TABLE = "loc.gotr_weak_cells"
        const val UNCHARGED = "obj.gotr_cell_uncharged"
        const val CHISEL = "obj.chisel"
        const val FRAGMENT = "obj.gotr_guardian_fragment"
        const val MAX_UNCHARGED = 10

        val GUARDIAN_STATIONS =
            listOf("loc.gotr_guardian_spawn_east" to false, "loc.gotr_guardian_spawn_west" to true)

        val TIER_NAMES = listOf("weak", "medium", "strong", "overcharged")

        val TILES =
            listOf(
                "loc.gotr_cell_tile_inactive",
                "loc.gotr_cell_tile_broken",
                "loc.gotr_cell_tile_broken_repairable",
                "loc.gotr_cell_tile_tier1",
                "loc.gotr_cell_tile_tier2",
                "loc.gotr_cell_tile_tier3",
                "loc.gotr_cell_tile_tier4",
            )
    }
}
