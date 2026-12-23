package org.rsmod.content.bosses.kalphitequeen

import dev.openrune.types.MesAnimType
import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.random.GameRandom
import org.rsmod.api.script.onOpNpc1
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class KalphiteOldMan @Inject constructor(private val random: GameRandom) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.kalphite_oldman") { startDialogue(it.npc) { talk() } }
    }

    private suspend fun Dialogue.talk() {
        when (random.of(4)) {
            0 -> {
                chatNpc(laugh, "She likes to be tickled hehehehe.")
                chatPlayer(confused, "Okay...")
            }
            1 -> chatNpc(neutral, "No thanks, I don't want any.")
            2 -> {
                chatNpc(shifty, "Pst, wanna hear a secret?")
                when (choice2("Sure!", 1, "No thanks.", 2)) {
                    1 -> {
                        chatPlayer(happy, "Sure!")
                        chatNpc(shocked, "They've got six legs... SIX!")
                    }
                    else -> chatPlayer(neutral, "No thanks.")
                }
            }
            else -> scream()
        }
    }

    private suspend fun Dialogue.scream() {
        chatNpc(scared, "AAAAAAAAARRRRRRGGGGGHHHHHHHH!")
        while (true) {
            when (choice2("What's wrong?", 1, "I'll leave you to it then...", 2)) {
                1 -> {
                    chatPlayer(quiz, "What's wrong?")
                    chatNpc(scared, "AAAAAAAAARRRRRRGGGGGHHHHHHHH!")
                }
                else -> {
                    chatPlayer(confused, "I'll leave you to it then...")
                    return
                }
            }
        }
    }

    private val Dialogue.scared: MesAnimType
        get() = mesanim("mesanim.scared")
}
