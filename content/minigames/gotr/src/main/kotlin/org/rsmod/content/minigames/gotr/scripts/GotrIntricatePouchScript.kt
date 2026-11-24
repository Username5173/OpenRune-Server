package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import java.util.Locale
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.random.GameRandom
import org.rsmod.api.script.onOpHeld1
import org.rsmod.api.script.onOpHeld2
import org.rsmod.content.interfaces.collectionlog.CollectionLog
import org.rsmod.content.minigames.gotr.gotrBagObtained
import org.rsmod.content.minigames.gotr.gotrLocketObtained
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrIntricatePouchScript
@Inject
constructor(private val random: GameRandom) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpHeld1(POUCH) { open(it.slot) }
        onOpHeld2(POUCH) { open(it.slot) }
    }

    private suspend fun ProtectedAccess.open(slot: Int) {
        if (inv.freeSpace() < FREE_SLOTS) {
            mesbox("You need at least two free inventory spaces to open this pouch.")
            return
        }
        inv[slot]?.takeIf { it.id == POUCH_ID } ?: return
        val rewards = roll()
        val txn = player.invTransaction(inv, autoCommit = false) {
            val inventory = select(inv)
            delete(inventory, POUCH_ID, 1)
            for (reward in rewards) {
                add(inventory, reward.obj.asRSCM(RSCMType.OBJ), reward.count)
            }
        }
        if (!txn.success) {
            return
        }
        for (reward in rewards) {
            spam(lootLine(reward))
            CollectionLog.grant(player, baseObjId(reward.obj), reward.count)
            markOnce(reward)
        }
        txn.commitAll()
        objbox(rewards.first().obj, "You open the intricate pouch and find something inside!")
    }

    private fun ProtectedAccess.roll(): List<Reward> =
        buildList {
            preRoll()?.let(::add) ?: add(mainRoll())
            if (random.of(TERTIARY_CHANCE) == 0) {
                add(Reward(TRAIL_CLUE, 1))
            }
        }

    private fun ProtectedAccess.preRoll(): Reward? {
        if (random.of(BLOOD_ESSENCE_CHANCE) == 0) {
            return Reward(BLOOD_ESSENCE, 1)
        }
        if (random.of(GENILAMP_CHANCE) == 0) {
            return Reward(GENILAMP, 1)
        }
        if (!hasOnce(LOCKET, OnceReward.LOCKET)) {
            if (random.of(LOCKET_CHANCE) == 0) {
                return Reward(LOCKET, 1, OnceReward.LOCKET)
            }
        }
        if (!hasOnce(BAG, OnceReward.BAG)) {
            if (random.of(BAG_CHANCE) == 0) {
                return Reward(BAG, 1, OnceReward.BAG)
            }
        }
        return null
    }

    private fun mainRoll(): Reward {
        val total = MAIN_TABLE.sumOf { it.weight }
        var roll = random.of(total)
        for (entry in MAIN_TABLE) {
            roll -= entry.weight
            if (roll < 0) {
                return Reward(entry.obj, random.of(entry.amount))
            }
        }
        val last = MAIN_TABLE.last()
        return Reward(last.obj, random.of(last.amount))
    }

    private fun ProtectedAccess.hasOnce(obj: String, once: OnceReward): Boolean =
        when (once) {
            OnceReward.LOCKET -> player.gotrLocketObtained
            OnceReward.BAG -> player.gotrBagObtained
        } || CollectionLog.hasObtained(player, obj)

    private fun ProtectedAccess.markOnce(reward: Reward) {
        when (reward.once) {
            OnceReward.LOCKET -> player.gotrLocketObtained = true
            OnceReward.BAG -> player.gotrBagObtained = true
            null -> Unit
        }
    }

    private fun lootLine(reward: Reward): String {
        val type = ServerCacheManager.getItem(reward.obj.asRSCM(RSCMType.OBJ))
        val base =
            type?.certlink?.takeIf { it != 0 }?.let { ServerCacheManager.getItem(it) } ?: type
        val name = base?.name ?: "item"
        return if (reward.count == 1) {
            "You found some loot: $name"
        } else {
            "You found some loot: ${"%,d".format(Locale.UK, reward.count)} x $name"
        }
    }

    private fun baseObjId(obj: String): Int {
        val type = ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ))
        return type?.certlink?.takeIf { it != 0 } ?: obj.asRSCM(RSCMType.OBJ)
    }

    private enum class OnceReward {
        LOCKET,
        BAG,
    }

    private data class Reward(val obj: String, val count: Int, val once: OnceReward? = null)

    private data class MainEntry(val obj: String, val weight: Int, val amount: IntRange = 1..1)

    private companion object {
        const val POUCH = "obj.gotr_intricate_pouch"
        const val BLOOD_ESSENCE = "obj.blood_essence_inactive"
        const val GENILAMP = "obj.macro_genilamp"
        const val LOCKET = "obj.gotr_tarnished_locket"
        const val BAG = "obj.gotr_lost_bag"
        const val TRAIL_CLUE = "obj.trail_clue_hard_map001"
        const val FREE_SLOTS = 2
        const val BLOOD_ESSENCE_CHANCE = 200
        const val GENILAMP_CHANCE = 15
        const val LOCKET_CHANCE = 40
        const val BAG_CHANCE = 60
        const val TERTIARY_CHANCE = 10
        val POUCH_ID = POUCH.asRSCM(RSCMType.OBJ)

        val MAIN_TABLE =
            listOf(
                MainEntry("obj.astralrune", 5, 150..200),
                MainEntry("obj.bloodrune", 5, 150..200),
                MainEntry("obj.chaosrune", 5, 200..300),
                MainEntry("obj.cosmicrune", 5, 200..300),
                MainEntry("obj.deathrune", 5, 150..200),
                MainEntry("obj.lawrune", 5, 200..250),
                MainEntry("obj.naturerune", 5, 200..300),
                MainEntry("obj.soulrune", 5, 150..200),
                MainEntry("obj.dragonshield_a", 1),
                MainEntry("obj.dragon_spear", 1),
                MainEntry("obj.crystal_key", 1),
                MainEntry("obj.dragon_med_helm", 1),
                MainEntry("obj.cert_blankrune_high", 1, 500..1000),
            )
    }
}
