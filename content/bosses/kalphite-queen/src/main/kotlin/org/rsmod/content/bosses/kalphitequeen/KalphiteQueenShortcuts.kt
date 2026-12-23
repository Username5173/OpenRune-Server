package org.rsmod.content.bosses.kalphitequeen

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.config.Constants
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.agilityLvl
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.content.travel.maptransports.MapTransportTable
import org.rsmod.game.entity.Player
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class KalphiteQueenShortcuts
@Inject
constructor(
    private val transports: MapTransportTable,
    private val lairState: KalphiteQueenLairState,
) : PluginScript() {

    private val Player.desertEliteDiaryComplete by
        boolVarBit("varbit.desert_diary_elite_complete")

    override fun ScriptContext.startup() {
        onOpLoc1(CREVICE) { squeezeThrough(it.loc) }
        onOpLoc2(CREVICE) { lairState.listen(this) }
        onOpLoc1(CRACK) { lairState.peek(this) }
        onOpLoc1(TUNNEL) { enterTunnel(it.loc) }
        onOpLoc1(BLOCKED_TUNNEL_LEFT) { enterTunnel(it.loc) }
        onOpLoc1(BLOCKED_TUNNEL_RIGHT) { enterTunnel(it.loc) }
    }

    private suspend fun ProtectedAccess.enterTunnel(loc: BoundLocInfo) {
        if (!QuestRequirements.hasCompleted(player, QUEST_DEATH_TO_THE_DORGESHUUN)) {
            mes("It looks like the tunnel is blocked at the other end.")
            return
        }
        with(transports) { travel(loc.id, op = 1) }
    }

    private suspend fun ProtectedAccess.squeezeThrough(loc: BoundLocInfo) {
        if (player.agilityLvl < AGILITY_LEVEL) {
            mes("You need level $AGILITY_LEVEL Agility in order to contort your body through this crack.")
            return
        }
        if (!player.desertEliteDiaryComplete) {
            mes("You need to complete the elite Desert Diary to use this shortcut.")
            return
        }

        arriveDelay()
        if (loc.coords == CREVICE_WEST) {
            squeezeWestToEast()
        } else {
            squeezeEastToWest()
        }
    }

    private suspend fun ProtectedAccess.squeezeWestToEast() {
        sound(SYNTH_CRACK_ENTER)
        delay(1)
        anim(SEQ_CRACK_ENTER, delay = CRACK_ANIM_DELAY)
        exactMove(player.coords, CREVICE_WEST, 0, MOVE_CYCLES, Constants.em_face_east)
        sound(SYNTH_TUNNEL_WALK, delay = TUNNEL_SOUND_DELAY)
        delay(1)

        anim(SEQ_TUNNEL_WALK)
        exactMove(CREVICE_WEST, CREVICE_EAST, 0, MOVE_CYCLES, Constants.em_face_south)
        delay(1)

        anim(SEQ_CRACK_LEAVE)
        exactMove(CREVICE_EAST, CREVICE_EAST_LANDING, 0, MOVE_CYCLES, Constants.em_face_south)
        sound(SYNTH_CRACK_LEAVE)
        delay(1)
    }

    private suspend fun ProtectedAccess.squeezeEastToWest() {
        sound(SYNTH_CRACK_ENTER)
        delay(1)
        anim(SEQ_CRACK_ENTER, delay = CRACK_ANIM_DELAY)
        exactMove(player.coords, CREVICE_EAST, 0, MOVE_CYCLES, Constants.em_face_south)
        sound(SYNTH_TUNNEL_WALK, delay = TUNNEL_SOUND_DELAY)
        delay(1)

        anim(SEQ_TUNNEL_WALK)
        exactMove(CREVICE_EAST, CREVICE_WEST, 0, MOVE_CYCLES, Constants.em_face_east)
        delay(1)

        anim(SEQ_CRACK_LEAVE)
        exactMove(CREVICE_WEST, CREVICE_WEST_LANDING, 0, MOVE_CYCLES, Constants.em_face_east)
        sound(SYNTH_CRACK_LEAVE)
        delay(1)
    }

    private fun ProtectedAccess.sound(id: Int, delay: Int = 0) {
        soundSynth(RSCM.getReverseMapping(RSCMType.SYNTH, id), delay = delay)
    }

    private companion object {
        private const val CREVICE = "loc.kalphite_wall_shortcut"
        private const val CRACK = "loc.kalphite_peek_crack"
        private const val TUNNEL = "loc.kalphite_hive_wall_update_entrance"
        private const val BLOCKED_TUNNEL_LEFT = "loc.dorgesh_caves_kalphite_l"
        private const val BLOCKED_TUNNEL_RIGHT = "loc.dorgesh_caves_kalphite_r"
        private const val QUEST_DEATH_TO_THE_DORGESHUUN = "quest_deathtothedorgeshuun"

        private const val AGILITY_LEVEL = 86
        private const val MOVE_CYCLES = 30
        private const val CRACK_ANIM_DELAY = 17
        private const val TUNNEL_SOUND_DELAY = 17
        private const val SEQ_CRACK_ENTER = "seq.agility_shortcut_crack_enter"
        private const val SEQ_TUNNEL_WALK = "seq.agilty_shortcut_tunnel_walk"
        private const val SEQ_CRACK_LEAVE = "seq.agility_shortcut_crack_leave"

        private const val SYNTH_CRACK_ENTER = 2676
        private const val SYNTH_TUNNEL_WALK = 2489
        private const val SYNTH_CRACK_LEAVE = 2490

        private val CREVICE_WEST = CoordGrid(3501, 9510, 2)
        private val CREVICE_WEST_LANDING = CoordGrid(3500, 9510, 2)
        private val CREVICE_EAST = CoordGrid(3506, 9506, 2)
        private val CREVICE_EAST_LANDING = CoordGrid(3506, 9505, 2)
    }
}
