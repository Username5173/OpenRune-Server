package org.rsmod.content.quest.area.alkharid.templeoftheeye

import dev.openrune.types.MesAnimType
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.content.quest.manager.menu
import org.rsmod.map.CoordGrid

private suspend fun Dialogue.sedridor(anim: MesAnimType, text: String) = chatNpc(anim, text)

private suspend fun Dialogue.traiborn(anim: MesAnimType, text: String) = chatNpc(anim, text)

private suspend fun Dialogue.perstenTemple(anim: MesAnimType, text: String) =
    chatNpcSpecific("Wizard Persten", "npc.tote_persten_temple", anim, text)

private suspend fun Dialogue.cordeliaTemple(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Cordelia", "npc.tote_cordelia_temple", anim, text)

private suspend fun Dialogue.felixTemple(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Felix", "npc.tote_felix_temple", anim, text)

private suspend fun Dialogue.tamaraTemple(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Tamara", "npc.tote_tamara_temple", anim, text)

private suspend fun Dialogue.greatGuardian(anim: MesAnimType, text: String) =
    chatNpcSpecific("The Great Guardian", "npc.tote_great_guardian", anim, text)

private suspend fun Dialogue.cutscenePersten(anim: MesAnimType, text: String) =
    chatNpcSpecific("Wizard Persten", "npc.tote_persten_cutscene", anim, text)

private suspend fun Dialogue.cutsceneTamara(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Tamara", "npc.tote_tamara_cutscene", anim, text)

private suspend fun Dialogue.cutsceneFelix(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Felix", "npc.tote_felix_cutscene", anim, text)

private suspend fun Dialogue.cutsceneCordelia(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Cordelia", "npc.tote_cordelia_cutscene", anim, text)

public suspend fun Dialogue.sedridorQuestDialogue(quest: TempleOfTheEye) {
    when (val stage = quest.stage(player)) {
        TempleOfTheEye.Stage.WizardTower -> sedridorIncantationHandIn(quest)
        in TempleOfTheEye.Stage.SedridorIncantation..TempleOfTheEye.Stage.RiddlesSeen ->
            sedridorWaiting(quest)
        TempleOfTheEye.Stage.RiddleSolved,
        TempleOfTheEye.Stage.ReadyForIncantation,
        -> sedridorReady(quest)
        TempleOfTheEye.Stage.TempleCutscene -> incantationCutscene(quest)
        in TempleOfTheEye.Stage.Temple..TempleOfTheEye.Stage.TutorialComplete ->
            sedridorPortalOpen(quest)
        TempleOfTheEye.Stage.ReportToSedridor -> sedridorFinale(quest)
        TempleOfTheEye.Stage.Complete -> sedridorAfterQuest(quest)
        else -> sedridor(neutral, "Hello again, ${player.displayName}. What can I do for you?")
    }
}

private suspend fun Dialogue.sedridorIncantationHandIn(quest: TempleOfTheEye) {
    chatPlayer(neutral, "I need your help with an incantation.")
    sedridor(quiz, "An incantation, hmm? What incantation?")
    chatPlayer(
        neutral,
        "A teleport that could potentially take us to an ancient teleportation matrix. Persten " +
            "reckons you might be able to use it to gain easier access to the runic altars.",
    )
    sedridor(quiz, "Wait... Persten sent you?")
    chatPlayer(
        neutral,
        "That's right. Oh, I should also mention that this teleportation matrix seems to have " +
            "some connection to your order, despite predating it by thousands of years.",
    )
    sedridor(
        quiz,
        "So Persten disappears for all this time, and then shows up again with knowledge on an " +
            "ancient teleportation matrix? I suppose I shouldn't be surprised. It's probably not " +
            "the strangest thing she's done.",
    )
    sedridor(neutral, "Anyway, what do you need my help with exactly?")
    chatPlayer(neutral, "Persten needs three other wizards to be able to perform the incantation.")
    sedridor(quiz, "Hmm... can I see it?")
    if (!access.has(TempleOfTheEye.AbyssalIncantation)) {
        chatPlayer(sad, "Oh, I don't have it with me.")
        sedridor(neutral, "I'd very much like to see it. Come back to me when you have it.")
        return
    }
    chatPlayer(neutral, "Sure.")
    access.take(TempleOfTheEye.AbyssalIncantation)
    objbox(TempleOfTheEye.AbyssalIncantation, "You give the incantation to Sedridor.")
    quest.setStage(access, TempleOfTheEye.Stage.SedridorIncantation)
    sedridor(
        quiz,
        "Hmm... this scroll is very interesting. Did you get it from a Zamorakian wizard, " +
            "perhaps? Don't lie to me, ${player.displayName}.",
    )
    chatPlayer(sad, "Well since you asked... I... well...")
    sedridor(
        neutral,
        "It's clear from your response that my suspicions are correct. This incantation is " +
            "written on very thin flesh rather than parchment, a horrific practice only used by " +
            "Zamorakians.",
    )
    sedridor(
        neutral,
        "Need I remind you that it was the Zamorakians who burnt down the first Wizards' Tower?",
    )
    chatPlayer(sad, "Er...")
    sedridor(
        neutral,
        "${player.displayName}, I'm going to be frank with you. Persten hasn't been seen here for " +
            "almost a year. My last meeting with her was to discuss changing her line of study " +
            "due to her lack of results.",
    )
    sedridor(
        neutral,
        "She was given one more year to produce something of note. Now, with time almost up, " +
            "she sends you here with Zamorakian incantations and odd claims about an ancient " +
            "teleportation matrix.",
    )
    chatPlayer(quiz, "But what if it's true? That teleportation matrix could change everything!")
    chatPlayer(
        worried,
        "Okay, I admit we went to some Zamorakians for help with the incantation, but they've " +
            "had no other involvement. Persten has even made sure they won't get anything " +
            "beneficial out of this.",
    )
    sedridor(
        neutral,
        "Hmm... You have been a great help to us in the past. For that, I will consider it. First " +
            "though, I will do a thorough arcane analysis of this incantation to determine if it " +
            "is safe to cast.",
    )
    sedridor(
        neutral,
        "Now, as for your three wizards, I can't be wasting the others' time with this sort of " +
            "thing, especially when I haven't even agreed to allow it yet.",
    )
    sedridor(
        neutral,
        "However, Traiborn has three new apprentices who could help. This might be a good " +
            "learning opportunity for them. Speak to him while I inspect this incantation.",
    )
    quest.setStage(access, TempleOfTheEye.Stage.Traiborn)
    sedridorOptions()
}

private suspend fun Dialogue.sedridorOptions() {
    when (
        menu(
            "Okay, thanks." to 0,
            "Can you teleport me to the Rune Essence Mine?" to 1,
            "Who else knows the teleport to the Rune Essence Mine?" to 2,
            "Could you tell me about the old Wizards' Tower?" to 3,
        )
    ) {
        1 -> {
            chatPlayer(quiz, "Can you teleport me to the Rune Essence Mine?")
            sedridor(happy, "Of course.")
            access.telejump(CoordGrid(2911, 4832, 0))
        }
        2 -> {
            chatPlayer(quiz, "Who else knows the teleport to the Rune Essence Mine?")
            sedridor(
                happy,
                "Apart from myself, there's also Aubury in Varrock, Wizard Cromperty in East " +
                    "Ardougne, Brimstail in the Tree Gnome Stronghold and Wizard Distentor in " +
                    "Yanille's Wizards' Guild.",
            )
        }
        3 -> {
            chatPlayer(quiz, "Could you tell me about the old Wizards' Tower?")
            sedridor(
                happy,
                "Of course. The first Wizards' Tower was built at the same time the Order of " +
                    "Wizards was founded. It was at the dawn of the Fifth Age, when the secrets " +
                    "of runecrafting were rediscovered.",
            )
            sedridor(
                sad,
                "Alas, it was burnt down by traitorous members of our own order. They followed " +
                    "the evil god of chaos, Zamorak, and wished to claim our magical discoveries " +
                    "in his name.",
            )
        }
        else -> chatPlayer(neutral, "Okay, thanks.")
    }
}

private suspend fun Dialogue.sedridorWaiting(quest: TempleOfTheEye) {
    chatNpc(happy, "Hello again, ${player.displayName}. What can I do for you?")
    when (
        menu(
            "Can you help me with that incantation?" to 0,
            "Can you teleport me to the Rune Essence Mine?" to 1,
            "Nothing thanks, I'm just looking around." to 2,
        )
    ) {
        0 -> {
            chatPlayer(quiz, "Can you help me with that incantation?")
            sedridor(
                neutral,
                "I haven't finished my analysis of it yet. While you wait, I suggest you speak " +
                    "with Traiborn. He has three new apprentices who could help you, assuming I " +
                    "agree to let things go ahead.",
            )
        }
        1 -> {
            chatPlayer(quiz, "Can you teleport me to the Rune Essence Mine?")
            sedridor(happy, "Of course.")
            access.telejump(CoordGrid(2911, 4832, 0))
        }
        else -> chatPlayer(neutral, "Nothing thanks, I'm just looking around.")
    }
}

private suspend fun Dialogue.sedridorReady(quest: TempleOfTheEye) {
    if (quest.stage(player) == TempleOfTheEye.Stage.RiddleSolved) {
        chatNpc(happy, "Hello again, ${player.displayName}. What can I do for you?")
        chatPlayer(neutral, "So we're ready to perform the incantation?")
        sedridor(quiz, "It seems so, assuming you are ready yourself?")
        quest.setStage(access, TempleOfTheEye.Stage.ReadyForIncantation)
    } else {
        chatNpc(happy, "Hello again, ${player.displayName}. What can I do for you?")
        sedridor(quiz, "Are you ready?")
    }
    if (
        !choice2(
            "Let's do it.",
            true,
            "Not yet.",
            false,
            title = "Are you ready to perform the incantation?",
        )
    ) {
        chatPlayer(neutral, "Not yet.")
        sedridor(neutral, "We will be here once you are.")
        return
    }
    chatPlayer(happy, "Let's do it.")
    incantationCutscene(quest)
}

private suspend fun Dialogue.incantationCutscene(quest: TempleOfTheEye) {
    quest.setStage(access, TempleOfTheEye.Stage.TempleCutscene)
    mesbox("A cutscene plays. The three apprentices and Traiborn appear.")
    cutscenePersten(happy, "Everyone ready?")
    cutsceneFelix(happy, "We won't let you down, Persten.")
    cutscenePersten(happy, "Alright, with me!")
    player.mes("Persten and co.: Saris! Val! Curak! Belito!")
    mesbox("A blue portal opens.")
    cutsceneTamara(shocked, "It worked!")
    cutsceneCordelia(happy, "Well what are we waiting for? Let's go in!")
    chatNpcSpecific(
        "Archmage Sedridor",
        "npc.tote_sedridor_cutscene",
        angry,
        "Go in? You three aren't going through that portal. We have no idea what's on the other side!",
    )
    chatNpcSpecific(
        "Archmage Sedridor",
        "npc.tote_sedridor_cutscene",
        neutral,
        "I have given Persten and ${player.displayName} permission to go through. Until we know " +
            "it's safe, no one else may enter.",
    )
    cutsceneCordelia(angry, "You can't be serious!")
    cutsceneTamara(worried, "Please let us help! We've all worked so hard for an opportunity like this!")
    cutsceneFelix(worried, "And we have Persten to look after us!")
    chatNpcSpecific(
        "Archmage Sedridor",
        "npc.tote_sedridor_cutscene",
        neutral,
        "No. You are only apprentices. You were here to help with the incantation, and you've " +
            "done that now. You should go back to your studies.",
    )
    chatNpcSpecific(
        "Wizard Traiborn",
        "npc.tote_traiborn_cutscene",
        happy,
        "Come now, Sedridor. The young thingummywuts have proven themselves to be more than " +
            "capable. Let them have their party!",
    )
    cutscenePersten(happy, "It's going to be quite something! You really should let them help!")
    chatNpcSpecific(
        "Archmage Sedridor",
        "npc.tote_sedridor_cutscene",
        angry,
        "Quiet, Persten!",
    )
    chatNpcSpecific(
        "Archmage Sedridor",
        "npc.tote_sedridor_cutscene",
        neutral,
        "Let it be known that I consider this a bad idea. That said, they are your apprentices, " +
            "Traiborn. If they have your permission, I won't stop them.",
    )
    cutscenePersten(happy, "Alright! Ready to make history?")
    cutsceneTamara(happy, "Let's go!")
    access.telejump(TempleOfTheEye.TempleArrival)
    quest.spawnTempleNpc("npc.tote_persten_temple", CoordGrid(2398, 5637, 0))
    quest.spawnTempleNpc("npc.tote_tamara_temple", CoordGrid(2398, 5635, 0))
    quest.spawnTempleNpc("npc.tote_felix_temple", CoordGrid(2399, 5635, 0))
    quest.spawnTempleNpc("npc.tote_cordelia_temple", CoordGrid(2400, 5635, 0))
    quest.setStage(access, TempleOfTheEye.Stage.Temple)
    mesbox("The five of you exit the portal at a strange, watery place.")
    perstenTemple(quiz, "Well this is... unexpected.")
    cordeliaTemple(confused, "Where are we?")
    felixTemple(shocked, "Are we... underwater?")
    tamaraTemple(quiz, "Let me cast a locator spell!")
    player.mes("Tamara casts the spell.")
    tamaraTemple(happy, "It seems we're deep below the sea, just south of Morytania!")
    perstenTemple(happy, "Fascinating...")
    perstenTemple(neutral, "Come, let's look around.")
    mesbox("You have arrived at the Temple of the Eye.")
}

private suspend fun Dialogue.sedridorPortalOpen(quest: TempleOfTheEye) {
    chatNpc(happy, "Hello again, ${player.displayName}. What can I do for you?")
    when (
        menu(
            "Are the others through the portal?" to 0,
            "Can you teleport me to the Rune Essence Mine?" to 1,
            "Nothing thanks, I'm just looking around." to 2,
        )
    ) {
        0 -> {
            chatPlayer(quiz, "Are the others through the portal?")
            sedridor(neutral, "I assume so. You should probably go through and join them.")
        }
        1 -> {
            chatPlayer(quiz, "Can you teleport me to the Rune Essence Mine?")
            sedridor(happy, "Of course.")
            access.telejump(CoordGrid(2911, 4832, 0))
        }
        else -> chatPlayer(neutral, "Nothing thanks, I'm just looking around.")
    }
}

public suspend fun Dialogue.traibornQuestDialogue(quest: TempleOfTheEye) {
    when (val stage = quest.stage(player)) {
        TempleOfTheEye.Stage.Traiborn -> traibornAskForApprentices(quest)
        in TempleOfTheEye.Stage.Apprentices..TempleOfTheEye.Stage.RiddlesSeen ->
            traibornRiddle(quest)
        TempleOfTheEye.Stage.RiddleSolved -> {
            traiborn(happy, "Ello young thingummywut.")
            chatPlayer(neutral, "So your apprentices can help with the incantation?")
            traiborn(happy, "That's right, young thingummywut. Now, don't keep Sedridor waiting!")
        }
        else -> traiborn(confused, "Ello young thingummywut.")
    }
}

private suspend fun Dialogue.traibornAskForApprentices(quest: TempleOfTheEye) {
    traiborn(confused, "Ello young thingummywut.")
    when (
        menu(
            "I need your apprentices to help with an incantation." to 0,
            "What's a thingummywut?" to 1,
            "I'd better go." to 2,
        )
    ) {
        0 -> {
            chatPlayer(quiz, "I need your apprentices to help with an incantation.")
            traiborn(quiz, "Right now? But we're having a party!")
            chatPlayer(confused, "A party?")
            traiborn(confused, "Party? What party?")
            chatPlayer(quiz, "You said you were having a party?")
            traiborn(
                happy,
                "Well I suppose it is a party of sorts. A study party! Would you like to join in? " +
                    "You look like you could use one!",
            )
            chatPlayer(neutral, "I'll pass... Anyway, Sedridor said your apprentices could help me with an incantation.")
            traiborn(quiz, "What kind of incantation?")
            chatPlayer(quiz, "One that could lead us to an ancient teleportation matrix.")
            traiborn(
                confused,
                "Teleportation matrix? Doesn't sound like the most comfortable place for a party... " +
                    "I bet it's full of thingummywuts as well!",
            )
            chatPlayer(
                neutral,
                "I'm not suggesting we move the party there. I'm suggesting that we cancel the " +
                    "party and discover the secrets of this teleportation matrix instead.",
            )
            traiborn(angry, "Cancel the party? You're certainly a party pooper!")
            chatPlayer(
                happy,
                "Alright, how about instead of cancelling the party, we finish it with a bang? " +
                    "What's currently on the agenda?",
            )
            traiborn(
                happy,
                "Finish it with a bang? Sedridor won't be happy if we burn the place down again, " +
                    "will he? Still, I like it!",
            )
            traiborn(
                neutral,
                "I've currently tasked each of the apprentices with solving a problem. If they " +
                    "all solve it, we can celebrate together!",
            )
            chatPlayer(quiz, "Sounds good. So, what's the problem?")
            traiborn(confused, "Problem? There's no problem! Everything is fine here. We're having a party!")
            chatPlayer(bored, "I mean what's the problem they have to solve?")
            traiborn(happy, "Oh! It's trivial! They just have to figure out what a thingummywut is!")
            chatPlayer(confused, "A thingummy... what?")
            traiborn(happy, "Precisely!")
            chatPlayer(neutral, "Right... I'll speak to the apprentices. Perhaps together we can figure this out.")
            traiborn(happy, "Good luck!")
            quest.setStage(access, TempleOfTheEye.Stage.Apprentices)
        }
        1 -> {
            chatPlayer(quiz, "What's a thingummywut?")
            traiborn(confused, "A thingummywut? Where? Where?")
            traiborn(
                confused,
                "Those pesky thingummywuts. They get everywhere. They leave a terrible mess too.",
            )
        }
        else -> chatPlayer(neutral, "I'd better go.")
    }
}

private suspend fun Dialogue.traibornRiddle(quest: TempleOfTheEye) {
    traiborn(confused, "Ello young thingummywut.")
    when (
        menu(
            "I think I know what a thingummywut is!" to 0,
            "What's a thingummywut?" to 1,
            "I'd better go." to 2,
        )
    ) {
        0 -> {
            if (!access.allRiddlesSeen()) {
                chatPlayer(neutral, "I think I know what a thingummywut is!")
                traiborn(quiz, "Oh? Do tell.")
                chatPlayer(confused, "I don't know.")
                traiborn(
                    neutral,
                    "Oh dear, how embarrassing. Perhaps my apprentices could teach you a thing or " +
                        "three. You should talk to them.",
                )
                return
            }
            chatPlayer(neutral, "I think I know what a thingummywut is!")
            traiborn(quiz, "Oh? Do tell.")
            val answer = access.countDialog("What is a thingummywut?")
            if (answer != 11) {
                chatPlayer(neutral, "$answer!")
                traiborn(neutral, "No, that's not right at all. You should think harder about this!")
                return
            }
            chatPlayer(happy, "11!")
            traiborn(happy, "Well done! That's correct!")
            traiborn(
                happy,
                "See, it's easier to solve problems when you put aside what's best for you and " +
                    "instead focus on what's best for the team!",
            )
            traiborn(happy, "Congratulations, you all pass!")
            cordeliaTemple(angry, "But you said that only the first of us to solve it would pass!")
            traiborn(
                happy,
                "Oh? Did I? I forgot. Either way, I hope you've all now learnt a valuable lesson " +
                    "in teamwork! You have this adventurer here to thank for that.",
            )
            tamaraTemple(quiz, "Wait, but we all had different puzzles written down?")
            felixTemple(happy, "Of course! We needed to combine our puzzles to solve it. Wow, that's genius! What a great way to teach us all teamwork!")
            traiborn(happy, "Now, finish with a bang did you say?")
            player.mes("Traiborn suddenly sets off some fireworks!")
            chatPlayer(shocked, "What the - what was that for?!")
            traiborn(happy, "Well, it was your idea after all. Now why don't you go tell Sedridor that my apprentices are free to help?")
            quest.setStage(access, TempleOfTheEye.Stage.RiddleSolved)
        }
        1 -> {
            chatPlayer(quiz, "What's a thingummywut?")
            traiborn(confused, "A thingummywut? Where? Where?")
        }
        else -> chatPlayer(neutral, "I'd better go.")
    }
}

private fun ProtectedAccess.allRiddlesSeen(): Boolean =
    player.vars["varbit.tote_spoken_to_tamara"] == 1 &&
        player.vars["varbit.tote_spoken_to_felix"] == 1 &&
        player.vars["varbit.tote_spoken_to_cordelia"] == 1

private suspend fun Dialogue.towerCordelia(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Cordelia", "npc.tote_cordelia_wizard_tower_child", anim, text)

private suspend fun Dialogue.towerFelix(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Felix", "npc.tote_felix_wizard_tower_child", anim, text)

private suspend fun Dialogue.towerTamara(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Tamara", "npc.tote_tamara_wizard_tower_child", anim, text)

public suspend fun Dialogue.towerApprenticeDialogue(quest: TempleOfTheEye, who: String) {
    when (val stage = quest.stage(player)) {
        TempleOfTheEye.Stage.Traiborn -> {
            when (who) {
                "cordelia" ->
                    towerCordelia(
                        confused,
                        "Thingummywut. Thin... gummy... what?",
                    )
                "felix" ->
                    towerFelix(
                        confused,
                        "So, if that's six and this is eight, then if we multiply... No, divide? " +
                            "No, that's not it either.",
                    )
                "tamara" ->
                    towerTamara(
                        confused,
                        "Air and earth? What about water and fire? Is this an elemental problem, " +
                            "or are they completely irrelevant?",
                    )
            }
            chatPlayer(quiz, "What are you talking about?")
            when (who) {
                "cordelia" ->
                    towerCordelia(
                        neutral,
                        "I'm a little busy trying to solve that mad wizard's puzzle. If you have " +
                            "any questions, ask him instead.",
                    )
                "felix" ->
                    towerFelix(
                        neutral,
                        "Oh, didn't see you there! I'm a little busy trying to solve a puzzle set " +
                            "by the great Traiborn. If you have any questions, could you ask him " +
                            "instead?",
                    )
                "tamara" ->
                    towerTamara(
                        neutral,
                        "Oh, didn't see you there. I'm a little busy trying to solve the puzzle " +
                            "Traiborn gave us. If you have any questions, you should ask him instead.",
                    )
            }
        }
        in TempleOfTheEye.Stage.Apprentices..TempleOfTheEye.Stage.RiddlesSeen ->
            towerRiddle(quest, who)
        else -> {
            when (who) {
                "cordelia" ->
                    towerCordelia(
                        neutral,
                        "Traiborn says I'm allowed to help you with this teleportation matrix. " +
                            "You should speak to Sedridor in the basement.",
                    )
                "felix" ->
                    towerFelix(
                        happy,
                        "I think I'm ready to meet Persten! You should go to the basement and let " +
                            "Sedridor know we're all ready.",
                    )
                "tamara" ->
                    towerTamara(
                        happy,
                        "Traiborn says I'm allowed to help you now. Let's find this teleportation " +
                            "matrix! I think you need to speak to Sedridor in the basement first though.",
                    )
            }
        }
    }
}

private suspend fun Dialogue.towerRiddle(quest: TempleOfTheEye, who: String) {
    val seen =
        when (who) {
            "cordelia" -> player.vars["varbit.tote_spoken_to_cordelia"] == 1
            "felix" -> player.vars["varbit.tote_spoken_to_felix"] == 1
            else -> player.vars["varbit.tote_spoken_to_tamara"] == 1
        }
    if (seen) {
        chatPlayer(quiz, "Could I see that puzzle again?")
        when (who) {
            "cordelia" -> towerCordelia(neutral, "Here it is.")
            "felix" -> towerFelix(happy, "Okay. Here you go!")
            else -> towerTamara(happy, "Sure! Just please don't tell the others you helped me.")
        }
        showRiddle(who)
        return
    }
    when (who) {
        "cordelia" -> {
            towerCordelia(confused, "Thingummywut. Thin... gummy... what?")
            chatPlayer(quiz, "Traiborn said you're trying to solve a puzzle? Maybe I could help?")
            towerCordelia(
                quiz,
                "Why? Do you think I need your help to solve this? I'll prove I'm smarter than " +
                    "these two!",
            )
            chatPlayer(
                neutral,
                "Oh, I don't doubt you're smart enough to solve this on your own. I'd just like " +
                    "to see the puzzle to further my own knowledge and understanding.",
            )
            towerCordelia(
                quiz,
                "You think I'll be persuaded that easily? I'm not as easy to fool as the others, " +
                    "but I admire your efforts nonetheless.",
            )
            chatPlayer(
                neutral,
                "I'll be honest then. In truth, I don't care about this puzzle at all. I'm " +
                    "actually looking to recruit some talented wizards to help uncover a long-lost " +
                    "teleportation matrix.",
            )
            towerCordelia(
                quiz,
                "Well that's infinitely more interesting! In that case, why do you care about the " +
                    "puzzle?",
            )
            chatPlayer(
                neutral,
                "Traiborn said that he wouldn't give his permission for you to join me until the " +
                    "puzzle is solved, so I thought I'd lend a hand.",
            )
            towerCordelia(
                happy,
                "Very well, you appear to be telling the truth, and I'd rather be uncovering a " +
                    "teleportation matrix than doing this. Here it is.",
            )
            VarPlayerIntMapSetter.set(player, "varbit.tote_spoken_to_cordelia", 1)
        }
        "felix" -> {
            towerFelix(
                confused,
                "So, if that's six and this is eight, then if we multiply... No, divide? No, " +
                    "that's not it either.",
            )
            chatPlayer(quiz, "Sounds like you're trying to solve a puzzle. Perhaps I could help?")
            towerFelix(
                happy,
                "Oh, hey there! Yes, I'm trying to solve a puzzle set by the world-renowned " +
                    "Traiborn himself! It truly is an honour to have someone like him take the " +
                    "time to teach an up-and-coming wizard such as myself.",
            )
            chatPlayer(quiz, "Why do you think so highly of him?")
            towerFelix(
                happy,
                "Oh, so many reasons! But the biggest is that amongst all of the wizards, he is " +
                    "the foremost expert in extra-planar magic!",
            )
            chatPlayer(quiz, "I see, and is this the branch of magic you want to specialise in?")
            towerFelix(
                happy,
                "Oh absolutely! That's why I'm here. I need to solve this puzzle to prove that " +
                    "I'm ready to learn all that he has to teach.",
            )
            chatPlayer(
                neutral,
                "Well that's actually not too different to the reason I'm here. I'm currently " +
                    "helping a wizard called Persten, and she seems to be quite knowledgeable on " +
                    "different planes.",
            )
            towerFelix(
                quiz,
                "You've met Persten? She studied directly under Traiborn for multiple years! I'd " +
                    "love to meet her, but she's hard to track down. Could you introduce us?",
            )
            chatPlayer(
                neutral,
                "Sure, I can do that. We need to solve this puzzle first though. Traiborn won't " +
                    "let you three leave until you do. Perhaps I could help you solve it?",
            )
            towerFelix(
                worried,
                "I'm not sure. I wouldn't want Traiborn to think poorly of me if I've cheated and " +
                    "asked for help... but I do want to work with Persten... Okay, I'll show you " +
                    "the puzzle.",
            )
            VarPlayerIntMapSetter.set(player, "varbit.tote_spoken_to_felix", 1)
        }
        else -> {
            towerTamara(
                confused,
                "Air and earth? What about water and fire? Is this an elemental problem, or are " +
                    "they completely irrelevant?",
            )
            chatPlayer(quiz, "What appears to be the problem?")
            towerTamara(neutral, "Oh, sorry! Didn't see you there.")
            chatPlayer(
                neutral,
                "Don't worry. What were you muttering about with air and earth? Is it related to " +
                    "the puzzle Traiborn gave you all?",
            )
            towerTamara(
                confused,
                "Yes, I just can't wrap my head around it. It feels like there are too many " +
                    "unknown variables. Besides, how does all this relate to a thingummywut in the " +
                    "first place? Whatever that actually is.",
            )
            chatPlayer(
                neutral,
                "I see. Perhaps I could take a look and help you out?",
            )
            towerTamara(
                worried,
                "I'm not sure... It sounds like cheating, but I really do want to beat Cordelia. " +
                    "She's always one step ahead of me, so it would be nice to finally win for a change.",
            )
            chatPlayer(
                neutral,
                "Well, I'm actually here to recruit the three of you to help uncover an old " +
                    "teleportation matrix. The only issue is that Traiborn won't let you leave " +
                    "until the puzzle is solved.",
            )
            towerTamara(
                happy,
                "Ooh! Did you say a teleportation matrix? Teleportation magic is my specialty! " +
                    "I'd love to help! Sure! Just please don't tell the others you helped me.",
            )
            VarPlayerIntMapSetter.set(player, "varbit.tote_spoken_to_tamara", 1)
        }
    }
    showRiddle(who)
    if (access.allRiddlesSeen()) {
        quest.setStage(access, TempleOfTheEye.Stage.RiddlesSeen)
    }
}

private suspend fun Dialogue.showRiddle(who: String) {
    val riddle =
        when (who) {
            "cordelia" ->
                "Fire is four and Body is seven.\n\n" +
                    "A thingummywut is less than three Water and more than three Air.\n\n" +
                    "What is a thingummywut?"
            "felix" ->
                "Water is six and Mind is eight.\n\n" +
                    "A thingummywut is less than two Body and more than two Earth.\n\n" +
                    "What is a thingummywut?"
            else ->
                "Earth is five and Air is three.\n\n" +
                    "A thingummywut is less than three Fire and more than one Mind.\n\n" +
                    "What is a thingummywut?"
        }
    mesbox(riddle)
}

public suspend fun Dialogue.templeApprenticeDialogue(quest: TempleOfTheEye, who: String) {
    val stage = quest.stage(player)
    if (stage == TempleOfTheEye.Stage.Temple) {
        when (who) {
            "cordelia" -> templeCordelia(quest)
            "felix" -> templeFelix(quest)
            "tamara" -> templeTamara(quest)
        }
        return
    }
    if (stage >= TempleOfTheEye.Stage.TempleApprentices) {
        when (who) {
            "cordelia" ->
                cordeliaTemple(
                    neutral,
                    "Don't disturb me! I'll need absolute silence if I'm to work out what this " +
                        "mysterious energy is.",
                )
            "felix" ->
                felixTemple(
                    happy,
                    "Isn't it brilliant? A statue of a justiciar! I wish I could have met her!",
                )
            "tamara" ->
                tamaraTemple(
                    happy,
                    "Not yet, but their mere presence here is an amazing discovery!",
                )
        }
    }
}

private suspend fun Dialogue.templeCordelia(quest: TempleOfTheEye) {
    chatPlayer(quiz, "Found anything interesting?")
    cordeliaTemple(
        quiz,
        "There's something strange about this big hole here. It's giving out the tiniest " +
            "amount of magical energy. I can't work out what it is though.",
    )
    chatPlayer(neutral, "You know, those plants look similar to stuff I've seen in the...")
    cordeliaTemple(angry, "Quiet! I'm more than capable of working this out. Maybe you should go help the others instead.")
    VarPlayerIntMapSetter.set(player, "varbit.tote_temple_cordelia", 1)
    quest.setStage(access, quest.allTempleApprenticesSeen(access))
}

private suspend fun Dialogue.templeFelix(quest: TempleOfTheEye) {
    chatPlayer(quiz, "That's an interesting statue.")
    felixTemple(
        happy,
        "See the plaque on it? It reads: 'Aliya, Justiciar of the Lion and guardian of the " +
            "Temple of the Eye.'",
    )
    chatPlayer(quiz, "Temple of the Eye?")
    felixTemple(
        happy,
        "That must be where we are right now! I've read about the justiciars before, in a book " +
            "back at the Wizards' Tower.",
    )
    chatPlayer(quiz, "What did the book say?")
    felixTemple(
        happy,
        "They were powerful warriors in service to Saradomin himself, back when the gods still " +
            "walked among us! This temple must be ancient. Imagine if Saradomin himself once " +
            "stood here!",
    )
    VarPlayerIntMapSetter.set(player, "varbit.tote_temple_felix", 1)
    quest.setStage(access, quest.allTempleApprenticesSeen(access))
}

private suspend fun Dialogue.templeTamara(quest: TempleOfTheEye) {
    chatPlayer(quiz, "What are you looking at?")
    tamaraTemple(
        happy,
        "Look! Rune guardians, like the ones at the Mage Training Arena! If this place was once " +
            "a teleportation matrix, these rune guardians might have helped the wizards that " +
            "used it.",
    )
    chatPlayer(quiz, "Anything different about them?")
    tamaraTemple(
        quiz,
        "Well, despite their age, they're actually of a remarkably similar design to the ones " +
            "used by modern wizards. Isn't that amazing?",
    )
    VarPlayerIntMapSetter.set(player, "varbit.tote_temple_tamara", 1)
    quest.setStage(access, quest.allTempleApprenticesSeen(access))
}

private fun TempleOfTheEye.allTempleApprenticesSeen(access: ProtectedAccess): Int =
    if (
        access.player.vars["varbit.tote_temple_cordelia"] == 1 &&
            access.player.vars["varbit.tote_temple_felix"] == 1 &&
            access.player.vars["varbit.tote_temple_tamara"] == 1
    ) {
        TempleOfTheEye.Stage.TempleApprentices
    } else {
        TempleOfTheEye.Stage.Temple
    }

public suspend fun Dialogue.templePerstenDialogue(quest: TempleOfTheEye) {
    when (val stage = quest.stage(player)) {
        TempleOfTheEye.Stage.Temple ->
            perstenTemple(
                happy,
                "This place is brilliant! The apprentices are looking around to see what they can " +
                    "discover. You should join them!",
            )
        TempleOfTheEye.Stage.TempleApprentices -> templeVision(quest)
        TempleOfTheEye.Stage.RiftCutscene -> riftCutscene(quest)
        TempleOfTheEye.Stage.Tutorial -> perstenTemple(neutral, "The Great Guardian needs our help!")
        else -> perstenTemple(neutral, "We must hold the rift closed.")
    }
}

private suspend fun Dialogue.templeVision(quest: TempleOfTheEye) {
    chatPlayer(happy, "Hey!")
    perstenTemple(neutral, "...")
    chatPlayer(quiz, "Hello?")
    perstenTemple(quiz, "Oh, sorry, I didn't see you there. I was lost in thought!")
    chatPlayer(quiz, "What were you thinking about?")
    perstenTemple(
        happy,
        "Hmm? Oh, I was looking at these markings here. They're very interesting! They seem to " +
            "be radiating a magical energy I've never encountered before!",
    )
    perstenTemple(happy, "Take a closer look! Maybe you'll feel the energy as well!")
    mesbox("You look at the markings...")
    mesbox("You begin to experience a vision, and walk towards a Mysterious Stone.")
    mesbox(
        "First Mysterious Voice: Saradomin be with you.\n" +
            "Second Mysterious Voice: And with you, Zachariah. So, it's really true?\n" +
            "Zachariah: Indeed it is, Aliya, and he has given us the task of protecting it.\n" +
            "Aliya: What would he have me do?\n" +
            "Zachariah: You must build a sanctuary for the Eye. The forces of chaos already seek " +
            "to reobtain it, as do countless others.\n" +
            "Aliya: I will keep it safe, no matter the cost. And you?\n" +
            "Zachariah: Zamorak has tasked his collector with finding the Eye. I will hunt him " +
            "down before he does, along with any others who would try to claim it.\n" +
            "Aliya: Then I wish you luck, brother.\n" +
            "Zachariah: There is one last thing, Aliya. You must keep the Eye secret from all " +
            "others, even our own. The fewer people that know the truth, the better.\n" +
            "Aliya: On my honour as a justiciar, it will be done.\n" +
            "Zachariah: Good. Saradomin be with you, sister.",
    )
    chatPlayer(shocked, "What the...")
    perstenTemple(quiz, "${player.displayName}?")
    chatPlayer(shocked, "Jas!")
    perstenTemple(quiz, "What did you say?")
    chatPlayer(confused, "I... I don't know.")
    perstenTemple(quiz, "Did you just say... 'Jas'?")
    chatPlayer(
        worried,
        "I can't remember. When I looked at the marks on the floor I had this... vision, but it's " +
            "all unclear.",
    )
    perstenTemple(quiz, "Curious...")
    perstenTemple(neutral, "Well, time to see what the others have found!")
    quest.setStage(access, TempleOfTheEye.Stage.RiftCutscene)
    riftCutscene(quest)
}

private suspend fun Dialogue.riftCutscene(quest: TempleOfTheEye) {
    perstenTemple(quiz, "Right, what have we discovered?")
    cordeliaTemple(
        neutral,
        "That large hole behind you is radiating a strange energy. I'm still trying to work out " +
            "what it is.",
    )
    perstenTemple(quiz, "Need a hand with that?")
    cordeliaTemple(angry, "No, I can work it out.")
    perstenTemple(happy, "You sure can! What else do we have?")
    tamaraTemple(
        happy,
        "There's some old rune guardians here with eye symbols on them.",
    )
    perstenTemple(happy, "So this place was definitely used by wizards at one point. Amazing!")
    felixTemple(
        happy,
        "Not just any wizards, Saradominist wizards! There's some statues of an old Saradominist " +
            "Justiciar called Aliya!",
    )
    perstenTemple(
        happy,
        "Remarkable! The justiciars haven't been around for thousands of years. That confirms " +
            "my suspicions about the age of this place.",
    )
    felixTemple(happy, "That's not all I found. Apparently, this place was once called the Temple of the Eye!")
    cordeliaTemple(quiz, "The Eye? What's the Eye?")
    tamaraTemple(
        quiz,
        "I remember reading about something called the Eye back at the Wizards' Tower! I only " +
            "came across mention of it once, but apparently it was a powerful artefact made by " +
            "Saradomin himself!",
    )
    perstenTemple(quiz, "Sorry... made by Saradomin, you say?")
    tamaraTemple(quiz, "That's what the book said. Why?")
    perstenTemple(
        happy,
        "Oh, just checking! I get all caught up in the moment and mishear things sometimes.",
    )
    chatPlayer(quiz, "This 'Eye'... did the book say what it looked like?")
    tamaraTemple(
        neutral,
        "It didn't. It didn't actually have any other information on it. I tried to learn more " +
            "from other books, but found nothing.",
    )
    felixTemple(neutral, "Anything else was probably lost when the first Wizards' Tower burnt down.")
    cordeliaTemple(
        shocked,
        "Of course! I've worked out what the energy from that hole is. It's abyssal energy!",
    )
    perstenTemple(quiz, "Hmm... Yes... Brilliant!")
    chatPlayer(quiz, "Persten?")
    perstenTemple(
        happy,
        "Ah, sorry! Lost in thought again! It was for a good reason though. I think I've just " +
            "about worked it all out!",
    )
    felixTemple(happy, "Amazing as always, Persten! We're so lucky to be able to work with you.")
    perstenTemple(
        happy,
        "Thank you! So, I reckon my theory that this is an old teleportation matrix was spot on! " +
            "The wizards here must have used power from the Abyss to create portals to the runic " +
            "altars.",
    )
    perstenTemple(
        happy,
        "Then, with the power from this 'Eye' and support from their rune guardians, they'd have " +
            "been able to create runes at lightning speed!",
    )
    perstenTemple(
        quiz,
        "The Eye must have had a huge impact on their work. They named the temple after it and " +
            "fashioned a symbol based on it.",
    )
    tamaraTemple(happy, "And we're still using that symbol today! We just never knew why until now!")
    felixTemple(quiz, "Should we report back to Sedridor?")
    perstenTemple(
        neutral,
        "In a moment. I'm just going to cast a simple revealing spell first, just in case there's " +
            "anything else hidden here.",
    )
    mesbox("Persten casts a revealing spell, but the Temple begins to rumble.")
    tamaraTemple(shocked, "What's happening?")
    perstenTemple(
        shocked,
        "Don't worry! I'm sure everything is fine. Let me handle this.",
    )
    mesbox("An abyssal rift opens.")
    perstenTemple(shocked, "Huh... now that is a problem.")
    mesbox("Persten is dragged into the rift.")
    felixTemple(shocked, "Persten!")
    mesbox("Abyssal creatures begin coming out of the rift.")
    cordeliaTemple(angry, "You don't belong in this temple, accursed filth!")
    mesbox("Cordelia casts a powerful spell that instantly kills all the invading creatures. Suddenly, the Great Guardian appears from the centre of the Temple.")
    quest.spawnTempleNpc("npc.tote_great_guardian", CoordGrid(2461, 5725, 0))
    greatGuardian(
        neutral,
        "And so the rift to the Scar is open once more. Humans, fight with us. Let us hold back " +
            "the Abyss!",
    )
    quest.setStage(access, TempleOfTheEye.Stage.Tutorial)
    mesbox("The Great Guardian and the apprentices prepare to hold the rift. Speak to them to help.")
}

public suspend fun Dialogue.greatGuardianDialogue(quest: TempleOfTheEye) {
    if (quest.stage(player) != TempleOfTheEye.Stage.Tutorial) {
        greatGuardian(neutral, "The rift is closed, for now. You should return to Archmage Sedridor.")
        return
    }
    greatGuardian(neutral, "Humans, use the cells. Protect me while I close the rift.")
    chatPlayer(quiz, "Cells?")
    greatGuardian(
        neutral,
        "The cells contain runic energy. Place them in the barriers and the guardians. Together, " +
            "we can hold back the Abyss.",
    )
    mesbox(
        "You help the apprentices place the cells and power the rune guardians. Together, you " +
            "hold back the Abyss while the Great Guardian closes the rift.",
    )
    greatGuardian(happy, "We are safe, for now.")
    tamaraTemple(shocked, "What was all that? What happened?")
    greatGuardian(
        neutral,
        "That was a rift into an area of the Abyss known as the Scar.",
    )
    cordeliaTemple(quiz, "The Scar? But I thought this was meant to be a teleportation matrix.")
    greatGuardian(
        neutral,
        "You are mistaken. While it is true that teleportation magic is strong here, that is only " +
            "a side effect of this temple's history.",
    )
    felixTemple(quiz, "What history?")
    greatGuardian(
        neutral,
        "This temple was built to house a powerful artefact. Many sought to claim this artefact " +
            "for themselves, including servants of the Fallen Empire.",
    )
    greatGuardian(
        neutral,
        "In their attempt to claim the artefact, they used magic they did not understand. The " +
            "rift to the Scar was created as a result.",
    )
    chatPlayer(quiz, "This artefact... you mean the Eye?")
    greatGuardian(
        neutral,
        "You are correct. The Eye was removed after the battle, but not before the Justiciar of " +
            "the Lion used it to seal the rift once more.",
    )
    greatGuardian(
        neutral,
        "She then created us, the Guardians of the Rift, to protect this place in the event the " +
            "rift was ever reopened.",
    )
    felixTemple(sad, "And we reopened it.")
    cordeliaTemple(neutral, "But it's been sealed again now! The danger is gone.")
    greatGuardian(
        neutral,
        "Incorrect. Without the power of the Eye, we have no way to seal the rift permanently. It " +
            "will soon reopen once more. You should leave before that happens.",
    )
    tamaraTemple(angry, "No. This was our mistake. I'm staying to help fix it.")
    felixTemple(happy, "Me too!")
    cordeliaTemple(neutral, "Well if you two are staying, I guess I will as well.")
    greatGuardian(neutral, "Your support will be invaluable.")
    tamaraTemple(
        neutral,
        "${player.displayName}, could you go back to the Wizards' Tower and let Sedridor know " +
            "what happened here?",
    )
    chatPlayer(neutral, "Alright, if you're absolutely sure about this.")
    felixTemple(worried, "What about Persten? We have to help her.")
    greatGuardian(
        neutral,
        "No part of the Abyss is more dangerous than the Scar. Your friend will have already been " +
            "consumed.",
    )
    greatGuardian(
        neutral,
        "Now, the power of the Abyss grows. The rift will soon reopen once more. Those of you " +
            "staying should prepare yourselves.",
    )
    chatPlayer(sad, "Then I guess I'd better go and see Sedridor. Good luck.")
    quest.setStage(access, TempleOfTheEye.Stage.ReportToSedridor)
    player.mes("You return to the Wizards' Tower.")
    access.telejump(CoordGrid(3104, 9573, 0))
}

private suspend fun Dialogue.sedridorFinale(quest: TempleOfTheEye) {
    chatPlayer(neutral, "Sedridor! It all went wrong!")
    sedridor(quiz, "What do you mean? Was there no teleportation matrix?")
    chatPlayer(
        neutral,
        "Kind of, but not really. The portal took us to the Temple of the Eye, an ancient " +
            "Saradominist temple built to house a powerful artefact.",
    )
    chatPlayer(
        neutral,
        "Long ago, a rift to the Abyss was created in the temple, but it was sealed. At least it " +
            "was, until Persten accidentally opened it again...",
    )
    chatPlayer(
        sad,
        "She was sucked into the Abyss, and all these abyssal creatures came out!",
    )
    sedridor(
        shocked,
        "Abyssal creatures? We have to get in there and stop this!",
    )
    chatPlayer(
        neutral,
        "It's okay again, for now. Some rune guardians called the Guardians of the Rift were " +
            "built to protect the temple from the Abyss. They helped us close the rift again, " +
            "but they say it will soon reopen.",
    )
    sedridor(
        sad,
        "This is a disaster! I knew that teleportation matrix was too good to be true. I should " +
            "have stopped this, but I was blinded by my own desires for that matrix!",
    )
    sedridor(quiz, "What of Traiborn's apprentices?")
    chatPlayer(
        neutral,
        "They're safe. They chose to stay and help the Guardians of the Rift keep the rift closed.",
    )
    sedridor(
        neutral,
        "Then I will ensure they have all the help they need. I will also begin researching this " +
            "rift at once. Maybe we can still find a way to close it permanently.",
    )
    sedridor(
        neutral,
        "In the meantime, I suggest you do what you can to help them as well. After all, this is " +
            "partially your doing.",
    )
    chatPlayer(neutral, "I know. I'll help wherever I'm needed.")
    sedridor(
        neutral,
        "Thank you, ${player.displayName}. I appreciate that you did not mean for things to go " +
            "this way. You should have this. It belonged to Persten. I don't want to think about " +
            "where she got it.",
    )
    objbox("obj.rcu_pouch_medium", "Sedridor shows you a pouch.")
    chatPlayer(quiz, "Do you think she's still alive?")
    sedridor(
        sad,
        "Sadly, that seems unlikely. Still, if anyone can survive the Abyss, it's her.",
    )
    sedridor(neutral, "Now, we'd better get to work.")
    access.grantMediumPouch(quest)
    quest.quest.completeQuest(access)
}

private fun ProtectedAccess.grantMediumPouch(quest: TempleOfTheEye) {
    if (inv.contains("obj.rcu_pouch_medium")) {
        return
    }
    if (invAdd(inv, "obj.rcu_pouch_medium", 1).failure) {
        VarPlayerIntMapSetter.set(player, "varbit.tote_owed_pouch", 1)
    }
}

private suspend fun Dialogue.sedridorAfterQuest(quest: TempleOfTheEye) {
    chatPlayer(happy, "Hello there.")
    sedridor(happy, "Hello again, ${player.displayName}. What can I do for you?")
    if (player.vars["varbit.tote_owed_pouch"] == 1) {
        if (access.give("obj.rcu_pouch_medium")) {
            VarPlayerIntMapSetter.set(player, "varbit.tote_owed_pouch", 0)
            objbox("obj.rcu_pouch_medium", "Sedridor hands you the medium pouch.")
        } else {
            sedridor(sad, "You still don't have enough space for this pouch. Come back when you do.")
            return
        }
    }
    when (
        menu(
            "How are things at the Temple of the Eye?" to 0,
            "Could you tell me about the old Wizards' Tower?" to 1,
            "Nothing thanks, I'm just looking around." to 2,
        )
    ) {
        0 -> {
            chatPlayer(quiz, "How are things at the Temple of the Eye?")
            sedridor(
                neutral,
                "Between the Guardians of the Rift and ourselves, we are managing to keep the " +
                    "Abyss at bay.",
            )
            sedridor(
                neutral,
                "However, despite all our research, we are no closer to working out how to close " +
                    "the rift permanently.",
            )
            sedridor(
                neutral,
                "Gaining a better understanding of the artefact that was once there is key, but " +
                    "we have found little mention of this 'Eye'.",
            )
            sedridor(
                angry,
                "All that knowledge lost because of those accursed Zamorakians! Anyway, if you " +
                    "wish to help defend the temple, just head through the portal.",
            )
        }
        1 -> {
            chatPlayer(quiz, "Could you tell me about the old Wizards' Tower?")
            sedridor(
                happy,
                "Of course. The first Wizards' Tower was built at the same time the Order of " +
                    "Wizards was founded. It was at the dawn of the Fifth Age, when the secrets " +
                    "of runecrafting were rediscovered.",
            )
            sedridor(
                sad,
                "Alas, that openness is what ultimately led to disaster. The wizards who served " +
                    "Zamorak tried to claim our magical discoveries in his name. They failed, but " +
                    "in retaliation, they burnt the entire tower to the ground.",
            )
        }
        else -> chatPlayer(neutral, "Nothing thanks, I'm just looking around.")
    }
}
