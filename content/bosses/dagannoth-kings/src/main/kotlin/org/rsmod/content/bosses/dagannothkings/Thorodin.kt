package org.rsmod.content.bosses.dagannothkings

import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.script.onOpNpc1
import org.rsmod.content.quest.manager.menu
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class Thorodin @Inject constructor() : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc1("npc.viking_frem_diary") {
            startDialogue(it.npc) { thorodin() }
        }
    }

    private suspend fun Dialogue.thorodin() {
        chatNpc(happy, "Hello!")
        while (true) {
            val options = buildList {
                add("Who are you?" to 0)
                add("I have a question about my Achievement Diary" to 1)
                if (player.vars["varbit.fremennik_diary_elite_complete"] != 0) {
                    add("About the Dagannoth Kings..." to 2)
                }
                add("Bye!" to 3)
            }
            when (menu(options)) {
                0 -> {
                    chatPlayer(quiz, "Who are you?")
                    chatNpc(happy, "Thorodin, taskmaster for the Fremennik Achievement Diary.")
                    chatPlayer(quiz, "What is the Achievement Diary?")
                    explainDiary()
                }

                1 -> {
                    chatPlayer(quiz, "I have a question about my Achievement diary.")
                    if (!diaryQuestions()) {
                        goodbye()
                        return
                    }
                }

                2 -> aboutDagannothKings()

                else -> {
                    goodbye()
                    return
                }
            }
        }
    }

    private suspend fun Dialogue.diaryQuestions(): Boolean {
        when (
            choice4(
                "What is the Achievement Diary?",
                1,
                "What are the rewards?",
                2,
                "How do I claim the rewards?",
                3,
                "Bye!",
                4,
            )
        ) {
            1 -> {
                chatPlayer(quiz, "What is the Achievement Diary?")
                explainDiary()
            }

            2 -> diaryRewards()

            3 -> {
                chatNpc(
                    happy,
                    "Just complete the tasks in the Fremennik Province so they're ticked off, then " +
                        "come and speak to me for your rewards.",
                )
            }

            else -> return false
        }
        return true
    }

    private suspend fun Dialogue.explainDiary() {
        chatNpc(
            happy,
            "It's a diary that helps you keep track of particular achievements. In the Fremennik " +
                "lands it can help you discover some quite useful things. Eventually, with enough " +
                "exploration, the inhabitants will reward you.",
        )
        chatNpc(happy, "You can see the list of tasks on the side-panel.")
    }

    private suspend fun Dialogue.diaryRewards() {
        chatNpc(
            happy,
            "Well, there are four different pairs of Fremennik sea boots, which match up with " +
                "the four levels of difficulty. Each has the same rewards as the previous level " +
                "and some additional benefits too... which tier of rewards",
        )
        chatNpc(happy, "would you like to know more about?")
        when (
            choice4(
                "Easy Rewards.",
                1,
                "Medium Rewards.",
                2,
                "Hard Rewards.",
                3,
                "Elite Rewards.",
                4,
            )
        ) {
            1 -> {
                chatPlayer(quiz, "Tell me more about the Easy rewards please!")
                chatNpc(
                    happy,
                    "If you complete all of the easy tasks in the Fremennik Province, Peer the " +
                        "Seer can bank items for you at all times and your enchanted lyre can hold " +
                        "an extra charge.",
                )
                chatPlayer(happy, "Thanks!")
            }

            2 -> {
                chatPlayer(quiz, "Tell me more about the Medium rewards please!")
                chatNpc(
                    happy,
                    "In addition to the easy rewards, your boots can teleport you to Rellekka once " +
                        "per day as well as an increased rate of gaining approval with your subjects.",
                )
                chatPlayer(happy, "Thanks!")
            }

            3 -> {
                chatPlayer(quiz, "Tell me more about the Hard rewards please!")
                chatNpc(
                    happy,
                    "In addition to the easy and medium benefits, you'll be able to change your " +
                        "lyre teleport location to Waterbirth Island, access two new Lunar spells and " +
                        "you'll receive extra Agility experience from the Rellekka rooftop",
                )
                chatNpc(happy, "course.")
                chatPlayer(happy, "Thanks!")
            }

            else -> {
                chatPlayer(quiz, "Tell me more about the Elite rewards please!")
                chatNpc(
                    happy,
                    "In addition to the previous tiers of rewards, your boots now have unlimited " +
                        "teleports to Rellekka, your lyre can be attuned to teleport you to Jatiszo " +
                        "or Neitiznot, you'll no longer need a seal of passage on Lunar Isle,",
                )
                chatNpc(
                    happy,
                    "Dagannoth bones will be dropped as notes and your subjects will approve of " +
                        "your kingdom management even faster than before.",
                )
                chatPlayer(happy, "Thanks!")
            }
        }
    }

    private suspend fun Dialogue.aboutDagannothKings() {
        if (!player.dagannothBonesUnnoted) {
            chatPlayer(quiz, "About the Dagannoth Kings...")
            chatNpc(
                happy,
                "Ah, yes. Because you've completed the elite tasks for the Fremennik Province, " +
                    "their bones will be noted for you.",
            )
            chatNpc(
                happy,
                "If you'd prefer, I can change it so they will drop their bones as they normally " +
                    "would?",
            )
            when (choice2("Yes, give me unnoted bones.", 1, "No, keep the bones noted.", 2)) {
                1 -> {
                    player.dagannothBonesUnnoted = true
                    chatNpc(
                        happy,
                        "Very well. In future, when you kill a Dagannoth King, they will drop " +
                            "their bones normally.",
                    )
                }

                else ->
                    chatNpc(
                        happy,
                        "Very well. If you change your mind, come talk to me again.",
                    )
            }
        } else {
            chatNpc(
                happy,
                "Ah, yes. You wanted the bones from the Dagannoth Kings to remain unnoted when " +
                    "you killed them.",
            )
            chatNpc(
                happy,
                "If you'd prefer, I can change them back to being noted instead?",
            )
            when (choice2("Yes, give me noted bones.", 1, "No, keep the bones unnoted.", 2)) {
                1 -> {
                    player.dagannothBonesUnnoted = false
                    chatNpc(
                        happy,
                        "Very well. In future, when you kill a Dagannoth King, their bones will " +
                            "be noted.",
                    )
                }

                else ->
                    chatNpc(
                        happy,
                        "Very well. If you change your mind, come talk to me again.",
                    )
            }
        }
    }

    private suspend fun Dialogue.goodbye() {
        chatPlayer(happy, "Bye!")
        chatNpc(happy, "See you later.")
    }
}
