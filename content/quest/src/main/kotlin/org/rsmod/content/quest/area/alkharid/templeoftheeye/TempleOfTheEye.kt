package org.rsmod.content.quest.area.alkharid.templeoftheeye

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.NpcMode
import dev.openrune.types.aconverted.SpotanimType
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.attr.AttributeKey
import org.rsmod.api.player.interact.NpcInteractions
import org.rsmod.api.player.music.MusicPlayer
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.scene.SceneSession
import org.rsmod.api.player.stat.statBase
import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.table.MusicRow
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.repo.region.RegionRepository
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.script.onOpHeld1
import org.rsmod.api.script.onOpHeld5
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpcU
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.api.script.onPlayerLogout
import org.rsmod.content.quest.area.wilderness.entertheabyss.EnterTheAbyss
import org.rsmod.content.quest.manager.ItemRewardDisplay
import org.rsmod.content.quest.manager.QuestRequirementResolver
import org.rsmod.content.quest.manager.QuestScript
import org.rsmod.content.quest.manager.rewards
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.npc.NpcUid
import org.rsmod.game.entity.util.PathingEntityCommon
import org.rsmod.game.interact.InteractionOp
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.loc.LocShape
import org.rsmod.game.map.Direction
import org.rsmod.game.proj.ProjAnim
import org.rsmod.game.region.Region
import org.rsmod.map.CoordGrid
import org.rsmod.map.zone.ZoneKey
import org.rsmod.plugin.scripts.ScriptContext
import org.rsmod.routefinder.collision.CollisionFlagMap

@Singleton
class TempleOfTheEye
@Inject
constructor(
    private val requirements: QuestRequirementResolver,
    private val npcRepo: NpcRepository,
    private val locRepo: LocRepository,
    private val objRepo: ObjRepository,
    private val regionRepo: RegionRepository,
    private val worldRepo: WorldRepository,
    private val collision: CollisionFlagMap,
    private val interactions: NpcInteractions,
    private val enterTheAbyss: EnterTheAbyss,
    private val musicPlayer: MusicPlayer,
) :
    QuestScript(
        "quest_templeoftheeye",
        "varp.tote_primary",
        rewards {
            xp("stat.runecrafting", 5_000.0)
            extra("Access to the Guardians of the Rift minigame")
            extra("A medium pouch (if you don't already have one)")
        },
        ItemRewardDisplay("obj.rcu_pouch_medium", zoom = 500),
        questVarbit = "varbit.tote",
    ) {

    private var Player.owedPouch by boolVarBit("varbit.tote_owed_pouch")

    private val sceneRegions = HashMap<Long, Region>()
    private val sceneActors = HashMap<Long, MutableList<Npc>>()

    internal val puzzleOrder = quest.attribute("ABYSS_ENERGY_ORDER", 0)
    internal val tutorialStep = quest.attribute("RIFT_TUTORIAL_STEP", 0)

    override fun ScriptContext.init() {
        check(quest.maxSteps == Stage.Complete) {
            "Temple of the Eye end state is ${quest.maxSteps} in the cache dbrow, " +
                "but the script completes at ${Stage.Complete}."
        }

        onOpNpc1(PerstenAlKharid) { talkToPersten(it.npc) }
        onOpNpc1(MageOfZamorak) { talkToMageOfZamorak(it.npc) }
        onOpNpc1(MageOfZamorakChild) { talkToMageOfZamorak(it.npc) }
        onOpNpcU(MageOfZamorak) { useItemOnMageOfZamorak(it.npc, it.objType.internalName) }
        onOpNpcU(MageOfZamorakChild) { useItemOnMageOfZamorak(it.npc, it.objType.internalName) }
        onOpNpc1(TeaSeller) { talkToTeaSeller(it.npc) }
        onOpNpcU(DarkMage) { useItemOnDarkMage(it.npc, it.objType.internalName) }

        onOpNpc1("npc.tote_persten_temple") {
            startDialogue(it.npc) { templePerstenDialogue(this@TempleOfTheEye) }
        }
        onOpNpc1("npc.tote_cordelia_wizard_tower_child") {
            startDialogue(it.npc) { towerApprenticeDialogue(this@TempleOfTheEye, "cordelia") }
        }
        onOpNpc1("npc.tote_felix_wizard_tower_child") {
            startDialogue(it.npc) { towerApprenticeDialogue(this@TempleOfTheEye, "felix") }
        }
        onOpNpc1("npc.tote_tamara_wizard_tower_child") {
            startDialogue(it.npc) { towerApprenticeDialogue(this@TempleOfTheEye, "tamara") }
        }
        onOpNpc1("npc.tote_cordelia_temple") { startTempleApprenticeDialogue(it.npc, "cordelia") }
        onOpNpc1("npc.tote_felix_temple") { startTempleApprenticeDialogue(it.npc, "felix") }
        onOpNpc1("npc.tote_tamara_temple") { startTempleApprenticeDialogue(it.npc, "tamara") }
        onOpNpc1("npc.tote_great_guardian") { startGreatGuardianDialogue(it.npc) }
        onOpNpc1("npc.tote_great_guardian_noop") { startGreatGuardianDialogue(it.npc) }

        for ((energy, loc) in AbyssalEnergies) {
            onOpLoc1(loc) { this@TempleOfTheEye.touchAbyssalEnergy(this, energy) }
        }

        onOpHeld1(EyeAmulet) { startDialogue { inspectEyeAmulet() } }
        onOpHeld5(EyeAmulet) { startDialogue { destroyEyeAmulet() } }
        onOpHeld1(AbyssalIncantation) { startDialogue { readAbyssalIncantation() } }
        onOpHeld5(AbyssalIncantation) { startDialogue { destroyAbyssalIncantation() } }
        onOpHeld1(StrongCupOfTea) { startDialogue { drinkStrongCupOfTea() } }
        onOpHeld5(StrongCupOfTea) { startDialogue { destroyStrongCupOfTea() } }

        onPlayerLogin {
            val exit = player.sceneExit()
            if (exit != null) {
                clearSceneExit(player)
                player.coords = exit
            }
            player.sceneBuildArea = null
            player.regionRebuildPending = true
            player.npcViewDistance = DEFAULT_NPC_VIEW_DISTANCE
            player.uuid?.let(sceneRegions::remove)?.let(regionRepo::unprotect)
            clearTrackedSceneActors(player)
            if (stage(player) >= Stage.TempleCutscene) {
                openTowerPortal()
            }
            if (stage(player) >= Stage.Temple) {
                openTempleBounds()
            }
            if (stage(player) >= Stage.RiftCutscene) {
                openTempleRift()
            }
            if (stage(player) in Stage.TempleCutscene until Stage.TutorialComplete) {
                openRiftEntry()
            } else {
                restoreRiftEntry()
            }
            if (stage(player) >= Stage.Tutorial) {
                openTutorialRift()
            }
            refreshTempleActors(player)
        }
        onPlayerLogout {
            val exit = player.sceneExit()
            if (exit != null) {
                player.coords = exit
            }
            clearSceneExit(player)
            clearTrackedSceneActors(player)
            player.npcViewDistance = DEFAULT_NPC_VIEW_DISTANCE
            player.uuid?.let(sceneRegions::remove)?.let(regionRepo::unprotect)
            player.sceneBuildArea = null
        }
    }

    internal fun refreshTempleActors(
        player: Player,
        map: (CoordGrid) -> CoordGrid = { it },
        track: Boolean = false,
    ) {
        if (!track && (player.coords.x !in 2380..2500 || player.coords.z !in 5620..5760)) {
            return
        }
        if (!track) {
            clearTempleActors()
        }
        spawnTempleActors(player, map, track)
    }

    internal fun openScene(access: ProtectedAccess): SceneSession? {
        val uuid = access.player.uuid ?: return null
        val region =
            sceneRegions[uuid]
                ?: regionRepo.add(TempleOfTheEyeScene.Montage.template)?.also {
                    regionRepo.protect(it)
                    sceneRegions[uuid] = it
                }
                ?: return null
        access.player.npcViewDistance = SCENE_NPC_VIEW_DISTANCE
        return SceneSession(access, region, TempleOfTheEyeScene.Montage)
    }

    internal fun closeActiveScene(player: Player) {
        player.sceneBuildArea = null
        player.npcViewDistance = DEFAULT_NPC_VIEW_DISTANCE
        player.uuid?.let(sceneRegions::remove)?.let(regionRepo::unprotect)
        clearTrackedSceneActors(player)
        clearSceneExit(player)
    }

    private fun spawnTempleActors(
        player: Player,
        map: (CoordGrid) -> CoordGrid,
        track: Boolean,
    ) {
        val stage = stage(player)
        if (stage in Stage.Temple until Stage.Tutorial) {
            spawnTempleNpc(
                player,
                "npc.tote_persten_temple",
                map(CoordGrid(2400, 5667, 0)),
                track,
                face = map(CoordGrid(2400, 5662, 0)),
            )
            spawnTempleNpc(player, "npc.tote_tamara_temple", map(CoordGrid(2384, 5657, 0)), track)
            spawnTempleNpc(player, "npc.tote_felix_temple", map(CoordGrid(2401, 5644, 0)), track)
            spawnTempleNpc(player, "npc.tote_cordelia_temple", map(CoordGrid(2398, 5676, 0)), track)
        }
        if (stage >= Stage.Tutorial) {
            spawnTempleNpc(player, "npc.tote_tamara_temple", map(CoordGrid(2462, 5734, 0)), track)
            spawnTempleNpc(player, "npc.tote_felix_temple", map(CoordGrid(2464, 5712, 0)), track)
            spawnTempleNpc(player, "npc.tote_cordelia_temple", map(CoordGrid(2466, 5733, 0)), track)
            spawnTempleNpc(
                player,
                "npc.tote_great_guardian_noop",
                map(CoordGrid(2461, 5725, 0)),
                track,
                face = map(CoordGrid(2463, 5744, 0)),
                spawnDirection = Direction.North,
            )
        }
    }

    override fun subTitle(): String =
        "talking to <col=800000>Wizard Persten</col> north of <col=800000>Al Kharid</col>."

    override fun questLog(player: ProtectedAccess) =
        questJournal(player) {
            description(
                "<red>Wizard Persten</red> has asked for my help tracing the origin of an " +
                    "ancient <red>eye amulet</red>."
            )
            for (step in JournalSteps) {
                objective(step.text) {
                    visibleWhen { stage(access.player) in step.from until step.until }
                }
            }
        }

    override fun completedLog(player: ProtectedAccess): String =
        completionJournal(player) {
            line(
                "Wizard Persten asked me to trace the origin of an ancient eye amulet. With " +
                    "help from the Mage of Zamorak and his initiate in the Abyss, we discovered " +
                    "it came from the Temple of the Eye."
            )
            line(
                "Traiborn's apprentices and I opened a portal to the temple. There we found an " +
                    "abyssal rift, and Persten was pulled into the Scar."
            )
            line(
                "The Great Guardian and the apprentices stayed to hold the rift closed. I " +
                    "returned to Archmage Sedridor, who promised to send them aid and gave me " +
                    "Persten's old pouch."
            )
        }

    public fun stage(player: Player): Int = quest.getQuestStage(player)

    internal fun setStage(access: ProtectedAccess, stage: Int) {
        quest.setQuestStage(access, stage)
    }

    internal fun energyOrder(player: Player): MutableList<Int> {
        var encoded = puzzleOrder.get(player)
        val order = mutableListOf<Int>()
        for (place in 5 downTo 0) {
            val divisor = POWERS_OF_SIX[place]
            order += (encoded / divisor) % 6
            encoded %= divisor
        }
        return order
    }

    internal fun storeEnergyOrder(player: Player, order: List<Int>) {
        var encoded = 0
        for (value in order) {
            encoded = encoded * 6 + value
        }
        puzzleOrder.set(player, encoded)
    }

    internal fun canStart(player: Player): Boolean {
        if (player.statBase("stat.runecrafting") < 10) {
            return false
        }
        return requirements.hasCompleted(player, "miniquest_entertheabyss")
    }

    internal suspend fun ProtectedAccess.startPerstenDialogue(npc: Npc) {
        startDialogue(npc) { perstenDialogue(this@TempleOfTheEye) }
    }

    internal suspend fun ProtectedAccess.startMageDialogue(npc: Npc) {
        startDialogue(npc) { mageOfZamorakDialogue(this@TempleOfTheEye) }
    }

    internal suspend fun ProtectedAccess.startTeaSellerDialogue(npc: Npc) {
        startDialogue(npc) { teaSellerDialogue(this@TempleOfTheEye) }
    }

    internal suspend fun ProtectedAccess.startDarkMageDialogue(npc: Npc) {
        startDialogue(npc) { darkMageDialogue(this@TempleOfTheEye) }
    }

    public suspend fun ProtectedAccess.startSedridorQuestDialogue(npc: Npc) {
        startDialogue(npc) { sedridorQuestDialogue(this@TempleOfTheEye) }
    }

    public suspend fun ProtectedAccess.startTraibornQuestDialogue(npc: Npc) {
        startDialogue(npc) { traibornQuestDialogue(this@TempleOfTheEye) }
    }

    public suspend fun ProtectedAccess.startTempleApprenticeDialogue(npc: Npc, who: String) {
        startDialogue(npc) { templeApprenticeDialogue(this@TempleOfTheEye, who) }
    }

    public suspend fun ProtectedAccess.startGreatGuardianDialogue(npc: Npc) {
        startDialogue(npc) { greatGuardianDialogue(this@TempleOfTheEye) }
    }

    public fun isInTempleQuest(player: Player): Boolean =
        stage(player) in TempleQuestStages

    public fun isInTowerQuest(player: Player): Boolean =
        stage(player) in TowerQuestStages

    public fun isTraibornQuest(player: Player): Boolean =
        stage(player) in Stage.Traiborn..Stage.RiddleSolved

    public fun isDarkMageQuest(player: Player): Boolean =
        stage(player) in Stage.WaterGiven..Stage.ReportToSedridor

    public suspend fun ProtectedAccess.startDarkMageQuestDialogue(npc: Npc) {
        startDarkMageDialogue(npc)
    }

    public fun spawnTempleNpc(
        player: Player,
        type: String,
        coords: CoordGrid,
        track: Boolean = false,
        face: CoordGrid? = null,
        spawnDirection: Direction? = null,
    ): Npc? {
        val existing =
            npcRepo.findAll(coords).firstOrNull { it.visType.internalName == type }
        if (existing != null) {
            existing.lockSceneActor()
            if (track) {
                trackSceneActor(player, existing)
            }
            return existing
        }
        val npc = Npc(type, coords)
        npc.lockSceneActor()
        if (face != null) {
            npc.faceSquare(face)
        }
        npc.respawnDir = spawnDirection ?: face?.let { directionTo(coords, it) } ?: npc.respawnDir
        npcRepo.add(npc, TempleNpcLifespan)
        if (track) {
            trackSceneActor(player, npc)
        }
        return npc
    }

    internal fun spawnSceneNpc(
        player: Player,
        type: String,
        coords: CoordGrid,
        face: CoordGrid? = null,
        spawnDirection: Direction? = null,
    ): Npc {
        val npc = Npc(type, coords)
        npc.lockSceneActor()
        if (face != null) {
            npc.faceSquare(face)
        }
        npc.respawnDir = spawnDirection ?: face?.let { directionTo(coords, it) } ?: npc.respawnDir
        npcRepo.add(npc, SCENE_NPC_LIFESPAN)
        trackSceneActor(player, npc)
        return npc
    }

    private fun Npc.lockSceneActor() {
        mode = NpcMode.None
        movementLocked = true
    }

    internal fun trackSceneActor(player: Player, npc: Npc) {
        val uuid = player.uuid ?: return
        sceneActors.getOrPut(uuid) { mutableListOf() }.add(npc)
    }

    internal fun clearTrackedSceneActors(player: Player) {
        val uuid = player.uuid ?: return
        val actors = sceneActors.remove(uuid) ?: return
        for (npc in actors) {
            if (npc.uid != NpcUid.NULL) {
                npcRepo.del(npc, Int.MAX_VALUE)
            }
        }
    }

    internal fun setSceneExit(player: Player, anchor: CoordGrid) {
        player.attr[SCENE_EXIT_COORD] = anchor.packed
    }

    internal fun clearSceneExit(player: Player) {
        player.attr.remove(SCENE_EXIT_COORD)
    }

    internal fun unlockMusicTrack(player: Player, row: String) {
        musicPlayer.unlock(player, MusicRow.getRow(row))
    }

    private fun Player.sceneExit(): CoordGrid? = attr[SCENE_EXIT_COORD]?.let(::CoordGrid)

    private fun directionTo(from: CoordGrid, to: CoordGrid): Direction {
        val dx = (to.x - from.x).coerceIn(-1, 1)
        val dz = (to.z - from.z).coerceIn(-1, 1)
        return Direction.entries.first { it.xOff == dx && it.zOff == dz }
    }

    internal fun findNpc(type: String, around: CoordGrid, radius: Int = 2): Npc? =
        npcRepo
            .findAll(ZoneKey.from(around), radius)
            .firstOrNull { it.visType.internalName == type && it.coords.level == around.level }

    internal fun interactWith(player: Player, npc: Npc) {
        interactions.interact(player, npc, InteractionOp.Op1)
    }

    internal fun moveSceneNpc(npc: Npc, dest: CoordGrid, face: CoordGrid? = null) {
        PathingEntityCommon.telejump(npc, collision, dest)
        if (face != null) {
            npc.faceSquare(face)
        }
    }

    internal fun removeSceneNpc(npc: Npc) {
        untrackSceneActor(npc)
        if (npc.uid != NpcUid.NULL) {
            npcRepo.del(npc, Int.MAX_VALUE)
        }
    }

    internal fun untrackSceneActor(npc: Npc) {
        for (actors in sceneActors.values) {
            actors.remove(npc)
        }
    }

    internal fun clearTempleActors() {
        val existing =
            npcRepo
                .findAll(ZoneKey.from(TEMPLE_CENTER), TEMPLE_ACTOR_RADIUS)
                .filter { it.visType.internalName in ACTOR_TYPES }
                .toList()
        for (npc in existing) {
            npcRepo.del(npc, Int.MAX_VALUE)
        }
    }

    internal fun openTowerPortal(map: (CoordGrid) -> CoordGrid = { it }) {
        val portal = map(TOWER_PORTAL)
        if (!locRepo.findLoc(portal, "loc.tote_portal_to_gotr_noop")) {
            locRepo.add(
                portal,
                "loc.tote_portal_to_gotr_noop",
                Int.MAX_VALUE,
                LocAngle.East,
                LocShape.CentrepieceStraight,
            )
        }
    }

    internal fun openTowerSceneLocs(map: (CoordGrid) -> CoordGrid = { it }) {
        replaceSceneLoc(
            map(CoordGrid(3103, 9576, 0)),
            "loc.wizards_tower_ladder_noop",
            LocAngle.South,
            LocShape.CentrepieceStraight,
            LocShape.CentrepieceStraight,
        )
        ensureSceneLoc(
            map(CoordGrid(3104, 9574, 0)),
            "loc.invisible_type8_nonblocking",
            LocAngle.West,
            LocShape.CentrepieceStraight,
        )
        replaceSceneLoc(
            map(CoordGrid(3108, 9570, 0)),
            "loc.poordoor_noop",
            LocAngle.West,
            LocShape.WallStraight,
            LocShape.WallStraight,
        )
    }

    private fun replaceSceneLoc(
        coords: CoordGrid,
        type: String,
        angle: LocAngle,
        shape: LocShape,
        replaceShape: LocShape,
    ) {
        locRepo.findAll(coords).firstOrNull { it.shape == replaceShape }?.let {
            locRepo.del(it, Int.MAX_VALUE)
        }
        ensureSceneLoc(coords, type, angle, shape)
    }

    private fun ensureSceneLoc(coords: CoordGrid, type: String, angle: LocAngle, shape: LocShape) {
        if (!locRepo.findLoc(coords, type)) {
            locRepo.add(coords, type, Int.MAX_VALUE, angle, shape)
        }
    }

    internal fun openTempleRift(map: (CoordGrid) -> CoordGrid = { it }) {
        for (coords in RIFT_TUBE_TILES) {
            val mapped = map(coords)
            if (!locRepo.findLoc(mapped, "loc.fx_warp01_tube01")) {
                locRepo.add(
                    mapped,
                    "loc.fx_warp01_tube01",
                    Int.MAX_VALUE,
                    LocAngle.East,
                    LocShape.CentrepieceStraight,
                )
            }
        }
        val core = map(RIFT_CORE)
        if (!locRepo.findLoc(core, "loc.gotr_abyssal_rift")) {
            locRepo.add(
                core,
                "loc.gotr_abyssal_rift",
                Int.MAX_VALUE,
                LocAngle.West,
                LocShape.CentrepieceStraight,
            )
        }
    }

    internal fun openRiftEntry(map: (CoordGrid) -> CoordGrid = { it }) {
        val entry = map(RIFT_ENTRY)
        locRepo.findAll(entry).firstOrNull {
            it.entity.id == "loc.gotr_entry".asRSCM(RSCMType.LOC)
        }?.let { locRepo.del(it, Int.MAX_VALUE) }
        ensureLoc(
            entry,
            "loc.gotr_entry_noop",
            LocAngle.East,
            LocShape.CentrepieceStraight,
        )
    }

    internal fun restoreRiftEntry(map: (CoordGrid) -> CoordGrid = { it }) {
        val entry = map(RIFT_ENTRY)
        locRepo.findAll(entry).firstOrNull {
            it.entity.id == "loc.gotr_entry_noop".asRSCM(RSCMType.LOC)
        }?.let { locRepo.del(it, Int.MAX_VALUE) }
        ensureLoc(
            entry,
            "loc.gotr_entry",
            LocAngle.East,
            LocShape.CentrepieceStraight,
        )
    }

    internal fun openTempleBounds(map: (CoordGrid) -> CoordGrid = { it }) {
        for (x in 2397..2401) {
            ensureLoc(
                map(CoordGrid(x, 5680, 0)),
                "loc.invisible_type8_blockrange",
                LocAngle.West,
                LocShape.CentrepieceStraight,
            )
        }
    }

    internal fun openTutorialRift(map: (CoordGrid) -> CoordGrid = { it }) {
        ensureLoc(
            map(TUTORIAL_RIFT),
            "loc.gotr_abyssal_rift",
            LocAngle.West,
            LocShape.CentrepieceStraight,
        )
        for (coords in TUTORIAL_RIFT_TUBES) {
            ensureLoc(
                map(coords),
                "loc.fx_warp01_tube01",
                LocAngle.East,
                LocShape.CentrepieceStraight,
            )
        }
        ensureObj("obj.bronze_pickaxe", map(CoordGrid(2461, 5708, 0)))
        ensureObj("obj.chisel", map(CoordGrid(2465, 5708, 0)))
    }

    private fun ensureLoc(coords: CoordGrid, type: String, angle: LocAngle, shape: LocShape) {
        if (!locRepo.findLoc(coords, type)) {
            locRepo.add(coords, type, Int.MAX_VALUE, angle, shape)
        }
    }

    private fun ensureObj(type: String, coords: CoordGrid) {
        if (objRepo.findAll(coords).any()) {
            return
        }
        objRepo.add(type, coords, Int.MAX_VALUE)
    }

    internal fun spotanimAt(spotanim: String, coords: CoordGrid, height: Int = 0, delay: Int = 0) {
        worldRepo.spotanimMap(
            SpotanimType(spotanim.asRSCM(RSCMType.SPOTANIM)),
            coords,
            height,
            delay,
        )
    }

    internal fun soundArea(
        coords: CoordGrid,
        synth: String,
        delay: Int = 0,
        loops: Int = 1,
        radius: Int = 10,
    ) {
        worldRepo.soundArea(coords, synth, delay, loops, radius)
    }

    internal fun mapProjAnim(
        spotanim: String,
        source: CoordGrid,
        target: CoordGrid,
        startTime: Int,
        endTime: Int,
        startHeight: Int,
        endHeight: Int,
    ) {
        worldRepo.projAnim(
            ProjAnim(
                spotanim = SpotanimType(spotanim.asRSCM(RSCMType.SPOTANIM)).id,
                startHeight = startHeight,
                endHeight = endHeight,
                startTime = startTime,
                endTime = endTime,
                angle = 0,
                progress = 0,
                sourceIndex = 0,
                targetIndex = 0,
                startCoord = source,
                endCoord = target,
            ),
        )
    }

    private suspend fun ProtectedAccess.talkToPersten(npc: Npc) {
        startPerstenDialogue(npc)
    }

    private suspend fun ProtectedAccess.talkToMageOfZamorak(npc: Npc) {
        if (usesTempleMageDialogue(player)) {
            startMageDialogue(npc)
        } else {
            enterTheAbyss.startVarrockMageDialogue(this, npc)
        }
    }

    private fun ProtectedAccess.usesTempleMageDialogue(player: Player): Boolean =
        stage(player) in Stage.Amulet until Stage.Complete

    private suspend fun ProtectedAccess.talkToTeaSeller(npc: Npc) {
        startTeaSellerDialogue(npc)
    }

    private suspend fun ProtectedAccess.talkToDarkMage(npc: Npc) {
        startDarkMageDialogue(npc)
    }

    private suspend fun ProtectedAccess.useItemOnMageOfZamorak(npc: Npc, item: String) {
        if (usesTempleMageDialogue(player)) {
            startDialogue(npc) { useItemOnMageOfZamorak(this@TempleOfTheEye, item) }
        } else {
            enterTheAbyss.useItemOnMage(this, npc, item)
        }
    }

    private suspend fun ProtectedAccess.useItemOnDarkMage(npc: Npc, item: String) {
        startDialogue(npc) { useItemOnDarkMage(this@TempleOfTheEye, item) }
    }

    internal class JournalStep(val from: Int, val until: Int, val text: String)

    internal object Stage {
        const val NotStarted = 0
        const val Started = 5
        const val Amulet = 10
        const val MageTask = 15
        const val TeaGiven = 20
        const val WaterGiven = 25
        const val Abyss = 30
        const val Puzzle = 35
        const val PuzzleSolved = 40
        const val Incantation = 45
        const val PerstenCopy = 50
        const val AmuletReturned = 55
        const val WizardTower = 60
        const val SedridorIncantation = 65
        const val Traiborn = 70
        const val Apprentices = 75
        const val RiddlesSeen = 80
        const val RiddleSolved = 85
        const val ReadyForIncantation = 90
        const val TempleCutscene = 95
        const val Temple = 100
        const val TempleApprentices = 105
        const val RiftCutscene = 110
        const val Tutorial = 115
        const val TutorialComplete = 120
        const val ReportToSedridor = 125
        const val Complete = 130
    }

    internal companion object {
        const val EyeAmulet = "obj.tote_amulet"
        const val StrongCupOfTea = "obj.tote_cup_of_tea_strong"
        const val AbyssalIncantation = "obj.tote_incantation"
        const val BucketOfWater = "obj.bucket_water"
        const val Chisel = "obj.chisel"
        const val Pickaxe = "obj.bronze_pickaxe"

        const val PerstenAlKharid = "npc.tote_persten_alkharid_child"
        const val MageOfZamorak = "npc.rcu_zammy_mage1_edge"
        const val MageOfZamorakChild = "npc.rcu_zammy_mage1_edgeb"
        const val TeaSeller = "npc.tea_seller"
        const val DarkMage = "npc.rcu_zammy_mage2"

        val AbyssEntry = CoordGrid(3039, 4836, 0)
        val WizardTowerEntrance = CoordGrid(3112, 3168, 0)
        val TempleArrival = CoordGrid(2400, 5637, 0)

        val SCENE_EXIT_COORD: AttributeKey<Int> = AttributeKey(persistenceKey = "tote_scene_exit")

        const val TempleNpcLifespan = 10_000
        const val TEMPLE_ACTOR_RADIUS = 10
        const val SCENE_NPC_LIFESPAN = 1_000
        const val SCENE_NPC_VIEW_DISTANCE = 48
        const val DEFAULT_NPC_VIEW_DISTANCE = 32
        val TOWER_PORTAL = CoordGrid(3104, 9574, 0)
        val TEMPLE_CENTER = CoordGrid(2440, 5690, 0)
        val RIFT_ENTRY = CoordGrid(2397, 5628, 0)
        val RIFT_TUBE_TILES =
            listOf(CoordGrid(2397, 5684, 0), CoordGrid(2398, 5684, 0), CoordGrid(2399, 5684, 0))
        val RIFT_CORE = CoordGrid(2396, 5686, 0)
        val TUTORIAL_RIFT = CoordGrid(2460, 5750, 0)
        val TUTORIAL_RIFT_TUBES =
            listOf(CoordGrid(2461, 5748, 0), CoordGrid(2462, 5748, 0), CoordGrid(2463, 5748, 0))
        val ACTOR_TYPES =
            setOf(
                "npc.tote_persten_temple",
                "npc.tote_tamara_temple",
                "npc.tote_felix_temple",
                "npc.tote_cordelia_temple",
                "npc.tote_persten_cutscene",
                "npc.tote_tamara_cutscene",
                "npc.tote_felix_cutscene",
                "npc.tote_cordelia_cutscene",
                "npc.tote_great_guardian",
                "npc.tote_great_guardian_noop",
            )
        val TowerQuestStages = Stage.WizardTower..Stage.Complete
        val TempleQuestStages = Stage.TempleCutscene..Stage.Complete

        val POWERS_OF_SIX = intArrayOf(1, 6, 36, 216, 1296, 7776)

        val AbyssalEnergies =
            linkedMapOf(
                "earth" to "loc.tote_abyssal_energy_earth",
                "cosmic" to "loc.tote_abyssal_energy_cosmic",
                "death" to "loc.tote_abyssal_energy_death",
                "nature" to "loc.tote_abyssal_energy_nature",
                "law" to "loc.tote_abyssal_energy_law",
                "fire" to "loc.tote_abyssal_energy_fire",
            )

        val JournalSteps =
            listOf(
                JournalStep(
                    Stage.Started,
                    Stage.Amulet,
                    "I agreed to help <red>Wizard Persten</red>. She is explaining what she " +
                        "found on the <red>eye amulet</red>.",
                ),
                JournalStep(
                    Stage.Amulet,
                    Stage.MageTask,
                    "I should take the <red>eye amulet</red> to the <red>Mage of Zamorak</red> " +
                        "in south-east <red>Varrock</red>.",
                ),
                JournalStep(
                    Stage.MageTask,
                    Stage.TeaGiven,
                    "The <red>Mage of Zamorak</red> wants a <red>bucket of water</red> and a " +
                        "<red>strong cup of tea</red> before he will help.",
                ),
                JournalStep(
                    Stage.TeaGiven,
                    Stage.WaterGiven,
                    "I gave the <red>Mage of Zamorak</red> his tea. He still wants the " +
                        "<red>bucket of water</red>.",
                ),
                JournalStep(
                    Stage.WaterGiven,
                    Stage.Abyss,
                    "The <red>Mage of Zamorak</red> has offered me a one-time teleport to the " +
                        "<red>Abyss</red>. I should take the amulet and bucket of water with me.",
                ),
                JournalStep(
                    Stage.Abyss,
                    Stage.Puzzle,
                    "I should use the <red>eye amulet</red> on the <red>Dark Mage</red> in the " +
                        "centre of the <red>Abyss</red>.",
                ),
                JournalStep(
                    Stage.Puzzle,
                    Stage.PuzzleSolved,
                    "The <red>Dark Mage</red> needs me to work out the order of the " +
                        "<red>abyssal energies</red> around the rift.",
                ),
                JournalStep(
                    Stage.PuzzleSolved,
                    Stage.Incantation,
                    "I worked out the order of the energies. I should speak to the " +
                        "<red>Dark Mage</red>.",
                ),
                JournalStep(
                    Stage.Incantation,
                    Stage.PerstenCopy,
                    "The <red>Dark Mage</red> gave me an <red>abyssal incantation</red>. I should " +
                        "take it back to <red>Wizard Persten</red>.",
                ),
                JournalStep(
                    Stage.PerstenCopy,
                    Stage.AmuletReturned,
                    "<red>Wizard Persten</red> copied the incantation. I should give her back " +
                        "the <red>eye amulet</red>.",
                ),
                JournalStep(
                    Stage.AmuletReturned,
                    Stage.WizardTower,
                    "<red>Wizard Persten</red> sent me to the <red>Wizards' Tower</red> to show " +
                        "the incantation to <red>Archmage Sedridor</red>.",
                ),
                JournalStep(
                    Stage.WizardTower,
                    Stage.SedridorIncantation,
                    "I should show the <red>abyssal incantation</red> to " +
                        "<red>Archmage Sedridor</red> in the <red>Wizards' Tower</red> basement.",
                ),
                JournalStep(
                    Stage.SedridorIncantation,
                    Stage.Traiborn,
                    "<red>Archmage Sedridor</red> is inspecting the incantation. I should speak " +
                        "to <red>Wizard Traiborn</red> about his apprentices.",
                ),
                JournalStep(
                    Stage.Traiborn,
                    Stage.Apprentices,
                    "<red>Wizard Traiborn</red> wants his three apprentices to help with the " +
                        "incantation, but first I must help them solve his puzzle.",
                ),
                JournalStep(
                    Stage.Apprentices,
                    Stage.RiddleSolved,
                    "I should speak to <red>Cordelia</red>, <red>Felix</red> and " +
                        "<red>Tamara</red> to see their riddles.",
                ),
                JournalStep(
                    Stage.RiddlesSeen,
                    Stage.RiddleSolved,
                    "I have seen all three riddles. I should tell <red>Wizard Traiborn</red> " +
                        "the answer is <red>11</red>.",
                ),
                JournalStep(
                    Stage.RiddleSolved,
                    Stage.ReadyForIncantation,
                    "The apprentices are free to help. I should tell <red>Archmage " +
                        "Sedridor</red>.",
                ),
                JournalStep(
                    Stage.ReadyForIncantation,
                    Stage.Temple,
                    "We are ready to perform the incantation in the <red>Wizards' Tower</red> " +
                        "basement.",
                ),
                JournalStep(
                    Stage.Temple,
                    Stage.TempleApprentices,
                    "We arrived at an ancient temple beneath the sea. I should explore and speak " +
                        "to the apprentices.",
                ),
                JournalStep(
                    Stage.TempleApprentices,
                    Stage.RiftCutscene,
                    "I should speak to <red>Wizard Persten</red> about what the apprentices " +
                        "found.",
                ),
                JournalStep(
                    Stage.RiftCutscene,
                    Stage.Tutorial,
                    "An <red>abyssal rift</red> has opened and Persten was pulled inside. I must " +
                        "help the Great Guardian and the apprentices.",
                ),
                JournalStep(
                    Stage.Tutorial,
                    Stage.ReportToSedridor,
                    "I helped the Great Guardian close the rift. I should return to the " +
                        "<red>Wizards' Tower</red> and tell <red>Archmage Sedridor</red>.",
                ),
                JournalStep(
                    Stage.ReportToSedridor,
                    Stage.Complete,
                    "I should speak to <red>Archmage Sedridor</red> in the <red>Wizards' " +
                        "Tower</red>.",
                ),
            )
    }
}
