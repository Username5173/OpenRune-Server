package org.rsmod.content.quest.area.alkharid.templeoftheeye

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.SynthType
import jakarta.inject.Inject
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.invtx.invDel
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.events.skilling.SkillingActionCompleteEvent
import org.rsmod.api.player.events.skilling.SkillingActionContext
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.output.soundSynth
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.statAdvance
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLocU
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.headbar.Headbar
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.loc.LocShape
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal object Tutorial {
    const val START = 15
    const val FELIX_CELL = 20
    const val CELL_TO_TAMARA = 25
    const val CELL_PLACED = 30
    const val MORE_CREATURES = 35
    const val SEE_FELIX = 40
    const val FIRST_GUARDIAN = 45
    const val SECOND_GUARDIAN = 50
    const val RUNIC_ENERGY = 55
    const val SHOW_ESSENCE = 60
    const val REPLACE_BARRIER = 65
    const val POWER_GUARDIAN = 70
    const val WATER_PORTAL = 75
    const val MORE_POWER = 80
    const val SHOW_CELL_TALISMAN = 85
    const val STRONGER_GUARDIAN = 90
    const val TALISMAN_RETURN = 95
    const val CHARGE_BARRIER = 100
    const val FINAL_GUARDIAN = 105
    const val CLOSE_RIFT = 110
    const val COMPLETE = 115

    const val POWER_STONES = 5
    const val FRAGMENTS_FOR_WORKBENCH = 5
    const val BARRIER_HITPOINTS = 50

    const val XP_BARRIER = 30.0
    const val XP_BARRIER_RECHARGE = 30.0
    const val XP_MEDIUM_BARRIER = 110.0
    const val XP_GUARDIAN = 30.0
    const val XP_MEDIUM_GUARDIAN = 100.0
    const val XP_GUARDIAN_CRAFTING = 80.0
    const val XP_MIND_ALTAR_ESSENCE = 46.0
    const val XP_WATER_ALTAR_ESSENCE = 50.0
    const val XP_POWER = 750.0
    const val XP_FINAL_POWER = 1650.0

    const val WEAK_CELL = "obj.gotr_cell_tier1"
    const val UNCHARGED_CELL = "obj.gotr_cell_uncharged"
    const val MEDIUM_CELL = "obj.gotr_cell_tier2"
    const val FRAGMENT = "obj.gotr_guardian_fragment"
    const val ESSENCE = "obj.gotr_guardian_essence"
    const val CATALYTIC_STONE = "obj.gotr_guardian_stone_catalytic"
    const val ELEMENTAL_STONE = "obj.gotr_guardian_stone_elemental"
    const val WATER_TALISMAN = "obj.gotr_portal_talisman_water"
    const val CHISEL = "obj.chisel"

    const val UNCHARGED_CELLS = "loc.tote_tutorial_uncharged_cells"
    const val INACTIVE_TILE_NOOP = "loc.gotr_cell_tile_inactive_noop"
    const val INACTIVE_TILE = "loc.gotr_cell_tile_inactive"
    const val TIER1_TILE = "loc.gotr_cell_tile_tier1"
    const val TIER2_TILE = "loc.gotr_cell_tile_tier2"
    const val BARRIER_TIER1 = "loc.gotr_barrier_tier1_3x3"
    const val BARRIER_TIER2 = "loc.gotr_barrier_tier2_3x3"
    const val ELEMENTAL_PILE = "loc.gotr_guardian_spawn_east"
    const val CATALYTIC_PILE = "loc.gotr_guardian_spawn_west"
    const val MIND_STATUE_LOC = "loc.tote_tutorial_portal_mind"
    const val WATER_STATUE_LOC = "loc.tote_tutorial_portal_water"
    const val MIND_PORTAL_LOC = "loc.tote_portal_mind_active"
    const val WATER_PORTAL_LOC = "loc.tote_portal_water_active"

    const val WEAK_ELEMENTAL = "npc.gotr_guardian_air"
    const val WEAK_CATALYTIC = "npc.gotr_guardian_mind"
    const val MEDIUM_ELEMENTAL = "npc.gotr_guardian_water"
    const val BARRIER_NPC_TIER1 = "npc.gotr_barrier_npc_tier1_large"
    const val BARRIER_NPC_TIER2 = "npc.gotr_barrier_npc_tier2_large"
    const val ABYSSAL_LEECH = "npc.gotr_abyssal_leech"
    const val ABYSSAL_WALKER = "npc.gotr_abyssal_walker"
    const val ABYSSAL_PYRAMID = "npc.gotr_abyssal_pyramid"

    val TILE = CoordGrid(2463, 5734, 0)
    val ARRIVAL = CoordGrid(2463, 5733, 0)
    val BARRIER = CoordGrid(2462, 5735, 0)
    val ELEMENTAL_POST = CoordGrid(2465, 5738, 0)
    val CATALYTIC_POST = CoordGrid(2458, 5737, 0)
    val ELEMENTAL_PILE_TILE = CoordGrid(2466, 5714, 0)
    val CATALYTIC_PILE_TILE = CoordGrid(2459, 5714, 0)
    val MINING_ROCK_TILE = CoordGrid(2449, 5714, 0)
    val WORKBENCH_TILE = CoordGrid(2459, 5710, 0)
    val WEAK_CELLS_TILE = CoordGrid(2466, 5710, 0)
    val UNCHARGED_CELLS_TILE = CoordGrid(2466, 5712, 0)
    val MIND_STATUE_TILE = CoordGrid(2460, 5718, 0)
    val WATER_STATUE_TILE = CoordGrid(2471, 5724, 0)
    val MIND_ARRIVAL = CoordGrid(2793, 4828, 0)
    val WATER_ARRIVAL = CoordGrid(2726, 4832, 0)
    val REAL_TEMPLE_ARRIVAL = CoordGrid(2398, 5669, 0)

    val CREATURE_TYPES = setOf(ABYSSAL_LEECH, ABYSSAL_WALKER, ABYSSAL_PYRAMID)
    val GUARDIAN_TYPES = setOf(WEAK_ELEMENTAL, WEAK_CATALYTIC, MEDIUM_ELEMENTAL)
}

internal object TutorialRules {
    fun cellTier(item: String): Int =
        when (item) {
            Tutorial.UNCHARGED_CELL -> 0
            Tutorial.WEAK_CELL -> 1
            Tutorial.MEDIUM_CELL -> 2
            else -> -1
        }

    fun cellItem(tier: Int): String =
        when (tier) {
            0 -> Tutorial.UNCHARGED_CELL
            1 -> Tutorial.WEAK_CELL
            else -> Tutorial.MEDIUM_CELL
        }

    fun chargedCellTier(current: Int, altar: Int): Int = maxOf(current, altar)

    fun canPower(stones: Int): Boolean = stones >= Tutorial.POWER_STONES

    fun stonesAfterPower(stones: Int): Int =
        (stones - Tutorial.POWER_STONES).coerceAtLeast(0)

    fun creatureTier(stage: Int): Int =
        when {
            stage >= Tutorial.CHARGE_BARRIER -> 3
            stage >= Tutorial.MORE_POWER -> 2
            stage >= Tutorial.SHOW_ESSENCE -> 1
            stage >= Tutorial.MORE_CREATURES -> 0
            else -> -1
        }
}

internal suspend fun Dialogue.tutorialFelixDialogue(quest: TempleOfTheEye) {
    val stage = quest.tutorialStage(player)
    when {
        stage < Tutorial.FELIX_CELL -> {
            chatPlayer(quiz, "What have you found?")
            felixTemple(
                happy,
                "Well... I can't say for sure, but I think the containers on this table contain " +
                    "small amounts of runic energy.",
            )
            chatPlayer(quiz, "Right, I'll take one to Tamara.")
            felixTemple(
                quiz,
                "Just make sure you don't take more than one! I tried to do that already and the " +
                    "energy within them exploded!",
            )
            chatPlayer(neutral, "Alright, thanks for the warning.")
            quest.setTutorialStage(player, Tutorial.FELIX_CELL)
            quest.tutorialHintTile(player, Tutorial.WEAK_CELLS_TILE)
        }
        stage < Tutorial.CELL_TO_TAMARA -> {
            felixTemple(
                neutral,
                "You should take one of these containers to Tamara. Just don't take more than " +
                    "one or they'll explode!",
            )
            chatPlayer(neutral, "Alright, thanks for the warning.")
        }
        stage < Tutorial.SEE_FELIX -> {
            felixTemple(
                neutral,
                "I'm not sure. Maybe Tamara will know what to do next.",
            )
        }
        stage < Tutorial.SECOND_GUARDIAN -> {
            chatPlayer(
                quiz,
                "Felix, we need to place cells in some imbued rocks. Any idea what that means?",
            )
            felixTemple(
                quiz,
                "I think the essence piles here are actually remains of old guardians. They seem " +
                    "to contain elemental and catalytic energies. Perhaps you could try infusing " +
                    "each one with a cell.",
            )
            chatPlayer(neutral, "Good idea.")
            felixTemple(
                neutral,
                "You'll probably need a chisel to shape the essence first. Looks like there's one " +
                    "on the floor there.",
            )
            chatPlayer(neutral, "Right, I'll get to work.")
            quest.setTutorialStage(player, Tutorial.FIRST_GUARDIAN)
            if (access.inv.contains(Tutorial.WEAK_CELL)) {
                quest.tutorialHintTile(player, Tutorial.ELEMENTAL_PILE_TILE, height = 64)
            } else {
                quest.tutorialHintTile(player, Tutorial.WEAK_CELLS_TILE)
            }
        }
        stage < Tutorial.RUNIC_ENERGY -> {
            felixTemple(
                neutral,
                "The guardians should be strong enough to fend off those creatures. Maybe Tamara " +
                    "will know what to do next.",
            )
        }
        stage < Tutorial.SHOW_ESSENCE -> {
            if (access.inv.contains(Tutorial.FRAGMENT)) {
                tutorialFelixWorkbench(quest)
            } else {
                felixTemple(
                    neutral,
                    "The guardians should be strong enough to fend off those creatures. Maybe " +
                        "Tamara will know what to do next.",
                )
            }
        }
        stage < Tutorial.WATER_PORTAL -> {
            chatPlayer(quiz, "What should I do now?")
            felixTemple(neutral, "I'm not sure. Maybe Tamara will know what to do.")
        }
        stage < Tutorial.STRONGER_GUARDIAN -> {
            chatPlayer(neutral, "I have some stones I can use to power the big guardian.")
            felixTemple(happy, "Great! You should go do that now.")
        }
        stage < Tutorial.TALISMAN_RETURN -> {
            chatPlayer(neutral, "I need to make another rune guardian.")
            felixTemple(
                neutral,
                "Go right ahead. Just use a chisel to shape one of these essence piles and then " +
                    "infuse the result with a cell.",
            )
        }
        else -> felixTemple(neutral, "I'm not sure. Maybe Tamara will know what to do.")
    }
}

private suspend fun Dialogue.tutorialFelixWorkbench(quest: TempleOfTheEye) {
    val discovered = player.vars["varbit.tote_rift_tutorial_discovered_workbench"] == 1
    if (discovered) {
        chatPlayer(quiz, "What should I do to power up the big guardian?")
        felixTemple(
            neutral,
            "You could use the workbench here to combine pure essence with fragments from the " +
                "nearby fallen guardians. The essence would then be perfect for capturing runic " +
                "energy.",
        )
        chatPlayer(neutral, "I'll give it a go.")
        quest.tutorialHintTile(player, Tutorial.WORKBENCH_TILE)
        return
    }
    chatPlayer(
        neutral,
        "We need to power up this big guardian somehow, but I need a way to capture runic energy. " +
            "Tamara said you might be able to help.",
    )
    felixTemple(
        quiz,
        "Hmm... I reckon this old workbench here might have been used for just that. There's " +
            "still plenty of pure essence on it for you to use, but that might not be enough...",
    )
    chatPlayer(
        neutral,
        "I have some fragments from the fallen guardians. What if I combined the pure essence " +
            "with them?",
    )
    felixTemple(happy, "Yes! That would be perfect!")
    chatPlayer(neutral, "I'll give it a go.")
    VarPlayerIntMapSetter.set(player, "varbit.tote_rift_tutorial_discovered_workbench", 1)
    quest.tutorialHintTile(player, Tutorial.WORKBENCH_TILE)
}

internal suspend fun Dialogue.tutorialTamaraDialogue(quest: TempleOfTheEye) {
    val stage = quest.tutorialStage(player)
    when {
        stage < Tutorial.CELL_TO_TAMARA -> tutorialTamaraShowCell(quest)
        stage < Tutorial.CELL_PLACED -> {
            tamaraTemple(neutral, "Try placing that cell in the tile next to me.")
            chatPlayer(neutral, "Alright.")
        }
        stage < Tutorial.SECOND_GUARDIAN -> {
            chatPlayer(neutral, "I'll see if Felix can help work out what to do next.")
            tamaraTemple(neutral, "Be careful!")
        }
        stage == Tutorial.SECOND_GUARDIAN -> tutorialTamaraRunicEnergy(quest)
        stage < Tutorial.SHOW_ESSENCE -> tutorialTamaraMineOrEssence(quest)
        stage < Tutorial.REPLACE_BARRIER ->
            if (access.inv.contains(Tutorial.CATALYTIC_STONE)) {
                tutorialTamaraAfterMindAltar(quest)
            } else {
                tutorialTamaraMindAltar()
            }
        stage < Tutorial.POWER_GUARDIAN -> {
            chatPlayer(quiz, "What do we do now?")
            tamaraTemple(neutral, "Just use those stones to power up this big guardian.")
            chatPlayer(neutral, "I'll get right on it.")
        }
        stage < Tutorial.MORE_POWER -> {
            chatPlayer(quiz, "What do we do now?")
            tamaraTemple(
                neutral,
                "Create some more of that essence and use it to capture energy from the Water " +
                    "Altar. You should then be able to use it to power up the guardian again. " +
                    "Make sure you take another uncharged cell with you.",
            )
            chatPlayer(neutral, "Alright, I'll be back.")
        }
        stage < Tutorial.SHOW_CELL_TALISMAN -> {
            chatPlayer(quiz, "What do we do now?")
            tamaraTemple(neutral, "Just use those stones to power up the guardian again.")
            chatPlayer(neutral, "Alright, I'll get right on it.")
        }
        stage < Tutorial.STRONGER_GUARDIAN -> tutorialTamaraShowTalisman(quest)
        stage < Tutorial.TALISMAN_RETURN -> {
            tamaraTemple(
                neutral,
                "Try making another rune guardian using that new cell. In the meantime, I'll see " +
                    "if I can work out what this talisman does.",
            )
            chatPlayer(neutral, "Alright.")
        }
        stage < Tutorial.CHARGE_BARRIER -> tutorialTamaraAfterMediumGuardian(quest)
        stage < Tutorial.FINAL_GUARDIAN -> tutorialTamaraChargeBarrier(quest)
        else ->
            tamaraTemple(
                neutral,
                "Let's charge the guardian with those stones you created and close this rift!",
            )
    }
}

private suspend fun Dialogue.tutorialTamaraShowCell(quest: TempleOfTheEye) {
    if (!access.inv.contains(Tutorial.WEAK_CELL)) {
        tamaraTemple(neutral, "You should take one of those containers from the table first.")
        return
    }
    mesbox("You show the cell to Tamara.")
    chatPlayer(neutral, "This is what Felix found.")
    tamaraTemple(
        happy,
        "That must be one of the cells we need! Try placing it in the tile next to me.",
    )
    chatPlayer(neutral, "Alright.")
    quest.setTutorialStage(player, Tutorial.CELL_TO_TAMARA)
    quest.tutorialHintTile(player, Tutorial.TILE, height = 32)
}

private suspend fun Dialogue.tutorialTamaraRunicEnergy(quest: TempleOfTheEye) {
    tamaraTemple(happy, "You made some rune guardians!")
    chatPlayer(neutral, "And they seem to be holding back those creatures.")
    greatGuardian(
        neutral,
        "Humans, I lack the power needed to close the rift! I require runic energy!",
    )
    chatPlayer(quiz, "Runic energy? Do we need more cells?")
    tamaraTemple(quiz, "Hmm... I don't think they'll work for this. We'll need something else...")
    tamaraTemple(
        happy,
        "Of course! We can use the rune guardians! See all the fallen guardians around here? " +
            "They'd have once been powered using runic energy!",
    )
    tamaraTemple(
        neutral,
        "If you were to obtain some fragments from them, you might be able to make something to " +
            "capture the runic energy needed.",
    )
    chatPlayer(quiz, "So mine the fallen guardians?")
    tamaraTemple(
        happy,
        "Exactly! Hopefully you can find a pickaxe somewhere. Once you have a few fragments, go " +
            "and speak to Felix. I'm sure he'll be able to help you use them.",
    )
    quest.setTutorialStage(player, Tutorial.RUNIC_ENERGY)
    quest.tutorialHintTile(player, Tutorial.MINING_ROCK_TILE)
}

private suspend fun Dialogue.tutorialTamaraMineOrEssence(quest: TempleOfTheEye) {
    if (access.inv.contains(Tutorial.ESSENCE)) {
        tutorialTamaraShowEssence(quest)
        return
    }
    tamaraTemple(neutral, "Do you have anything to capture some runic energy with?")
    if (access.inv.contains(Tutorial.FRAGMENT)) {
        chatPlayer(neutral, "I have some fragments from the fallen guardians.")
        tamaraTemple(neutral, "Take them to Felix. He'll hopefully know what to do with them.")
    } else {
        chatPlayer(neutral, "Not yet.")
        tamaraTemple(
            neutral,
            "Try mining some fragments from the fallen guardians. Once you have a few, go and " +
                "speak to Felix. I'm sure he'll be able to help you use them.",
        )
    }
}

private suspend fun Dialogue.tutorialTamaraShowEssence(quest: TempleOfTheEye) {
    mesbox("You show the guardian essence to Tamara.")
    chatPlayer(neutral, "Do you think this will work?")
    tamaraTemple(happy, "Perfect! Now we just need to capture some runic energy with it.")
    chatPlayer(quiz, "How?")
    greatGuardian(
        neutral,
        "I shall now use power from the Abyss to open a portal to the Runic Altar of Mind.",
    )
    tamaraTemple(
        neutral,
        "Well... I guess that's your answer. Head to the Mind Altar and craft some runes. That " +
            "essence you have should capture some of the runic energy released. Take an uncharged " +
            "cell with you as well.",
    )
    chatPlayer(quiz, "Why?")
    tamaraTemple(quiz, "I have a theory to test.")
    chatPlayer(neutral, "Fair enough. I'll be back soon.")
    quest.setTutorialStage(player, Tutorial.SHOW_ESSENCE)
    quest.openMindPortal(player)
    if (access.inv.contains(Tutorial.UNCHARGED_CELL)) {
        quest.tutorialHintTile(player, Tutorial.MIND_STATUE_TILE)
    } else {
        quest.tutorialHintTile(player, Tutorial.UNCHARGED_CELLS_TILE)
    }
}

private suspend fun Dialogue.tutorialTamaraMindAltar() {
    tamaraTemple(
        neutral,
        "Head to the Mind Altar and craft some runes. That essence you made should capture some " +
            "of the runic energy released. Take an uncharged cell with you as well.",
    )
    chatPlayer(quiz, "Why?")
    tamaraTemple(quiz, "I have a theory to test.")
    chatPlayer(neutral, "Fair enough. I'll be back soon.")
}

private suspend fun Dialogue.tutorialTamaraAfterMindAltar(quest: TempleOfTheEye) {
    mesbox("You show the guardian stones to Tamara.")
    chatPlayer(neutral, "Look! This is what happened when I took that essence to the Mind Altar.")
    tamaraTemple(happy, "Great! That's exactly what I was hoping for. What about the cell?")
    mesbox("You show the cell to Tamara.")
    chatPlayer(neutral, "It seemed to capture energy from the altar as well.")
    tamaraTemple(happy, "I had a feeling it would! It's all coming together!")
    quest.setTutorialStage(player, Tutorial.REPLACE_BARRIER)
    chatPlayer(quiz, "What do we do now?")
    tamaraTemple(
        neutral,
        "First, you should use that new cell to replace the one powering the barrier here. I " +
            "don't think the current one will last much longer.",
    )
    chatPlayer(quiz, "And then?")
    tamaraTemple(neutral, "Then just use those stones to power up this big guardian.")
    chatPlayer(neutral, "I'll get right on it.")
    quest.tutorialHintTile(player, Tutorial.TILE, height = 32)
}

private suspend fun Dialogue.tutorialTamaraShowTalisman(quest: TempleOfTheEye) {
    mesbox("You show the cell and the talisman to Tamara.")
    chatPlayer(
        neutral,
        "Something odd happened at the Water Altar. The energy in this cell seems different to " +
            "before. The essence also formed this strange talisman.",
    )
    tamaraTemple(
        happy,
        "Oh, fascinating! I guess it makes sense that the stronger the runic energy, the more " +
            "powerful the cell will be. After all, water is more powerful than air or mind.",
    )
    tamaraTemple(
        neutral,
        "Try making another rune guardian using that cell. In the meantime, I'll see if I can " +
            "work out what this talisman does.",
    )
    quest.setTutorialStage(player, Tutorial.STRONGER_GUARDIAN)
    quest.tutorialHintTile(player, Tutorial.ELEMENTAL_PILE_TILE, height = 64)
}

private suspend fun Dialogue.tutorialTamaraAfterMediumGuardian(quest: TempleOfTheEye) {
    chatPlayer(neutral, "That cell made a more powerful rune guardian!")
    tamaraTemple(
        happy,
        "Great! We're almost there! I think we just need to power up this guardian one more time " +
            "for it to be able to close that rift.",
    )
    greatGuardian(
        neutral,
        "I must conserve my power. The portal to the Runic Altar of Water has closed.",
    )
    quest.closeWaterPortal(player)
    chatPlayer(quiz, "But we need that portal!")
    tamaraTemple(
        neutral,
        "Don't worry, I think there's another way. I reckon that talisman you gave me can be used " +
            "to return to the Water Altar without the portal being open.",
    )
    mesbox("Tamara hands you the talisman.")
    quest.setTutorialStage(player, Tutorial.CHARGE_BARRIER)
    tamaraTemple(
        neutral,
        "Just present that talisman to the statue where the portal to the Water Altar was. Make " +
            "sure you take more essence and another cell with you.",
    )
    quest.tutorialHintTile(player, Tutorial.MINING_ROCK_TILE)
}

private suspend fun Dialogue.tutorialTamaraChargeBarrier(quest: TempleOfTheEye) {
    chatPlayer(neutral, "I have another cell. Do you want me to power up the barrier again?")
    tamaraTemple(
        happy,
        "That's right! If my theory is correct, it should produce an even stronger barrier!",
    )
    VarPlayerIntMapSetter.set(player, "varbit.tote_rift_tutorial_barrier_chat", 1)
    quest.tutorialHintTile(player, Tutorial.TILE, height = 32)
}

internal suspend fun Dialogue.tutorialGreatGuardianDialogue(quest: TempleOfTheEye) {
    val stage = quest.tutorialStage(player)
    when {
        stage < Tutorial.POWER_GUARDIAN -> {
            greatGuardian(neutral, "Humans, use the cells. Protect me while I close the rift.")
        }
        stage < Tutorial.WATER_PORTAL -> tutorialPowerGuardian(quest, Tutorial.CATALYTIC_STONE)
        stage < Tutorial.STRONGER_GUARDIAN -> tutorialPowerGuardian(quest, Tutorial.ELEMENTAL_STONE)
        stage < Tutorial.CLOSE_RIFT -> {
            greatGuardian(neutral, "Human, the stones have fueled me, but more are needed.")
        }
        else -> tutorialCloseRift(quest)
    }
}

private suspend fun Dialogue.tutorialPowerGuardian(quest: TempleOfTheEye, stone: String) {
    if (!TutorialRules.canPower(access.inv.count(stone))) {
        greatGuardian(neutral, "Human, the stones have fueled me, but more are needed.")
        return
    }
    if (access.invDel(access.inv, stone, Tutorial.POWER_STONES).failure) {
        return
    }
    player.statAdvance(
        "stat.runecrafting",
        Tutorial.XP_POWER,
        rate = 1.0,
        globalRate = 1.0,
    )
    greatGuardian(neutral, "Human, the stones have fueled me, but more are needed.")
    if (stone == Tutorial.CATALYTIC_STONE) {
        chatPlayer(neutral, "The guardian still needs more energy!")
        tamaraTemple(neutral, "I guess we need to repeat the process again.")
        greatGuardian(
            neutral,
            "I shall now use power from the Abyss to open a portal to the Runic Altar of Water.",
        )
        tamaraTemple(
            neutral,
            "Looks like the portal to the Mind Altar has closed. I guess the guardian only keeps " +
                "them open for so long. You'll need to use the new portal instead. Make sure you " +
                "take another uncharged cell with you.",
        )
        quest.setTutorialStage(player, Tutorial.WATER_PORTAL)
        quest.closeMindPortal(player)
        quest.openWaterPortal(player)
        quest.tutorialHintTile(player, Tutorial.MINING_ROCK_TILE)
        return
    }
    quest.setTutorialStage(player, Tutorial.SHOW_CELL_TALISMAN)
    quest.tutorialHintNpc(player, "npc.tote_tamara_temple")
}

private suspend fun Dialogue.tutorialCloseRift(quest: TempleOfTheEye) {
    if (!TutorialRules.canPower(access.inv.count(Tutorial.ELEMENTAL_STONE))) {
        greatGuardian(neutral, "Human, the stones have fueled me, but more are needed.")
        return
    }
    if (access.invDel(access.inv, Tutorial.ELEMENTAL_STONE, Tutorial.POWER_STONES).failure) {
        return
    }
    player.statAdvance(
        "stat.runecrafting",
        Tutorial.XP_FINAL_POWER,
        rate = 1.0,
        globalRate = 1.0,
    )
    quest.setTutorialStage(player, Tutorial.COMPLETE)
    quest.tutorialClearHint(player)
    greatGuardian(neutral, "Humans, I now have the power to close the rift. Brace yourselves!")
    access.delay(2)
    val guardian = quest.findSceneNpc(player, "npc.tote_great_guardian")
    guardian?.anim("seq.rift_guardian_spawn")
    quest.closeTutorialRiftEffect(access)
    access.delay(3)
    quest.finishTutorialScene(access)
    access.delay(2)
    greatGuardian(neutral, "We are safe, for now.")
    tutorialFinale(quest)
}

private suspend fun Dialogue.tutorialFinale(quest: TempleOfTheEye) {
    tamaraTemple(shocked, "What was all that? What happened?")
    greatGuardian(neutral, "That was a rift into an area of the Abyss known as the Scar.")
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
    quest.restoreRiftEntry()
    player.mes("You return to the Wizards' Tower.")
    access.telejump(CoordGrid(3104, 9573, 0))
}

public class TempleOfTheEyeTutorial
@Inject
constructor(private val quest: TempleOfTheEye, private val locs: LocRepository) {
    public fun takeWeakCell(access: ProtectedAccess) = access.doTakeWeakCell()

    public fun takeUnchargedCell(access: ProtectedAccess) = access.doTakeUnchargedCell()

    public suspend fun placeCell(
        access: ProtectedAccess,
        coords: CoordGrid,
        selected: String? = null,
    ) = access.doPlaceCell(coords, selected)

    public suspend fun assemble(
        access: ProtectedAccess,
        coords: CoordGrid,
        catalytic: Boolean,
        selected: String? = null,
    ) = access.doAssemble(coords, catalytic, selected)

    public suspend fun enterAltar(access: ProtectedAccess, altar: String) =
        access.doEnterAltar(altar)

    public fun miningComplete(player: Player, product: SkillingActionContext.Product) {
        if (product.item != Tutorial.FRAGMENT || !quest.isTutorial(player)) {
            return
        }
        player.statAdvance(
            "stat.mining",
            FRAGMENT_MINING_XP * product.count,
            rate = 1.0,
            globalRate = 1.0,
        )
        if (player.inv.count(Tutorial.FRAGMENT) >= Tutorial.FRAGMENTS_FOR_WORKBENCH) {
            player.mes(
                "I think I have enough fragments. I should speak to Felix about what to do with " +
                    "them."
            )
            quest.tutorialHintNpc(player, "npc.tote_felix_temple")
        }
    }

    private fun ProtectedAccess.doTakeWeakCell() {
        if (!quest.isTutorial(player) || quest.tutorialStage(player) < Tutorial.FELIX_CELL) {
            return
        }
        if (inv.contains(Tutorial.WEAK_CELL) || inv.contains(Tutorial.MEDIUM_CELL)) {
            mes("You can only carry one charged cell at a time.")
            return
        }
        if (invAdd(inv, Tutorial.WEAK_CELL, 1).failure) {
            mes("You don't have enough inventory space.")
            return
        }
        if (quest.tutorialStage(player) == Tutorial.FIRST_GUARDIAN) {
            quest.tutorialHintTile(player, Tutorial.ELEMENTAL_PILE_TILE, height = 64)
        } else {
            quest.tutorialHintAfterUnchargedCell(player)
        }
    }

    private fun ProtectedAccess.doTakeUnchargedCell() {
        if (!quest.isTutorial(player)) {
            return
        }
        if (invAdd(inv, Tutorial.UNCHARGED_CELL, 1).failure) {
            mes("You don't have enough inventory space.")
            return
        }
        quest.tutorialHintAfterUnchargedCell(player)
    }

    private suspend fun ProtectedAccess.doPlaceCell(coords: CoordGrid, selected: String? = null) {
        if (!quest.isTutorial(player)) {
            return
        }
        val stage = quest.tutorialStage(player)
        val expectedStage =
            when (stage) {
                Tutorial.CELL_TO_TAMARA,
                Tutorial.REPLACE_BARRIER,
                Tutorial.CHARGE_BARRIER,
                -> stage
                else -> return
            }
        val cell =
            selected?.takeIf { inv.contains(it) }
                ?: listOf(Tutorial.MEDIUM_CELL, Tutorial.WEAK_CELL, Tutorial.UNCHARGED_CELL)
                    .firstOrNull { inv.contains(it) }
                ?: run {
                    mes("You need a charged cell to place on the tile.")
                    return
                }
        if (cell == Tutorial.UNCHARGED_CELL) {
            mes("You need a charged cell to place on the tile.")
            return
        }
        val tier =
            when (cell) {
                Tutorial.WEAK_CELL -> 1
                Tutorial.MEDIUM_CELL -> 2
                else -> return
            }
        if (expectedStage == Tutorial.CELL_TO_TAMARA && tier != 1) {
            return
        }
        if (expectedStage == Tutorial.REPLACE_BARRIER && tier != 1) {
            return
        }
        if (expectedStage == Tutorial.CHARGE_BARRIER && tier != 2) {
            return
        }
        if (invDel(inv, cell, 1).failure) {
            return
        }
        val tileType = if (tier == 1) Tutorial.TIER1_TILE else Tutorial.TIER2_TILE
        val barrierType = if (tier == 1) Tutorial.BARRIER_TIER1 else Tutorial.BARRIER_TIER2
        val barrierNpcType =
            if (tier == 1) Tutorial.BARRIER_NPC_TIER1 else Tutorial.BARRIER_NPC_TIER2
        replaceGroundDecor(coords, tileType)
        val barrierCoords = coords.translate(-1, 1)
        replaceCentrepiece(barrierCoords, barrierType)
        replaceBarrierNpc(barrierCoords, barrierNpcType)
        anim("seq.human_pickupfloor")
        when (expectedStage) {
            Tutorial.CELL_TO_TAMARA -> {
                player.statAdvance(
                    "stat.runecrafting",
                    Tutorial.XP_BARRIER,
                    rate = 1.0,
                    globalRate = 1.0,
                )
                quest.setTutorialStage(player, Tutorial.CELL_PLACED)
                startDialogue { tutorialBarrierDialogue() }
            }
            Tutorial.REPLACE_BARRIER -> {
                player.statAdvance(
                    "stat.runecrafting",
                    Tutorial.XP_BARRIER_RECHARGE,
                    rate = 1.0,
                    globalRate = 1.0,
                )
                mes("The weak cell is consumed as it <col=ff0000>recharges</col> the barrier.")
                quest.setTutorialStage(player, Tutorial.POWER_GUARDIAN)
                quest.tutorialHintNpc(player, "npc.tote_great_guardian")
            }
            Tutorial.CHARGE_BARRIER -> {
                player.statAdvance(
                    "stat.runecrafting",
                    Tutorial.XP_MEDIUM_BARRIER,
                    rate = 1.0,
                    globalRate = 1.0,
                )
                mes("The medium cell is consumed as it <col=ff0000>strengthens</col> the barrier.")
                quest.setTutorialStage(player, Tutorial.FINAL_GUARDIAN)
                startDialogue { tutorialBarrierUpgradeDialogue() }
            }
        }
    }

    private suspend fun Dialogue.tutorialBarrierDialogue() {
        tamaraTemple(neutral, "It worked! This barrier should protect us against those creatures!")
        quest.setTutorialStage(player, Tutorial.MORE_CREATURES)
        tamaraTemple(neutral, "And just in time too. Here come more of them!")
        access.spawnCreatures()
        chatPlayer(quiz, "What do we do now?")
        tamaraTemple(neutral, "I'm not sure. The barrier won't hold out for long!")
        greatGuardian(
            neutral,
            "Humans, we need more support. Restore my brethren! Place cells within imbued rocks " +
                "and they will do the rest.",
        )
        tamaraTemple(quiz, "Imbued rocks? What does that mean?")
        quest.setTutorialStage(player, Tutorial.SEE_FELIX)
        chatPlayer(neutral, "I'll see if Felix can help.")
        tamaraTemple(neutral, "Be careful!")
        quest.tutorialHintNpc(player, "npc.tote_felix_temple")
    }

    private suspend fun Dialogue.tutorialBarrierUpgradeDialogue() {
        chatPlayer(neutral, "Look! The barrier changed!")
        tamaraTemple(
            happy,
            "Just as I thought! We can create better barriers by using stronger cells!",
        )
        quest.setTutorialStage(player, Tutorial.CLOSE_RIFT)
        tamaraTemple(
            neutral,
            "Now, let's charge the guardian with those stones you created and close this rift!",
        )
        quest.tutorialHintNpc(player, "npc.tote_great_guardian")
    }

    private suspend fun ProtectedAccess.doAssemble(
        coords: CoordGrid,
        catalytic: Boolean,
        selected: String? = null,
    ) {
        if (!quest.isTutorial(player)) {
            return
        }
        val stage = quest.tutorialStage(player)
        if (stage != Tutorial.FIRST_GUARDIAN && stage != Tutorial.STRONGER_GUARDIAN) {
            return
        }
        if (!inv.contains(Tutorial.CHISEL)) {
            mes("You need a chisel to carve the essence into a guardian.")
            return
        }
        val cell =
            selected?.takeIf { inv.contains(it) }
                ?: listOf(Tutorial.MEDIUM_CELL, Tutorial.WEAK_CELL, Tutorial.UNCHARGED_CELL)
                    .firstOrNull { inv.contains(it) }
                ?: run {
                    mesbox(
                        "You will need a charged cell to power any rift guardians you create from " +
                            "this essence pile.",
                    )
                    return
                }
        if (cell == Tutorial.UNCHARGED_CELL) {
            mesbox(
                "You will need a charged cell to power any rift guardians you create from this " +
                    "essence pile.",
            )
            return
        }
        val tier = if (cell == Tutorial.MEDIUM_CELL) 2 else 1
        if (stage == Tutorial.STRONGER_GUARDIAN && (tier != 2 || catalytic)) {
            return
        }
        if (stage == Tutorial.FIRST_GUARDIAN && tier != 1) {
            return
        }
        val alreadyMade =
            if (catalytic) {
                player.vars["varbit.tote_rift_tutorial_mind_guardian_made"] == 1
            } else {
                player.vars["varbit.tote_rift_tutorial_air_guardian_made"] == 1
            }
        if (alreadyMade && stage == Tutorial.FIRST_GUARDIAN) {
            return
        }
        if (stage == Tutorial.STRONGER_GUARDIAN &&
            player.vars["varbit.tote_rift_tutorial_tier2_guardian_made"] == 1
        ) {
            return
        }
        if (invDel(inv, cell, 1).failure) {
            return
        }
        spam("You scrape together what usable components you can find.")
        anim("seq.human_pickupfloor")
        soundSynth(SynthType(GUARDIAN_SCRAPE_SOUND), loops = 2)
        delay(2)
        if (!inv.contains(Tutorial.CHISEL)) {
            return
        }
        spam("You carve out a place for the cell and carefully place it inside the guardian.")
        anim("seq.gotr_chisel_guardian")
        soundSynth(SynthType(GUARDIAN_CHISEL_SOUND), loops = 2)
        delay(2)
        val npcType =
            when {
                catalytic && tier == 1 -> Tutorial.WEAK_CATALYTIC
                catalytic -> Tutorial.WEAK_CATALYTIC
                tier == 2 -> Tutorial.MEDIUM_ELEMENTAL
                else -> Tutorial.WEAK_ELEMENTAL
            }
        val pileType = if (catalytic) Tutorial.CATALYTIC_PILE else Tutorial.ELEMENTAL_PILE
        removePile(coords, pileType)
        val npc =
            quest.spawnTutorialNpc(
                player,
                npcType,
                coords,
                spawnDirection = org.rsmod.game.map.Direction.South,
            )
        npc?.anim("seq.rift_guardian_spawn")
        delay(1)
        val post = if (catalytic) Tutorial.CATALYTIC_POST else Tutorial.ELEMENTAL_POST
        val mappedPost = quest.tutorialCoords(player, post)
        if (npc != null) {
            npc.movementLocked = false
            quest.moveSceneNpc(npc, mappedPost)
            npc.movementLocked = true
        }
        spam(
            "The powers of the ${if (tier == 1) "weak" else "medium"} cell extend into the " +
                "essence. A Guardian comes to life."
        )
        soundSynth(SynthType(GUARDIAN_ALIVE_SOUND))
        player.statAdvance(
            "stat.crafting",
            Tutorial.XP_GUARDIAN_CRAFTING,
            rate = 1.0,
            globalRate = 1.0,
        )
        player.statAdvance(
            "stat.runecrafting",
            if (tier == 2) Tutorial.XP_MEDIUM_GUARDIAN else Tutorial.XP_GUARDIAN,
            rate = 1.0,
            globalRate = 1.0,
        )
        delay(1)
        addPile(coords, pileType)
        if (stage == Tutorial.FIRST_GUARDIAN) {
            if (catalytic) {
                VarPlayerIntMapSetter.set(player, "varbit.tote_rift_tutorial_mind_guardian_made", 1)
            } else {
                VarPlayerIntMapSetter.set(player, "varbit.tote_rift_tutorial_air_guardian_made", 1)
            }
            val otherMade =
                if (catalytic) {
                    player.vars["varbit.tote_rift_tutorial_air_guardian_made"] == 1
                } else {
                    player.vars["varbit.tote_rift_tutorial_mind_guardian_made"] == 1
                }
            if (!otherMade) {
                startDialogue {
                    felixTemple(
                        happy,
                        if (catalytic) {
                            "It worked! Looks like it's following the catalytic symbols on the " +
                                "ground."
                        } else {
                            "It worked! Looks like it's following the elemental symbols on the " +
                                "ground."
                        },
                    )
                    felixTemple(neutral, "Try creating another one using the other essence pile.")
                }
                quest.tutorialHintTile(
                    player,
                    if (catalytic) Tutorial.ELEMENTAL_PILE_TILE else Tutorial.CATALYTIC_PILE_TILE,
                    height = 64,
                )
            } else {
                quest.setTutorialStage(player, Tutorial.SECOND_GUARDIAN)
                startDialogue {
                    felixTemple(
                        happy,
                        if (catalytic) {
                            "Amazing! Looks like this one's following the catalytic symbols."
                        } else {
                            "Amazing! Looks like this one's following the elemental symbols."
                        },
                    )
                    felixTemple(
                        neutral,
                        "These guardians should be strong enough to fend off those creatures. " +
                            "Head back to Tamara and see what we should do next.",
                    )
                }
                quest.tutorialHintNpc(player, "npc.tote_tamara_temple")
            }
        } else {
            if (player.vars["varbit.tote_rift_tutorial_tier2_guardian_made"] == 1) {
                return
            }
            quest.setTutorialStage(player, Tutorial.TALISMAN_RETURN)
            VarPlayerIntMapSetter.set(player, "varbit.tote_rift_tutorial_tier2_guardian_made", 1)
            startDialogue {
                felixTemple(
                    happy,
                    "Look at that! I don't know what you did, but that guardian is much stronger " +
                        "than the ones you made before.",
                )
            }
            quest.tutorialHintNpc(player, "npc.tote_tamara_temple")
        }
    }

    private suspend fun ProtectedAccess.doEnterAltar(altar: String) {
        if (!quest.isTutorial(player)) {
            return
        }
        quest.enterTutorialAltar(this, altar)
    }

    private fun ProtectedAccess.spawnCreatures() {
        quest.restoreTutorialCreatures(player)
    }

    private fun ProtectedAccess.replaceGroundDecor(coords: CoordGrid, type: String) {
        locs.findAll(coords).firstOrNull { it.shape == LocShape.GroundDecor }?.let {
            locs.del(it, Int.MAX_VALUE)
        }
        locs.add(coords, type, Int.MAX_VALUE, LocAngle.West, LocShape.GroundDecor)
    }

    private fun ProtectedAccess.replaceCentrepiece(coords: CoordGrid, type: String) {
        locs.findAll(coords).firstOrNull { it.shape == LocShape.CentrepieceStraight }?.let {
            locs.del(it, Int.MAX_VALUE)
        }
        locs.add(coords, type, Int.MAX_VALUE, LocAngle.West, LocShape.CentrepieceStraight)
    }

    private fun ProtectedAccess.replaceBarrierNpc(coords: CoordGrid, type: String) {
        val existing =
            quest.findSceneNpc(player, type)
                ?: quest.findSceneNpc(player, Tutorial.BARRIER_NPC_TIER1)
        existing?.let { quest.removeSceneNpc(it) }
        val npc = quest.spawnTutorialNpc(player, type, coords) ?: return
        npc.showTutorialHealth(
            Tutorial.BARRIER_HITPOINTS,
            Tutorial.BARRIER_HITPOINTS,
            large = true,
        )
    }

    private fun ProtectedAccess.removePile(coords: CoordGrid, type: String) {
        locs.findAll(coords).firstOrNull {
            it.entity.id == type.asRSCM(RSCMType.LOC) && it.shape == LocShape.CentrepieceStraight
        }?.let { locs.del(it, Int.MAX_VALUE) }
    }

    private fun ProtectedAccess.addPile(coords: CoordGrid, type: String) {
        if (!locs.findLoc(coords, type)) {
            locs.add(coords, type, Int.MAX_VALUE, LocAngle.West, LocShape.CentrepieceStraight)
        }
    }

    private companion object {
        const val GUARDIAN_SCRAPE_SOUND = 942
        const val GUARDIAN_CHISEL_SOUND = 2586
        const val GUARDIAN_ALIVE_SOUND = 956
        const val FRAGMENT_MINING_XP = 5.0
    }
}

internal fun Npc.showTutorialHealth(hp: Int, max: Int, large: Boolean = false) {
    val bar = if (large) "headbar.health_50" else "headbar.health_30"
    val type = checkNotNull(ServerCacheManager.getHealthBar(bar.asRSCM(RSCMType.HEADBAR)))
    val fill = (hp * type.segments / max.coerceAtLeast(1)).coerceIn(0, type.segments)
    hitpoints = hp.coerceAtLeast(0)
    showHeadbar(Headbar.fromNoSource(type.id, type.id, fill, fill, 0, 0))
}

internal class TempleOfTheEyeTutorialScript
@Inject
constructor(
    private val tutorial: TempleOfTheEyeTutorial,
    private val quest: TempleOfTheEye,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(Tutorial.UNCHARGED_CELLS) { tutorial.takeUnchargedCell(this) }
        onOpLoc1(Tutorial.INACTIVE_TILE_NOOP) {
            tutorial.placeCell(this, it.loc.coords)
        }
        for (cell in listOf(Tutorial.WEAK_CELL, Tutorial.UNCHARGED_CELL, Tutorial.MEDIUM_CELL)) {
            onOpLocU(Tutorial.INACTIVE_TILE_NOOP, cell) {
                tutorial.placeCell(this, it.loc.coords, cell)
            }
        }
        onOpLoc1(Tutorial.MIND_PORTAL_LOC) { tutorial.enterAltar(this, "mind") }
        onOpLoc1(Tutorial.WATER_PORTAL_LOC) { tutorial.enterAltar(this, "water") }
        onOpLocU(Tutorial.WATER_STATUE_LOC, Tutorial.WATER_TALISMAN) {
            if (quest.tutorialStage(player) >= Tutorial.TALISMAN_RETURN) {
                tutorial.enterAltar(this, "water")
            }
        }
        onEvent<SkillingActionCompleteEvent> {
            val product = context as? SkillingActionContext.Product ?: return@onEvent
            tutorial.miningComplete(player, product)
        }
    }
}
