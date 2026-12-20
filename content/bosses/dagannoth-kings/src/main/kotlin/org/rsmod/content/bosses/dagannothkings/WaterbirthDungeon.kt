package org.rsmod.content.bosses.dagannothkings

import jakarta.inject.Inject
import org.rsmod.api.config.Constants
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.agilityLvl
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.script.onIfModalButton
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.api.script.onOpLoc3
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

private var ProtectedAccess.cwsWarningState by intVarBit("varbit.cws_warning_1")

class WaterbirthDungeon @Inject constructor() : PluginScript() {

    override fun ScriptContext.startup() {
        onOpLoc1("loc.dagannoth_caveentrance_rock") {
            if (it.loc.coords == MAIN_ENTRANCE) {
                enterMainCave()
            }
        }
        onOpLoc1("loc.dagannoth_caveentrance_ice") {
            if (it.loc.coords == ASKELADDEN_ENTRANCE) {
                travel(LADDER_ROOM)
            } else {
                travel(ICE_ENTRANCE_FIRST_ROOM)
            }
        }
        onOpLoc1("loc.dagannoth_rocky_steps") { fadeTravel(ROCKY_STEPS_EXIT) }

        onOpLoc1("loc.dagannoth_crevice") { squeezeThrough(it.loc.coords) }

        onOpLoc1("loc.dagexp_entrance_ladder") { climb(LADDER_ROOM, delayTicks = 0) }
        onOpLoc1("loc.dagexp_exit_ladder") { climbExitLadder() }

        onOpLoc1("loc.dagannoth_ladder_base_ext2") {
            climbOption(ASKELADDEN_EXIT, DUNGEON_ENTRY)
        }
        onOpLoc2("loc.dagannoth_ladder_base_ext2") { climbWithFade(ASKELADDEN_EXIT) }
        onOpLoc3("loc.dagannoth_ladder_base_ext2") { climbExt2Down(DUNGEON_ENTRY) }

        // No capture covers this z=1 iron ladder; its surface landing is assumed to match ext2.
        onOpLoc1("loc.dagannoth_ladder_base") {
            climbOption(ASKELADDEN_EXIT, LADDER_ROOM)
        }
        onOpLoc2("loc.dagannoth_ladder_base") { climb(ASKELADDEN_EXIT) }
        onOpLoc3("loc.dagannoth_ladder_base") { climb(LADDER_ROOM) }

        onOpLoc1("loc.dagannoth_waterbirth_rock_climb_agility_shortcut_bottom") {
            climbRocks(ROCKS_BOTTOM_DESTINATION, Constants.em_face_south)
        }
        onOpLoc1("loc.dagannoth_waterbirth_rock_climb_agility_shortcut_top") {
            climbRocks(ROCKS_TOP_DESTINATION, Constants.em_face_north)
        }

        for (route in VERIFIED_CLIMBS + UNVERIFIED_CLIMBS) {
            onOpLoc1(route.loc) { climb(route.destination) }
        }

        onIfModalButton(CWS_WARNING_YES) {
            ifClose()
            telejump(ROCK_ENTRANCE_FIRST_ROOM)
        }
        onIfModalButton(CWS_WARNING_NO) { ifClose() }
        onIfModalButton(CWS_WARNING_CLOSE) { ifClose() }
        onIfModalButton(CWS_WARNING_TOGGLE) {
            val state = cwsWarningState
            if (state < WARNING_SHOWN_ENOUGH) {
                return@onIfModalButton
            }
            if (state == WARNING_OFF) {
                cwsWarningState = WARNING_SHOWN_ENOUGH
                mes(WARNING_ON_MESSAGE)
            } else {
                cwsWarningState = WARNING_OFF
                mes(WARNING_OFF_MESSAGE)
            }
        }
    }

    private suspend fun ProtectedAccess.enterMainCave() {
        arriveDelay()
        val state = cwsWarningState
        if (state >= WARNING_OFF) {
            delay(1)
            telejump(ROCK_ENTRANCE_FIRST_ROOM)
            return
        }
        val shown =
            if (state < WARNING_SHOWN_ENOUGH) {
                val next = state + 1
                cwsWarningState = next
                next
            } else {
                state
            }
        ifOpenMainModal(CWS_WARNING_INTERFACE)
        ifSetHide(CWS_WARNING_LAYER, hide = shown < WARNING_SHOWN_ENOUGH)
    }

    private suspend fun ProtectedAccess.travel(destination: CoordGrid) {
        arriveDelay()
        delay(1)
        telejump(destination)
    }

    private suspend fun ProtectedAccess.fadeTravel(destination: CoordGrid) {
        arriveDelay()
        fadeOut()
        delay(1)
        telejump(destination)
        fadeIn()
        closeFadeOverlay(cycles = 2)
    }

    private suspend fun ProtectedAccess.climbOption(
        upDestination: CoordGrid,
        downDestination: CoordGrid,
    ) {
        arriveDelay()
        startDialogue {
            val up =
                choice2(
                    "Climb Up.",
                    true,
                    "Climb Down.",
                    false,
                    title = "Climb up or down the ladder?",
                )
            climb(if (up) upDestination else downDestination)
        }
    }

    private suspend fun ProtectedAccess.climb(
        destination: CoordGrid,
        delayTicks: Int = 1,
    ) {
        arriveDelay()
        if (delayTicks > 0) {
            delay(delayTicks)
        }
        telejump(destination)
    }

    private suspend fun ProtectedAccess.climbWithFade(destination: CoordGrid) {
        arriveDelay()
        anim("seq.human_reachforladder")
        fadeOut()
        delay(1)
        telejump(destination)
        delay(1)
        fadeIn()
        closeFadeOverlay(cycles = 2)
    }

    private suspend fun ProtectedAccess.climbExt2Down(destination: CoordGrid) {
        arriveDelay()
        delay(2)
        anim("seq.human_reachforladder")
        delay(1)
        telejump(destination)
    }

    private suspend fun ProtectedAccess.climbExitLadder() {
        arriveDelay()
        if (!QuestRequirements.hasCompleted(player, "quest_horrorfromthedeep")) {
            mes("You must complete Horror from the Deep before you can use this ladder.")
            return
        }
        fadeOut()
        delay(1)
        telejump(LIGHTHOUSE_EXIT)
        fadeIn()
        closeFadeOverlay(cycles = 2)
    }

    private suspend fun ProtectedAccess.climbRocks(destination: CoordGrid, facing: Int) {
        arriveDelay()
        if (player.agilityLvl < ROCKS_AGILITY) {
            mes("You need an Agility level of at least $ROCKS_AGILITY to attempt this.")
            return
        }
        soundSynth("synth.climbing_loop", loops = 4, delay = 10)
        anim("seq.death_human_climbing_down", delay = 10)
        exactMove(coords, destination, delay1 = 10, delay2 = 120, dir = facing)
        delay(4)
        resetAnim()
    }

    private suspend fun ProtectedAccess.squeezeThrough(crevice: CoordGrid) {
        arriveDelay()
        if (player.agilityLvl < CREVICE_AGILITY) {
            mes("You need an Agility level of $CREVICE_AGILITY to squeeze through this crevice.")
            return
        }
        val destination = if (crevice.level == 3) CREVICE_DOWN else CREVICE_UP
        anim("seq.human_crawling")
        delay(1)
        spam("You crawl through the narrow crevice.")
        telejump(destination)
        resetAnim()
    }

    private fun ProtectedAccess.fadeOut() {
        fadeOverlay(0, 255, 0, 0, FADE_CLIENT_DURATION)
    }

    private fun ProtectedAccess.fadeIn() {
        fadeOverlay(0, 0, 0, 255, FADE_CLIENT_DURATION)
    }

    private data class Climb(val loc: String, val destination: CoordGrid)

    private companion object {
        val MAIN_ENTRANCE = CoordGrid(2519, 3738, 0)
        val ASKELADDEN_ENTRANCE = CoordGrid(2542, 3740, 0)
        val ROCKY_STEPS_EXIT = CoordGrid(2523, 3740, 0)
        val ASKELADDEN_EXIT = CoordGrid(2544, 3741, 0)

        val ROCK_ENTRANCE_FIRST_ROOM = CoordGrid(2442, 10146, 0)

        // The second ice entrance at 2743,3832 has no capture; this landing is assumed.
        val ICE_ENTRANCE_FIRST_ROOM = CoordGrid(2444, 10146, 0)

        val LADDER_ROOM = CoordGrid(2545, 10143, 0)

        val DUNGEON_ENTRY = CoordGrid(1799, 4406, 3)

        val LIGHTHOUSE_EXIT = CoordGrid(2506, 10018, 0)

        val ROCKS_BOTTOM_DESTINATION = CoordGrid(2547, 3744, 0)
        val ROCKS_TOP_DESTINATION = CoordGrid(2547, 3749, 0)

        const val CREVICE_AGILITY = 81
        const val ROCKS_AGILITY = 85
        val CREVICE_DOWN = CoordGrid(1862, 4406, 1)

        // No capture covers the return crevice; this mirrors the forward landing.
        val CREVICE_UP = CoordGrid(1852, 4406, 3)

        const val FADE_CLIENT_DURATION = 50

        const val CWS_WARNING_INTERFACE = "interface.cws_warning_1"
        const val CWS_WARNING_LAYER = "component.cws_warning_1:cws_warning_layer"
        const val CWS_WARNING_YES = "component.cws_warning_1:warn1"
        const val CWS_WARNING_NO = "component.cws_warning_1:warn2"
        const val CWS_WARNING_CLOSE = "component.cws_warning_1:cws_close"
        const val CWS_WARNING_TOGGLE = "component.cws_warning_1:cws_toggle_button"
        const val WARNING_SHOWN_ENOUGH = 6
        const val WARNING_OFF = 7
        const val WARNING_OFF_MESSAGE =
            "You have toggled this warning screen off. You will not see this warning screen " +
                "unless you speak to the Doomsayer in Lumbridge to turn it on again."
        const val WARNING_ON_MESSAGE =
            "You have toggled this warning screen interface on. You will continue to see this " +
                "warning screen until you turn it off."

        // Landings confirmed by rsprot 3433 or TSPS. The TSPS ladder26 capture's second side
        // is ladder27.
        val VERIFIED_CLIMBS =
            listOf(
                Climb("loc.dagexp_ladder1", CoordGrid(1810, 4405, 2)),
                Climb("loc.dagexp_ladder4", CoordGrid(1826, 4404, 3)),
                Climb("loc.dagexp_ladder9", CoordGrid(1799, 4385, 2)),
                Climb("loc.dagexp_ladder21", CoordGrid(1890, 4409, 0)),
                Climb("loc.dagexp_ladder26", CoordGrid(1824, 4382, 2)),
                Climb("loc.dagexp_ladder27", CoordGrid(1838, 4374, 2)),
                Climb("loc.dagexp_ladder29", CoordGrid(1850, 4387, 1)),
            )

        val UNVERIFIED_CLIMBS =
            listOf(
                Climb("loc.dagexp_ladder2", CoordGrid(1808, 4405, 3)),
                Climb("loc.dagexp_ladder3", CoordGrid(1823, 4404, 2)),
                Climb("loc.dagexp_ladder5", CoordGrid(1834, 4387, 2)),
                Climb("loc.dagexp_ladder6", CoordGrid(1834, 4389, 3)),
                Climb("loc.dagexp_ladder7", CoordGrid(1810, 4393, 1)),
                Climb("loc.dagexp_ladder8", CoordGrid(1811, 4394, 2)),
                Climb("loc.dagexp_ladder10", CoordGrid(1799, 4388, 1)),
                Climb("loc.dagexp_ladder11", CoordGrid(1797, 4382, 1)),
                Climb("loc.dagexp_ladder12", CoordGrid(1797, 4382, 2)),
                Climb("loc.dagexp_ladder13", CoordGrid(1800, 4369, 2)),
                Climb("loc.dagexp_ladder14", CoordGrid(1802, 4369, 1)),
                Climb("loc.dagexp_ladder15", CoordGrid(1828, 4362, 1)),
                Climb("loc.dagexp_ladder16", CoordGrid(1826, 4362, 2)),
                Climb("loc.dagexp_ladder17", CoordGrid(1863, 4374, 2)),
                Climb("loc.dagexp_ladder18", CoordGrid(1863, 4371, 1)),
                Climb("loc.dagexp_ladder19", CoordGrid(1864, 4390, 1)),
                Climb("loc.dagexp_ladder20", CoordGrid(1864, 4388, 2)),
                Climb("loc.dagexp_ladder22", CoordGrid(1890, 4407, 1)),
                Climb("loc.dagexp_ladder23", CoordGrid(1957, 4372, 1)),
                Climb("loc.dagexp_ladder24", CoordGrid(1957, 4371, 0)),
                Climb("loc.dagexp_ladder25", CoordGrid(1824, 4378, 3)),
                Climb("loc.dagexp_ladder28", CoordGrid(1838, 4378, 3)),
                Climb("loc.dagexp_ladder30", CoordGrid(1850, 4386, 2)),
                Climb("loc.dagexp_ladder31", CoordGrid(1932, 4378, 1)),
                Climb("loc.dagexp_ladder32", CoordGrid(1932, 4379, 2)),
                Climb("loc.dagexp_ladder33", CoordGrid(1961, 4391, 2)),
                Climb("loc.dagexp_ladder34", CoordGrid(1961, 4392, 3)),
            )
    }
}
