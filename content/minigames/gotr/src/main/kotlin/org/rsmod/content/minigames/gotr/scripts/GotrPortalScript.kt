package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.invtx.invDel
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.baseAgilityLvl
import org.rsmod.api.player.stat.runecraftingLvl
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.minigames.gotr.gotrPortalBottomVisible
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.content.skills.runecrafting.RunecraftAltarExitEvent
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrPortalScript @Inject constructor(private val game: GotrGame) : PluginScript() {
    override fun ScriptContext.startup() {
        for ((rune, portal) in PORTALS) {
            onOpLoc1(portal) { enter(rune) }
            onOpLoc2(portal) { toggleTalisman(rune) }
        }
        onOpLoc1(BLOOD_EXIT_PORTAL) {
            if (game.isOnAltarVisit(player)) {
                game.returnFromAltar(player)
            }
        }
        onOpLoc1(AGILITY_SHORTCUT_TOP) { climb(AGILITY_EAST_LANDING) }
        onOpLoc1(AGILITY_SHORTCUT_BOTTOM) { climb(AGILITY_WEST_LANDING) }
        onOpLoc1(HUGE_PORTAL_TOP) { enterHugeRemains() }
        onOpLoc1(HUGE_PORTAL_BOTTOM) { leaveHugeRemains() }
        onEvent<RunecraftAltarExitEvent> {
            if (!game.isOnAltarVisit(player)) {
                return@onEvent
            }
            cancelled = true
            game.returnFromAltar(player)
        }
    }

    private suspend fun ProtectedAccess.enter(rune: String) {
        if (!game.isMember(player)) {
            mes("You need to be inside the Temple of the Eye to use this.")
            return
        }
        val naturallyOpen = game.isPortalOpen(rune)
        val talisman = "obj.gotr_portal_talisman_$rune"
        if (!game.portalsAvailable() || (!naturallyOpen && !inv.contains(talisman))) {
            mes("This rift is not currently active.")
            return
        }
        if (STONE_TYPES.any { inv.contains(it) }) {
            mesbox(
                "You should feed the guardian stones to the Great Guardian before making more of them."
            )
            return
        }
        val altarName = DISPLAY_NAMES.getValue(rune)
        val levelRequirement = LEVEL_REQUIREMENTS.getValue(rune)
        if (player.runecraftingLvl < levelRequirement) {
            mesbox("You need a Runecraft level of $levelRequirement to enter the $altarName rift.")
            return
        }
        QUEST_REQUIREMENTS[rune]?.let { (quest, questName) ->
            if (!QuestRequirements.hasCompleted(player, quest)) {
                mesbox("You need to have completed $questName to enter the $altarName rift.")
                return
            }
        }

        val dest = LANDINGS.getValue(rune)
        val talismanSlot =
            if (naturallyOpen) -1 else inv.indexOfFirst { it?.id == talisman.asRSCM(RSCMType.OBJ) }
        val consumed = if (talismanSlot >= 0) inv[talismanSlot] else null
        if (!naturallyOpen) {
            if (consumed == null) {
                return
            }
            if (invDel(inv, talisman, 1, slot = talismanSlot).failure) {
                return
            }
        }
        game.visitAltar(player, dest)
        telejump(dest)
        if (player.coords != dest) {
            game.leave(player)
            if (consumed != null) {
                inv[talismanSlot] = consumed
            }
            return
        }
        spam("You step through the rift and find yourself at the $altarName Altar.")
    }

    private fun ProtectedAccess.toggleTalisman(rune: String) {
        val symbol = "varbit.gotr_talisman_toggle_$rune"
        val current = player.vars[symbol]
        VarPlayerIntMapSetter.set(player, symbol, if (current == 0) 1 else 0)
        mes(
            if (current == 0) {
                "You will no longer receive portal talismans from this altar."
            } else {
                "You will receive portal talismans from this altar."
            },
        )
    }

    private fun ProtectedAccess.climb(destination: CoordGrid) {
        if (player.baseAgilityLvl < AGILITY_REQUIREMENT) {
            mes("You need an Agility level of $AGILITY_REQUIREMENT to use this shortcut.")
            return
        }
        telejump(destination)
    }

    private suspend fun ProtectedAccess.enterHugeRemains() {
        if (!game.isMember(player) || !game.isHugeRemainsPortalOpen()) {
            return
        }
        delay(PORTAL_DELAY)
        if (!game.isMember(player) || !game.isHugeRemainsPortalOpen()) {
            return
        }
        player.gotrPortalBottomVisible = true
        telejump(HUGE_REMAINS_LANDING)
        if (player.coords != HUGE_REMAINS_LANDING) {
            player.gotrPortalBottomVisible = false
            return
        }
        spam(PORTAL_STEP_MESSAGE)
    }

    private suspend fun ProtectedAccess.leaveHugeRemains() {
        if (!game.isMember(player) || !player.gotrPortalBottomVisible) {
            return
        }
        delay(PORTAL_DELAY)
        if (!game.isMember(player) || !player.gotrPortalBottomVisible) {
            return
        }
        game.returnFromHugePortal(player)
        spam(PORTAL_STEP_MESSAGE)
    }

    private companion object {
        const val BLOOD_EXIT_PORTAL = "loc.bloodtemple_exit_portal"
        const val AGILITY_SHORTCUT_TOP = "loc.gotr_agility_shortcut_top"
        const val AGILITY_SHORTCUT_BOTTOM = "loc.gotr_agility_shortcut_bottom"
        const val HUGE_PORTAL_TOP = "loc.gotr_agility_portal_top"
        const val HUGE_PORTAL_BOTTOM = "loc.gotr_agility_portal_bottom_child"
        const val AGILITY_REQUIREMENT = 56
        const val PORTAL_DELAY = 3
        const val PORTAL_STEP_MESSAGE =
            "You step through the portal and find yourself in another part of the temple."
        val HUGE_REMAINS_LANDING = CoordGrid(3592, 9503, 0)
        val AGILITY_EAST_LANDING = CoordGrid(3637, 9503, 0)
        val AGILITY_WEST_LANDING = CoordGrid(3633, 9503, 0)

        val STONE_TYPES =
            listOf(
                GotrGame.STONE_ELEMENTAL,
                GotrGame.STONE_CATALYTIC,
                GotrGame.STONE_POLYELEMENTAL,
                GotrGame.STONE_POLYCATALYTIC,
            )

        val PORTALS =
            mapOf(
                "air" to "loc.gotr_portal_air",
                "water" to "loc.gotr_portal_water",
                "earth" to "loc.gotr_portal_earth",
                "fire" to "loc.gotr_portal_fire",
                "mind" to "loc.gotr_portal_mind",
                "body" to "loc.gotr_portal_body",
                "cosmic" to "loc.gotr_portal_cosmic",
                "chaos" to "loc.gotr_portal_chaos",
                "nature" to "loc.gotr_portal_nature",
                "law" to "loc.gotr_portal_law",
                "death" to "loc.gotr_portal_death",
                "blood" to "loc.gotr_portal_blood",
            )

        val LANDINGS =
            mapOf(
                "air" to CoordGrid(2841, 4830, 0),
                "water" to CoordGrid(2725, 4832, 0),
                "earth" to CoordGrid(2657, 4830, 0),
                "fire" to CoordGrid(2576, 4848, 0),
                "mind" to CoordGrid(2793, 4829, 0),
                "body" to CoordGrid(2519, 4847, 0),
                "cosmic" to CoordGrid(2142, 4813, 0),
                "chaos" to CoordGrid(2280, 4837, 0),
                "nature" to CoordGrid(2400, 4835, 0),
                "law" to CoordGrid(2464, 4819, 0),
                "death" to CoordGrid(2208, 4830, 0),
                "blood" to CoordGrid(3231, 4832, 0),
            )

        val DISPLAY_NAMES =
            mapOf(
                "air" to "Air",
                "water" to "Water",
                "earth" to "Earth",
                "fire" to "Fire",
                "mind" to "Mind",
                "body" to "Body",
                "cosmic" to "Cosmic",
                "chaos" to "Chaos",
                "nature" to "Nature",
                "law" to "Law",
                "death" to "Death",
                "blood" to "Blood",
            )

        val LEVEL_REQUIREMENTS =
            mapOf(
                "air" to 1,
                "mind" to 2,
                "water" to 5,
                "earth" to 9,
                "fire" to 14,
                "body" to 20,
                "cosmic" to 27,
                "chaos" to 35,
                "nature" to 44,
                "law" to 54,
                "death" to 65,
                "blood" to 77,
            )

        val QUEST_REQUIREMENTS =
            mapOf(
                "cosmic" to ("quest_lostcity" to "Lost City"),
                "law" to ("quest_trollstronghold" to "Troll Stronghold"),
                "death" to ("quest_mourning2" to "Mourning's End Part II"),
                "blood" to ("quest_sinsofthefather" to "Sins of the Father"),
            )
    }
}
