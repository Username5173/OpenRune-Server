package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.aconverted.SynthType
import jakarta.inject.Inject
import java.util.Locale
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.baseRunecraftingLvl
import org.rsmod.api.random.GameRandom
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.api.script.onOpLoc3
import org.rsmod.api.script.onOpLocU
import org.rsmod.content.interfaces.collectionlog.CollectionLog
import org.rsmod.content.minigames.gotr.gotrBookObtained
import org.rsmod.content.minigames.gotr.gotrCatalyticPoints
import org.rsmod.content.minigames.gotr.gotrElementalPoints
import org.rsmod.content.minigames.gotr.gotrTotalSearches
import org.rsmod.content.minigames.gotr.gotrUnlockedNeedle
import org.rsmod.content.other.pets.PetRewards
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrRewardRiftScript
@Inject
constructor(
    private val random: GameRandom,
    private val petRewards: PetRewards,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(REWARD_RIFT) { search() }
        onOpLoc2(REWARD_RIFT) { check() }
        onOpLoc3(REWARD_RIFT) { bigSearch() }
        onOpLocU(REWARD_RIFT, PEARL) { sacrificePearls(it.invSlot) }
        onOpLocU(REWARD_RIFT, NEEDLE) { makeAbyssalNeedle(it.invSlot) }
    }

    private suspend fun ProtectedAccess.check() {
        val elemental = player.gotrElementalPoints
        val catalytic = player.gotrCatalyticPoints
        val searches = minOf(elemental, catalytic)
        mesbox(
            "You have ${format(catalytic)} catalytic energy and ${format(elemental)} elemental " +
                "energy. You can use them to search the rift ${format(searches)} times. You have " +
                "searched the rift ${format(player.gotrTotalSearches)} times."
        )
    }

    private suspend fun ProtectedAccess.search() {
        if (!canSearch()) {
            mesbox(NOTHING)
            return
        }
        anim(SEARCH_ANIM)
        while (true) {
            delay(SEARCH_TICKS)
            anim(SEARCH_ANIM)
            if (searchOnce() != SearchResult.SUCCESS) {
                return
            }
            soundSynth(SynthType(LOOT_SOUND))
            if (!canSearch()) {
                mesbox(EMPTIED)
                return
            }
        }
    }

    private suspend fun ProtectedAccess.bigSearch() {
        if (!canSearch()) {
            mesbox(NOTHING)
            return
        }
        anim(SEARCH_ANIM)
        delay(SEARCH_TICKS)
        var searched = 0
        var full = false
        while (searched < BIG_SEARCH) {
            when (searchOnce()) {
                SearchResult.SUCCESS -> searched++
                SearchResult.NO_SPACE -> {
                    full = true
                    break
                }
                SearchResult.NO_POINTS -> break
            }
        }
        if (searched > 0) {
            soundSynth(SynthType(LOOT_SOUND))
        }
        when {
            full -> Unit
            !canSearch() -> mesbox(EMPTIED)
            searched == BIG_SEARCH -> {
                mes("You can find ${format(searchesLeft())} more rewards in the rift.")
            }
        }
    }

    private suspend fun ProtectedAccess.sacrificePearls(slot: Int) {
        val held = inv[slot]?.takeIf { it.id == PEARL_ID }?.count ?: 0
        if (held < PEARL_SEARCH_COST) {
            mes("You need $PEARL_SEARCH_COST abyssal pearls to search the rift with them.")
            return
        }
        anim(SEARCH_ANIM)
        delay(SEARCH_TICKS)
        if (searchOnce(slot) != SearchResult.SUCCESS) {
            return
        }
        soundSynth(SynthType(LOOT_SOUND))
        if (canSearch()) {
            mes("You can find ${format(searchesLeft())} more rewards in the rift.")
        }
    }

    private fun ProtectedAccess.makeAbyssalNeedle(slot: Int) {
        val needle = inv[slot]?.takeIf { it.id == NEEDLE_ID } ?: return
        val txn = player.invTransaction(inv, autoCommit = false) {
            val inventory = select(inv)
            delete(inventory, NEEDLE_ID, 1)
            add(inventory, ABYSSAL_NEEDLE_ID, 1)
        }
        if (!txn.success) {
            return
        }
        txn.commitAll()
        player.gotrUnlockedNeedle = true
        CollectionLog.grant(player, ABYSSAL_NEEDLE)
    }

    private suspend fun ProtectedAccess.searchOnce(pearlSlot: Int? = null): SearchResult {
        if (pearlSlot == null && !canSearch()) {
            return SearchResult.NO_POINTS
        }
        if (pearlSlot != null && (inv[pearlSlot]?.count ?: 0) < PEARL_SEARCH_COST) {
            return SearchResult.NO_POINTS
        }
        val rewards = rollRewards()
        if (slotsNeeded(rewards) > inv.freeSpace()) {
            mesbox(SPACE)
            return SearchResult.NO_SPACE
        }
        val txn = player.invTransaction(inv, autoCommit = false) {
            val inventory = select(inv)
            if (pearlSlot != null) {
                delete(inventory, PEARL_ID, PEARL_SEARCH_COST)
            }
            for (reward in rewards) {
                add(inventory, reward.obj.asRSCM(RSCMType.OBJ), reward.count)
            }
        }
        if (!txn.success) {
            mesbox(SPACE)
            return SearchResult.NO_SPACE
        }
        for (reward in rewards) {
            spam(lootLine(reward))
            CollectionLog.grant(player, baseObjId(reward.obj), reward.count)
            markOnce(reward)
        }
        txn.commitAll()
        if (pearlSlot == null) {
            player.gotrElementalPoints = (player.gotrElementalPoints - 1).coerceAtLeast(0)
            player.gotrCatalyticPoints = (player.gotrCatalyticPoints - 1).coerceAtLeast(0)
        }
        player.gotrTotalSearches = (player.gotrTotalSearches + 1).coerceAtMost(MAX_SEARCHES)
        if (random.of(PET_CHANCE) == 0) {
            petRewards.give(player, PET)
        }
        return SearchResult.SUCCESS
    }

    private fun ProtectedAccess.rollRewards(): List<Reward> =
        buildList {
            rareReward()?.let(::add)
            add(mainReward())
        }

    private fun ProtectedAccess.rareReward(): Reward? {
        if (!player.gotrBookObtained && !CollectionLog.hasObtained(player, BOOK)) {
            if (random.of(BOOK_CHANCE) == 0) {
                return Reward(BOOK, 1, OnceReward.BOOK)
            }
        }
        if (random.of(CATALYTIC_TALISMAN_CHANCE) == 0) {
            return Reward(CATALYTIC_TALISMAN, 1)
        }
        if (!player.gotrUnlockedNeedle && !CollectionLog.hasObtained(player, ABYSSAL_NEEDLE)) {
            if (random.of(ABYSSAL_NEEDLE_CHANCE) == 0) {
                return Reward(ABYSSAL_NEEDLE, 1, OnceReward.NEEDLE)
            }
        }
        if (random.of(LANTERN_CHANCE) == 0) {
            return Reward(LANTERN, 1)
        }
        for (dye in DYES) {
            if (random.of(DYE_CHANCE) == 0) {
                return Reward(dye, 1)
            }
        }
        return null
    }

    private fun ProtectedAccess.mainReward(): Reward {
        val missingPouches = POUCHES.filterNot { owns(it) }
        val entries =
            if (missingPouches.isEmpty()) {
                MAIN_TABLE.filter { it.table != MainTable.POUCH }
            } else {
                MAIN_TABLE
            }
        val total = entries.sumOf { it.weight }
        var roll = random.of(total)
        for (entry in entries) {
            roll -= entry.weight
            if (roll < 0) {
                return resolve(entry, missingPouches)
            }
        }
        return resolve(entries.last(), missingPouches)
    }

    private fun ProtectedAccess.resolve(entry: MainEntry, missingPouches: List<String>): Reward =
        when (entry.table) {
            MainTable.POUCH -> Reward(missingPouches.first(), 1)
            MainTable.TALISMAN -> talismanReward()
            MainTable.ITEM -> Reward(entry.obj, runeAmount(entry))
        }

    private fun ProtectedAccess.talismanReward(): Reward {
        val total = TALISMANS.sumOf { it.weight }
        var roll = random.of(total)
        for (entry in TALISMANS) {
            roll -= entry.weight
            if (roll < 0) {
                val obj =
                    if (entry.quest != null && !QuestRequirements.hasCompleted(player, entry.quest)) {
                        "obj.cert_air_talisman"
                    } else {
                        entry.obj
                    }
                return Reward(obj, 1)
            }
        }
        return Reward("obj.cert_air_talisman", 1)
    }

    private fun ProtectedAccess.runeAmount(entry: MainEntry): Int {
        val amount = random.of(entry.amount)
        if (player.baseRunecraftingLvl >= entry.level) {
            return amount
        }
        return maxOf(1, amount / 3)
    }

    private fun ProtectedAccess.slotsNeeded(rewards: List<Reward>): Int =
        rewards.count { reward ->
            val type = ServerCacheManager.getItem(reward.obj.asRSCM(RSCMType.OBJ))
            type == null || !type.stackable || !inv.contains(type)
        }

    private fun ProtectedAccess.owns(obj: String): Boolean {
        val type = ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ)) ?: return false
        return inv.contains(type) || worn.contains(type) || bank.contains(type)
    }

    private fun ProtectedAccess.markOnce(reward: Reward) {
        when (reward.once) {
            OnceReward.BOOK -> player.gotrBookObtained = true
            OnceReward.NEEDLE -> player.gotrUnlockedNeedle = true
            null -> Unit
        }
    }

    private fun ProtectedAccess.lootLine(reward: Reward): String {
        val type = ServerCacheManager.getItem(reward.obj.asRSCM(RSCMType.OBJ))
        val base =
            type?.certlink?.takeIf { it != 0 }?.let { ServerCacheManager.getItem(it) } ?: type
        val name = base?.name ?: "item"
        return if (reward.count == 1) {
            "You found some loot: $name"
        } else {
            "You found some loot: ${reward.count} x $name"
        }
    }

    private fun baseObjId(obj: String): Int {
        val type = ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ))
        return type?.certlink?.takeIf { it != 0 } ?: obj.asRSCM(RSCMType.OBJ)
    }

    private fun ProtectedAccess.canSearch(): Boolean = searchesLeft() > 0

    private fun ProtectedAccess.searchesLeft(): Int =
        minOf(player.gotrElementalPoints, player.gotrCatalyticPoints)

    private fun format(value: Int): String = "%,d".format(Locale.UK, value)

    private enum class SearchResult {
        SUCCESS,
        NO_POINTS,
        NO_SPACE,
    }

    private enum class OnceReward {
        BOOK,
        NEEDLE,
    }

    private enum class MainTable {
        ITEM,
        POUCH,
        TALISMAN,
    }

    private data class Reward(val obj: String, val count: Int, val once: OnceReward? = null)

    private data class TalismanEntry(val obj: String, val weight: Int, val quest: String? = null)

    private data class MainEntry(
        val obj: String,
        val weight: Int,
        val amount: IntRange = 1..1,
        val level: Int = 0,
        val table: MainTable = MainTable.ITEM,
    )

    private companion object {
        const val REWARD_RIFT = "loc.gotr_reward_rift"
        const val PEARL = "obj.abyssal_pearl"
        const val NEEDLE = "obj.needle"
        const val ABYSSAL_NEEDLE = "obj.abyssal_needle"
        const val BOOK = "obj.gotr_book"
        const val CATALYTIC_TALISMAN = "obj.catalytic_talisman"
        const val LANTERN = "obj.abyssal_lantern"
        const val PET = "obj.abyssalpet"
        const val SEARCH_ANIM = "seq.picking_low_shorter"
        const val NOTHING = "There doesn't seem to be anything in the rift for you."
        const val EMPTIED = "There doesn't seem to be anything else in the rift for you."
        const val SPACE = "You'll need two free inventory spaces to keep searching the rift."
        const val SEARCH_TICKS = 3
        const val BIG_SEARCH = 5
        const val LOOT_SOUND = 2581
        const val PEARL_SEARCH_COST = 25
        const val MAX_SEARCHES = 65_535
        const val BOOK_CHANCE = 20
        const val CATALYTIC_TALISMAN_CHANCE = 200
        const val ABYSSAL_NEEDLE_CHANCE = 300
        const val LANTERN_CHANCE = 700
        const val DYE_CHANCE = 1_200
        const val PET_CHANCE = 4_000
        val PEARL_ID = PEARL.asRSCM(RSCMType.OBJ)
        val NEEDLE_ID = NEEDLE.asRSCM(RSCMType.OBJ)
        val ABYSSAL_NEEDLE_ID = ABYSSAL_NEEDLE.asRSCM(RSCMType.OBJ)

        val DYES =
            listOf("obj.abyssal_red_dye", "obj.abyssal_green_dye", "obj.abyssal_blue_dye")

        val POUCHES =
            listOf(
                "obj.rcu_pouch_small",
                "obj.rcu_pouch_medium",
                "obj.rcu_pouch_large",
                "obj.rcu_pouch_giant",
            )

        val TALISMANS =
            listOf(
                TalismanEntry("obj.cert_air_talisman", 48),
                TalismanEntry("obj.cert_water_talisman", 48),
                TalismanEntry("obj.cert_earth_talisman", 48),
                TalismanEntry("obj.cert_fire_talisman", 48),
                TalismanEntry("obj.cert_mind_talisman", 64),
                TalismanEntry("obj.cert_body_talisman", 64),
                TalismanEntry("obj.cert_chaos_talisman", 64),
                TalismanEntry("obj.cert_cosmic_talisman", 64),
                TalismanEntry("obj.cert_nature_talisman", 64),
                TalismanEntry("obj.elemental_talisman", 16),
                TalismanEntry("obj.law_talisman", 16, "quest_trollstronghold"),
                TalismanEntry("obj.cert_death_talisman", 16, "quest_mourning2"),
            )

        val MAIN_TABLE =
            listOf(
                MainEntry("", 15, table = MainTable.POUCH),
                MainEntry("obj.airrune", 4, 400..500, 1),
                MainEntry("obj.waterrune", 4, 400..500, 5),
                MainEntry("obj.earthrune", 4, 400..500, 9),
                MainEntry("obj.firerune", 4, 400..500, 14),
                MainEntry("obj.mindrune", 4, 250..400, 2),
                MainEntry("obj.bodyrune", 4, 80..150, 20),
                MainEntry("obj.chaosrune", 10, 61..150, 35),
                MainEntry("obj.cosmicrune", 10, 20..30, 27),
                MainEntry("obj.naturerune", 10, 28..150, 44),
                MainEntry("obj.lawrune", 10, 5..120, 54),
                MainEntry("obj.deathrune", 10, 5..120, 65),
                MainEntry("obj.bloodrune", 10, 5..120, 77),
                MainEntry("", 16, table = MainTable.TALISMAN),
                MainEntry("obj.abyssal_pearl", 18, 14..16),
                MainEntry("obj.gotr_intricate_pouch", 5),
                MainEntry("obj.abyssal_ashes", 1),
                MainEntry(NEEDLE, 1),
            )
    }
}
