package org.rsmod.content.bosses.kalphitequeen

import jakarta.inject.Inject
import org.rsmod.api.config.constants
import org.rsmod.api.game.process.GameLifecycle
import org.rsmod.api.player.ironman.isAnyIronman
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.api.script.onOpLoc3
import org.rsmod.api.script.onOpLocU
import org.rsmod.game.entity.Player
import org.rsmod.game.loc.BoundLocInfo
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class KalphiteQueenLair
@Inject
constructor(
    private val locRepo: LocRepository,
    private val instance: KalphiteQueenInstance,
    private val lairState: KalphiteQueenLairState,
) : PluginScript() {

    private var Player.desertHardDiaryComplete by
        boolVarBit("varbit.desert_diary_hard_complete")

    override fun ScriptContext.startup() {
        onEvent<GameLifecycle.LateCycle> { lairState.tick() }

        onOpLocU(SURFACE_ENTRANCE, ROPE) { attachSurfaceRope(it.loc) }
        onOpLocU(SURFACE_ENTRANCE_WITH_ROPE, ROPE) { mes(ALREADY_ATTACHED) }
        onOpLoc1(SURFACE_ENTRANCE) { mes(NEED_ROPE) }
        onOpLoc1(SURFACE_ENTRANCE_WITH_ROPE) { teleport(SURFACE_LANDING) }
        onOpLoc1(BURROW_EXIT) { teleport(SURFACE_EXIT) }

        onOpLocU(CHAMBER_ENTRANCE, ROPE) { attachChamberRope(it.loc) }
        onOpLocU(CHAMBER_ENTRANCE_WITH_ROPE, ROPE) { mes(ALREADY_ATTACHED) }
        onOpLoc1(CHAMBER_ENTRANCE) { mes(NEED_ROPE) }
        onOpLoc2(CHAMBER_ENTRANCE) { mes(NEED_ROPE) }
        onOpLoc1(CHAMBER_ENTRANCE_WITH_ROPE) { enterChamber() }
        onOpLoc2(CHAMBER_ENTRANCE_WITH_ROPE) { enterChamber() }
        onOpLoc3(CHAMBER_ENTRANCE) { lairState.peek(this) }
        onOpLoc3(CHAMBER_ENTRANCE_WITH_ROPE) { lairState.peek(this) }
        onOpLoc1(CHAMBER_EXIT) {
            if (instance.session(player) != null) {
                instance.leave(this)
                return@onOpLoc1
            }
            teleport(CHAMBER_EXIT_LANDING)
        }
    }

    private suspend fun ProtectedAccess.enterChamber() {
        if (player.isAnyIronman) {
            instance.enter(this)
            return
        }
        teleport(CHAMBER_LANDING)
    }

    private fun ProtectedAccess.attachSurfaceRope(loc: BoundLocInfo) {
        if (!attachRope(loc, SURFACE_ENTRANCE_WITH_ROPE, surface = true)) return
        teleport(SURFACE_LANDING)
    }

    private fun ProtectedAccess.attachChamberRope(loc: BoundLocInfo) {
        attachRope(loc, CHAMBER_ENTRANCE_WITH_ROPE, surface = false)
    }

    private fun ProtectedAccess.attachRope(
        loc: BoundLocInfo,
        withRope: String,
        surface: Boolean,
    ): Boolean {
        if (invDel(inv, ROPE, 1).failure) {
            mes(NEED_ROPE)
            return false
        }
        if (surface) {
            vars[SURFACE_ROPE_VARBIT] = 1
        } else {
            vars[CHAMBER_ROPE_VARBIT] = 1
            vars[CHAMBER_ENTRANCE_VARBIT] = 2
        }
        val duration =
            if (player.desertHardDiaryComplete) {
                Int.MAX_VALUE
            } else {
                constants.lootdrop_duration
            }
        locRepo.del(loc, duration)
        val access = this
        locRepo.add(loc.coords, withRope, duration, loc.angle, loc.shape) {
            if (duration != Int.MAX_VALUE) {
                if (surface) {
                    access.vars[SURFACE_ROPE_VARBIT] = 0
                } else {
                    access.vars[CHAMBER_ROPE_VARBIT] = 0
                    access.vars[CHAMBER_ENTRANCE_VARBIT] = 0
                }
            }
        }
        return true
    }

    private companion object {
        private const val SURFACE_ENTRANCE = "loc.kalphite_burrow_entrance"
        private const val SURFACE_ENTRANCE_WITH_ROPE = "loc.kalphite_burrow_entrance_withrope"
        private const val BURROW_EXIT = "loc.kalphite_burrow_exit"
        private const val CHAMBER_ENTRANCE = "loc.kalphite_chamber_entrance_update"
        private const val CHAMBER_ENTRANCE_WITH_ROPE = "loc.kalphite_chamber_entrance_withrope"
        private const val CHAMBER_EXIT = "loc.kalphite_chamber_exit"
        private const val ROPE = "obj.rope"
        private const val SURFACE_ROPE_VARBIT = "varbit.kalphite_chamber_entrance_rope"
        private const val CHAMBER_ROPE_VARBIT = "varbit.kalphite_rope_2"
        private const val CHAMBER_ENTRANCE_VARBIT = "varbit.kalphite_chamber_entrance"

        private const val NEED_ROPE = "You need a rope to do that."
        private const val ALREADY_ATTACHED = "There's already a rope attached to this entrance."

        private val SURFACE_LANDING = CoordGrid(3483, 9510, 2)
        private val SURFACE_EXIT = CoordGrid(3226, 3108, 0)
        private val CHAMBER_LANDING = CoordGrid(3508, 9493, 0)
        private val CHAMBER_EXIT_LANDING = CoordGrid(3508, 9497, 2)
    }
}
