package org.rsmod.content.quest.area.alkharid.templeoftheeye

import dev.openrune.types.MesAnimType
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.invtx.invDel
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.forcedWalk
import org.rsmod.api.player.stat.statBase
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.content.quest.manager.menu
import org.rsmod.content.quest.manager.startQuestPrompt
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid

private suspend fun Dialogue.persten(anim: MesAnimType, text: String) =
    chatNpcSpecific("Wizard Persten", "npc.tote_persten_alkharid_child", anim, text)

private suspend fun Dialogue.mage(anim: MesAnimType, text: String) =
    chatNpcSpecific("Mage of Zamorak", "npc.rcu_zammy_mage1_edgeb", anim, text)

internal fun ProtectedAccess.has(item: String): Boolean = inv.contains(item)

internal fun ProtectedAccess.hasAll(vararg items: String): Boolean = items.all(::has)

internal fun ProtectedAccess.give(item: String): Boolean =
    invAdd(inv, item, 1).failure.not()

internal fun ProtectedAccess.take(item: String): Boolean =
    invDel(inv, item, 1).failure.not()

internal suspend fun Dialogue.perstenDialogue(quest: TempleOfTheEye) {
    when (val stage = quest.stage(player)) {
        TempleOfTheEye.Stage.NotStarted -> perstenBeforeQuest(quest)
        TempleOfTheEye.Stage.Started -> perstenGiveAmulet(quest, short = true)
        TempleOfTheEye.Stage.Amulet -> perstenAmuletStage(quest)
        in TempleOfTheEye.Stage.MageTask..TempleOfTheEye.Stage.WaterGiven ->
            perstenWaitingForMage(quest, stage)
        in TempleOfTheEye.Stage.Abyss..TempleOfTheEye.Stage.PuzzleSolved ->
            perstenWaitingForMage(quest, stage)
        in TempleOfTheEye.Stage.Incantation..TempleOfTheEye.Stage.AmuletReturned ->
            perstenIncantation(quest, stage)
        TempleOfTheEye.Stage.WizardTower -> {
            persten(
                neutral,
                "Hello again! Did you take that incantation to Sedridor?",
            )
            if (
                !access.has(TempleOfTheEye.AbyssalIncantation) &&
                    player.vars["varbit.tote_received_incantation_before"] == 1
            ) {
                chatPlayer(sad, "I may have lost it.")
                persten(neutral, "No matter, I can give you a copy of mine. Try not to lose it this time!")
                if (access.give(TempleOfTheEye.AbyssalIncantation)) {
                    objbox(
                        TempleOfTheEye.AbyssalIncantation,
                        "Persten hands you a copy of the incantation.",
                    )
                }
            } else {
                chatPlayer(neutral, "Not yet.")
            }
            if (player.vars["varbit.tote_tower_teleport_used"] == 1) {
                persten(neutral, "Well hurry up! This could be the biggest discovery of our lifetimes!")
                return
            }
            persten(
                happy,
                "If you want, I can teleport you to the Wizards' Tower. Consider it a one-time " +
                    "gift from me.",
            )
            if (
                choice2(
                    "Yes.",
                    true,
                    "No.",
                    false,
                    title = "Teleport to the Wizards' Tower? You can only use this teleport once.",
                )
            ) {
                VarPlayerIntMapSetter.set(player, "varbit.tote_tower_teleport_used", 1)
                access.telejump(TempleOfTheEye.WizardTowerEntrance)
                player.mes("You are teleported to the Wizards' Tower.")
            } else {
                chatPlayer(neutral, "I think I'll walk.")
                persten(neutral, "Well let me know if you change your mind.")
            }
        }
        else -> persten(neutral, "I'll meet you at the Wizards' Tower.")
    }
}

private suspend fun Dialogue.perstenBeforeQuest(quest: TempleOfTheEye) {
    VarPlayerIntMapSetter.set(player, "varbit.tote_pre_story", 1)
    var askedWho = false
    persten(happy, "Hello!")
    chatPlayer(neutral, "Hey there.")
    while (true) {
        when (
            menu(
                "Who are you?" to 0,
                "What's a wizard doing in Al Kharid?" to 1,
                "See you around." to 2,
            )
        ) {
            0 -> {
                chatPlayer(quiz, "Who are you?")
                persten(
                    quiz,
                    "What? You haven't heard of me? The great Mia Persten of the Order of " +
                        "Wizards? The leading researcher in teleportation magic? The creator of " +
                        "the Home Teleport spell?",
                )
                chatPlayer(sad, "Oh, I'm sorry. I didn't mean to offend you. I'm ${player.displayName}.")
                persten(
                    happy,
                    "No offence taken! My research tends to take me far from the Wizards' Tower. " +
                        "I've been all across Gielinor and even to some other planes of existence!",
                )
                chatPlayer(quiz, "Other planes of existence? Sounds exciting!")
                persten(happy, "Exciting and terrifying! Brilliant, right?")
                askedWho = true
            }
            1 -> {
                if (askedWho) {
                    chatPlayer(quiz, "So what are you doing in Al Kharid?")
                    persten(neutral, "Should I not be in Al Kharid?")
                    chatPlayer(neutral, "Er... good question. I guess I just haven't seen a wizard around here before.")
                    persten(
                        happy,
                        "Well, maybe you should start expecting the unexpected! That way you can " +
                            "spend less time worrying about why I'm here, and more time asking " +
                            "life's real questions.",
                    )
                } else {
                    chatPlayer(quiz, "What's a wizard doing in Al Kharid?")
                    persten(neutral, "Why shouldn't a wizard be in Al Kharid?")
                    chatPlayer(neutral, "Er... good question. I guess I just haven't seen a wizard around here before.")
                    persten(
                        happy,
                        "Well for a start, I'm not just any wizard. The name's Mia Persten. I'm " +
                            "the leading researcher in teleportation magic for the Order of Wizards.",
                    )
                    chatPlayer(happy, "Pleased to meet you. I'm ${player.displayName}.")
                    persten(
                        happy,
                        "Now as for your question, maybe you should start expecting the " +
                            "unexpected! That way you can spend less time worrying about why I'm " +
                            "here, and more time asking life's real questions.",
                    )
                }
                chatPlayer(quiz, "Right... and what kind of questions are you referring to?")
                persten(
                    happy,
                    "Well, that's the thing. It's different for everyone! Why do trees grow from " +
                        "stumps substantially faster than from seeds? Where do meteorites come " +
                        "from? Why do we have to hold our arms out to teleport successfully?",
                )
                chatPlayer(neutral, "I don't know. What are the answers?")
                persten(happy, "I don't know either!")
                chatPlayer(quiz, "So you're in Al Kharid to work out how trees grow?")
                persten(happy, "No, silly! I came here to buy something.")
                chatPlayer(quiz, "Something?")
                if (!quest.canStart(player)) {
                    if (player.statBase("stat.runecrafting") < 10) {
                        persten(neutral, "That's right! Something! Tell me, what do you know of runecrafting?")
                        chatPlayer(sad, "Not a lot really.")
                        persten(
                            sad,
                            "A shame. Unfortunately, this something requires some understanding " +
                                "in that area.",
                        )
                    } else {
                        persten(neutral, "That's right! Something! Tell me, what do you know of the Abyss?")
                        chatPlayer(sad, "Not a lot really.")
                        persten(
                            sad,
                            "A shame. Unfortunately, this something requires somewhat of an " +
                                "abyssal understanding.",
                        )
                    }
                    mesbox("You do not meet all of the requirements to start the Temple of the Eye quest.")
                    return
                }
                persten(neutral, "That's right! Something! Tell me, what do you know of the Abyss?")
                chatPlayer(quiz, "The Abyss? I know all about the Abyss.")
                persten(quiz, "Really? It's quite unusual for an adventurer like yourself to have knowledge in that area.")
                chatPlayer(
                    neutral,
                    "Well I recently helped a group of Zamorakian wizards gain access to the Rune " +
                        "Essence Mine. In return, they gave me access to the Abyss.",
                )
                persten(
                    shocked,
                    "Zamorakian wizards? You do realise that the Z.M.I. are enemies to the Order " +
                        "of Wizards, right?",
                )
                chatPlayer(sad, "Maybe I shouldn't have mentioned that...")
                persten(
                    neutral,
                    "Oh, don't worry about it. The Order of Wizards may be a Saradominist group, " +
                        "but I've never personally had much time for gods. I prefer knowledge to " +
                        "religion.",
                )
                persten(
                    neutral,
                    "Still, it's maybe best you don't tell anyone else. I can't imagine my fellow " +
                        "wizards will be happy to know that you gave away details on their secret mine.",
                )
                persten(
                    quiz,
                    "Enough about them though. You've just shared quite the revelation with me! Is " +
                        "it really true that the Z.M.I. have found a way to access the Abyss?",
                )
                chatPlayer(neutral, "That's right.")
                persten(
                    happy,
                    "Well in that case, I think you might be the perfect person to aid me in a " +
                        "little task.",
                )
                if (org.rsmod.content.quest.manager.Quest.get("quest_onesmallfavour") != null) {
                    if (player.rsOneSmallFavour()) {
                        chatPlayer(
                            worried,
                            "A little task? This sounds like the time someone asked me for one " +
                                "small favour. I'm not sure if I'm ready for that again.",
                        )
                        persten(happy, "Oh, don't be silly! This will be fun!")
                        chatPlayer(neutral, "Alright, what kind of task is it?")
                    } else {
                        chatPlayer(quiz, "What kind of task?")
                    }
                } else {
                    chatPlayer(quiz, "What kind of task?")
                }
                persten(
                    quiz,
                    "Well I can't go telling you that until you agree, can I? Wouldn't want you " +
                        "sharing my secrets.",
                )
                chatPlayer(confused, "You're not giving me much to go on here.")
                persten(happy, "There'll be quite the reward for you at the end!")
                if (!startQuestPrompt(quest.quest)) {
                    chatPlayer(neutral, "I'd rather not get involved.")
                    persten(
                        sad,
                        "That's a shame. Well, you just let me know if you reconsider.",
                    )
                    return
                }
                quest.setStage(access, TempleOfTheEye.Stage.Started)
                perstenExplainAmulet(quest)
                return
            }
            else -> {
                chatPlayer(neutral, "See you around.")
                return
            }
        }
    }
}

private fun Player.rsOneSmallFavour(): Boolean =
    org.rsmod.content.quest.manager.QuestRequirements.hasCompleted(this, "quest_onesmallfavour")

private suspend fun Dialogue.perstenExplainAmulet(quest: TempleOfTheEye) {
    chatPlayer(neutral, "Alright, what do you need from me?")
    persten(
        happy,
        "You'll help? Great! Well first, a question for you: you say the Z.M.I. have gained " +
            "access to the Abyss? By any chance, are they using it to gain quick access to the " +
            "runic altars for runecrafting purposes?",
    )
    chatPlayer(quiz, "Yes, but how did you...")
    persten(
        happy,
        "I knew it! I've been wondering for some time how they've been creating so many runes. " +
            "I'd never considered that they'd somehow gained access to the Abyss, but I now " +
            "realise it was the obvious explanation.",
    )
    chatPlayer(quiz, "So is that what you're after? You want access to the Abyss as well?")
    persten(
        happy,
        "Well, yes, but actually, no. It seems we've jumped ahead a bit. Let's go back to why " +
            "I'm here.",
    )
    chatPlayer(quiz, "The 'something' you bought?")
    persten(happy, "The 'something' I bought! Here, take a look.")
    objbox(TempleOfTheEye.EyeAmulet, "Persten shows you an amulet.")
    persten(
        neutral,
        "A foolish archaeologist by the name of Asgarnia Smith recently found this washed up " +
            "near the Ruins of Uzer. Despite his apparent archaeological credentials, he " +
            "dismissed it as junk.",
    )
    persten(
        neutral,
        "Luckily, I was able to buy it from him before he disposed of it. Can you believe he " +
            "thought the 100 coins I paid was too much? If only he knew the true value of " +
            "something like this...",
    )
    chatPlayer(quiz, "Why is it so valuable?")
    persten(
        quiz,
        "You see that eye on it? That is the symbol of both the Order of Wizards and our home, " +
            "the Wizards' Tower. Thing is, that's only the start.",
    )
    persten(
        quiz,
        "From what I can tell, this amulet is thousands of years old, but our order was only " +
            "formed at the dawn of the Fifth Age. That wasn't even two hundred years ago!",
    )
    chatPlayer(confused, "But how...")
    persten(
        shocked,
        "Hang on! I'm not done yet. I also inspected the amulet for magical energies and found " +
            "something fascinating! I recognised two distinct magical signatures.",
    )
    persten(
        quiz,
        "The first is the same magic found in rune essence. That's already pretty exciting, but " +
            "it's the second that will blow your mind!",
    )
    chatPlayer(quiz, "What was it?")
    persten(
        neutral,
        "I'm getting to that! My, you do like interrupting, don't you? Don't worry, I understand. " +
            "I get quite excited about these things as well!",
    )
    persten(
        shocked,
        "Anyway, here's the big reveal for you: the second signature was energy from the Abyss!",
    )
    chatPlayer(
        quiz,
        "So you have an amulet with the symbol of your order on it, but it predates your order " +
            "by thousands of years?",
    )
    chatPlayer(
        quiz,
        "It also turned up miles from where your order is based, and is filled with energy from " +
            "a dimension that until recently, no one had even been to?",
    )
    persten(happy, "Now you see why this is so exciting!")
    chatPlayer(quiz, "So what do you need from me?")
    persten(
        neutral,
        "I need to find out where this amulet came from. It should be possible to trace it using " +
            "the abyssal energy it still contains.",
    )
    persten(neutral, "This is where you ask 'What's the catch?'")
    chatPlayer(bored, "*sigh* What's the catch?")
    persten(
        happy,
        "I'm glad you asked, ${player.displayName}! Unfortunately, the spell needed to trace the " +
            "amulet will only work properly from inside the Abyss.",
    )
    chatPlayer(neutral, "Oh I see where this is going. You don't have access to the Abyss, but I do.")
    persten(
        happy,
        "Precisely! While I don't care about the religious squabbling between the Z.M.I. and my " +
            "order, I still can't see them wanting to work with me any time soon.",
    )
    chatPlayer(quiz, "So I need to take this amulet to the Abyss and work out where it came from?")
    persten(
        neutral,
        "Correct! I imagine you'll need the help of your Z.M.I. friends. Just maybe don't tell " +
            "them who gave it to you.",
    )
    chatPlayer(neutral, "I'll visit the Mage of Zamorak in Varrock. He should be able to help me.")
    persten(neutral, "Return to me once you are done. Oh, and don't forget the amulet!")
    perstenGiveAmulet(quest, short = false)
}

private suspend fun Dialogue.perstenGiveAmulet(quest: TempleOfTheEye, short: Boolean) {
    if (!short) {
        if (!access.give(TempleOfTheEye.EyeAmulet)) {
            objbox(
                TempleOfTheEye.EyeAmulet,
                "Persten tries to hand you the amulet, but you don't have enough room to take it.",
            )
            return
        }
        VarPlayerIntMapSetter.set(player, "varbit.tote_received_amulet_before", 1)
        objbox(TempleOfTheEye.EyeAmulet, "Persten hands you the amulet.")
        quest.setStage(access, TempleOfTheEye.Stage.Amulet)
        return
    }
    persten(
        neutral,
        "Hello again! Here, take this amulet to your Z.M.I. friend in Varrock. Hopefully he can " +
            "tell us where it came from.",
    )
    if (!access.give(TempleOfTheEye.EyeAmulet)) {
        objbox(
            TempleOfTheEye.EyeAmulet,
            "Persten tries to hand you an amulet, but you don't have enough room to take it.",
        )
        return
    }
    VarPlayerIntMapSetter.set(player, "varbit.tote_received_amulet_before", 1)
    objbox(TempleOfTheEye.EyeAmulet, "Persten hands you an amulet.")
    quest.setStage(access, TempleOfTheEye.Stage.Amulet)
}

private suspend fun Dialogue.perstenAmuletStage(quest: TempleOfTheEye) {
    if (!access.has(TempleOfTheEye.EyeAmulet)) {
        persten(
            neutral,
            "Hello again! Here, take this amulet to your Z.M.I. friend in Varrock. Hopefully he " +
                "can tell us where it came from.",
        )
        if (!access.give(TempleOfTheEye.EyeAmulet)) {
            objbox(
                TempleOfTheEye.EyeAmulet,
                "Persten tries to hand you an amulet, but you don't have enough room to take it.",
            )
            return
        }
        objbox(TempleOfTheEye.EyeAmulet, "Persten hands you an amulet.")
        return
    }
    persten(happy, "Hello again! Any luck with that amulet?")
    chatPlayer(neutral, "Not yet.")
    persten(
        neutral,
        "You should take it to your Z.M.I. friend in Varrock. Hopefully he can tell us where it " +
            "came from.",
    )
}

private suspend fun Dialogue.perstenWaitingForMage(quest: TempleOfTheEye, stage: Int) {
    persten(happy, "Hello again! Any luck with that amulet?")
    if (!access.has(TempleOfTheEye.EyeAmulet)) {
        chatPlayer(sad, "Sorry, but I lost it.")
        persten(shocked, "You lost a one of a kind ancient artefact?")
        chatPlayer(sad, "Yes...")
        persten(
            neutral,
            "Well, good job I found it again. Here you go. Take it to your Z.M.I. friend in " +
                "Varrock. Hopefully he can tell us where it came from.",
        )
        if (access.give(TempleOfTheEye.EyeAmulet)) {
            objbox(TempleOfTheEye.EyeAmulet, "Persten hands you an amulet.")
        } else {
            objbox(
                TempleOfTheEye.EyeAmulet,
                "Persten tries to hand you an amulet, but you don't have enough room to take it.",
            )
        }
        return
    }
    chatPlayer(neutral, "Not yet.")
    when (stage) {
        in TempleOfTheEye.Stage.MageTask..TempleOfTheEye.Stage.WaterGiven ->
            persten(
                neutral,
                "You should take it to your Z.M.I. friend in Varrock. Hopefully he can tell us " +
                    "where it came from.",
            )
        else ->
            persten(
                neutral,
                "You should take it to your Z.M.I. friend in Varrock. Hopefully he can tell us " +
                    "where it came from.",
            )
    }
}

private suspend fun Dialogue.perstenIncantation(quest: TempleOfTheEye, stage: Int) {
    if (stage == TempleOfTheEye.Stage.Incantation) {
        persten(happy, "Hello again! Any luck with that amulet?")
        if (!access.has(TempleOfTheEye.AbyssalIncantation)) {
            chatPlayer(sad, "I lost the incantation.")
            persten(
                neutral,
                "You lost it? No matter, I can give you a copy of mine. Try not to lose it this " +
                    "time!",
            )
            if (access.give(TempleOfTheEye.AbyssalIncantation)) {
                objbox(
                    TempleOfTheEye.AbyssalIncantation,
                    "Persten hands you a copy of the incantation.",
                )
            }
            return
        }
        chatPlayer(happy, "Yes! I have an incantation that could lead us to wherever it came from.")
        persten(happy, "Brilliant! Let's have a look.")
        objbox(
            TempleOfTheEye.AbyssalIncantation,
            "You show the incantation to Persten and she quickly makes a copy for herself.",
        )
        persten(quiz, "Oh, fascinating! Hmm... But that would mean...")
        chatPlayer(quiz, "That would mean what?")
        persten(neutral, "Shhh! I'm thinking.")
        chatPlayer(bored, "...")
        persten(happy, "Yes... Two... no three more! Silly me! Counted myself didn't I.")
        persten(
            quiz,
            "Well it should be fine. I can't see them saying no. After all, it's their symbol as " +
                "well...",
        )
        chatPlayer(confused, "What are you on about?")
        persten(
            happy,
            "Oh yes, you're here! Brilliant! You'll be pleased to know that I've worked out what " +
                "we must do next.",
        )
        chatPlayer(quiz, "And that is?")
        persten(
            neutral,
            "Patience, young adventurer. Before we get to that, let me share with you my theory " +
                "on where this amulet came from.",
        )
        persten(
            happy,
            "While you were gone, I was thinking about why the amulet would have magical energy " +
                "from both rune essence and the Abyss. All of a sudden, it hit me!",
        )
        chatPlayer(confused, "Ouch?")
        persten(
            happy,
            "Quite the opposite! The source of this amulet must be an ancient teleportation " +
                "matrix to the runic altars, just like the one the Z.M.I. have in the Abyss!",
        )
        persten(
            happy,
            "This is good news, in case you were wondering! Access to a teleportation matrix like " +
                "that will be life changing when it comes to my work!",
        )
        persten(
            neutral,
            "Of course, the rest of my order will be very happy as well. It'll completely remove " +
                "the advantage the Z.M.I. currently have. Now there's a balance that Guthix " +
                "himself would love!",
        )
        quest.setStage(access, TempleOfTheEye.Stage.PerstenCopy)
    }
    if (stage <= TempleOfTheEye.Stage.PerstenCopy) {
        persten(
            neutral,
            "Ah, but this talk of the Z.M.I. has reminded me of something. Could I have that " +
                "amulet back?",
        )
        if (access.has(TempleOfTheEye.EyeAmulet)) {
            chatPlayer(neutral, "Here you go.")
            access.take(TempleOfTheEye.EyeAmulet)
            objbox(TempleOfTheEye.EyeAmulet, "You give the amulet back to Persten.")
        } else {
            chatPlayer(sad, "Maybe...")
            persten(neutral, "Don't worry, I found it for you. I'll keep hold of it for now.")
        }
        quest.setStage(access, TempleOfTheEye.Stage.AmuletReturned)
        persten(neutral, "Now, just give me a moment...")
        objbox(TempleOfTheEye.EyeAmulet, "Persten casts a spell on the amulet.")
        persten(neutral, "Ah, yes. Well, that's not surprising.")
        chatPlayer(quiz, "What is it?")
        persten(
            quiz,
            "Your Z.M.I. friends cast a transmission spell on the amulet. Had we taken it with us, " +
                "it would have transmitted all sorts of information back to them about the origin.",
        )
        persten(
            neutral,
            "It's not a problem. I suspected they might do something like this. The good news is " +
                "that this means they have no intention of using that incantation themselves.",
        )
        persten(
            neutral,
            "Anyway, I've modified their spell to send false information to them. They'll be none " +
                "the wiser.",
        )
        chatPlayer(
            quiz,
            "I thought you didn't care about religion? Why don't you want the Z.M.I. getting that " +
                "information?",
        )
        persten(
            happy,
            "Oh, my friend, you misunderstand. I have no issues with the Z.M.I. having the " +
                "information, but I don't want them getting it before I've even had a chance to " +
                "determine what it is!",
        )
        chatPlayer(neutral, "I see. So what now?")
        persten(
            happy,
            "Yes, back to business! The incantation is quite complex, so we will need the help of " +
                "three other wizards to perform it. I'm afraid I'm not including you in that, " +
                "although you are very talented!",
        )
        chatPlayer(quiz, "Thanks, I think... so where do we get these other wizards?")
        persten(
            happy,
            "From the Wizards' Tower of course! My fellow wizards won't be able to resist getting " +
                "their hands on a teleportation matrix, especially one that may be connected to " +
                "the history of our order!",
        )
        persten(
            neutral,
            "Now, you head to the Wizards' Tower and show that incantation to Sedridor. I have a " +
                "couple of things to prepare first, but I will join you there soon.",
        )
        persten(neutral, "Oh, and whatever you do, don't mention the Z.M.I. while you're there.")
        chatPlayer(neutral, "Alright, I'll see you soon.")
        quest.setStage(access, TempleOfTheEye.Stage.WizardTower)
    }
    if (player.vars["varbit.tote_tower_teleport_used"] == 1) {
        persten(neutral, "Well hurry up! This could be the biggest discovery of our lifetimes!")
        return
    }
    if (quest.stage(player) < TempleOfTheEye.Stage.WizardTower) {
        quest.setStage(access, TempleOfTheEye.Stage.WizardTower)
    }
    persten(
        happy,
        "Hey, if you want, I can teleport you to the Wizards' Tower. Consider it a one-time gift " +
            "from me.",
    )
    if (!choice2("Yes.", true, "No.", false, title = "Teleport to the Wizards' Tower? You can only use this teleport once.")) {
        chatPlayer(neutral, "I think I'll walk.")
        persten(neutral, "Well let me know if you change your mind.")
        return
    }
    VarPlayerIntMapSetter.set(player, "varbit.tote_tower_teleport_used", 1)
    access.telejump(TempleOfTheEye.WizardTowerEntrance)
    player.mes("You are teleported to the Wizards' Tower.")
}

internal suspend fun Dialogue.mageOfZamorakDialogue(quest: TempleOfTheEye) {
    val stage = quest.stage(player)
    mage(neutral, "Ah, you again. What do you want?")
    when {
        stage <= TempleOfTheEye.Stage.Amulet -> mageAmuletDiscussion(quest)
        stage == TempleOfTheEye.Stage.MageTask -> mageCheckTea(quest)
        stage == TempleOfTheEye.Stage.TeaGiven -> mageTeaGiven(quest)
        stage == TempleOfTheEye.Stage.WaterGiven -> mageOfferTeleport(quest)
        stage in TempleOfTheEye.Stage.Abyss..TempleOfTheEye.Stage.PuzzleSolved ->
            mageAfterAbyss(quest)
        else -> mageAfterAbyss(quest)
    }
}

private suspend fun Dialogue.mageAmuletDiscussion(quest: TempleOfTheEye) {
    when (
        menu(
            "I need your help with an amulet." to 0,
            "Can you tell me more about the Abyss?" to 1,
            "Can you tell me more about your group?" to 2,
            "Nothing. I'm just looking around." to 3,
        )
    ) {
        0 -> {
            chatPlayer(quiz, "I need your help with an amulet.")
            mage(quiz, "An amulet? What amulet?")
            if (!access.has(TempleOfTheEye.EyeAmulet)) {
                chatPlayer(sad, "Oh, I don't actually have it with me. I'll be back.")
                mage(neutral, "Right...")
                return
            }
            objbox(TempleOfTheEye.EyeAmulet, "You show the amulet to the Mage of Zamorak.")
            mage(quiz, "That eye on it... That is the symbol of the Order of Wizards. What's all this about?")
            chatPlayer(
                neutral,
                "The amulet is giving off abyssal energy. I was hoping you could help me work out " +
                    "where it came from.",
            )
            mage(neutral, "Why should I?")
            chatPlayer(neutral, "Well I did help you gain access to the Rune Essence Mine.")
            mage(neutral, "And we gave you knowledge on the Abyss in return. We owe you no further favours.")
            chatPlayer(
                quiz,
                "Are you not even slightly curious about how an amulet with the symbol of the " +
                    "Order of Wizards on it is giving off abyssal energy? After all, they don't " +
                    "have access to the Abyss.",
            )
            mage(angry, "I hope you're not about to tell me that you shared our secrets with the Saradominists?")
            chatPlayer(neutral, "Of course not.")
            mage(quiz, "Then where did you get the amulet?")
            chatPlayer(sad, "I... bought it from an archaeologist.")
            mage(neutral, "There's something off about all of this. Show it to me again.")
            objbox(
                TempleOfTheEye.EyeAmulet,
                "You show the amulet to the Mage of Zamorak again. As you do, he casts a spell upon it.",
            )
            chatPlayer(quiz, "What was that?")
            mage(quiz, "Just a spell to tell me more about it. It seems this amulet is very unusual.")
            chatPlayer(quiz, "So you'll help?")
            mage(neutral, "Very well, but first you must do something for me. Bring me a bucket of water and a strong cup of tea.")
            chatPlayer(quiz, "A strong cup of tea?")
            mage(
                neutral,
                "That's right. The tea seller just north east of here can give you one. He owes " +
                    "me, in fact, so just tell him Herbert sent you.",
            )
            chatPlayer(quiz, "Wait... Your name is Herbert?")
            mage(neutral, "Is that a problem?")
            chatPlayer(neutral, "I guess not. I just never had you down as a Herbert.")
            quest.setStage(access, TempleOfTheEye.Stage.MageTask)
        }
        1 -> mageAbyssLore()
        2 -> mageGroupLore()
        else -> chatPlayer(neutral, "Nothing. I'm just looking around.")
    }
}

private suspend fun Dialogue.mageAbyssLore() {
    chatPlayer(quiz, "Can you tell me more about the Abyss?")
    mage(
        neutral,
        "The Abyss is a realm of chaos and darkness, filled with the raw stuff of magic. The " +
            "Zamorakians use it to reach the runic altars without being seen.",
    )
}

private suspend fun Dialogue.mageGroupLore() {
    chatPlayer(quiz, "Can you tell me more about your group?")
    mage(
        neutral,
        "We are the Zamorak Magical Institute. We study magic the Order of Wizards is too " +
            "afraid to touch. That is all you need to know.",
    )
}

private suspend fun Dialogue.mageCheckTea(quest: TempleOfTheEye) {
    mage(neutral, "Do you have a bucket of water and a strong cup of tea?")
    if (!access.hasAll(TempleOfTheEye.BucketOfWater, TempleOfTheEye.StrongCupOfTea)) {
        chatPlayer(sad, "Not yet.")
        mage(
            neutral,
            "I will not help you until you bring them to me. The tea seller just north east of " +
                "here can give you a strong cup of tea. Just tell him Herbert sent you.",
        )
        return
    }
    chatPlayer(neutral, "Here you go.")
    access.take(TempleOfTheEye.StrongCupOfTea)
    mesbox("The Mage of Zamorak takes the strong cup of tea from you and immediately drinks it.")
    mage(happy, "Aaah, nothing like a nice cuppa tea!")
    quest.setStage(access, TempleOfTheEye.Stage.TeaGiven)
    mageTeaGiven(quest)
}

private suspend fun Dialogue.mageTeaGiven(quest: TempleOfTheEye) {
    mage(
        neutral,
        "Right, a deal is a deal, but the spell to determine the origin of that amulet will only " +
            "work from the Abyss, so you'll need to have the initiate there perform it for you.",
    )
    mage(neutral, "Meet me in the Wilderness when you're ready to be teleported there.")
    chatPlayer(quiz, "Can't you just teleport me from here?")
    mage(quiz, "From the middle of Varrock? What if someone is watching?")
    chatPlayer(
        neutral,
        "If someone was watching, they'd know you have a secret Chaos Temple here in Varrock. I " +
            "reckon you're pretty safe.",
    )
    mage(neutral, "Fine, but don't expect me to make a habit of this. I will offer you a single teleport from here directly to the initiate in the Abyss. Make sure you are definitely ready.")
    chatPlayer(quiz, "Hang on... what was the bucket of water for?")
    mage(
        neutral,
        "Ah, that. While time passes slower in the Abyss, the initiate maintaining the rift has " +
            "still been there for quite a while. He needs a good bath.",
    )
    chatPlayer(quiz, "So you just want me to throw it over him?")
    mage(neutral, "Exactly. Now, are you ready to be teleported? Don't forget, this is a one-time offer. In future, you'll need to meet me in the Wilderness to access the Abyss.")
    quest.setStage(access, TempleOfTheEye.Stage.WaterGiven)
    mageOfferTeleport(quest)
}

private suspend fun Dialogue.mageOfferTeleport(quest: TempleOfTheEye) {
    if (!access.has(TempleOfTheEye.EyeAmulet)) {
        chatPlayer(sad, "I should probably get the amulet first.")
        mage(neutral, "That would be wise.")
        return
    }
    if (!access.has(TempleOfTheEye.BucketOfWater)) {
        chatPlayer(sad, "I should probably get that bucket of water first.")
        mage(neutral, "That would be wise.")
        return
    }
    if (!choice2("Yes.", true, "No.", false, title = "Teleport to the Abyss? You can only teleport from here once.")) {
        chatPlayer(neutral, "I'm not ready yet.")
        mage(neutral, "Well then return to me when you are, but try not to waste too much of my time.")
        return
    }
    npc?.say("Veniens! Sallakar! Rinnesset!")
    VarPlayerIntMapSetter.set(player, "varbit.tote_abyss_teleport_used", 1)
    access.telejump(TempleOfTheEye.AbyssEntry)
    player.mes("You are teleported to the centre of the Abyss.")
}

private suspend fun Dialogue.mageAfterAbyss(quest: TempleOfTheEye) {
    mage(
        neutral,
        "The spell to determine the origin of that amulet will only work from the Abyss, so " +
            "you'll need to have the initiate there perform it for you.",
    )
    if (access.has(TempleOfTheEye.AbyssalIncantation)) {
        chatPlayer(neutral, "Oh, he already did that.")
        mage(neutral, "Then why are you talking to me? You have what you need.")
        return
    }
    if (player.vars["varbit.tote_abyss_teleport_used"] == 1) {
        mage(neutral, "I already gave you your one-time teleport to the Abyss from here, so you'll need to meet me in the Wilderness if you want teleporting there.")
        chatPlayer(neutral, "Alright.")
    } else {
        mageOfferTeleport(quest)
    }
}

internal suspend fun Dialogue.teaSellerDialogue(quest: TempleOfTheEye) {
    val stage = quest.stage(player)
    chatNpc(happy, "Greetings! Are you in need of refreshment?")
    when (
        menu(
            "Could I have a strong cup of tea?" to 0,
            "What are you selling?" to 1,
            "No thanks." to 2,
        )
    ) {
        0 -> {
            if (stage < TempleOfTheEye.Stage.MageTask || stage > TempleOfTheEye.Stage.WaterGiven) {
                chatPlayer(quiz, "Could I have a strong cup of tea?")
                chatNpc(confused, "A strong cup of tea? I'm not sure what you mean.")
                return
            }
            chatPlayer(quiz, "Could I have a strong cup of tea?")
            if (player.vars["varbit.tote_received_tea_before"] == 1) {
                chatNpc(quiz, "For Herbert? I already gave you one for him.")
                if (access.has(TempleOfTheEye.StrongCupOfTea)) {
                    chatPlayer(neutral, "Ah yes, how silly of me.")
                    return
                }
                chatPlayer(sad, "Sorry, but I need another.")
                chatNpc(neutral, "Hmm... alright, but I can't keep making these for free you know.")
            } else {
                chatNpc(quiz, "A strong cup of tea? What do you mean?")
                chatPlayer(neutral, "Herbert sent me for one.")
                chatNpc(
                    happy,
                    "Ah, well why didn't you say that? Between you and me, Herbert's strong cups " +
                        "of tea are actually just my regular cups of tea, but if it makes him happy...",
                )
                VarPlayerIntMapSetter.set(player, "varbit.tote_received_tea_before", 1)
            }
            if (!access.give(TempleOfTheEye.StrongCupOfTea)) {
                objbox(
                    TempleOfTheEye.StrongCupOfTea,
                    "The Tea Seller tries to hand you a strong cup of tea, but you don't have " +
                        "enough room to take it.",
                )
                return
            }
            objbox(TempleOfTheEye.StrongCupOfTea, "The Tea Seller hands you a strong cup of tea.")
            chatNpc(happy, "I hope Herbert enjoys it.")
        }
        1 -> {
            chatPlayer(quiz, "What are you selling?")
            chatNpc(happy, "Tea, mostly. And a few other bits and pieces. Would you like a cup?")
        }
        else -> chatPlayer(neutral, "No thanks.")
    }
}

internal suspend fun Dialogue.darkMageDialogue(quest: TempleOfTheEye) {
    val stage = quest.stage(player)
    when {
        stage == TempleOfTheEye.Stage.WaterGiven -> {
            chatPlayer(neutral, "Hello there.")
            chatNpc(angry, "Quiet! You must not break my concentration!")
            when (
                menu(
                    "Why not?" to 0,
                    "What are you doing here?" to 1,
                    "I need your help with an amulet." to 2,
                    "Sorry, I'll go." to 3,
                )
            ) {
                0 -> {
                    chatPlayer(quiz, "Why not?")
                    chatNpc(
                        angry,
                        "Because I am maintaining a rift to the Abyss, and if I lose " +
                            "concentration, we will all be in a lot of trouble!",
                    )
                }
                1 -> {
                    chatPlayer(quiz, "What are you doing here?")
                    chatNpc(
                        neutral,
                        "I am the initiate charged with maintaining this rift. Now leave me be.",
                    )
                }
                2 -> darkMageAmulet(quest)
                else -> chatPlayer(neutral, "Sorry, I'll go.")
            }
        }
        stage == TempleOfTheEye.Stage.Abyss || stage == TempleOfTheEye.Stage.Puzzle -> {
            chatPlayer(neutral, "Hello there.")
            chatNpc(angry, "Quiet! You must not break my concentration!")
            when (
                menu(
                    "What do I need to do with this energy?" to 0,
                    "Sorry, I'll go." to 1,
                )
            ) {
                0 -> darkMageEnergyInstructions(quest)
                else -> chatPlayer(neutral, "Sorry, I'll go.")
            }
        }
        stage == TempleOfTheEye.Stage.PuzzleSolved -> {
            chatPlayer(neutral, "I've worked out which order the energy goes in.")
            darkMageGiveIncantation(quest)
        }
        stage >= TempleOfTheEye.Stage.Incantation -> {
            chatPlayer(neutral, "Hello there.")
            chatNpc(angry, "Quiet! You must not break my concentration!")
            when (
                menu(
                    "About that incantation..." to 0,
                    "Sorry, I'll go." to 1,
                )
            ) {
                0 -> darkMageReclaimIncantation(quest)
                else -> chatPlayer(neutral, "Sorry, I'll go.")
            }
        }
        else -> {
            chatPlayer(neutral, "Hello there.")
            chatNpc(angry, "Quiet! You must not break my concentration!")
        }
    }
}

private suspend fun Dialogue.darkMageEnergyInstructions(quest: TempleOfTheEye) {
    if (quest.stage(player) == TempleOfTheEye.Stage.Abyss) {
        chatPlayer(quiz, "What do I need to do with this energy?")
        chatNpc(neutral, "Work out which order it goes in!")
        chatPlayer(neutral, "Right...")
        access.startEnergyPuzzle(quest)
        quest.setStage(access, TempleOfTheEye.Stage.Puzzle)
        return
    }
    chatPlayer(quiz, "What do I need to do with this energy?")
    chatNpc(neutral, "Work out which order it goes in!")
    chatPlayer(neutral, "Right...")
}

private suspend fun Dialogue.darkMageGiveIncantation(quest: TempleOfTheEye) {
    chatNpc(neutral, "Yes, I can see that. Now, hang on.")
    objbox(
        TempleOfTheEye.AbyssalIncantation,
        "The Dark Mage pauses for a moment, as if lost in thought. He then hastily pulls out a " +
            "scroll and scribbles something on it.",
    )
    chatNpc(
        neutral,
        "I've noted the details on this scroll. A competent enough wizard should be able to use " +
            "it to cast a teleportation spell to take you right there.",
    )
    chatPlayer(quiz, "Can you tell me anything about the place?")
    chatNpc(
        neutral,
        "With all the time I've spent here, I'd like to consider myself an expert on the Abyss, " +
            "but there's something very strange about the place this amulet came from.",
    )
    chatPlayer(quiz, "Strange how?")
    chatNpc(
        neutral,
        "Well if I knew that, it wouldn't be strange, would it? Now, if you're done bothering " +
            "me, I need to stay focused on this rift!",
    )
    if (!access.give(TempleOfTheEye.AbyssalIncantation)) {
        player.mes("You don't have enough inventory space for the incantation.")
        return
    }
    VarPlayerIntMapSetter.set(player, "varbit.tote_received_incantation_before", 1)
    objbox(TempleOfTheEye.AbyssalIncantation, "The Dark Mage hands you an incantation.")
    quest.setStage(access, TempleOfTheEye.Stage.Incantation)
}

private suspend fun Dialogue.darkMageAmulet(quest: TempleOfTheEye) {
    chatPlayer(neutral, "I need your help with an amulet.")
    chatNpc(quiz, "Amulet?")
    if (!access.has(TempleOfTheEye.EyeAmulet)) {
        chatPlayer(sad, "Yes, but I don't seem to have it with me. I'll be back soon.")
        chatNpc(angry, "What? Are you trying to waste my time?")
        return
    }
    if (!access.has(TempleOfTheEye.BucketOfWater)) {
        chatPlayer(sad, "Yes, but I also need to go and get a bucket of water.")
        chatNpc(angry, "What? Are you trying to waste my time?")
        return
    }
    chatNpc(neutral, "Oh, hang on. Someone is trying to contact me...")
    mesbox("The Dark Mage suddenly starts talking to someone else.")
    chatNpc(angry, "What do you want? Can't you see I'm busy?")
    chatNpc(neutral, "Fine. A simple transfiguration spell should resolve things for you.")
    chatNpc(angry, "Now can you leave me alone? I can't keep affording these distractions!")
    mesbox("The Dark Mage turns back to you.")
    chatNpc(quiz, "What did you want? Something about an amulet?")
    chatPlayer(neutral, "Yes, but first...")
    access.take(TempleOfTheEye.BucketOfWater)
    objbox(TempleOfTheEye.BucketOfWater, "You throw the bucket of water over the Dark Mage.")
    chatNpc(shocked, "What in the actual...")
    chatPlayer(neutral, "Sorry, but Herbert said you needed a wash.")
    chatNpc(
        angry,
        "Are you serious? What if I'd lost concentration and let this rift collapse? Do you like " +
            "having a brain that isn't made of mush? Because mush is all that would have been left!",
    )
    chatPlayer(neutral, "I like my brain how it is, thanks. Now, could you help me?")
    chatNpc(angry, "Why should I? I'm soaked thanks to you!")
    chatPlayer(neutral, "Herbert said you would.")
    chatNpc(neutral, "Of course he did! Alright then, what do you want?")
    chatPlayer(
        neutral,
        "This amulet is giving off abyssal energy. I need you to cast a spell to tell me where " +
            "it came from.",
    )
    chatNpc(neutral, "Let's have a look then.")
    objbox(TempleOfTheEye.EyeAmulet, "You show the amulet to the Dark Mage.")
    chatNpc(neutral, "Right, just give me a moment.")
    objbox(TempleOfTheEye.EyeAmulet, "The Dark Mage casts a spell on the amulet.")
    chatNpc(
        neutral,
        "Okay, this spell will allow me to triangulate the origin of the amulet. To make things " +
            "easier, I'm using this rift to compare energy from that origin with energy from the " +
            "runic altars.",
    )
    chatNpc(
        neutral,
        "Of course, thanks to the ways time and space work in this place, the information won't " +
            "necessarily come in the right order.",
    )
    chatPlayer(quiz, "Meaning?")
    chatNpc(
        neutral,
        "Meaning I'll need you to help, you fool! You see that energy that's just emerged from " +
            "the rift? Work out which order it goes in!",
    )
    chatPlayer(neutral, "Right...")
    quest.setStage(access, TempleOfTheEye.Stage.Abyss)
    access.startEnergyPuzzle(quest)
    quest.setStage(access, TempleOfTheEye.Stage.Puzzle)
}

private fun ProtectedAccess.startEnergyPuzzle(quest: TempleOfTheEye) {
    val remaining = mutableListOf(0, 1, 2, 3, 4, 5)
    val order = mutableListOf<Int>()
    while (remaining.isNotEmpty()) {
        order += remaining.removeAt(random.of(remaining.size))
    }
    quest.storeEnergyOrder(player, order)
    setEnergyVarbits(1)
}

private fun ProtectedAccess.setEnergyVarbits(value: Int) {
    for (varbit in ENERGY_VARBITS) {
        VarPlayerIntMapSetter.set(player, varbit, value)
    }
}

private fun ProtectedAccess.energyProgress(): Int =
    ENERGY_VARBITS.count { player.vars[it] == 2 }

internal suspend fun TempleOfTheEye.touchAbyssalEnergy(access: ProtectedAccess, energy: String) {
    if (stage(access.player) != TempleOfTheEye.Stage.Puzzle) {
        return
    }
    val order = energyOrder(access.player)
    val progress = access.energyProgress()
    val expected = ABYSSAL_ENERGY_NAMES[order.getOrElse(progress) { -1 }]
    val varbit = "varbit.tote_abyssal_energy_$energy"
    if (energy != expected) {
        access.setEnergyVarbits(1)
        access.mes("The $energy energy does not respond to your touch.")
        return
    }
    VarPlayerIntMapSetter.set(access.player, varbit, 2)
    access.mes("The $energy energy reacts strangely to your touch.")
    if (access.energyProgress() == ABYSSAL_ENERGY_NAMES.size) {
        access.setEnergyVarbits(0)
        setStage(access, TempleOfTheEye.Stage.PuzzleSolved)
        access.soundSynth("synth.lore_goad_4")
        val darkMage = findNpc(DARK_MAGE, DARK_MAGE_POS, radius = 2)
        if (darkMage == null) {
            access.mes("The energies around the rift settle into a clear pattern.")
            return
        }
        access.forcedWalk(DARK_MAGE_STAND, crossTiles = 10)
        access.faceSquare(darkMage.coords)
        access.startDarkMageDialogue(darkMage)
    }
}

private val DARK_MAGE_POS = CoordGrid(3039, 4834, 0)
private val DARK_MAGE_STAND = CoordGrid(3039, 4835, 0)
private const val DARK_MAGE = "npc.rcu_zammy_mage2"

private suspend fun Dialogue.darkMageReclaimIncantation(quest: TempleOfTheEye) {
    chatPlayer(quiz, "About that incantation...")
    chatNpc(quiz, "What about it?")
    if (access.has(TempleOfTheEye.AbyssalIncantation)) {
        chatPlayer(neutral, "Er... Nothing.")
        chatNpc(angry, "Nothing! Would you leave me alone!")
        return
    }
    chatPlayer(sad, "I lost it.")
    chatNpc(angry, "Oh the things I would do to you if I wasn't maintaining this rift! Here, take this you fool!")
    if (access.give(TempleOfTheEye.AbyssalIncantation)) {
        objbox(TempleOfTheEye.AbyssalIncantation, "The Dark Mage hands you an incantation.")
    } else {
        player.mes("You don't have enough inventory space for the incantation.")
    }
}

internal suspend fun Dialogue.useItemOnMageOfZamorak(quest: TempleOfTheEye, item: String) {
    when (item) {
        TempleOfTheEye.EyeAmulet,
        TempleOfTheEye.StrongCupOfTea,
        TempleOfTheEye.AbyssalIncantation,
        -> mageOfZamorakDialogue(quest)
        else -> mage(neutral, "I have no use for that.")
    }
}

internal suspend fun Dialogue.useItemOnDarkMage(quest: TempleOfTheEye, item: String) {
    when (item) {
        TempleOfTheEye.EyeAmulet,
        TempleOfTheEye.BucketOfWater,
        -> darkMageDialogue(quest)
        else -> chatNpc(angry, "Quiet! You must not break my concentration!")
    }
}

internal suspend fun Dialogue.inspectEyeAmulet() {
    mesbox(
        "A curious amulet bearing the eye symbol of the Order of Wizards. It hums with a faint " +
            "abyssal energy.",
    )
}

internal suspend fun Dialogue.destroyEyeAmulet() {
    if (
        !choice2(
            "Yes.",
            true,
            "No.",
            false,
            title = "Are you sure you want to destroy the eye amulet?",
        )
    ) {
        return
    }
    if (access.take(TempleOfTheEye.EyeAmulet)) {
        player.mes("You destroy the eye amulet.")
        player.mes(
            "You can obtain another from Wizard Persten north of Al Kharid while she still has " +
                "it.",
        )
    }
}

internal suspend fun Dialogue.readAbyssalIncantation() {
    mesbox("You don't understand the incantation. It needs the knowledge of a wizard.")
}

internal suspend fun Dialogue.destroyAbyssalIncantation() {
    if (
        !choice2(
            "Yes.",
            true,
            "No.",
            false,
            title = "Are you sure you want to destroy the abyssal incantation?",
        )
    ) {
        return
    }
    if (access.take(TempleOfTheEye.AbyssalIncantation)) {
        player.mes("You destroy the abyssal incantation.")
        player.mes("You can obtain another from the Dark Mage in the Abyss.")
    }
}

internal suspend fun Dialogue.drinkStrongCupOfTea() {
    if (access.take(TempleOfTheEye.StrongCupOfTea)) {
        player.mes("You drink the tea. It's quite refreshing.")
    }
}

internal suspend fun Dialogue.destroyStrongCupOfTea() {
    if (
        !choice2(
            "Yes.",
            true,
            "No.",
            false,
            title = "Are you sure you want to destroy the strong cup of tea?",
        )
    ) {
        return
    }
    if (access.take(TempleOfTheEye.StrongCupOfTea)) {
        player.mes("You destroy the strong cup of tea.")
        player.mes("You can obtain another from the Tea Seller in Varrock.")
    }
}

private val ENERGY_VARBITS =
    listOf(
        "varbit.tote_abyssal_energy_earth",
        "varbit.tote_abyssal_energy_cosmic",
        "varbit.tote_abyssal_energy_death",
        "varbit.tote_abyssal_energy_nature",
        "varbit.tote_abyssal_energy_law",
        "varbit.tote_abyssal_energy_fire",
    )

private val ABYSSAL_ENERGY_NAMES =
    listOf("earth", "cosmic", "death", "nature", "law", "fire")
