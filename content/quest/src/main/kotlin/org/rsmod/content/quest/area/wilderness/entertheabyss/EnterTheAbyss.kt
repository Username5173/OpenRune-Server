package org.rsmod.content.quest.area.wilderness.entertheabyss

import dev.openrune.ServerCacheManager
import dev.openrune.definition.type.widget.IfEvent
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.script.onOpHeld1
import org.rsmod.api.script.onOpHeld5
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.script.onOpNpc4
import org.rsmod.api.shops.Shops
import org.rsmod.api.table.BooksRow
import org.rsmod.content.quest.manager.ItemRewardDisplay
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.content.quest.manager.QuestScript
import org.rsmod.content.quest.manager.menu
import org.rsmod.content.quest.manager.rewards
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class EnterTheAbyss
@Inject
constructor(
    private val shops: Shops,
    private val abyssTeleport: AbyssTeleport,
) :
    QuestScript(
        questKey = "miniquest_entertheabyss",
        questVarp = "varp.abyssal_miniquest",
        rewards =
            rewards {
                xp("stat.runecrafting", 1_000.0)
                extra("Abyssal book")
                extra("Small pouch")
                extra("Ability to enter the Abyss")
            },
        completedQuestItemDisplay = ItemRewardDisplay("obj.rcu_pouch_small"),
    ) {

    override fun ScriptContext.init() {
        onOpNpc1(WILDERNESS_MAGE) { startWildernessMageDialogue(this, it.npc) }
        onOpNpc1(WILDERNESS_MAGE_A) { startWildernessMageDialogue(this, it.npc) }
        onOpNpc1(WILDERNESS_MAGE_B) { startWildernessMageDialogue(this, it.npc) }

        onOpNpc3(WILDERNESS_MAGE) { openBattleRunes(it.npc) }
        onOpNpc3(WILDERNESS_MAGE_A) { openBattleRunes(it.npc) }
        onOpNpc3(WILDERNESS_MAGE_B) { openBattleRunes(it.npc) }

        onOpNpc4(WILDERNESS_MAGE_B) { teleportToAbyssDialogue(it.npc) }

        onOpHeld1(ABYSSAL_BOOK) { readAbyssalBook() }
        onOpHeld5(SCRYING_ORB_EMPTY) { destroyScryingOrb(it.type.internalName) }
        onOpHeld5(SCRYING_ORB_FULL) { destroyScryingOrb(it.type.internalName) }
    }

    override fun subTitle(): String =
        "talking to the <col=800000>Mage of Zamorak</col> in the " +
            "<col=800000>Wilderness</col> north of <col=800000>Edgeville</col>."

    override fun questLog(player: ProtectedAccess) =
        questJournal(player) {
            description(
                "The <red>Mage of Zamorak</red> wants me to help the " +
                    "<red>Zamorak Magical Institute</red> gain access to the " +
                    "<red>Rune Essence Mine</red>."
            ) {
                hideWhenQuestStarted()
            }

            objective(
                "I can start this miniquest by speaking to the <red>Mage of Zamorak</red> " +
                    "in the <red>Wilderness</red> north of <red>Edgeville</red>."
            ) {
                visibleWhen { stage(access.player) == STAGE_NOT_STARTED }
            }

            objective("I must have completed <red>Rune Mysteries</red>.") {
                visibleWhen { stage(access.player) == STAGE_NOT_STARTED }
            }

            objective(
                "I should meet the <red>Mage of Zamorak</red> at the " +
                    "<red>Chaos Temple</red> in south-east <red>Varrock</red>."
            ) {
                visibleWhen { stage(access.player) == STAGE_MEET_IN_VARROCK }
            }

            objective(
                "I should carry the <red>scrying orb</red> to the " +
                    "<red>Rune Essence Mine</red> from three different locations."
            ) {
                visibleWhen {
                    stage(access.player) == STAGE_COLLECTING &&
                        EnterTheAbyssReadings.readingCount(access.player) < 3
                }
            }

            objective(
                "I have filled the <red>scrying orb</red> with the magic of three " +
                    "different teleports. I should return it to the " +
                    "<red>Mage of Zamorak</red> in south-east <red>Varrock</red>."
            ) {
                visibleWhen { stage(access.player) == STAGE_READY }
            }
        }

    override fun completedLog(player: ProtectedAccess): String =
        completionJournal(player) {
            line(
                "I helped the Zamorak Magical Institute access the Rune Essence Mine."
            )
            line(
                "In return, I can now enter the Abyss, and the Mage of Zamorak gave me " +
                    "an abyssal book and a small pouch."
            )
        }

    private fun stage(player: Player): Int = quest.getQuestStage(player)

    private fun ProtectedAccess.has(item: String): Boolean = inv.contains(item)

    private fun ProtectedAccess.owns(item: String): Boolean = item in inv || item in bank

    private fun ProtectedAccess.take(item: String): Boolean =
        invDel(inv, item, 1).failure.not()

    private fun ProtectedAccess.give(item: String): Boolean =
        invAdd(inv, item, 1).failure.not()

    private fun Player.wearingGodItem(): String? {
        for (item in worn) {
            if (item == null) continue
            val type = ServerCacheManager.getItem(item.id) ?: continue
            val name = type.name.lowercase()
            if (
                name.contains("saradomin") ||
                    name == "holy book" ||
                    name == "staff of light"
            ) {
                return "Saradomin"
            }
            if (name.contains("guthix") || name == "book of balance") {
                return "Guthix"
            }
        }
        return null
    }

    internal suspend fun startWildernessMageDialogue(access: ProtectedAccess, npc: Npc) {
        access.startDialogue(npc) { wildernessMageDialogue() }
    }

    internal suspend fun startVarrockMageDialogue(access: ProtectedAccess, npc: Npc) {
        access.startDialogue(npc) { varrockMageDialogue() }
    }

    internal suspend fun useItemOnMage(access: ProtectedAccess, npc: Npc, item: String) {
        access.startDialogue(npc) {
            if (player.wearingGodItem() != null) {
                chatNpc(
                    neutral,
                    "How dare you wear such disrespectful attire in this holy place? " +
                        "Remove those immediately if you wish to speak to me.",
                )
                return@startDialogue
            }
            chatNpc(neutral, "I have no use for that.")
        }
    }

    private suspend fun Dialogue.wildernessMageDialogue() {
        when (player.wearingGodItem()) {
            "Saradomin" -> {
                chatNpc(neutral, "I don't speak to Saradominist filth.")
                return
            }
            "Guthix" -> {
                chatNpc(neutral, "Pathetic Guthixian... Don't bother me.")
                return
            }
        }

        if (stage(player) >= STAGE_COMPLETE) {
            wildernessAfterQuest()
            return
        }

        val notStarted = stage(player) == STAGE_NOT_STARTED
        if (notStarted && hasRuneMysteries(player)) {
            quest.setQuestStage(access, STAGE_MEET_IN_VARROCK)
            VarPlayerIntMapSetter.set(player, "varbit.abyssal_miniquest_intro", 1)
        }

        if (notStarted) {
            chatNpc(
                neutral,
                "If you want to talk, this isn't the place for it. Meet me in " +
                    "Varrock's Chaos Temple, by the rune shop. Unless you're here to " +
                    "buy something?",
            )
        } else {
            chatNpc(
                neutral,
                "I already told you to meet me in Varrock's Chaos Temple, by the rune " +
                    "shop. Unless you're here to buy something?",
            )
        }

        when (
            menu(
                "Let's see what you're selling." to 0,
                "Alright, I'll go." to 1,
            )
        ) {
            0 -> {
                chatPlayer(neutral, "Let's see what you're selling.")
                access.openBattleRunes()
            }
            else -> chatPlayer(neutral, "Alright, I'll go.")
        }
    }

    private suspend fun Dialogue.wildernessAfterQuest() {
        chatNpc(
            neutral,
            "This isn't the place to talk. Visit me in Varrock's Chaos Temple if you " +
                "have something to discuss. Unless you're here to teleport or buy " +
                "something?",
        )

        if (giveMissingRewardsIfPending()) {
            return
        }

        val options = mutableListOf<Pair<String, Int>>()
        options += "Let's see what you're selling." to 0
        options += "Could you teleport me to the Abyss?" to 1
        if (!access.owns(SMALL_POUCH)) {
            options += "I've lost my small pouch." to 2
        }
        options += "Alright, I'll go." to 3

        when (menu(options)) {
            0 -> {
                chatPlayer(neutral, "Let's see what you're selling.")
                access.openBattleRunes()
            }
            1 -> {
                chatPlayer(neutral, "Could you teleport me to the Abyss?")
                teleportToAbyss()
            }
            2 -> givePouch()
            else -> chatPlayer(neutral, "Alright, I'll go.")
        }
    }

    private suspend fun Dialogue.varrockMageDialogue() {
        when (player.wearingGodItem()) {
            "Saradomin",
            "Guthix",
            -> {
                chatNpc(
                    neutral,
                    "How dare you wear such disrespectful attire in this holy place? " +
                        "Remove those immediately if you wish to speak to me.",
                )
                return
            }
        }

        when (stage(player)) {
            STAGE_NOT_STARTED -> notStartedDialogue()
            STAGE_MEET_IN_VARROCK -> varrockIntro()
            STAGE_COLLECTING,
            STAGE_READY,
            -> collectingDialogue()
            else -> varrockAfterQuest()
        }
    }

    private suspend fun Dialogue.notStartedDialogue() {
        chatNpc(neutral, "Ah, you again. What do you want?")
        chatPlayer(neutral, "Nothing. I'm just looking around.")
        chatNpc(neutral, "Very well.")
    }

    private suspend fun Dialogue.varrockIntro() {
        if (player.vars[RECONSIDER_VARBIT] == 1) {
            shortOffer()
            return
        }

        chatNpc(
            neutral,
            "Ah, you again. The Wilderness is hardly the appropriate place for a " +
                "conversation now, is it? What was it you wanted?",
        )
        chatPlayer(neutral, "Err... I didn't really want anything.")
        chatNpc(neutral, "So why did you approach me?")
        chatPlayer(neutral, "I was just wondering why you sell runes in the Wilderness?")
        chatNpc(
            neutral,
            "Well I can't go doing it in the middle of Varrock, can I? In case you " +
                "hadn't noticed, I'm a servant of Zamorak. The Saradominists have made " +
                "sure that people like me are not welcome in these parts.",
        )

        when (
            menu(
                "Where do you get your runes from?" to 0,
                "Interesting. Thanks for the information." to 1,
            )
        ) {
            0 -> runeExplanation()
            else -> chatPlayer(neutral, "Interesting. Thanks for the information.")
        }
    }

    private suspend fun Dialogue.runeExplanation() {
        chatPlayer(neutral, "Where do you get your runes from?")
        chatNpc(neutral, "Well we craft them of course.")
        chatPlayer(neutral, "We?")
        chatNpc(
            neutral,
            "My associates and I. Despite the best attempts of the Saradominists, " +
                "there's still more of us around than they'd like.",
        )
        chatPlayer(
            neutral,
            "I can't imagine they like you crafting runes much. Do they not try and " +
                "stop you?",
        )
        chatNpc(
            neutral,
            "Ha! I'm sure they'd love to, but we have methods of runecrafting that " +
                "they can only dream of!",
        )
        chatPlayer(neutral, "Care to share?")
        chatNpc(
            neutral,
            "Why would I? You are not a member of our institute. How do I know you " +
                "won't just go and share all of our secrets with those Saradominist " +
                "fools in the Order of Wizards.",
        )

        when (
            menu(
                "Maybe I could make it worth your while?" to 0,
                "But I'm a loyal servant of Zamorak as well!" to 1,
                "You're right. I'm a faithful follower of Saradomin." to 2,
                "Actually, I'm not interested." to 3,
            )
        ) {
            0 -> offerFromWorthwhile()
            1 -> offerFromLoyalty()
            2 -> {
                chatPlayer(neutral, "You're right. I'm a faithful follower of Saradomin.")
                chatNpc(neutral, "Then you have no place here! Leave, before I make you!")
            }
            else -> {
                chatPlayer(neutral, "Actually, I'm not interested.")
                chatNpc(neutral, "Then you should be gone, for I am very busy.")
            }
        }
    }

    private suspend fun Dialogue.offerFromWorthwhile() {
        chatPlayer(neutral, "Maybe I could make it worth your while?")
        chatNpc(neutral, "How? What do you have to offer?")
        chatPlayer(neutral, "Well what is it you want?")
        offerCommon()
        chatNpc(
            neutral,
            "You did what? You helped the Order of Wizards?",
        )
        chatPlayer(neutral, "Err...")
        when (
            menu(
                "Yes, but I can still help you as well." to 0,
                "I did it so that I could then steal their secrets." to 1,
                "Sorry, I just remembered that I have to take my pet rat for a walk." to 2,
            )
        ) {
            0 -> {
                chatPlayer(neutral, "Yes, but I can still help you as well.")
                chatNpc(
                    neutral,
                    "So you're a mercenary with no allegiance? Not the type I like " +
                        "working with, but if you have knowledge of the Rune Essence " +
                        "Mine, I seemingly have little choice.",
                )
                agreement()
            }
            1 -> stealSecrets()
            else -> petRat()
        }
    }

    private suspend fun Dialogue.offerFromLoyalty() {
        chatPlayer(neutral, "But I'm a loyal servant of Zamorak as well!")
        chatNpc(
            neutral,
            "Even if you speak the truth, it takes more than just being a follower " +
                "of Zamorak to gain the secrets of the institute. You would need to " +
                "offer something in return.",
        )
        chatPlayer(neutral, "Like what?")
        offerCommon()
        chatNpc(
            neutral,
            "You did what? You helped the Order of Wizards? I thought you claimed to " +
                "be a servant of Zamorak?",
        )
        chatPlayer(neutral, "Err...")
        when (
            menu(
                "I did it so that I could then steal their secrets." to 0,
                "Okay, fine. I don't really serve Zamorak." to 1,
                "Sorry, I just remembered that I have to take my pet rat for a walk." to 2,
            )
        ) {
            0 -> stealSecrets()
            1 -> {
                chatPlayer(neutral, "Okay, fine. I don't really serve Zamorak.")
                chatNpc(
                    neutral,
                    "Then give me one good reason why I shouldn't have you teleported " +
                        "into the depths of a volcano!",
                )
                when (
                    menu(
                        "Because I can still help you." to 0,
                        "Alright, I'll leave. Just don't go teleporting me anywhere." to 1,
                    )
                ) {
                    0 -> {
                        chatPlayer(neutral, "Because I can still help you.")
                        chatNpc(
                            neutral,
                            "You would help both sides for your own gain? I suppose as " +
                                "a Zamorakian, I can respect that, even if I don't like it.",
                        )
                        agreement()
                    }
                    else -> {
                        chatPlayer(
                            neutral,
                            "Alright, I'll leave. Just don't go teleporting me anywhere.",
                        )
                        chatNpc(neutral, "Be glad that I am merciful! Now go!")
                    }
                }
            }
            else -> petRat()
        }
    }

    private suspend fun Dialogue.offerCommon() {
        chatNpc(
            neutral,
            "Until recently, our runecrafting secrets allowed us to produce runes " +
                "at a far superior rate compared to the inept Order of Wizards, but " +
                "something has changed.",
        )
        chatNpc(
            neutral,
            "From what we can gather, they've somehow rediscovered how to access the " +
                "lost Rune Essence Mine.",
        )
        chatPlayer(
            neutral,
            "Ah, well I know all about that. I was actually the one to help them do it!",
        )
    }

    private suspend fun Dialogue.stealSecrets() {
        chatPlayer(neutral, "I did it so that I could then steal their secrets.")
        chatNpc(neutral, "You did? Perhaps I underestimated you.")
        agreement()
    }

    private suspend fun Dialogue.agreement() {
        chatNpc(
            neutral,
            "Alright, if you help us access the Rune Essence Mine, we will share our " +
                "runecrafting secrets with you in return.",
        )
        dealChoices()
    }

    private suspend fun Dialogue.dealChoices() {
        when (
            menu(
                "Deal." to 0,
                "No deal." to 1,
                "I need to think about it." to 2,
            )
        ) {
            0 -> acceptDeal()
            1 -> {
                chatPlayer(neutral, "No deal.")
                chatNpc(neutral, "Fine. I will find another way.")
            }
            else -> {
                chatPlayer(neutral, "I need to think about it.")
                chatNpc(neutral, "I will be here once you have decided.")
                VarPlayerIntMapSetter.set(player, "varbit.abyssal_miniquest_reconsider", 1)
            }
        }
    }

    private suspend fun Dialogue.acceptDeal() {
        chatPlayer(neutral, "Deal.")
        VarPlayerIntMapSetter.set(player, "varbit.abyssal_miniquest_choice", 1)
        chatNpc(
            neutral,
            "Good. Now, all I need from you is the spell that will teleport me to the " +
                "Rune Essence Mine.",
        )
        chatPlayer(neutral, "Err... I don't actually know the spell.")
        chatNpc(neutral, "What? Then how do you get there.")
        chatPlayer(
            neutral,
            "Oh, well the people who do know the spell just teleport me there directly.",
        )
        chatNpc(
            neutral,
            "Hmm... I see. That makes this slightly more complex, but no matter. You " +
                "can still help us.",
        )
        chatPlayer(neutral, "How?")
        chatNpc(
            neutral,
            "I'll give you a scrying orb with a standard cypher spell cast upon it. " +
                "The orb will absorb mystical energies that it is exposed to.",
        )
        chatNpc(
            neutral,
            "If you teleport to the Rune Essence Mine from three different locations, " +
                "the orb will absorb the energies of the spell and allow us to " +
                "reverse-engineer the magic behind it.",
        )
        chatNpc(neutral, "Do you know of three different people who can teleport you there?")
        chatPlayer(neutral, "Maybe?")
        chatNpc(
            neutral,
            "Well if not, I'm sure one of those fools in the Order of Wizards can tell " +
                "you. Now, here's the orb.",
        )

        if (access.owns(SCRYING_ORB_EMPTY) || access.owns(SCRYING_ORB_FULL)) {
            quest.setQuestStage(access, STAGE_COLLECTING)
            return
        }
        if (access.inv.freeSpace() < 1) {
            objbox(
                SCRYING_ORB_EMPTY,
                "The Mage of Zamorak tries to hand you an orb, but you don't have " +
                    "enough room to take it.",
            )
            VarPlayerIntMapSetter.set(player, "varbit.abyssal_miniquest_reconsider", 1)
            return
        }

        access.give(SCRYING_ORB_EMPTY)
        quest.setQuestStage(access, STAGE_COLLECTING)
        VarPlayerIntMapSetter.set(player, "varbit.abyssal_miniquest_orb", 1)
        objbox(SCRYING_ORB_EMPTY, "The Mage of Zamorak hands you an orb.")
    }

    private suspend fun Dialogue.shortOffer() {
        chatNpc(
            neutral,
            "You again. Have you considered my offer? If you help us access the Rune " +
                "Essence Mine, we will share our runecrafting secrets with you in return.",
        )
        dealChoices()
    }

    private suspend fun Dialogue.collectingDialogue() {
        if (stage(player) == STAGE_COLLECTING && EnterTheAbyssReadings.readingCount(player) >= 3) {
            if (access.chargeOrb()) {
                quest.setQuestStage(access, STAGE_READY)
            }
        }

        if (stage(player) >= STAGE_READY) {
            readyDialogue()
            return
        }

        if (access.has(SCRYING_ORB_FULL)) {
            quest.setQuestStage(access, STAGE_READY)
            readyDialogue()
            return
        }

        if (access.has(SCRYING_ORB_EMPTY)) {
            notYetDialogue()
            return
        }

        if (SCRYING_ORB_FULL in access.bank) {
            chatNpc(neutral, LOST_ORB_GREETING)
            chatPlayer(neutral, "Yes, but it's in my bank.")
            chatNpc(neutral, "Well it is of no use there. Bring it to me.")
            return
        }
        if (SCRYING_ORB_EMPTY in access.bank) {
            chatNpc(neutral, LOST_ORB_GREETING)
            chatPlayer(neutral, "It's in my bank.")
            chatNpc(neutral, "Well it is of no use there. Bring it to me.")
            return
        }

        lostOrbDialogue(
            if (EnterTheAbyssReadings.readingCount(player) >= 3) {
                SCRYING_ORB_FULL
            } else {
                SCRYING_ORB_EMPTY
            }
        )
    }

    private suspend fun Dialogue.readyDialogue() {
        if (access.has(SCRYING_ORB_EMPTY)) {
            access.chargeOrb()
        }
        if (access.has(SCRYING_ORB_FULL)) {
            handInOrb()
            return
        }
        if (SCRYING_ORB_FULL in access.bank) {
            chatNpc(neutral, LOST_ORB_GREETING)
            chatPlayer(neutral, "Yes, but it's in my bank.")
            chatNpc(neutral, "Well it is of no use there. Bring it to me.")
            return
        }
        if (SCRYING_ORB_EMPTY in access.bank) {
            chatNpc(neutral, LOST_ORB_GREETING)
            chatPlayer(neutral, "It's in my bank.")
            chatNpc(neutral, "Well it is of no use there. Bring it to me.")
            return
        }
        lostOrbDialogue(SCRYING_ORB_FULL)
    }

    private suspend fun Dialogue.notYetDialogue() {
        chatNpc(neutral, LOST_ORB_GREETING)
        chatPlayer(neutral, "Not yet.")
        chatNpc(
            neutral,
            "You must carry it with you and teleport to the Rune Essence Mine from " +
                "three different locations. Return to me once you have done so.",
        )
    }

    private suspend fun Dialogue.lostOrbDialogue(replacement: String) {
        chatNpc(neutral, LOST_ORB_GREETING)
        when (
            menu(
                "I lost it. Could I have another?" to 0,
                "Not yet." to 1,
            )
        ) {
            0 -> {
                chatPlayer(neutral, "I lost it. Could I have another?")
                chatNpc(neutral, "Fool! Take this, and don't lose it this time!")
                if (access.inv.freeSpace() < 1) {
                    objbox(
                        replacement,
                        "The Mage of Zamorak tries to hand you an orb, but you don't " +
                            "have enough room to take it.",
                    )
                    return
                }
                access.give(replacement)
                objbox(replacement, "The Mage of Zamorak hands you an orb.")
                if (replacement == SCRYING_ORB_FULL && stage(player) < STAGE_READY) {
                    quest.setQuestStage(access, STAGE_READY)
                }
            }
            else -> {
                chatPlayer(neutral, "Not yet.")
                chatNpc(
                    neutral,
                    "You must carry it with you and teleport to the Rune Essence Mine " +
                        "from three different locations. Return to me once you have done so.",
                )
            }
        }
    }

    private suspend fun Dialogue.handInOrb() {
        chatNpc(neutral, LOST_ORB_GREETING)
        chatPlayer(neutral, "Here you go.")
        if (!access.take(SCRYING_ORB_FULL)) return
        objbox(SCRYING_ORB_FULL, "You hand the orb to the Mage of Zamorak.")
        chatNpc(neutral, "Right, let's take a look at this orb...")
        chatNpc(
            neutral,
            "Yes, this will do nicely. Once again, the Zamorak Magical Institute has " +
                "overcome the Order of Wizards!",
        )
        chatNpc(
            neutral,
            "You have done well. Now, time for us to uphold our end of the bargin.",
        )
        chatNpc(
            neutral,
            "The reason we are able to craft so many runes is because we do not visit " +
                "the runic altars in the traditional way. Instead, we have found a way " +
                "to teleport to them directly.",
        )
        chatPlayer(neutral, "How?")
        chatNpc(
            neutral,
            "Via another plane known as the Abyss. It is a complex place that cannot " +
                "be easily explained, but I will share our research notes with you so " +
                "you may better understand it.",
        )
        chatPlayer(neutral, "So can I use the Abyss?")
        chatNpc(
            neutral,
            "Yes. Visit me in the Wilderness whenever you wish to be teleported " +
                "there. Just be careful, for it is a dangerous place. Still, I'm sure " +
                "you'll agree that the risk is worth the reward.",
        )
        chatPlayer(neutral, "How is it dangerous?")
        chatNpc(
            neutral,
            "There are creatures there that will hunt and attack any visitors on " +
                "sight. The magic we use for teleporting there can also be a bit... " +
                "unstable.",
        )
        chatPlayer(neutral, "What do you mean?")
        chatNpc(neutral, "Just don't expect to be using any prayers in there.")
        chatNpc(
            neutral,
            "Anyway, you may also have this pouch as well. I'm sure you will find it " +
                "useful. Now, we're done here.",
        )

        giveCompletionItems()
        quest.setQuestStage(access, STAGE_COMPLETE)
    }

    private suspend fun Dialogue.giveCompletionItems() {
        val given = mutableListOf<String>()
        for (item in COMPLETION_ITEMS) {
            if (access.owns(item)) continue
            if (access.inv.freeSpace() < 1) continue
            if (access.give(item)) {
                given += item
            }
        }

        when (given.size) {
            2 ->
                doubleobjbox(
                    ABYSSAL_BOOK,
                    SMALL_POUCH,
                    "The Mage of Zamorak hands you a book and a pouch.",
                )
            1 -> objbox(given[0], completionBoxText(given[0]))
        }

        val pendingBook = !access.owns(ABYSSAL_BOOK)
        val pendingPouch = !access.owns(SMALL_POUCH)
        if (!pendingBook && !pendingPouch) {
            VarPlayerIntMapSetter.set(player, "varbit.abyssal_miniquest_reward", 1)
            return
        }
        VarPlayerIntMapSetter.set(player, "varbit.abyssal_miniquest_reward", 0)
        access.mes("You do not have enough inventory space for all of the Mage's rewards.")
        access.mes("Speak to the Mage of Zamorak again when you have some free space.")
    }

    private fun completionBoxText(item: String): String =
        if (item == ABYSSAL_BOOK) {
            "The Mage of Zamorak hands you an abyssal book."
        } else {
            "The Mage of Zamorak hands you a small pouch."
        }

    private suspend fun Dialogue.givePouch() {
        chatPlayer(neutral, "I've lost my small pouch.")
        chatNpc(neutral, "Here you go.")
        if (access.inv.freeSpace() < 1) {
            objbox(
                SMALL_POUCH,
                "The Mage of Zamorak tries to hand you a pouch, but you don't have " +
                    "enough room to take it.",
            )
            return
        }
        access.give(SMALL_POUCH)
        objbox(SMALL_POUCH, "The Mage of Zamorak hands you a small pouch.")
    }

    private suspend fun Dialogue.giveMissingRewardsIfPending(): Boolean {
        if (player.vars[REWARD_VARBIT] != 0) return false
        if (access.owns(ABYSSAL_BOOK) && access.owns(SMALL_POUCH)) {
            VarPlayerIntMapSetter.set(player, REWARD_VARBIT, 1)
            return false
        }
        chatNpc(neutral, "Ah, you again. I believe I still have something for you.")
        giveCompletionItems()
        return true
    }

    private suspend fun Dialogue.varrockAfterQuest() {
        if (giveMissingRewardsIfPending()) {
            return
        }

        chatNpc(neutral, "Ah, you again. What do you want?")
        while (true) {
            val options = mutableListOf<Pair<String, Int>>()
            if (QuestRequirements.hasCompleted(player, "quest_templeoftheeye")) {
                options += "About that incantation your initiate gave me..." to 0
            }
            options += "Can you tell me more about the Abyss?" to 1
            options += "Can you tell me more about your group?" to 2
            if (!access.owns(SMALL_POUCH)) {
                options += "I've lost my small pouch." to 3
            }
            options += "Nothing. I'm just looking around." to 4

            when (menu(options)) {
                0 -> incantationChat()
                1 -> abyssLore()
                2 -> groupLore()
                3 -> givePouch()
                else -> {
                    chatPlayer(neutral, "Nothing. I'm just looking around.")
                    chatNpc(neutral, "Very well.")
                    return
                }
            }
            chatNpc(neutral, "Now, did you want something else?")
        }
    }

    private suspend fun Dialogue.incantationChat() {
        chatPlayer(neutral, "About that incantation your initiate gave me...")
        if (player.vars["varbit.tote_zmi_postquest_chat"] == 0) {
            chatNpc(
                neutral,
                "Ah yes, the one to trace that amulet. Don't think I didn't notice " +
                    "that you modified the transmission spell I put on it. Next time " +
                    "you need help, we might not be so willing.",
            )
            chatPlayer(
                neutral,
                "Well maybe you should have asked first! Besides, you wouldn't have " +
                    "got anything useful out of it. In tracing that amulet, we " +
                    "accidently managed to open an uncontrollable rift to the Abyss.",
            )
            chatNpc(neutral, "And does this 'we' include the Order of Wizards?")
            chatPlayer(neutral, "Maybe...")
            chatNpc(
                neutral,
                "I knew it! It's just like them to play with magic they don't " +
                    "understand. First they burnt down the Wizards' Tower, now they're " +
                    "opening uncontrollable abyssal rifts!",
            )
            chatNpc(
                neutral,
                "Perhaps the fools should leave the dangerous magic to us next time!",
            )
            chatPlayer(
                neutral,
                "Oh, that reminds me. That incantation didn't appear to be written on " +
                    "parchment. What was it?",
            )
            chatNpc(
                neutral,
                "Hmm... probably the flesh of an abyssal creature. Why do you ask?",
            )
            chatPlayer(
                neutral,
                "Oh, I just thought it might be human flesh. I'm relieved it wasn't!",
            )
            chatNpc(
                neutral,
                "You've been spending too much time with your friends in the Order of " +
                    "Wizards! I know that we Zamorakians have a bad reputation, but do " +
                    "you really think we'd be so barbaric?",
            )
            VarPlayerIntMapSetter.set(player, "varbit.tote_zmi_postquest_chat", 1)
            return
        }

        chatNpc(
            neutral,
            "Ah yes, the one that led those fools in the Order of Wizards to open an " +
                "uncontrollable abyssal rift! Perhaps they should leave the dangerous " +
                "magic to us next time!",
        )
        chatNpc(
            neutral,
            "Not to mention that they tried to convince you that we wrote that " +
                "incantation on human flesh! Their lies never cease to amaze me!",
        )
        chatPlayer(neutral, "Right...")
    }

    private suspend fun Dialogue.abyssLore() {
        chatPlayer(neutral, "Can you tell me more about the Abyss?")
        chatNpc(
            neutral,
            "It is a hard place to describe. We often refer to it as another plane, " +
                "but that isn't quite accurate. If anything, it is more like a plane " +
                "that sits between all other planes.",
        )
        chatPlayer(neutral, "Right... And what does it have to do with runecrafting?")
        chatNpc(
            neutral,
            "In truth, nothing at all. However, it has everything to do with " +
                "teleportation. You see, time and space work differently in the Abyss.",
        )
        chatNpc(
            neutral,
            "For example, you can travel to the Abyss, walk a few steps and then " +
                "exit, only to find yourself somewhere completely different from where " +
                "you entered. You might even find yourself on a different plane.",
        )
        chatNpc(
            neutral,
            "You can also enter the Abyss and spend days there, but on your return, " +
                "only moments have passed.",
        )
        chatNpc(
            neutral,
            "This is why the Abyss is so useful. It can be used as an effective hub " +
                "for teleportation. In fact, all teleportation that we know of uses " +
                "the Abyss, you just don't realise it.",
        )
        chatPlayer(
            neutral,
            "Wait... So when I teleport, I'm actually travelling through the Abyss?",
        )
        chatNpc(
            neutral,
            "In some ways, I suppose you are. Whenever you use a teleport spell, that " +
                "spell is actually travelling through the Abyss and using it to link " +
                "two places together.",
        )
        chatPlayer(neutral, "So did you discover the Abyss?")
        chatNpc(
            neutral,
            "No. Knowledge of the Abyss has existed for a long time, hence it being " +
                "used for teleportation. However, we believe we may be the first to " +
                "have properly gained access in centuries.",
        )
        chatPlayer(neutral, "How did you manage it?")
        chatNpc(
            neutral,
            "By complete accident. One of our initiates was performing a routine " +
                "teleportation experiment when something went wrong. Instead of ending " +
                "up at their destination, they found themselves in the Abyss.",
        )
    }

    private suspend fun Dialogue.groupLore() {
        chatPlayer(neutral, "Can you tell me more about your group?")
        chatNpc(
            neutral,
            "I suppose you have proven yourself trustworthy. We are a group of mages " +
                "in service to Zamorak. Our group is called the Zamorak Magical " +
                "Institute, or Z.M.I. for short.",
        )
        chatNpc(
            neutral,
            "Few actually know of us. Saradominist groups like the Order of Wizards " +
                "hold sway over these lands, so we are forced to work in the shadows. " +
                "However, make no mistake, our power far exceeds theirs.",
        )
        chatPlayer(neutral, "You don't seem to like the Order of Wizards very much.")
        chatNpc(
            neutral,
            "And why would we? Did you know that the Order of Wizards wasn't always a " +
                "Saradominist group? Once they allowed mages of all faiths to study " +
                "with them, but they became greedy.",
        )
        chatPlayer(neutral, "What happened?")
        chatNpc(
            neutral,
            "They started to desire more control. They banned Zamorakian wizards from " +
                "certain areas of study, claiming them to be too dangerous. In " +
                "reality, they just wanted that knowledge for themselves.",
        )
        chatNpc(
            neutral,
            "It all went wrong for them, of course. A Zamorakian wizard made a great " +
                "breakthrough in teleportation magic, but the Saradominists stole his " +
                "research.",
        )
        chatNpc(
            neutral,
            "They used it to perform a ritual, but their lack of understanding caused " +
                "it to go wrong. The entire Wizards' Tower burnt down. Many were " +
                "killed, and years of research was destroyed.",
        )
        chatNpc(
            neutral,
            "Naturally, they blamed the Zamorakians. Claimed we intentionally burnt " +
                "the tower down. After the tower was rebuilt, we were banished from the " +
                "Order of Wizards and forced underground.",
        )
        chatPlayer(neutral, "And that's how the Z.M.I. was formed?")
        chatNpc(neutral, "Exactly.")
    }

    private suspend fun Dialogue.petRat() {
        chatPlayer(
            neutral,
            "Sorry, I just remembered that I have to take my pet rat for a walk.",
        )
        chatNpc(neutral, "What?")
        chatPlayer(neutral, "Yup! Got to go!")
    }

    private fun ProtectedAccess.chargeOrb(): Boolean {
        val slot = inv.indexOfFirst { it?.id == EMPTY_ORB_TYPE.id }
        if (slot < 0) return false
        invReplaceSlot(inv, slot, 1, FULL_ORB_TYPE)
        return true
    }

    private fun ProtectedAccess.openBattleRunes() {
        VarPlayerIntMapSetter.set(player, "varbit.abyssal_miniquest_seen_shop", 1)
        if (stage(player) >= STAGE_COMPLETE) {
            shops.open(
                player,
                "Battle Runes",
                "inv.darkruneshop_uber",
                buyPercentage = 55.0,
                sellPercentage = 100.0,
                changePercentage = 0.2,
            )
            return
        }
        shops.open(
            player,
            "Battle Runes",
            "inv.darkruneshop_crap",
            buyPercentage = 40.0,
            sellPercentage = 130.0,
            changePercentage = 3.0,
        )
    }

    private suspend fun ProtectedAccess.openBattleRunes(npc: Npc) {
        val god = player.wearingGodItem()
        if (god != null) {
            startDialogue(npc) {
                when (god) {
                    "Saradomin" -> chatNpc(neutral, "I don't speak to Saradominist filth.")
                    else -> chatNpc(neutral, "Pathetic Guthixian... Don't bother me.")
                }
            }
            return
        }
        openBattleRunes()
    }

    private suspend fun ProtectedAccess.teleportToAbyssDialogue(npc: Npc) {
        startDialogue(npc) { teleportToAbyss() }
    }

    private suspend fun Dialogue.teleportToAbyss() {
        if (stage(player) < STAGE_COMPLETE) {
            return
        }
        val mage = checkNotNull(npc) { "The Abyss teleport requires the Mage of Zamorak." }
        abyssTeleport.teleport(access, mage)
    }

    private suspend fun ProtectedAccess.destroyScryingOrb(item: String) {
        startDialogue {
            if (
                !choice2(
                    "Yes.",
                    true,
                    "No.",
                    false,
                    title = "Are you sure you want to destroy the scrying orb?",
                )
            ) {
                return@startDialogue
            }
            if (take(item)) {
                access.mes("You destroy the scrying orb.")
                access.mes("You can obtain another from the Mage of Zamorak in Varrock.")
            }
        }
    }

    private suspend fun ProtectedAccess.readAbyssalBook() {
        var spread = 0
        openSpread(spread)
        anim("seq.human_readbook")
        while (true) {
            val input = pauseButton()
            val turned =
                when (input.component) {
                    BOOK_LEFT_PAGE -> spread - 1
                    BOOK_RIGHT_PAGE -> spread + 1
                    else -> return
                }
            if (turned !in BOOK_SPREADS.indices) {
                continue
            }
            val forward = turned > spread
            spread = turned
            openSpread(spread)
            if (forward) {
                anim("seq.human_readbook_turnright")
                spotanim("spotanim.readbook_spotanim_turnright", height = BOOK_SPOTANIM_HEIGHT)
            } else {
                anim("seq.human_readbook_turnleft")
                spotanim("spotanim.readbook_spotanim_turnleft", height = BOOK_SPOTANIM_HEIGHT)
            }
        }
    }

    private fun ProtectedAccess.openSpread(spread: Int) {
        ifOpenMainModal("interface.book")
        ifSetText("component.book:title", ABYSSAL_BOOK_ROW.title)
        ifSetEvents(BOOK_LEFT_PAGE, -1..-1, IfEvent.PauseButton)
        ifSetEvents(BOOK_RIGHT_PAGE, -1..-1, IfEvent.PauseButton)
        val (left, right) = BOOK_SPREADS[spread]
        for (line in 1..BOOK_LINES_PER_PAGE) {
            ifSetText("component.book:page_left_text_$line", left.getOrElse(line - 1) { "" })
            ifSetText("component.book:page_right_text_$line", right.getOrElse(line - 1) { "" })
        }
        ifSetText("component.book:page_left_number", (spread * 2 + 1).toString())
        ifSetText("component.book:page_right_number", (spread * 2 + 2).toString())
        ifSetHide(BOOK_LEFT_PAGE, spread == 0)
        ifSetHide(BOOK_RIGHT_PAGE, spread == BOOK_SPREADS.lastIndex)
    }

    private fun hasRuneMysteries(player: Player): Boolean =
        QuestRequirements.hasCompleted(player, "quest_runemysteries")

    private companion object {
        const val STAGE_NOT_STARTED = 0
        const val STAGE_MEET_IN_VARROCK = 1
        const val STAGE_COLLECTING = 2
        const val STAGE_READY = 3
        const val STAGE_COMPLETE = 4

        const val WILDERNESS_MAGE = "npc.rcu_zammy_mage1"
        const val WILDERNESS_MAGE_A = "npc.rcu_zammy_mage1a"
        const val WILDERNESS_MAGE_B = "npc.rcu_zammy_mage1b"

        const val SCRYING_ORB_EMPTY = "obj.scrying_orb_empty"
        const val SCRYING_ORB_FULL = "obj.scrying_orb_full"
        const val ABYSSAL_BOOK = "obj.rcu_instruction_book"
        const val SMALL_POUCH = "obj.rcu_pouch_small"

        const val REWARD_VARBIT = "varbit.abyssal_miniquest_reward"
        const val RECONSIDER_VARBIT = "varbit.abyssal_miniquest_reconsider"

        const val LOST_ORB_GREETING =
            "You again. Have you managed to use that scrying orb to obtain the " +
                "information I need?"

        val COMPLETION_ITEMS = listOf(ABYSSAL_BOOK, SMALL_POUCH)

        val EMPTY_ORB_TYPE: ItemServerType by lazy {
            requireNotNull(ServerCacheManager.getItem(SCRYING_ORB_EMPTY.asRSCM(RSCMType.OBJ)))
        }
        val FULL_ORB_TYPE: ItemServerType by lazy {
            requireNotNull(ServerCacheManager.getItem(SCRYING_ORB_FULL.asRSCM(RSCMType.OBJ)))
        }

        const val BOOK_LINES_PER_PAGE = 15
        const val BOOK_SPOTANIM_HEIGHT = 92
        const val BOOK_LEFT_PAGE = "component.book:page_left_button"
        const val BOOK_RIGHT_PAGE = "component.book:page_right_button"

        val ABYSSAL_BOOK_ROW: BooksRow by lazy { BooksRow.getRow("dbrow.book_abyssal") }

        val BOOK_SPREADS: List<Pair<List<String>, List<String>>> by lazy {
            val pages = ABYSSAL_BOOK_ROW.pages.map { it.split("<br>") }
            pages.chunked(2).map { pair -> pair[0] to pair.getOrElse(1) { emptyList() } }
        }
    }
}
