package org.rsmod.content.quest.area.alkharid.templeoftheeye

import dev.openrune.types.MesAnimType
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.output.ClientScripts
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.protect.forcedWalk
import org.rsmod.api.player.scene.SceneSession
import org.rsmod.api.player.ui.ifSetText
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.content.quest.area.misthalin.SceneCamera
import org.rsmod.content.quest.area.misthalin.beginScene
import org.rsmod.game.entity.Npc
import org.rsmod.game.map.Direction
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
private val TEMPLE_ARRIVAL_CORDELIA = CoordGrid(2400, 5630, 0)
private val TEMPLE_ARRIVAL_TAMARA = CoordGrid(2398, 5630, 0)
private val TEMPLE_TOWER_ARRIVAL = CoordGrid(2399, 5639, 0)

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

private class TempleParty {
    lateinit var persten: Npc
    var tamara: Npc? = null
    var felix: Npc? = null
    var cordelia: Npc? = null
}

private class RiftParty(
    val persten: Npc,
    val tamara: Npc,
    val felix: Npc,
    val cordelia: Npc,
)

internal suspend fun Dialogue.incantationCutscene(quest: TempleOfTheEye) {
    access.ifCloseChat()
    val session = quest.openScene(access)
    val scene = SceneMap(session)
    session?.useWindow(TempleOfTheEyeScene.TOWER, reload = true)
    lateinit var actors: TowerSceneActors
    access.beginScene(
        vantage = scene[TOWER_PLAYER],
        faceAt = scene[TOWER_PORTAL],
        camera = scene.camera(TOWER_CAMERA),
        underFade = { actors = quest.spawnTowerScene(scene) },
        setup = {
            midiSong("midi.vision")
            setMusicTrack("Vision")
            ClientScripts.highlightingOff(player)
        },
    )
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
    quest.openTowerPortal { scene[it] }
    access.soundSynth("synth.teleportblock_impact")
    access.screenFlash(25)
    sceneTamara(567, "It worked!")
    sceneCordelia(happy, "Well what are we waiting for? Let's go in!")
    sceneSedridor(
        576,
        "Go in? You three aren't going through that portal. We have no idea what's on the " +
            "other side!",
    )
    sceneSedridor(
        590,
        "I have given Persten and ${player.displayName} permission to go through. Until we know " +
            "it's safe, no one else may enter.",
    )
    sceneCordelia(614, "You can't be serious!")
    sceneTamara(
        611,
        "Please let us help! We've all worked so hard for an opportunity like this!",
    )
    sceneFelix(567, "And we have Persten to look after us!")
    sceneSedridor(
        590,
        "No. You are only apprentices. You were here to help with the incantation, and you've " +
            "done that now. You should go back to your studies.",
    )
    sceneTraiborn(
        happy,
        "Come now, Sedridor. The young thingummywuts have proven themselves to be more than " +
            "capable. Let them have their party!",
    )
    scenePersten(happy, "It's going to be quite something! You really should let them help!")
    sceneSedridor(614, "Quiet, Persten!")
    sceneSedridor(
        556,
        "Let it be known that I consider this a bad idea. That said, they are your apprentices, " +
            "Traiborn. If they have your permission, I won't stop them.",
    )
    scenePersten(happy, "Alright! Ready to make history?")
    sceneTamara(happy, "Let's go!")
    quest.setStage(access, TempleOfTheEye.Stage.TempleCutscene)
    templeArrival(quest, actors, scene, session)
}

private suspend fun Dialogue.templeArrival(
    quest: TempleOfTheEye,
    actors: TowerSceneActors,
    scene: SceneMap,
    session: SceneSession?,
) {
    access.ifCloseChat()
    session?.useWindow(TempleOfTheEyeScene.ARRIVAL, reload = true)
    access.fadeToBlack()
    quest.restoreTowerScene(actors)
    access.midiSong("midi.temple_of_the_eye")
    access.setMusicTrack("Temple of the Eye")
    access.telejump(scene[TEMPLE_ARRIVAL])
    access.rebuildAppearance()
    access.resetAnim()
    access.faceSquare(scene[CoordGrid(2400, 5638, 0)])
    access.camMoveToV3(
        scene[CoordGrid(2399, 5636, 0)],
        height = 550,
        rate = 232,
        rate2 = 100,
    )
    access.camLookAtV3(
        scene[CoordGrid(2399, 5626, 0)],
        height = 300,
        rate = 232,
        rate2 = 100,
    )
    access.camMoveToV3(
        scene[CoordGrid(2399, 5645, 0)],
        height = 550,
        rate = 1,
        rate2 = 0,
    )
    access.camLookAtV3(
        scene[CoordGrid(2399, 5626, 0)],
        height = 300,
        rate = 1,
        rate2 = 0,
    )
    quest.clearTempleActors()
    access.fadeFromBlack(duration = 80)
    access.screenFlash(100)
    access.delay(10)
    val party = TempleParty()
    party.persten =
        quest.spawnArrivalNpc("npc.tote_persten_cutscene", scene[TEMPLE_ARRIVAL_PERSTEN])
    access.delay(4)
    party.persten.walkScene(scene[CoordGrid(2398, 5637, 0)])
    access.delay(2)
    access.forcedWalk(scene[TEMPLE_ARRIVAL_END], crossTiles = 8)
    access.delay(2)
    val felix =
        quest.spawnArrivalNpc("npc.tote_felix_cutscene", scene[TEMPLE_ARRIVAL_FELIX])
    party.felix = felix
    felix.walkScene(scene[CoordGrid(2399, 5637, 0)])
    val cordelia =
        quest.spawnArrivalNpc("npc.tote_cordelia_cutscene", scene[TEMPLE_ARRIVAL_CORDELIA])
    party.cordelia = cordelia
    cordelia.walkScene(scene[CoordGrid(2400, 5637, 0)])
    access.delay(2)
    val tamara =
        quest.spawnArrivalNpc("npc.tote_tamara_cutscene", scene[TEMPLE_ARRIVAL_TAMARA])
    party.tamara = tamara
    tamara.walkScene(scene[CoordGrid(2398, 5637, 0)])
    access.delay(7)
    access.screenFlash(75)
    access.delay(1)
    scenePersten(575, "Well this is... unexpected.")
    sceneCordelia(575, "Where are we?")
    sceneFelix(575, "Are we... underwater?")
    sceneTamara(567, "Let me cast a locator spell!")
    access.camMoveToV3(
        scene[CoordGrid(2391, 5641, 0)],
        height = 720,
        rate = 232,
        rate2 = 100,
    )
    access.camLookAtV3(
        scene[CoordGrid(2403, 5634, 0)],
        height = 480,
        rate = 232,
        rate2 = 100,
    )
    tamara.anim("seq.human_castsuperheatitem")
    tamara.spotanim("spotanim.tote_locate_cast", height = 92)
    access.soundSynth("synth.teleportblock_cast", delay = 25)
    access.delay(4)
    access.camMoveToV3(
        scene[CoordGrid(2399, 5645, 0)],
        height = 1100,
        rate = 2,
        rate2 = 0,
    )
    access.camLookAtV3(
        scene[CoordGrid(2399, 5668, 0)],
        height = 100,
        rate = 2,
        rate2 = 0,
    )
    sceneTamara(568, "It seems we're deep below the sea, just south of Morytania!")
    scenePersten(567, "Fascinating...")
    scenePersten(567, "Come, let's look around.")
    quest.setStage(access, TempleOfTheEye.Stage.Temple)
    for (npc in listOfNotNull(party.persten, party.felix, party.cordelia, party.tamara)) {
        quest.removeSceneNpc(npc)
    }
    quest.closeScene(access, session)
    access.fadeToBlack()
    access.telejump(TEMPLE_TOWER_ARRIVAL)
    access.rebuildAppearance()
    access.resetAnim()
    quest.clearTempleActors()
    quest.openTempleBounds()
    quest.refreshTempleActors(player)
    access.restoreCutsceneView(fadeOut = false)
}

internal suspend fun Dialogue.templeVision(quest: TempleOfTheEye) {
    scenePlayer(happy, "Hey!")
    scenePerstenTemple(579, "...")
    scenePlayer(quiz, "Hello?")
    scenePerstenTemple(567, "Oh, sorry, I didn't see you there. I was lost in thought!")
    scenePlayer(quiz, "What were you thinking about?")
    scenePerstenTemple(
        569,
        "Hmm? Oh, I was looking at these markings here. They're very interesting! They seem to " +
            "be radiating a magical energy I've never encountered before!",
    )
    scenePerstenTemple(568, "Take a closer look! Maybe you'll feel the energy as well!")
    mesbox("You look at the markings...")
    access.ifCloseChat()
    val session = quest.openScene(access)
    val scene = SceneMap(session)
    session?.useWindow(TempleOfTheEyeScene.VISION, reload = true)
    access.beginScene(
        vantage = scene[TEMPLE_VISION],
        faceAt = scene[TEMPLE_STONE],
        camera = scene.camera(VISION_CAMERA),
        fadeInDuration = 80,
        fadeInColour = 5461,
        fadeInTransparency = 170,
        setup = {
            midiSong("midi.vision")
            setMusicTrack("Vision")
            ClientScripts.highlightingOff(player)
        },
    )
    access.delay(2)
    access.camLookAtV3(
        scene[VISION_TRACK_CAMERA.lookAt],
        height = VISION_TRACK_CAMERA.lookAtHeight,
        rate = VISION_TRACK_CAMERA.rate,
        rate2 = VISION_TRACK_CAMERA.rate2,
    )
    access.forcedWalk(scene[TEMPLE_VISION_END], crossTiles = 8)
    access.screenFlash(50)
    access.delay(1)
    visionVoice1(588, "Saradomin be with you.")
    visionVoice2(588, "And with you, Zachariah. So, it's really true?")
    zachariah(589, "Indeed it is, Aliya, and he has given us the task of protecting it.")
    aliya(554, "What would he have me do?")
    zachariah(
        589,
        "You must build a sanctuary for the Eye. The forces of chaos already seek to reobtain it, " +
            "as do countless others.",
    )
    aliya(554, "I will keep it safe, no matter the cost. And you?")
    zachariah(
        590,
        "Zamorak has tasked his collector with finding the Eye. I will hunt him down before he " +
            "does, along with any others who would try to claim it.",
    )
    aliya(554, "Then I wish you luck, brother.")
    zachariah(
        590,
        "There is one last thing, Aliya. You must keep the Eye secret from all others, even our " +
            "own. The fewer people that know the truth, the better.",
    )
    aliya(554, "On my honour as a justiciar, it will be done.")
    zachariah(588, "Good. Saradomin be with you, sister.")
    scenePlayer(shocked, "What the...")
    access.fadeToBlack()
    quest.closeScene(access, session)
    access.telejump(TEMPLE_PERSTEN.translateX(-1))
    access.rebuildAppearance()
    access.resetAnim()
    quest.clearTempleActors()
    quest.openRiftEntry()
    val persten = quest.spawnSceneNpc(
        "npc.tote_persten_cutscene",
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
    access.midiSong("midi.temple_of_the_eye")
    access.setMusicTrack("Temple of the Eye")
    access.fadeFromBlack()
    scenePersten(575, "${player.displayName}?")
    scenePlayer(shocked, "Jas!")
    scenePersten(575, "What did you say?")
    scenePlayer(confused, "I... I don't know.")
    access.screenFlash(75)
    scenePersten(575, "Did you just say... 'Jas'?")
    scenePlayer(
        worried,
        "I can't remember. When I looked at the marks on the floor I had this... vision, but it's " +
            "all unclear.",
    )
    scenePersten(575, "Curious...")
    scenePersten(567, "Well, time to see what the others have found!")
    quest.removeSceneNpc(persten)
    quest.setStage(access, TempleOfTheEye.Stage.RiftCutscene)
    riftCutscene(quest)
}

internal suspend fun Dialogue.riftCutscene(quest: TempleOfTheEye) {
    access.ifCloseChat()
    ClientScripts.highlightingOff(player)
    access.fadeToBlack()
    val session = quest.openScene(access)
    val scene = SceneMap(session)
    session?.useWindow(TempleOfTheEyeScene.RIFT, reload = true)
    access.telejump(scene[RIFT_PLAYER])
    access.rebuildAppearance()
    access.resetAnim()
    access.faceSquare(scene[CoordGrid(2398, 5670, 0)])
    quest.clearTempleActors()
    quest.openRiftEntry { scene[it] }
    val party = quest.spawnRiftParty(scene)
    val camera = scene.camera(RIFT_CAMERA)
    access.camMoveToV3(
        camera.eye,
        height = camera.eyeHeight,
        rate = camera.rate,
        rate2 = camera.rate2,
    )
    access.camLookAtV3(
        camera.lookAt,
        height = camera.lookAtHeight,
        rate = camera.rate,
        rate2 = camera.rate2,
    )
    access.runClientScript(5224, player.combatLevel)
    access.midiSong("midi.temple_of_the_eye")
    access.setMusicTrack("Temple of the Eye")
    access.fadeFromBlack()
    access.faceSquare(scene[CoordGrid(2399, 5675, 0)])
    scenePersten(567, "Right, what have we discovered?")
    sceneCordelia(
        589,
        "That large hole behind you is radiating a strange energy. I'm still trying to work out " +
            "what it is.",
    )
    scenePersten(567, "Need a hand with that?")
    sceneCordelia(614, "No, I can work it out.")
    scenePersten(567, "You sure can! What else do we have?")
    sceneTamara(568, "There's some old rune guardians here with eye symbols on them.")
    scenePersten(568, "So this place was definitely used by wizards at one point. Amazing!")
    sceneFelix(
        569,
        "Not just any wizards, Saradominist wizards! There's some statues of an old Saradominist " +
            "Justiciar called Aliya!",
    )
    scenePersten(
        569,
        "Remarkable! The justiciars haven't been around for thousands of years. That confirms " +
            "my suspicions about the age of this place.",
    )
    sceneFelix(
        568,
        "That's not all I found. Apparently, this place was once called the Temple of the Eye!",
    )
    sceneCordelia(575, "The Eye? What's the Eye?")
    sceneTamara(
        570,
        "I remember reading about something called the Eye back at the Wizards' Tower! I only " +
            "came across mention of it once, but apparently it was a powerful artefact made by " +
            "Saradomin himself!",
    )
    scenePersten(575, "Sorry... made by Saradomin, you say?")
    sceneTamara(575, "That's what the book said. Why?")
    scenePersten(
        568,
        "Oh, just checking! I get all caught up in the moment and mishear things sometimes.",
    )
    access.screenFlash(100)
    scenePlayer(quiz, "This 'Eye'... did the book say what it looked like?")
    sceneTamara(
        612,
        "It didn't. It didn't actually have any other information on it. I tried to learn more " +
            "from other books, but found nothing.",
    )
    sceneFelix(611, "Anything else was probably lost when the first Wizards' Tower burnt down.")
    sceneCordelia(
        568,
        "Of course! I've worked out what the energy from that hole is. It's abyssal energy!",
    )
    scenePersten(567, "Hmm... Yes... Brilliant!")
    scenePlayer(quiz, "Persten?")
    scenePersten(
        568,
        "Ah, sorry! Lost in thought again! It was for a good reason though. I think I've just " +
            "about worked it all out!",
    )
    sceneFelix(568, "Amazing as always, Persten! We're so lucky to be able to work with you.")
    scenePersten(
        570,
        "Thank you! So, I reckon my theory that this is an old teleportation matrix was spot on! " +
            "The wizards here must have used power from the Abyss to create portals to the runic " +
            "altars.",
    )
    scenePersten(
        569,
        "Then, with the power from this 'Eye' and support from their rune guardians, they'd have " +
            "been able to create runes at lightning speed!",
    )
    scenePersten(
        569,
        "The Eye must have had a huge impact on their work. They named the temple after it and " +
            "fashioned a symbol based on it.",
    )
    sceneTamara(568, "And we're still using that symbol today! We just never knew why until now!")
    sceneFelix(567, "Should we report back to Sedridor?")
    scenePersten(
        568,
        "In a moment. I'm just going to cast a simple revealing spell first, just in case there's " +
            "anything else hidden here.",
    )
    party.persten.anim("seq.human_castsuperheatitem")
    party.persten.spotanim("spotanim.tote_reveal_cast", height = 92)
    access.soundSynth("synth.teleportblock_cast", delay = 25)
    access.delay(4)
    access.soundSynth("synth.contact_rumble_long")
    for (coords in RIFT_RUMBLE_TILES) {
        quest.spotanimAt("spotanim.castlewars_catapult_splash", scene[coords], delay = 20)
    }
    sceneTamara(596, "What's happening?")
    access.screenFlash(100)
    access.delay(1)
    scenePersten(568, "Don't worry! I'm sure everything is fine. Let me handle this.")
    access.camMoveToV3(
        scene[CoordGrid(2399, 5667, 0)],
        height = 470,
        rate = 3,
        rate2 = 0,
    )
    access.camLookAtV3(
        scene[CoordGrid(2399, 5684, 0)],
        height = 270,
        rate = 1,
        rate2 = 0,
    )
    access.screenFlash(75)
    access.camMoveToV3(
        scene[CoordGrid(2399, 5667, 0)],
        height = 710,
        rate = 3,
        rate2 = 0,
    )
    quest.openTempleRift { scene[it] }
    access.soundSynth("synth.portal_create")
    access.midiSong("midi.guardian_preparation")
    access.setMusicTrack("The Guardians Prepare")
    access.screenFlash(75)
    scenePersten(567, "Huh... now that is a problem.")
    access.screenFlash(75)
    quest.moveSceneNpc(party.persten, scene[RIFT_PULLED])
    party.persten.anim("seq.tote_flyback")
    access.soundSynth("synth.fire_teleport")
    access.delay(2)
    sceneFelix(571, "Persten!")
    quest.removeSceneNpc(party.persten)
    access.screenFlash(50)
    val monsters = quest.spawnRiftMonsters(access, scene)
    access.delay(5)
    access.camMoveToV3(
        scene[CoordGrid(2399, 5667, 0)],
        height = 400,
        rate = 3,
        rate2 = 0,
    )
    sceneCordelia(614, "You don't belong in this temple, accursed filth!")
    party.cordelia.anim("seq.human_casting")
    access.soundSynth("synth.saradomin_strike", delay = 2)
    for (npc in monsters) {
        npc.spotanim("spotanim.saradomin_lightning", height = 128, delay = 22)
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
        scene[CoordGrid(2386, 5663, 0)],
        height = 970,
        rate = 232,
        rate2 = 100,
    )
    access.camLookAtV3(
        scene[CoordGrid(2408, 5667, 0)],
        height = 170,
        rate = 232,
        rate2 = 100,
    )
    val guardian =
        quest.spawnSceneNpc(
            "npc.tote_great_guardian_noop",
            scene[RIFT_GUARDIAN],
            face = scene[CoordGrid(2399, 5680, 0)],
            spawnDirection = Direction.North,
        )
    guardian.anim("seq.portal_guardian_spawn")
    access.soundSynth("synth.lore_summon")
    access.screenFlash(25)
    access.delay(2)
    sceneGreatGuardian(
        neutral,
        "And so the rift to the Scar is open once more. Humans, fight with us. Let us hold back " +
            "the Abyss!",
    )
    quest.setStage(access, TempleOfTheEye.Stage.Tutorial)
    for (npc in listOfNotNull(party.tamara, party.felix, party.cordelia, guardian)) {
        quest.removeSceneNpc(npc)
    }
    quest.closeScene(access, session)
    access.fadeToBlack()
    access.telejump(TUTORIAL_ARRIVAL)
    access.rebuildAppearance()
    access.resetAnim()
    access.faceSquare(CoordGrid(2463, 5738, 0))
    quest.clearTempleActors()
    quest.refreshTempleActors(player)
    quest.openTutorialRift()
    access.midiSong("midi.guardians_of_the_rift")
    access.setMusicTrack("Guardians of the Rift")
    access.restoreCutsceneView(fadeOut = false)
    quest.tutorialStep.set(player, 1)
    sceneTamara(
        572,
        "What do we do now? What if more of those creatures come through that rift?",
    )
    sceneCordelia(
        615,
        "Well don't think I'll be stopping them all again! I may be powerful, but that spell " +
            "still took a lot out of me.",
    )
    sceneGreatGuardianTemple(588, "Humans, use the cells. Protect me while I close the rift.")
    sceneTamara(575, "Cells?")
    sceneFelix(
        572,
        "Tamara! ${player.displayName}! I think I've found something over here!",
    )
    scenePlayer(neutral, "On my way!")
    VarPlayerIntMapSetter.set(player, "varbit.current_hint_arrow", 7)
}

private fun TempleOfTheEye.spawnTowerScene(scene: SceneMap = SceneMap(null)): TowerSceneActors {
    val baseNpcs = mutableListOf<Npc>()
    if (scene.session == null) {
        hideBaseNpc("npc.head_wizard", SEDRIDOR_SPAWN, HIDDEN_SEDRIDOR)?.let(baseNpcs::add)
        hideBaseNpc("npc.tote_persten_tower_parent", PERSTEN_SPAWN, HIDDEN_PERSTEN)
            ?.let(baseNpcs::add)
        hideBaseNpc("npc.chicken", TOWER_PLAYER, HIDDEN_CHICKEN)?.let(baseNpcs::add)
        hideBaseNpc("npc.wizard", TOWER_PLAYER, HIDDEN_WIZARD)?.let(baseNpcs::add)
    }
    val sceneNpcs =
        listOf(
            spawnSceneNpc(
                "npc.tote_sedridor_cutscene",
                scene[TOWER_SEDRIDOR],
                scene[TOWER_PORTAL],
            ),
            spawnSceneNpc(
                "npc.tote_persten_cutscene",
                scene[TOWER_PERSTEN],
                scene[TOWER_PORTAL],
            ),
            spawnSceneNpc(
                "npc.tote_traiborn_cutscene",
                scene[TOWER_TRAIBORN],
                scene[TOWER_PORTAL],
            ),
            spawnSceneNpc(
                "npc.tote_tamara_cutscene",
                scene[TOWER_TAMARA],
                scene[TOWER_PORTAL],
            ),
            spawnSceneNpc(
                "npc.tote_felix_cutscene",
                scene[TOWER_FELIX],
                scene[TOWER_PORTAL],
            ),
            spawnSceneNpc(
                "npc.tote_cordelia_cutscene",
                scene[TOWER_CORDELIA],
                scene[TOWER_PORTAL],
            ),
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

private fun TempleOfTheEye.spawnArrivalNpc(type: String, coords: CoordGrid): Npc =
    spawnSceneNpc(
        type,
        coords,
        face = CoordGrid(coords.x, coords.z + 1, coords.level),
        spawnDirection = Direction.North,
    )

private fun TempleOfTheEye.spawnRiftParty(scene: SceneMap = SceneMap(null)): RiftParty {
    val persten =
        spawnSceneNpc(
            "npc.tote_persten_cutscene",
            scene[RIFT_PERSTEN],
            face = scene[CoordGrid(2399, 5668, 0)],
            spawnDirection = Direction.South,
        )
    val tamara =
        spawnSceneNpc(
            "npc.tote_tamara_cutscene",
            scene[RIFT_TAMARA],
            face = scene[CoordGrid(2399, 5672, 0)],
            spawnDirection = Direction.NorthWest,
        )
    val felix =
        spawnSceneNpc(
            "npc.tote_felix_cutscene",
            scene[RIFT_FELIX],
            face = scene[CoordGrid(2399, 5672, 0)],
            spawnDirection = Direction.NorthWest,
        )
    val cordelia =
        spawnSceneNpc(
            "npc.tote_cordelia_cutscene",
            scene[RIFT_CORDELIA],
            face = scene[CoordGrid(2399, 5672, 0)],
            spawnDirection = Direction.NorthEast,
        )
    return RiftParty(persten, tamara, felix, cordelia)
}

private suspend fun TempleOfTheEye.spawnRiftMonsters(
    access: ProtectedAccess,
    scene: SceneMap = SceneMap(null),
): List<Npc> {
    val monsters = mutableListOf<Npc>()
    suspend fun wave(vararg spawns: Pair<String, Int>) {
        for ((type, x) in spawns) {
            val npc =
                spawnSceneNpc(
                    type,
                    scene[CoordGrid(x, 5685, 0)],
                    face = scene[CoordGrid(x, 5680, 0)],
                    spawnDirection = Direction.South,
                )
            npc.movementLocked = false
            npc.walk(scene[CoordGrid(x, 5677, 0)])
            npc.spotanim("spotanim.abyssal_demon_teleport")
            monsters += npc
        }
        access.soundSynth("synth.quick_teleport")
        access.delay(1)
    }
    wave(WALKER to 2398, PYRAMID to 2400)
    wave(PYRAMID to 2397)
    wave(WALKER to 2399)
    wave(PYRAMID to 2398, WALKER to 2401)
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

private suspend fun ProtectedAccess.restoreCutsceneView(fadeOut: Boolean = true) {
    if (fadeOut) {
        fadeToBlack()
    }
    ifCloseChat()
    ClientScripts.highlightingOn(player)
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
    player.ifSetText("component.music:now_playing_text", title)
}

private fun ProtectedAccess.screenFlash(intensity: Int) {
    runClientScript(4517, 0, 100, intensity)
    runClientScript(4518, 100, 100)
}

private class SceneMap(val session: SceneSession?) {
    operator fun get(coords: CoordGrid): CoordGrid = session?.get(coords) ?: coords

    fun camera(camera: SceneCamera): SceneCamera =
        if (session == null) {
            camera
        } else {
            SceneCamera(
                eye = session[camera.eye],
                eyeHeight = camera.eyeHeight,
                lookAt = session[camera.lookAt],
                lookAtHeight = camera.lookAtHeight,
                rate = camera.rate,
                rate2 = camera.rate2,
            )
        }
}

private fun Npc.walkScene(dest: CoordGrid) {
    movementLocked = false
    walk(dest)
}

private suspend fun Dialogue.sceneSedridor(anim: MesAnimType, text: String) =
    chatNpcSpecific("Archmage Sedridor", "npc.tote_sedridor_cutscene", anim, text)

private suspend fun Dialogue.sceneSedridor(anim: Int, text: String) =
    chatNpcSpecificAnim("Archmage Sedridor", "npc.tote_sedridor_cutscene", anim, text)

private suspend fun Dialogue.sceneTraiborn(anim: MesAnimType, text: String) =
    chatNpcSpecific("Wizard Traiborn", "npc.tote_traiborn_cutscene", anim, text)

private suspend fun Dialogue.scenePersten(anim: MesAnimType, text: String) =
    chatNpcSpecific("Wizard Persten", "npc.tote_persten_cutscene", anim, text)

private suspend fun Dialogue.scenePersten(anim: Int, text: String) =
    chatNpcSpecificAnim("Wizard Persten", "npc.tote_persten_cutscene", anim, text)

private suspend fun Dialogue.scenePerstenTemple(anim: Int, text: String) =
    chatNpcSpecificAnim("Wizard Persten", "npc.tote_persten_temple", anim, text)

private suspend fun Dialogue.sceneTamara(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Tamara", "npc.tote_tamara_cutscene", anim, text)

private suspend fun Dialogue.sceneTamara(anim: Int, text: String) =
    chatNpcSpecificAnim("Apprentice Tamara", "npc.tote_tamara_cutscene", anim, text)

private suspend fun Dialogue.sceneFelix(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Felix", "npc.tote_felix_cutscene", anim, text)

private suspend fun Dialogue.sceneFelix(anim: Int, text: String) =
    chatNpcSpecificAnim("Apprentice Felix", "npc.tote_felix_cutscene", anim, text)

private suspend fun Dialogue.sceneCordelia(anim: MesAnimType, text: String) =
    chatNpcSpecific("Apprentice Cordelia", "npc.tote_cordelia_cutscene", anim, text)

private suspend fun Dialogue.sceneCordelia(anim: Int, text: String) =
    chatNpcSpecificAnim("Apprentice Cordelia", "npc.tote_cordelia_cutscene", anim, text)

private suspend fun Dialogue.sceneGreatGuardian(anim: MesAnimType, text: String) =
    chatNpcSpecific("The Great Guardian", "npc.tote_great_guardian_noop", anim, text)

private suspend fun Dialogue.sceneGreatGuardianTemple(anim: Int, text: String) =
    chatNpcSpecificAnim("The Great Guardian", "npc.tote_great_guardian", anim, text)

private suspend fun Dialogue.scenePlayer(anim: MesAnimType, text: String) = chatPlayer(anim, text)

private suspend fun Dialogue.visionVoice1(anim: MesAnimType, text: String) =
    chatNpcSpecific("First Mysterious Voice", "npc.tote_voice_1", anim, text)

private suspend fun Dialogue.visionVoice1(anim: Int, text: String) =
    chatNpcSpecificAnim("First Mysterious Voice", "npc.tote_voice_1", anim, text)

private suspend fun Dialogue.visionVoice2(anim: MesAnimType, text: String) =
    chatNpcSpecific("Second Mysterious Voice", "npc.tote_voice_2", anim, text)

private suspend fun Dialogue.visionVoice2(anim: Int, text: String) =
    chatNpcSpecificAnim("Second Mysterious Voice", "npc.tote_voice_2", anim, text)

private suspend fun Dialogue.zachariah(anim: MesAnimType, text: String) =
    chatNpcSpecific("Zachariah", "npc.tote_voice_1", anim, text)

private suspend fun Dialogue.zachariah(anim: Int, text: String) =
    chatNpcSpecificAnim("Zachariah", "npc.tote_voice_1", anim, text)

private suspend fun Dialogue.aliya(anim: MesAnimType, text: String) =
    chatNpcSpecific("Aliya", "npc.tote_voice_2", anim, text)

private suspend fun Dialogue.aliya(anim: Int, text: String) =
    chatNpcSpecificAnim("Aliya", "npc.tote_voice_2", anim, text)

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

private const val CASTING_WORDS = "Saris! Val! Curak! Belito!"
private const val WALKER = "npc.tote_abyssal_walker_cutscene"
private const val PYRAMID = "npc.tote_abyssal_pyramid_cutscene"
private const val WALKER_DEATH = "seq.abyssal_walker_death"
private const val PYRAMID_DEATH = "seq.abyssal_pyramid_death"
private const val WALKER_DEATH_SOUND = "synth.abyssal_walker_death"
private const val PYRAMID_DEATH_SOUND = "synth.fourface_death"
