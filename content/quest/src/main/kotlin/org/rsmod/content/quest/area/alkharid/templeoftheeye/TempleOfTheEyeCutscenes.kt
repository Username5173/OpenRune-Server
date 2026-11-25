package org.rsmod.content.quest.area.alkharid.templeoftheeye

import dev.openrune.types.MesAnimType
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.output.ClientScripts
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.forcedWalk
import org.rsmod.api.player.ui.ifSetText
import org.rsmod.content.quest.area.misthalin.SceneCamera
import org.rsmod.content.quest.area.misthalin.beginScene
import org.rsmod.game.entity.Npc
import org.rsmod.map.CoordGrid

private val TOWER_PLAYER = CoordGrid(3102, 9570, 0)
private val TOWER_PORTAL = CoordGrid(3104, 9574, 0)
private val TOWER_SEDRIDOR = CoordGrid(3104, 9570, 0)
private val TOWER_PERSTEN = CoordGrid(3106, 9573, 0)
private val TOWER_TRAIBORN = CoordGrid(3106, 9570, 0)
private val TOWER_TAMARA = CoordGrid(3103, 9572, 0)
private val TOWER_FELIX = CoordGrid(3104, 9572, 0)
private val TOWER_CORDELIA = CoordGrid(3105, 9572, 0)

private val HIDDEN_SEDRIDOR = CoordGrid(3100, 9550, 0)
private val HIDDEN_PERSTEN = CoordGrid(3101, 9550, 0)
private val HIDDEN_CHICKEN = CoordGrid(3102, 9550, 0)
private val HIDDEN_WIZARD = CoordGrid(3103, 9550, 0)

private val TOWER_CAMERA =
    SceneCamera(
        eye = CoordGrid(3107, 9563, 0),
        eyeHeight = 550,
        lookAt = CoordGrid(3104, 9573, 0),
        lookAtHeight = 250,
        rate = 232,
        rate2 = 100,
    )

private val TEMPLE_ARRIVAL = CoordGrid(2400, 5630, 0)
private val TEMPLE_ARRIVAL_END = CoordGrid(2400, 5637, 0)
private val TEMPLE_ARRIVAL_PERSTEN = CoordGrid(2398, 5630, 0)
private val TEMPLE_ARRIVAL_FELIX = CoordGrid(2399, 5630, 0)
private val TEMPLE_ARRIVAL_CORDELIA = CoordGrid(2401, 5630, 0)
private val TEMPLE_ARRIVAL_TAMARA = CoordGrid(2397, 5630, 0)

private val TEMPLE_VISION = CoordGrid(2400, 5738, 0)
private val TEMPLE_VISION_END = CoordGrid(2400, 5731, 0)
private val TEMPLE_STONE = CoordGrid(2399, 5727, 0)
private val TEMPLE_PERSTEN = CoordGrid(2400, 5667, 0)

private val RIFT_PLAYER = CoordGrid(2398, 5669, 0)
private val RIFT_PERSTEN = CoordGrid(2399, 5672, 0)
private val RIFT_TAMARA = CoordGrid(2400, 5669, 0)
private val RIFT_FELIX = CoordGrid(2401, 5670, 0)
private val RIFT_CORDELIA = CoordGrid(2397, 5670, 0)
private val RIFT_PULLED = CoordGrid(2399, 5687, 0)
private val RIFT_GUARDIAN = CoordGrid(2397, 5661, 0)
private val TUTORIAL_ARRIVAL = CoordGrid(2463, 5733, 0)

private val VISION_CAMERA =
    SceneCamera(
        eye = CoordGrid(2389, 5734, 0),
        eyeHeight = 760,
        lookAt = CoordGrid(2403, 5739, 0),
        lookAtHeight = 560,
        rate = 232,
        rate2 = 100,
    )

private val VISION_TRACK_CAMERA =
    SceneCamera(
        eye = CoordGrid(2389, 5734, 0),
        eyeHeight = 760,
        lookAt = CoordGrid(2403, 5728, 0),
        lookAtHeight = 560,
        rate = 1,
        rate2 = 0,
    )

private val VISION_RETURN_CAMERA =
    SceneCamera(
        eye = CoordGrid(2388, 5670, 0),
        eyeHeight = 879,
        lookAt = CoordGrid(2402, 5664, 0),
        lookAtHeight = 679,
        rate = 232,
        rate2 = 100,
    )

private val RIFT_CAMERA =
    SceneCamera(
        eye = CoordGrid(2395, 5662, 0),
        eyeHeight = 470,
        lookAt = CoordGrid(2401, 5675, 0),
        lookAtHeight = 270,
        rate = 232,
        rate2 = 100,
    )

private class TowerSceneActors(
    val baseNpcs: List<Npc>,
    val sceneNpcs: List<Npc>,
) {
    val sedridor: Npc get() = actor("npc.tote_sedridor_cutscene")
    val persten: Npc get() = actor("npc.tote_persten_cutscene")
    val tamara: Npc get() = actor("npc.tote_tamara_cutscene")
    val felix: Npc get() = actor("npc.tote_felix_cutscene")
    val cordelia: Npc get() = actor("npc.tote_cordelia_cutscene")

    private fun actor(type: String): Npc =
        sceneNpcs.first { it.visType.internalName == type }
}

private class TempleParty(
    val persten: Npc,
    val tamara: Npc,
    val felix: Npc,
    val cordelia: Npc,
)

private class RiftParty(
    val persten: Npc,
    val tamara: Npc,
    val felix: Npc,
    val cordelia: Npc,
)

internal suspend fun Dialogue.incantationCutscene(quest: TempleOfTheEye) {
    access.ifCloseChat()
    lateinit var actors: TowerSceneActors
    access.beginScene(
        vantage = TOWER_PLAYER,
        faceAt = TOWER_PORTAL,
        camera = TOWER_CAMERA,
        underFade = { actors = quest.spawnTowerScene() },
    )
    access.midiSong("midi.vision")
    access.setMusicTrack("Vision")
    ClientScripts.highlightingOff(player)
    scenePersten(happy, "Everyone ready?")
    sceneFelix(happy, "We won't let you down, Persten.")
    scenePersten(happy, "Alright, with me!")
    access.delay(1)
    for (npc in listOf(actors.tamara, actors.felix, actors.cordelia, actors.persten)) {
        npc.anim("seq.human_teleport_other_casting")
        npc.spotanim("spotanim.tote_portal_cast")
        npc.say(CASTING_WORDS)
    }
    access.soundSynth("synth.tele_other_cast")
    access.delay(5)
    quest.openTowerPortal()
    access.soundSynth("synth.teleportblock_impact")
    access.screenFlash(25)
    sceneTamara(shocked, "It worked!")
    sceneCordelia(happy, "Well what are we waiting for? Let's go in!")
    sceneSedridor(
        angry,
        "Go in? You three aren't going through that portal. We have no idea what's on the " +
            "other side!",
    )
    sceneSedridor(
        neutral,
        "I have given Persten and ${player.displayName} permission to go through. Until we know " +
            "it's safe, no one else may enter.",
    )
    sceneCordelia(angry, "You can't be serious!")
    sceneTamara(
        worried,
        "Please let us help! We've all worked so hard for an opportunity like this!",
    )
    sceneFelix(worried, "And we have Persten to look after us!")
    sceneSedridor(
        neutral,
        "No. You are only apprentices. You were here to help with the incantation, and you've " +
            "done that now. You should go back to your studies.",
    )
    sceneTraiborn(
        happy,
        "Come now, Sedridor. The young thingummywuts have proven themselves to be more than " +
            "capable. Let them have their party!",
    )
    scenePersten(happy, "It's going to be quite something! You really should let them help!")
    sceneSedridor(angry, "Quiet, Persten!")
    sceneSedridor(
        neutral,
        "Let it be known that I consider this a bad idea. That said, they are your apprentices, " +
            "Traiborn. If they have your permission, I won't stop them.",
    )
    scenePersten(happy, "Alright! Ready to make history?")
    sceneTamara(happy, "Let's go!")
    quest.setStage(access, TempleOfTheEye.Stage.TempleCutscene)
    templeArrival(quest, actors)
}

private suspend fun Dialogue.templeArrival(quest: TempleOfTheEye, actors: TowerSceneActors) {
    access.ifCloseChat()
    access.fadeToBlack()
    quest.restoreTowerScene(actors)
    access.telejump(TEMPLE_ARRIVAL)
    access.rebuildAppearance()
    access.camMoveToV3(
        CoordGrid(2399, 5645, 0),
        height = 550,
        rate = 1,
        rate2 = 0,
    )
    access.camLookAtV3(
        CoordGrid(2399, 5626, 0),
        height = 300,
        rate = 1,
        rate2 = 0,
    )
    quest.clearTempleActors()
    val party = quest.spawnArrivalParty()
    access.fadeFromBlack(duration = 80)
    access.midiSong("midi.temple_of_the_eye")
    access.setMusicTrack("Temple of the Eye")
    access.screenFlash(100)
    access.delay(2)
    party.persten.walkScene(CoordGrid(2398, 5637, 0))
    party.felix.walkScene(CoordGrid(2399, 5637, 0))
    party.cordelia.walkScene(CoordGrid(2401, 5637, 0))
    access.delay(1)
    party.tamara.walkScene(CoordGrid(2397, 5637, 0))
    access.forcedWalk(TEMPLE_ARRIVAL_END, crossTiles = 8)
    access.delay(2)
    quest.settleArrivalParty(party)
    scenePersten(quiz, "Well this is... unexpected.")
    sceneCordelia(confused, "Where are we?")
    sceneFelix(shocked, "Are we... underwater?")
    sceneTamara(quiz, "Let me cast a locator spell!")
    access.camMoveToV3(
        CoordGrid(2391, 5641, 0),
        height = 720,
        rate = 232,
        rate2 = 100,
    )
    access.camLookAtV3(
        CoordGrid(2403, 5634, 0),
        height = 480,
        rate = 232,
        rate2 = 100,
    )
    party.tamara.anim("seq.human_castsuperheatitem")
    party.tamara.spotanim("spotanim.tote_locate_cast", height = 92)
    access.soundSynth("synth.teleportblock_cast", delay = 25)
    access.delay(4)
    access.camMoveToV3(
        CoordGrid(2399, 5645, 0),
        height = 1100,
        rate = 2,
        rate2 = 0,
    )
    access.camLookAtV3(
        CoordGrid(2399, 5668, 0),
        height = 100,
        rate = 2,
        rate2 = 0,
    )
    sceneTamara(happy, "It seems we're deep below the sea, just south of Morytania!")
    scenePersten(happy, "Fascinating...")
    scenePersten(neutral, "Come, let's look around.")
    quest.setStage(access, TempleOfTheEye.Stage.Temple)
    quest.clearTempleActors()
    quest.refreshTempleActors(player)
    access.restoreCutsceneView()
}

internal suspend fun Dialogue.templeVision(quest: TempleOfTheEye) {
    scenePlayer(happy, "Hey!")
    scenePersten(neutral, "...")
    scenePlayer(quiz, "Hello?")
    scenePersten(quiz, "Oh, sorry, I didn't see you there. I was lost in thought!")
    scenePlayer(quiz, "What were you thinking about?")
    scenePersten(
        happy,
        "Hmm? Oh, I was looking at these markings here. They're very interesting! They seem to " +
            "be radiating a magical energy I've never encountered before!",
    )
    scenePersten(happy, "Take a closer look! Maybe you'll feel the energy as well!")
    mesbox("You look at the markings...")
    access.ifCloseChat()
    access.beginScene(
        vantage = TEMPLE_VISION,
        faceAt = TEMPLE_STONE,
        camera = VISION_CAMERA,
    )
    access.midiSong("midi.vision")
    access.setMusicTrack("Vision")
    ClientScripts.highlightingOff(player)
    access.delay(2)
    access.camLookAtV3(
        VISION_TRACK_CAMERA.lookAt,
        height = VISION_TRACK_CAMERA.lookAtHeight,
        rate = VISION_TRACK_CAMERA.rate,
        rate2 = VISION_TRACK_CAMERA.rate2,
    )
    access.forcedWalk(TEMPLE_VISION_END, crossTiles = 8)
    access.screenFlash(50)
    access.delay(1)
    visionVoice1(neutral, "Saradomin be with you.")
    visionVoice2(neutral, "And with you, Zachariah. So, it's really true?")
    zachariah(neutral, "Indeed it is, Aliya, and he has given us the task of protecting it.")
    aliya(neutral, "What would he have me do?")
    zachariah(
        neutral,
        "You must build a sanctuary for the Eye. The forces of chaos already seek to reobtain it, " +
            "as do countless others.",
    )
    aliya(neutral, "I will keep it safe, no matter the cost. And you?")
    zachariah(
        neutral,
        "Zamorak has tasked his collector with finding the Eye. I will hunt him down before he " +
            "does, along with any others who would try to claim it.",
    )
    aliya(neutral, "Then I wish you luck, brother.")
    zachariah(
        neutral,
        "There is one last thing, Aliya. You must keep the Eye secret from all others, even our " +
            "own. The fewer people that know the truth, the better.",
    )
    aliya(neutral, "On my honour as a justiciar, it will be done.")
    zachariah(neutral, "Good. Saradomin be with you, sister.")
    scenePlayer(shocked, "What the...")
    access.fadeToBlack()
    access.telejump(TEMPLE_PERSTEN.translateX(-1))
    access.rebuildAppearance()
    quest.clearTempleActors()
    val persten = quest.spawnSceneNpc(
        "npc.tote_persten_temple",
        TEMPLE_PERSTEN,
        TEMPLE_PERSTEN.translateX(-1),
    )
    access.camMoveToV3(
        VISION_RETURN_CAMERA.eye,
        height = VISION_RETURN_CAMERA.eyeHeight,
        rate = VISION_RETURN_CAMERA.rate,
        rate2 = VISION_RETURN_CAMERA.rate2,
    )
    access.camLookAtV3(
        VISION_RETURN_CAMERA.lookAt,
        height = VISION_RETURN_CAMERA.lookAtHeight,
        rate = VISION_RETURN_CAMERA.rate,
        rate2 = VISION_RETURN_CAMERA.rate2,
    )
    access.faceSquare(TEMPLE_PERSTEN)
    access.fadeFromBlack()
    access.midiSong("midi.temple_of_the_eye")
    access.setMusicTrack("Temple of the Eye")
    scenePersten(quiz, "${player.displayName}?")
    scenePlayer(shocked, "Jas!")
    scenePersten(quiz, "What did you say?")
    scenePlayer(confused, "I... I don't know.")
    access.screenFlash(75)
    scenePersten(quiz, "Did you just say... 'Jas'?")
    scenePlayer(
        worried,
        "I can't remember. When I looked at the marks on the floor I had this... vision, but it's " +
            "all unclear.",
    )
    scenePersten(quiz, "Curious...")
    scenePersten(neutral, "Well, time to see what the others have found!")
    quest.removeSceneNpc(persten)
    quest.setStage(access, TempleOfTheEye.Stage.RiftCutscene)
    riftCutscene(quest)
}

internal suspend fun Dialogue.riftCutscene(quest: TempleOfTheEye) {
    access.ifCloseChat()
    player.npcViewDistance = 32
    ClientScripts.highlightingOff(player)
    access.fadeToBlack()
    access.telejump(RIFT_PLAYER)
    access.rebuildAppearance()
    quest.clearTempleActors()
    val party = quest.spawnRiftParty()
    access.camMoveToV3(
        RIFT_CAMERA.eye,
        height = RIFT_CAMERA.eyeHeight,
        rate = RIFT_CAMERA.rate,
        rate2 = RIFT_CAMERA.rate2,
    )
    access.camLookAtV3(
        RIFT_CAMERA.lookAt,
        height = RIFT_CAMERA.lookAtHeight,
        rate = RIFT_CAMERA.rate,
        rate2 = RIFT_CAMERA.rate2,
    )
    access.fadeFromBlack()
    access.midiSong("midi.temple_of_the_eye")
    access.setMusicTrack("Temple of the Eye")
    access.faceSquare(CoordGrid(2399, 5675, 0))
    scenePersten(quiz, "Right, what have we discovered?")
    sceneCordelia(
        neutral,
        "That large hole behind you is radiating a strange energy. I'm still trying to work out " +
            "what it is.",
    )
    scenePersten(quiz, "Need a hand with that?")
    sceneCordelia(angry, "No, I can work it out.")
    scenePersten(happy, "You sure can! What else do we have?")
    sceneTamara(happy, "There's some old rune guardians here with eye symbols on them.")
    scenePersten(happy, "So this place was definitely used by wizards at one point. Amazing!")
    sceneFelix(
        happy,
        "Not just any wizards, Saradominist wizards! There's some statues of an old Saradominist " +
            "Justiciar called Aliya!",
    )
    scenePersten(
        happy,
        "Remarkable! The justiciars haven't been around for thousands of years. That confirms " +
            "my suspicions about the age of this place.",
    )
    sceneFelix(
        happy,
        "That's not all I found. Apparently, this place was once called the Temple of the Eye!",
    )
    sceneCordelia(quiz, "The Eye? What's the Eye?")
    sceneTamara(
        quiz,
        "I remember reading about something called the Eye back at the Wizards' Tower! I only " +
            "came across mention of it once, but apparently it was a powerful artefact made by " +
            "Saradomin himself!",
    )
    scenePersten(quiz, "Sorry... made by Saradomin, you say?")
    sceneTamara(quiz, "That's what the book said. Why?")
    scenePersten(
        happy,
        "Oh, just checking! I get all caught up in the moment and mishear things sometimes.",
    )
    access.screenFlash(100)
    scenePlayer(quiz, "This 'Eye'... did the book say what it looked like?")
    sceneTamara(
        neutral,
        "It didn't. It didn't actually have any other information on it. I tried to learn more " +
            "from other books, but found nothing.",
    )
    sceneFelix(neutral, "Anything else was probably lost when the first Wizards' Tower burnt down.")
    sceneCordelia(
        shocked,
        "Of course! I've worked out what the energy from that hole is. It's abyssal energy!",
    )
    scenePersten(quiz, "Hmm... Yes... Brilliant!")
    scenePlayer(quiz, "Persten?")
    scenePersten(
        happy,
        "Ah, sorry! Lost in thought again! It was for a good reason though. I think I've just " +
            "about worked it all out!",
    )
    sceneFelix(happy, "Amazing as always, Persten! We're so lucky to be able to work with you.")
    scenePersten(
        happy,
        "Thank you! So, I reckon my theory that this is an old teleportation matrix was spot on! " +
            "The wizards here must have used power from the Abyss to create portals to the runic " +
            "altars.",
    )
    scenePersten(
        happy,
        "Then, with the power from this 'Eye' and support from their rune guardians, they'd have " +
            "been able to create runes at lightning speed!",
    )
    scenePersten(
        quiz,
        "The Eye must have had a huge impact on their work. They named the temple after it and " +
            "fashioned a symbol based on it.",
    )
    sceneTamara(happy, "And we're still using that symbol today! We just never knew why until now!")
    sceneFelix(quiz, "Should we report back to Sedridor?")
    scenePersten(
        neutral,
        "In a moment. I'm just going to cast a simple revealing spell first, just in case there's " +
            "anything else hidden here.",
    )
    party.persten.anim("seq.human_castsuperheatitem")
    party.persten.spotanim("spotanim.tote_reveal_cast", height = 92)
    access.soundSynth("synth.teleportblock_cast", delay = 25)
    access.delay(4)
    access.soundSynth("synth.contact_rumble_long")
    for (coords in RIFT_RUMBLE_TILES) {
        quest.spotanimAt("spotanim.castlewars_catapult_splash", coords, delay = 20)
    }
    sceneTamara(shocked, "What's happening?")
    access.screenFlash(100)
    access.delay(1)
    scenePersten(shocked, "Don't worry! I'm sure everything is fine. Let me handle this.")
    access.camMoveToV3(
        CoordGrid(2399, 5667, 0),
        height = 470,
        rate = 3,
        rate2 = 0,
    )
    access.camLookAtV3(
        CoordGrid(2399, 5684, 0),
        height = 270,
        rate = 1,
        rate2 = 0,
    )
    access.screenFlash(75)
    access.camMoveToV3(
        CoordGrid(2399, 5667, 0),
        height = 710,
        rate = 3,
        rate2 = 0,
    )
    quest.openTempleRift()
    access.soundSynth("synth.portal_create")
    access.midiSong("midi.guardian_preparation")
    access.setMusicTrack("The Guardians Prepare")
    access.screenFlash(50)
    scenePersten(shocked, "Huh... now that is a problem.")
    access.screenFlash(75)
    quest.moveSceneNpc(party.persten, RIFT_PULLED)
    party.persten.anim("seq.tote_flyback")
    access.soundSynth("synth.fire_teleport")
    access.delay(2)
    sceneFelix(shocked, "Persten!")
    quest.removeSceneNpc(party.persten)
    access.screenFlash(50)
    val monsters = quest.spawnRiftMonsters(access)
    access.camMoveToV3(
        CoordGrid(2399, 5667, 0),
        height = 400,
        rate = 3,
        rate2 = 0,
    )
    sceneCordelia(angry, "You don't belong in this temple, accursed filth!")
    party.cordelia.anim("seq.human_casting")
    access.soundSynth("synth.saradomin_strike", delay = 2)
    for (npc in monsters) {
        quest.spotanimAt("spotanim.saradomin_lightning", npc.coords, height = 128, delay = 22)
    }
    access.delay(2)
    for (npc in monsters) {
        val death = if (npc.visType.internalName == WALKER) WALKER_DEATH else PYRAMID_DEATH
        npc.anim(death)
        val sound =
            if (npc.visType.internalName == WALKER) WALKER_DEATH_SOUND else PYRAMID_DEATH_SOUND
        access.soundSynth(sound, delay = 4)
    }
    access.delay(3)
    for (npc in monsters) {
        quest.removeSceneNpc(npc)
    }
    access.camMoveToV3(
        CoordGrid(2386, 5663, 0),
        height = 970,
        rate = 232,
        rate2 = 100,
    )
    access.camLookAtV3(
        CoordGrid(2408, 5667, 0),
        height = 170,
        rate = 232,
        rate2 = 100,
    )
    val guardian = quest.spawnSceneNpc("npc.tote_great_guardian_noop", RIFT_GUARDIAN, RIFT_PLAYER)
    guardian.anim("seq.portal_guardian_spawn")
    access.midiSong("midi.guardians_of_the_rift")
    access.setMusicTrack("Guardians of the Rift")
    access.soundSynth("synth.lore_summon")
    access.screenFlash(25)
    access.delay(2)
    sceneGreatGuardian(
        neutral,
        "And so the rift to the Scar is open once more. Humans, fight with us. Let us hold back " +
            "the Abyss!",
    )
    quest.setStage(access, TempleOfTheEye.Stage.Tutorial)
    access.fadeToBlack()
    access.telejump(TUTORIAL_ARRIVAL)
    access.rebuildAppearance()
    quest.clearTempleActors()
    quest.refreshTempleActors(player)
    access.restoreCutsceneView()
    quest.tutorialStep.set(player, 1)
    sceneTamara(
        worried,
        "What do we do now? What if more of those creatures come through that rift?",
    )
    sceneCordelia(
        neutral,
        "Well don't think I'll be stopping them all again! I may be powerful, but that spell " +
            "still took a lot out of me.",
    )
    sceneGreatGuardian(neutral, "Humans, use the cells. Protect me while I close the rift.")
    sceneTamara(quiz, "Cells?")
    sceneFelix(
        happy,
        "Tamara! ${player.displayName}! I think I've found something over here!",
    )
    scenePlayer(neutral, "On my way!")
}

private fun TempleOfTheEye.spawnTowerScene(): TowerSceneActors {
    val baseNpcs = mutableListOf<Npc>()
    hideBaseNpc("npc.head_wizard", SEDRIDOR_SPAWN, HIDDEN_SEDRIDOR)?.let(baseNpcs::add)
    hideBaseNpc("npc.tote_persten_tower_parent", PERSTEN_SPAWN, HIDDEN_PERSTEN)?.let(baseNpcs::add)
    hideBaseNpc("npc.chicken", TOWER_PLAYER, HIDDEN_CHICKEN)?.let(baseNpcs::add)
    hideBaseNpc("npc.wizard", TOWER_PLAYER, HIDDEN_WIZARD)?.let(baseNpcs::add)
    val sceneNpcs =
        listOf(
            spawnSceneNpc("npc.tote_sedridor_cutscene", TOWER_SEDRIDOR, TOWER_PORTAL),
            spawnSceneNpc("npc.tote_persten_cutscene", TOWER_PERSTEN, TOWER_PORTAL),
            spawnSceneNpc("npc.tote_traiborn_cutscene", TOWER_TRAIBORN, TOWER_PORTAL),
            spawnSceneNpc("npc.tote_tamara_cutscene", TOWER_TAMARA, TOWER_PORTAL),
            spawnSceneNpc("npc.tote_felix_cutscene", TOWER_FELIX, TOWER_PORTAL),
            spawnSceneNpc("npc.tote_cordelia_cutscene", TOWER_CORDELIA, TOWER_PORTAL),
        )
    return TowerSceneActors(baseNpcs, sceneNpcs)
}

private fun TempleOfTheEye.hideBaseNpc(type: String, around: CoordGrid, hidden: CoordGrid): Npc? =
    findNpc(type, around)?.also {
        it.movementLocked = true
        moveSceneNpc(it, hidden)
    }

private fun TempleOfTheEye.restoreTowerScene(actors: TowerSceneActors) {
    for (npc in actors.sceneNpcs) {
        removeSceneNpc(npc)
    }
    for (npc in actors.baseNpcs) {
        npc.movementLocked = false
        moveSceneNpc(npc, npc.spawnCoords)
    }
}

private fun TempleOfTheEye.spawnArrivalParty(): TempleParty {
    val persten =
        spawnSceneNpc("npc.tote_persten_cutscene", TEMPLE_ARRIVAL_PERSTEN, TEMPLE_ARRIVAL_END)
    val felix = spawnSceneNpc("npc.tote_felix_cutscene", TEMPLE_ARRIVAL_FELIX, TEMPLE_ARRIVAL_END)
    val cordelia =
        spawnSceneNpc("npc.tote_cordelia_cutscene", TEMPLE_ARRIVAL_CORDELIA, TEMPLE_ARRIVAL_END)
    val tamara = spawnSceneNpc("npc.tote_tamara_cutscene", TEMPLE_ARRIVAL_TAMARA, TEMPLE_ARRIVAL_END)
    return TempleParty(persten, tamara, felix, cordelia)
}

private fun TempleOfTheEye.spawnRiftParty(): RiftParty {
    val persten = spawnSceneNpc("npc.tote_persten_cutscene", RIFT_PERSTEN, RIFT_PLAYER)
    val tamara = spawnSceneNpc("npc.tote_tamara_cutscene", RIFT_TAMARA, RIFT_PLAYER)
    val felix = spawnSceneNpc("npc.tote_felix_cutscene", RIFT_FELIX, RIFT_PLAYER)
    val cordelia = spawnSceneNpc("npc.tote_cordelia_cutscene", RIFT_CORDELIA, RIFT_PLAYER)
    return RiftParty(persten, tamara, felix, cordelia)
}

private fun TempleOfTheEye.settleArrivalParty(party: TempleParty) {
    settleSceneNpc(party.persten, CoordGrid(2398, 5637, 0))
    settleSceneNpc(party.felix, CoordGrid(2399, 5637, 0))
    settleSceneNpc(party.cordelia, CoordGrid(2401, 5637, 0))
    settleSceneNpc(party.tamara, CoordGrid(2397, 5637, 0))
}

private fun TempleOfTheEye.settleSceneNpc(npc: Npc, dest: CoordGrid) {
    npc.movementLocked = true
    if (npc.coords != dest) {
        moveSceneNpc(npc, dest)
    }
    npc.faceSquare(TEMPLE_ARRIVAL_END)
}

private fun TempleOfTheEye.spawnRiftMonsters(access: ProtectedAccess): List<Npc> {
    val monsters = mutableListOf<Npc>()
    for ((index, x) in RIFT_MONSTER_TILES.withIndex()) {
        val type = if (index % 2 == 0) WALKER else PYRAMID
        val npc = spawnSceneNpc(type, CoordGrid(x, 5685, 0), RIFT_PLAYER)
        spotanimAt("spotanim.abyssal_demon_teleport", npc.coords)
        access.soundSynth("synth.quick_teleport")
        monsters += npc
    }
    return monsters
}

private suspend fun ProtectedAccess.fadeToBlack(duration: Int = 50) {
    fadeOverlay(0, 255, 0, 0, duration)
    delay(2)
}

private suspend fun ProtectedAccess.fadeFromBlack(duration: Int = 50) {
    fadeOverlay(0, 0, 0, 255, duration)
    delay(2)
}

private suspend fun ProtectedAccess.restoreCutsceneView() {
    fadeToBlack()
    ifCloseChat()
    ClientScripts.highlightingOn(player)
    player.npcViewDistance = null
    showEntityOps()
    restoreLastAcceptAid()
    maxDrawDistance(false)
    minimapReset()
    camModeReset()
    showTopLevel()
    showHealthHud()
    camReset()
    openTopLevelTabs()
    syncDrawDistance()
    fadeFromBlack()
    closeFadeOverlayNow()
}

private fun ProtectedAccess.setMusicTrack(title: String) {
    player.ifSetText("component.music:now_playing_title", title)
}

private fun ProtectedAccess.screenFlash(intensity: Int) {
    runClientScript(4517, 0, 100, intensity)
    runClientScript(4518, 100, 100)
}

private fun Npc.walkScene(dest: CoordGrid) {
    movementLocked = false
    walk(dest)
}

private suspend fun Dialogue.sceneSedridor(anim: MesAnimType, text: String) =
    chatNpcSpecific("Archmage Sedridor", "npc.tote_sedridor_cutscene", anim, text)

private suspend fun Dialogue.sceneTraiborn(anim: MesAnimType, text: String) =
    chatNpcSpecific("Wizard Traiborn", "npc.tote_traiborn_cutscene", anim, text)

private suspend fun Dialogue.scenePersten(anim: MesAnimType, text: String) =
    chatNpcSpecific("Wizard Persten", "npc.tote_persten_cutscene", anim, text)

private suspend fun Dialogue.sceneTamara(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Tamara", "npc.tote_tamara_cutscene", anim, text)

private suspend fun Dialogue.sceneFelix(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Felix", "npc.tote_felix_cutscene", anim, text)

private suspend fun Dialogue.sceneCordelia(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Cordelia", "npc.tote_cordelia_cutscene", anim, text)

private suspend fun Dialogue.sceneGreatGuardian(anim: MesAnimType, text: String) =
    chatNpcSpecific("The Great Guardian", "npc.tote_great_guardian_noop", anim, text)

private suspend fun Dialogue.scenePlayer(anim: MesAnimType, text: String) = chatPlayer(anim, text)

private suspend fun Dialogue.visionVoice1(anim: MesAnimType, text: String) =
    chatNpcSpecific("First Mysterious Voice", "npc.tote_voice_1", anim, text)

private suspend fun Dialogue.visionVoice2(anim: MesAnimType, text: String) =
    chatNpcSpecific("Second Mysterious Voice", "npc.tote_voice_2", anim, text)

private suspend fun Dialogue.zachariah(anim: MesAnimType, text: String) =
    chatNpcSpecific("Zachariah", "npc.tote_voice_1", anim, text)

private suspend fun Dialogue.aliya(anim: MesAnimType, text: String) =
    chatNpcSpecific("Aliya", "npc.tote_voice_2", anim, text)

private val SEDRIDOR_SPAWN = CoordGrid(3103, 9571, 0)
private val PERSTEN_SPAWN = CoordGrid(3105, 9570, 0)
private val RIFT_RUMBLE_TILES =
    listOf(
        CoordGrid(2397, 5677, 0),
        CoordGrid(2404, 5671, 0),
        CoordGrid(2398, 5673, 0),
        CoordGrid(2393, 5672, 0),
        CoordGrid(2407, 5675, 0),
        CoordGrid(2391, 5675, 0),
        CoordGrid(2402, 5674, 0),
        CoordGrid(2395, 5676, 0),
        CoordGrid(2403, 5677, 0),
    )
private val RIFT_MONSTER_TILES = listOf(2397, 2398, 2399, 2400, 2401, 2402)

private const val CASTING_WORDS = "Saris! Val! Curak! Belito!"
private const val WALKER = "npc.tote_abyssal_walker_cutscene"
private const val PYRAMID = "npc.tote_abyssal_pyramid_cutscene"
private const val WALKER_DEATH = "seq.abyssal_walker_death"
private const val PYRAMID_DEATH = "seq.abyssal_pyramid_death"
private const val WALKER_DEATH_SOUND = "synth.abyssal_walker_death"
private const val PYRAMID_DEATH_SOUND = "synth.fourface_death"
