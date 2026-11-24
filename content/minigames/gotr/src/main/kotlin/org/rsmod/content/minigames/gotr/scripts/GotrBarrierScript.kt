package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.api.script.onOpLoc3
import org.rsmod.api.script.onOpLoc4
import org.rsmod.api.script.onOpNpc3
import org.rsmod.content.minigames.gotr.GotrEnterResult
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.minigames.gotr.GotrRules
import org.rsmod.content.minigames.gotr.gotrColourfulFadeDisabled
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrBarrierScript @Inject constructor(private val game: GotrGame) : PluginScript() {
    override fun ScriptContext.startup() {
        for (barrier in BARRIER_LOCS) {
            onOpLoc1(barrier) { crossBarrier(quick = false) }
            onOpLoc2(barrier) { peek() }
            onOpLoc3(barrier) { crossBarrier(quick = true) }
            onOpLoc4(barrier) { toggleVisualEffects() }
        }
        onOpNpc3("npc.gotr_tamara_2op") { game.toggleBarrierLock(player) }
    }

    private suspend fun ProtectedAccess.crossBarrier(quick: Boolean) {
        if (player.coords.z >= GotrRules.ARENA_MIN_Z) {
            if (!quick) {
                delay(2)
            }
            game.leave(player)
            telejump(GotrRules.LOBBY_ARRIVAL)
            return
        }
        if (!quick) {
            delay(2)
        }
        when (val result = game.tryEnter(player)) {
            is GotrEnterResult.Allowed -> {
                telejump(GotrRules.ARENA_ARRIVAL)
                if (player.coords != GotrRules.ARENA_ARRIVAL) {
                    game.leave(player)
                }
            }
            is GotrEnterResult.Denied -> mesbox(result.message)
        }
    }

    private suspend fun ProtectedAccess.peek() {
        mesbox(game.peekMessage())
    }

    private fun ProtectedAccess.toggleVisualEffects() {
        val disabled = !player.gotrColourfulFadeDisabled
        player.gotrColourfulFadeDisabled = disabled
        mes(
            if (disabled) {
                "Portal visual effects are now disabled."
            } else {
                "Portal visual effects are now enabled."
            },
        )
    }

    private companion object {
        val BARRIER_LOCS =
            listOf("loc.gotr_barrier", "loc.gotr_barrier_closed", "loc.gotr_barrier_noentry")
    }
}
