package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.invtx.invDel
import org.rsmod.api.player.output.mes
import org.rsmod.api.random.GameRandom
import org.rsmod.api.script.onEvent
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.minigames.gotr.gotrTalismanToggleAir
import org.rsmod.content.minigames.gotr.gotrTalismanToggleBlood
import org.rsmod.content.minigames.gotr.gotrTalismanToggleBody
import org.rsmod.content.minigames.gotr.gotrTalismanToggleChaos
import org.rsmod.content.minigames.gotr.gotrTalismanToggleCosmic
import org.rsmod.content.minigames.gotr.gotrTalismanToggleDeath
import org.rsmod.content.minigames.gotr.gotrTalismanToggleEarth
import org.rsmod.content.minigames.gotr.gotrTalismanToggleFire
import org.rsmod.content.minigames.gotr.gotrTalismanToggleLaw
import org.rsmod.content.minigames.gotr.gotrTalismanToggleMind
import org.rsmod.content.minigames.gotr.gotrTalismanToggleNature
import org.rsmod.content.minigames.gotr.gotrTalismanToggleWater
import org.rsmod.content.quest.area.alkharid.templeoftheeye.TempleOfTheEye
import org.rsmod.content.skills.runecrafting.items.AbyssalLantern
import org.rsmod.content.skills.runecrafting.RunecraftCraftEvent
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrAltarScript
@Inject
constructor(
    private val game: GotrGame,
    private val random: GameRandom,
    private val temple: TempleOfTheEye,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onEvent<RunecraftCraftEvent> {
            if (temple.isTutorial(player)) {
                temple.onTutorialAltarCraft(player, altarRune, guardianEssence)
                return@onEvent
            }
            craft(player, altarRune, guardianEssence, combination)
        }
    }

    private fun craft(player: Player, altarRune: String, essence: Int, combination: Boolean) {
        if (essence <= 0 || !game.isMember(player)) {
            return
        }
        val altar = altarRune.removePrefix("obj.").removeSuffix("rune")
        val elemental = altar in ELEMENTAL_ALTARS
        val stone =
            when {
                combination && elemental -> GotrGame.STONE_POLYELEMENTAL
                combination -> GotrGame.STONE_POLYCATALYTIC
                elemental -> GotrGame.STONE_ELEMENTAL
                else -> GotrGame.STONE_CATALYTIC
            }
        player.invAdd(player.inv, stone, essence)
        chargeCell(player, altar)
        rollTalisman(player, altar, essence)
    }

    private fun chargeCell(player: Player, altar: String) {
        val tier = cellTier(altar)
        val current = CELLS.indexOfFirst { player.inv.contains(it) }
        if (current >= 0) {
            if (current + 1 >= tier) {
                player.mes("Your cell absorbs a small amount of excess energy.")
                return
            }
            if (player.invDel(player.inv, CELLS[current], 1).failure) {
                return
            }
            if (player.invAdd(player.inv, CELLS[tier - 1], 1).failure) {
                player.invAdd(player.inv, CELLS[current], 1)
                return
            }
            player.mes("Your cell absorbs a high amount of excess energy.")
            return
        }
        if (!player.inv.contains(UNCHARGED)) {
            return
        }
        if (player.invDel(player.inv, UNCHARGED, 1).failure) {
            return
        }
        if (player.invAdd(player.inv, CELLS[tier - 1], 1).failure) {
            player.invAdd(player.inv, UNCHARGED, 1)
            return
        }
        player.mes("Your cell absorbs a high amount of excess energy.")
    }

    private fun rollTalisman(player: Player, altar: String, essence: Int) {
        if (!talismanEnabled(player, altar)) {
            return
        }
        val talisman = "obj.gotr_portal_talisman_$altar"
        val denominator = AbyssalLantern.talismanDenominator(player)
        repeat(essence) {
            if (random.of(denominator) == 0) {
                player.invAdd(player.inv, talisman, 1)
            }
        }
    }

    private fun talismanEnabled(player: Player, altar: String): Boolean =
        when (altar) {
            "air" -> !player.gotrTalismanToggleAir
            "water" -> !player.gotrTalismanToggleWater
            "earth" -> !player.gotrTalismanToggleEarth
            "fire" -> !player.gotrTalismanToggleFire
            "mind" -> !player.gotrTalismanToggleMind
            "body" -> !player.gotrTalismanToggleBody
            "cosmic" -> !player.gotrTalismanToggleCosmic
            "chaos" -> !player.gotrTalismanToggleChaos
            "nature" -> !player.gotrTalismanToggleNature
            "law" -> !player.gotrTalismanToggleLaw
            "death" -> !player.gotrTalismanToggleDeath
            "blood" -> !player.gotrTalismanToggleBlood
            else -> false
        }

    private fun cellTier(altar: String): Int =
        when (altar) {
            "air", "mind", "body" -> 1
            "water", "cosmic", "chaos" -> 2
            "earth", "nature", "law" -> 3
            "fire", "death", "blood" -> 4
            else -> 1
        }

    private companion object {
        const val UNCHARGED = "obj.gotr_cell_uncharged"

        val CELLS =
            listOf(
                "obj.gotr_cell_tier1",
                "obj.gotr_cell_tier2",
                "obj.gotr_cell_tier3",
                "obj.gotr_cell_tier4",
            )
        val ELEMENTAL_ALTARS = setOf("air", "water", "earth", "fire")
    }
}
