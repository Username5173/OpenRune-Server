package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.types.aconverted.SynthType
import jakarta.inject.Inject
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.output.soundSynth
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.statAdvance
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.api.script.onOpLocU
import org.rsmod.content.minigames.gotr.GotrDefence
import org.rsmod.content.minigames.gotr.GotrDefenceRules
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.minigames.gotr.GotrPhase
import org.rsmod.content.quest.area.alkharid.templeoftheeye.TempleOfTheEye
import org.rsmod.content.quest.area.alkharid.templeoftheeye.TempleOfTheEyeTutorial
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrCellScript
@Inject
constructor(
    private val game: GotrGame,
    private val defence: GotrDefence,
    private val temple: TempleOfTheEye,
    private val tutorial: TempleOfTheEyeTutorial,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(UNCHARGED_TABLE) { takeUncharged(10) }
        onOpLoc2(UNCHARGED_TABLE) { takeUncharged(1) }
        onOpLoc1(WEAK_TABLE) {
            if (temple.isTutorial(player)) {
                tutorial.takeWeakCell(this)
            } else {
                takeWeak()
            }
        }
        onOpLoc2(WEAK_TABLE) { takeChisel() }

        for (tile in TILES) {
            onOpLoc1(tile) {
                if (temple.isTutorial(player)) {
                    tutorial.placeCell(this, it.loc.coords)
                } else {
                    useTile(it.loc.coords)
                }
            }
            for (cell in GotrDefenceRules.CELLS + UNCHARGED) {
                onOpLocU(tile, cell) {
                    if (temple.isTutorial(player)) {
                        tutorial.placeCell(this, it.loc.coords, cell)
                    } else {
                        useTile(it.loc.coords, cell)
                    }
                }
            }
            onOpLocU(tile, FRAGMENT) { useTile(it.loc.coords) }
        }
        for ((station, catalytic) in GUARDIAN_STATIONS) {
            onOpLoc1(station) {
                if (temple.isTutorial(player)) {
                    tutorial.assemble(this, it.loc.coords, catalytic)
                } else {
                    assemble(it.loc.coords, catalytic)
                }
            }
            onOpLocU(station, CHISEL) {
                if (temple.isTutorial(player)) {
                    tutorial.assemble(this, it.loc.coords, catalytic)
                } else {
                    assemble(it.loc.coords, catalytic)
                }
            }
            for (cell in GotrDefenceRules.CELLS + UNCHARGED) {
                onOpLocU(station, cell) {
                    if (temple.isTutorial(player)) {
                        tutorial.assemble(this, it.loc.coords, catalytic, cell)
                    } else {
                        assemble(it.loc.coords, catalytic, cell)
                    }
                }
            }
        }
        for (barrier in BARRIER_TILES) {
            for (cell in GotrDefenceRules.CELLS + UNCHARGED) {
                onOpLocU(barrier, cell) {
                    val tile = defence.siteTileForBarrier(it.loc.coords)
                    if (tile != null) {
                        useTile(tile, cell)
                    }
                }
            }
        }
    }

    private suspend fun ProtectedAccess.takeUncharged(amount: Int) {
        if (!game.isMember(player)) {
            return
        }
        val held = inv.count(UNCHARGED)
        val count = minOf(amount, MAX_UNCHARGED - held, inv.freeSpace())
        if (count <= 0) {
            if (held >= MAX_UNCHARGED) {
                mesbox("You can only carry ten of these at a time.")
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
                mesbox("It looks like you'll need 12 guardian fragments to repair this.")
                return
            }
            if (invDel(inv, FRAGMENT, GotrDefenceRules.REPAIR_FRAGMENTS).failure) {
                return
            }
            if (!defence.repair(coords)) {
                invAdd(inv, FRAGMENT, GotrDefenceRules.REPAIR_FRAGMENTS)
                return
            }
            anim("seq.human_pickupfloor")
            game.rewardCell(
                player,
                GotrDefenceRules.REPAIR_ENERGY,
                GotrDefenceRules.REPAIR_ENERGY,
                0.0,
            )
            mes(
                "The magical power of the guardian essence restores the cell tile. " +
                    "It can now fit a charged cell again."
            )
            return
        }
        val beforeTier = defence.barrierTier(coords) ?: 0
        val beforeHp = defence.barrierHealth(coords) ?: 0
        val selection = selectCell(selected, coords, TILE_NO_CELL) ?: return
        if (invDel(inv, selection.first, 1).failure) {
            return
        }
        val use = defence.placeCell(coords, selection.second)
        if (use == null) {
            invAdd(inv, selection.first, 1)
            return
        }
        anim("seq.human_pickupfloor")
        soundSynth(
            SynthType(
                when (use.verb) {
                    "creates" -> CELL_PLACE_SOUND
                    "strengthens" -> CELL_STRENGTHEN_SOUND
                    else -> CELL_RECHARGE_SOUND
                }
            )
        )
        if (selection.first != UNCHARGED && game.phase() == GotrPhase.ACTIVE) {
            val xp =
                GotrDefenceRules.BARRIER_XP[selection.second - 1] +
                    if (use.verb == "strengthens") STRENGTHEN_BONUS_XP else 0.0
            val maxHp = GotrDefenceRules.BARRIER_HITPOINTS[use.tier - 1]
            val full = use.verb == "recharges" && beforeTier == use.tier && beforeHp >= maxHp
            if (full) {
                game.rewardFullBarrierRecharge(player, use.energy, xp.toInt())
            } else {
                game.rewardCell(player, use.energy, use.energy, xp)
            }
        }
        if (use.verb != "creates") {
            mes(
                "The ${TIER_NAMES[selection.second - 1]} cell is consumed as it " +
                    "<col=ff0000>${use.verb}</col> the barrier.",
            )
        }
    }

    private suspend fun ProtectedAccess.assemble(
        coords: CoordGrid,
        catalytic: Boolean,
        selected: String? = null,
    ) {
        if (!game.isMember(player) || game.phase() == GotrPhase.ENDED) {
            return
        }
        if (!inv.contains(CHISEL)) {
            mes("You need a chisel to carve the essence into a guardian.")
            return
        }
        if (defence.guardianCount() >= defence.guardianLimit()) {
            mes("There are already enough rift guardians in the room.")
            return
        }
        val selection = selectCell(selected, null, GUARDIAN_NO_CELL) ?: return
        spam("You scrape together what usable components you can find.")
        anim("seq.human_pickupfloor")
        soundSynth(SynthType(GUARDIAN_SCRAPE_SOUND), loops = 2)
        delay(2)
        if (!game.isMember(player) || game.phase() == GotrPhase.ENDED) {
            return
        }
        if (!inv.contains(CHISEL)) {
            return
        }
        spam("You carve out a place for the cell and carefully place it inside the guardian.")
        anim("seq.gotr_chisel_guardian")
        soundSynth(SynthType(GUARDIAN_CHISEL_SOUND), loops = 2)
        delay(2)
        if (!game.isMember(player) || game.phase() == GotrPhase.ENDED) {
            return
        }
        if (invDel(inv, selection.first, 1).failure) {
            return
        }
        val spawned =
            defence.guardianCount() < defence.guardianLimit() &&
                defence.assemble(selection.second, catalytic, coords)
        delay(1)
        if (spawned) {
            spam(
                "The powers of the ${TIER_NAMES[selection.second - 1]} cell extend into the " +
                    "essence. A Guardian comes to life."
            )
            soundSynth(SynthType(GUARDIAN_ALIVE_SOUND))
        } else {
            spam("The powers of the cell extend into the essence, but no guardian forms.")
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

    private suspend fun ProtectedAccess.selectCell(
        selected: String?,
        coords: CoordGrid?,
        noCellMessage: String,
    ): Pair<String, Int>? {
        val chosen =
            selected?.takeIf { inv.contains(it) }
                ?: GotrDefenceRules.CELLS.lastOrNull { inv.contains(it) }
                ?: UNCHARGED.takeIf { inv.contains(it) }
        if (chosen == null) {
            objbox(GotrDefenceRules.CELLS.first(), noCellMessage)
            return null
        }
        if (chosen == UNCHARGED) {
            if (!canUseUncharged()) {
                objbox(GotrDefenceRules.CELLS.first(), noCellMessage)
                return null
            }
            if (coords != null && (defence.barrierTier(coords) ?: 0) != 0) {
                objbox(GotrDefenceRules.CELLS.first(), noCellMessage)
                return null
            }
            return UNCHARGED to 1
        }
        return chosen to (GotrDefenceRules.CELLS.indexOf(chosen) + 1)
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
        const val CELL_PLACE_SOUND = 5455
        const val CELL_STRENGTHEN_SOUND = 5441
        const val CELL_RECHARGE_SOUND = 5428
        const val GUARDIAN_SCRAPE_SOUND = 942
        const val GUARDIAN_CHISEL_SOUND = 2586
        const val GUARDIAN_ALIVE_SOUND = 956
        const val STRENGTHEN_BONUS_XP = 10.0
        const val TILE_NO_CELL = "You need a charged cell to place on the tile."
        const val GUARDIAN_NO_CELL =
            "You will need a charged cell to power any rift guardians you create from this " +
                "essence pile."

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

        val BARRIER_TILES =
            listOf(
                "loc.gotr_barrier_tier1",
                "loc.gotr_barrier_tier1_3x3",
                "loc.gotr_barrier_tier2",
                "loc.gotr_barrier_tier2_3x3",
                "loc.gotr_barrier_tier3",
                "loc.gotr_barrier_tier3_3x3",
                "loc.gotr_barrier_tier4",
                "loc.gotr_barrier_tier4_3x3",
            )
    }
}
