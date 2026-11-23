package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.game.process.GameLifecycle
import org.rsmod.api.player.output.mes
import org.rsmod.api.script.onCommand
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onPlayerQueueWithArgs
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.player.SessionStateEvent
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrScript @Inject constructor(private val game: GotrGame) : PluginScript() {
    override fun ScriptContext.startup() {
        onEvent<GameLifecycle.LateCycle> { game.tick() }
        onEvent<SessionStateEvent.Logout> { game.logout(player) }
        onEvent<SessionStateEvent.Login> { game.login(player) }
        onPlayerQueueWithArgs<String>(SUMMARY_QUEUE) { mesbox(it.args) }

        onCommand("gotr") {
            desc = "Guardians of the Rift debug controls"
            invalidArgs = "Usage: ::gotr join|start|prep|active|win|fail|status"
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
            else -> player.mes("Usage: ::gotr join|start|prep|active|win|fail|status")
        }
    }

    private companion object {
        const val SUMMARY_QUEUE = "queue.gotr_round_summary"
    }
}
