package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.game.process.GameLifecycle
import org.rsmod.api.invtx.invAddOrDrop
import org.rsmod.api.player.output.mes
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.script.onCommand
import org.rsmod.api.script.onEvent
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.minigames.gotr.gotrCatalyticPoints
import org.rsmod.content.minigames.gotr.gotrElementalPoints
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.player.SessionStateEvent
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrScript
@Inject
constructor(private val game: GotrGame, private val objRepo: ObjRepository) : PluginScript() {
    override fun ScriptContext.startup() {
        onEvent<GameLifecycle.LateCycle> { game.tick() }
        onEvent<SessionStateEvent.Logout> { game.logout(player) }
        onEvent<SessionStateEvent.Login> { game.login(player) }

        onCommand("gotr") {
            desc = "Guardians of the Rift debug controls"
            invalidArgs = USAGE
            cheat { runCheat() }
        }
    }

    private fun Cheat.runCheat() {
        when (args.firstOrNull()?.lowercase()) {
            "join" -> {
                game.forceJoin(player)
                player.mes("GOTR ${game.statusText()}")
            }
            "start" -> {
                game.forceJoin(player)
                game.forcePreparation()
                player.mes("GOTR ${game.statusText()}")
            }
            "prep" -> {
                game.forcePreparation()
                player.mes("GOTR ${game.statusText()}")
            }
            "active" -> {
                game.forceActive()
                player.mes("GOTR ${game.statusText()}")
            }
            "win" -> {
                game.forceWin()
                player.mes("GOTR ${game.statusText()}")
            }
            "fail" -> {
                game.forceFail()
                player.mes("GOTR ${game.statusText()}")
            }
            "status" -> player.mes("GOTR ${game.statusText()}")
            "hold" -> {
                val locked = game.togglePowerLock()
                player.mes("GOTR power lock ${if (locked) "on" else "off"}")
                player.mes("GOTR ${game.statusText()}")
            }
            "power" -> {
                val value = argInt(1)
                if (value == null) {
                    player.mes("Usage: ::gotr power <value>")
                    return
                }
                game.forcePower(value)
                player.mes("GOTR ${game.statusText()}")
            }
            "portals" -> {
                val elemental = args.getOrNull(1)
                val catalytic = args.getOrNull(2)
                if (elemental == null || catalytic == null) {
                    player.mes("Usage: ::gotr portals <elemental> <catalytic>")
                    return
                }
                if (!game.forcePortals(elemental, catalytic)) {
                    player.mes(
                        "Could not open portals. Join the minigame first and check the rune " +
                            "names. Elemental: air water earth fire. Catalytic: mind body " +
                            "cosmic chaos nature law death blood."
                    )
                    return
                }
                player.mes("GOTR ${game.statusText()}")
            }
            "huge" -> {
                if (!game.forceHugePortal()) {
                    player.mes("Could not open the huge portal.")
                    return
                }
                player.mes("GOTR huge portal open for ${game.hugePortalTicksRemaining()} ticks")
            }
            "wave" -> {
                val count = argInt(1) ?: 8
                if (!game.forceWave(count)) {
                    player.mes("Could not spawn a wave.")
                    return
                }
                player.mes("GOTR spawned a wave of $count creatures")
            }
            "points" -> {
                val elemental = argInt(1)
                if (elemental == null) {
                    player.mes("Usage: ::gotr points <elemental> [catalytic]")
                    return
                }
                val catalytic = argInt(2) ?: elemental
                player.gotrElementalPoints = elemental.coerceAtLeast(0)
                player.gotrCatalyticPoints = catalytic.coerceAtLeast(0)
                player.mes("GOTR points elemental=$elemental catalytic=$catalytic")
            }
            "pearls" -> {
                val count = (argInt(1) ?: 500).coerceAtLeast(1)
                player.invAddOrDrop(objRepo, "obj.abyssal_pearl", count)
                player.mes("GOTR added $count abyssal pearls")
            }
            "essence" -> {
                val requested = (argInt(1) ?: 100).coerceAtLeast(1)
                val count = minOf(requested, player.inv.freeSpace())
                if (count <= 0) {
                    player.mes("Your inventory is full.")
                    return
                }
                player.invAddOrDrop(objRepo, "obj.gotr_guardian_essence", count)
                player.mes("GOTR added $count guardian essence")
            }
            "cells" -> {
                val count = (argInt(1) ?: 1).coerceAtLeast(1)
                for (cell in CELLS) {
                    player.invAddOrDrop(objRepo, cell, count)
                }
                player.mes("GOTR added $count of each cell")
            }
            "fragments" -> {
                val count = (argInt(1) ?: 24).coerceAtLeast(1)
                player.invAddOrDrop(objRepo, "obj.gotr_guardian_fragment", count)
                player.mes("GOTR added $count guardian fragments")
            }
            "stones" -> {
                val count = (argInt(1) ?: 1).coerceAtLeast(1)
                for (stone in STONES) {
                    player.invAddOrDrop(objRepo, stone, count)
                }
                player.mes("GOTR added $count of each guardian stone")
            }
            "needle" -> {
                player.invAddOrDrop(objRepo, "obj.needle", 1)
                player.mes("GOTR added a needle")
            }
            else -> player.mes(USAGE)
        }
    }

    private fun Cheat.argInt(index: Int): Int? = args.getOrNull(index)?.toIntOrNull()

    private companion object {
        const val USAGE =
            "Usage: ::gotr join|start|prep|active|win|fail|status|power <n>|" +
                "portals <elemental> <catalytic>|huge|wave [n]|points <elemental> [catalytic]|" +
                "pearls [n]|essence [n]|cells [n]|fragments [n]|stones [n]|needle|hold"

        val STONES =
            listOf(
                GotrGame.STONE_ELEMENTAL,
                GotrGame.STONE_CATALYTIC,
                GotrGame.STONE_POLYELEMENTAL,
                GotrGame.STONE_POLYCATALYTIC,
            )

        val CELLS =
            listOf(
                "obj.gotr_cell_uncharged",
                "obj.gotr_cell_tier1",
                "obj.gotr_cell_tier2",
                "obj.gotr_cell_tier3",
                "obj.gotr_cell_tier4",
            )
    }
}
