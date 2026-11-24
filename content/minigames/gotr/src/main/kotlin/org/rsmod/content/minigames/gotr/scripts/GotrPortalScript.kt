package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.SynthType
import jakarta.inject.Inject
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.invtx.invDel
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.output.soundSynth
import org.rsmod.api.player.output.spam
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.baseAgilityLvl
import org.rsmod.api.player.stat.runecraftingLvl
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.minigames.gotr.GotrHud
import org.rsmod.content.minigames.gotr.gotrColourfulFadeDisabled
import org.rsmod.content.minigames.gotr.gotrPortalBottomVisible
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.content.skills.runecrafting.RunecraftAltarExitEvent
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrPortalScript
@Inject
constructor(private val game: GotrGame, private val hud: GotrHud) : PluginScript() {
    override fun ScriptContext.startup() {
        for ((rune, portal) in PORTALS) {
            onOpLoc1(portal) { enter(rune) }
            onOpLoc2(portal) { toggleTalisman(rune) }
        }
        onOpLoc1(BLOOD_EXIT_PORTAL) {
            if (game.isOnAltarVisit(player)) {
                game.returnFromAltar(player)
                spam("You step through the portal and find yourself back in the temple.")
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
            player.spam("You step through the portal and find yourself back in the temple.")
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
        val overlay = OVERLAYS[rune]
        hud.hideHud(player)
        if (overlay != null && !player.gotrColourfulFadeDisabled) {
            hud.showPortalOverlay(player, overlay.first, overlay.second)
            soundSynth(SynthType(PORTAL_SOUND))
            delay(PORTAL_DELAY)
            if (naturallyOpen && (!game.isMember(player) || !game.isPortalOpen(rune))) {
                hud.finishPortalOverlay(player)
                hud.hideAtmosphere(player)
                mesbox("The Guardian is dormant. Its energy might return soon.")
                return
            }
        } else {
            delay(PORTAL_DELAY)
        }
        game.visitAltar(player, dest)
        telejump(dest)
        if (player.coords != dest) {
            game.leave(player)
            if (consumed != null) {
                inv[talismanSlot] = consumed
            }
            if (overlay != null) {
                hud.finishPortalOverlay(player)
                hud.hideAtmosphere(player)
            }
            return
        }
        spam("You step through the rift and find yourself at the $altarName Altar.")
        if (overlay != null) {
            hud.finishPortalOverlay(player)
            delay(1)
            hud.hideAtmosphere(player)
        }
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

    private suspend fun ProtectedAccess.climb(destination: CoordGrid) {
        if (player.baseAgilityLvl < AGILITY_REQUIREMENT) {
            mes("You need an Agility level of $AGILITY_REQUIREMENT to climb this rubble.")
            return
        }
        val start = player.coords
        anim("seq.death_human_climbing_down")
        delay(10)
        soundSynth(SynthType(RUBBLE_SOUND), loops = 6, delay = 19)
        exactMove(
            start = start,
            end = destination,
            delay1 = 0,
            delay2 = CLIMB_CYCLES,
            dir = if (destination.x > start.x) 1536 else 512,
        )
        soundSynth(SynthType(RUBBLE_LANDING_SOUND), delay = CLIMB_CYCLES)
    }

    private suspend fun ProtectedAccess.enterHugeRemains() {
        if (!game.isMember(player)) {
            mes("There's no need to do that right now.")
            return
        }
        if (!game.isHugeRemainsPortalOpen()) {
            return
        }
        hud.hideHud(player)
        if (!player.gotrColourfulFadeDisabled) {
            hud.showPortalOverlay(player, HUGE_OVERLAY.first, HUGE_OVERLAY.second)
            soundSynth(SynthType(PORTAL_SOUND))
        }
        delay(PORTAL_DELAY)
        if (!game.isMember(player) || !game.isHugeRemainsPortalOpen()) {
            hud.finishPortalOverlay(player)
            hud.hideAtmosphere(player)
            return
        }
        player.gotrPortalBottomVisible = true
        telejump(HUGE_REMAINS_LANDING)
        if (player.coords != HUGE_REMAINS_LANDING) {
            player.gotrPortalBottomVisible = false
            hud.finishPortalOverlay(player)
            hud.hideAtmosphere(player)
            return
        }
        spam(PORTAL_STEP_MESSAGE)
        hud.finishPortalOverlay(player)
        delay(1)
        hud.hideAtmosphere(player)
    }

    private suspend fun ProtectedAccess.leaveHugeRemains() {
        if (!game.isMember(player) || !player.gotrPortalBottomVisible) {
            return
        }
        hud.hideHud(player)
        if (!player.gotrColourfulFadeDisabled) {
            hud.showPortalOverlay(player, HUGE_OVERLAY.first, HUGE_OVERLAY.second)
            soundSynth(SynthType(PORTAL_SOUND))
        }
        delay(PORTAL_DELAY)
        if (!game.isMember(player) || !player.gotrPortalBottomVisible) {
            hud.finishPortalOverlay(player)
            hud.hideAtmosphere(player)
            return
        }
        game.returnFromHugePortal(player)
        spam(PORTAL_STEP_MESSAGE)
        hud.finishPortalOverlay(player)
        delay(1)
        hud.hideAtmosphere(player)
    }

    private companion object {
        const val BLOOD_EXIT_PORTAL = "loc.bloodtemple_exit_portal"
        const val AGILITY_SHORTCUT_TOP = "loc.gotr_agility_shortcut_top"
        const val AGILITY_SHORTCUT_BOTTOM = "loc.gotr_agility_shortcut_bottom"
        const val HUGE_PORTAL_TOP = "loc.gotr_agility_portal_top"
        const val HUGE_PORTAL_BOTTOM = "loc.gotr_agility_portal_bottom_parent"
        const val AGILITY_REQUIREMENT = 56
        const val PORTAL_DELAY = 2
        const val PORTAL_SOUND = 1098
        const val RUBBLE_SOUND = 2454
        const val RUBBLE_LANDING_SOUND = 2455
        const val CLIMB_CYCLES = 90
        const val PORTAL_STEP_MESSAGE =
            "You step through the portal and find yourself in another part of the temple."
        val HUGE_REMAINS_LANDING = CoordGrid(3592, 9503, 0)
        val AGILITY_EAST_LANDING = CoordGrid(3637, 9503, 0)
        val AGILITY_WEST_LANDING = CoordGrid(3633, 9503, 0)

        val HUGE_OVERLAY = 44090 to 15855475

        val OVERLAYS =
            mapOf(
                "air" to (38742 to 15724013),
                "water" to (44091 to 527582),
                "earth" to (44089 to 2809369),
                "fire" to (44092 to 16293385),
                "mind" to (44092 to 16293385),
                "body" to (44091 to 527582),
                "cosmic" to (44091 to 527582),
                "chaos" to (44092 to 16293385),
                "nature" to (44089 to 2809369),
                "law" to (44091 to 527582),
                "death" to (38742 to 15724013),
                "blood" to (35737 to 12262933),
            )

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
                "air" to CoordGrid(2841, 4829, 0),
                "water" to CoordGrid(2726, 4832, 0),
                "earth" to CoordGrid(2655, 4830, 0),
                "fire" to CoordGrid(2574, 4849, 0),
                "mind" to CoordGrid(2793, 4828, 0),
                "body" to CoordGrid(2521, 4834, 0),
                "cosmic" to CoordGrid(2162, 4833, 0),
                "chaos" to CoordGrid(2281, 4837, 0),
                "nature" to CoordGrid(2400, 4835, 0),
                "law" to CoordGrid(2464, 4818, 0),
                "death" to CoordGrid(2208, 4830, 0),
                "blood" to CoordGrid(3239, 4832, 0),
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
