package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.invtx.invAddOrDrop
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.api.script.onOpLoc3
import org.rsmod.content.interfaces.collectionlog.CollectionLog
import org.rsmod.content.minigames.gotr.gotrCatalyticPoints
import org.rsmod.content.minigames.gotr.gotrElementalPoints
import org.rsmod.content.minigames.gotr.gotrTotalSearches
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrRewardRiftScript
@Inject
constructor(private val random: GameRandom, private val repo: ObjRepository) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(REWARD_RIFT) { search(1) }
        onOpLoc2(REWARD_RIFT) { check() }
        onOpLoc3(REWARD_RIFT) { search(5) }
    }

    private fun ProtectedAccess.check() {
        val elemental = player.gotrElementalPoints
        val catalytic = player.gotrCatalyticPoints
        val searches = minOf(elemental, catalytic)
        mes(
            "You have $catalytic catalytic energy and $elemental elemental energy. You can use " +
                "them to search the rift $searches times. You have searched the rift " +
                "${player.gotrTotalSearches} times."
        )
    }

    private fun ProtectedAccess.search(attempts: Int) {
        val elemental = player.gotrElementalPoints
        val catalytic = player.gotrCatalyticPoints
        val available = minOf(elemental, catalytic)
        if (available <= 0) {
            mes("There doesn't seem to be anything in the rift for you.")
            return
        }
        val rolls = minOf(attempts, available)
        var remainingElemental = elemental
        var remainingCatalytic = catalytic
        repeat(rolls) {
            remainingElemental--
            remainingCatalytic--
            player.gotrElementalPoints = remainingElemental
            player.gotrCatalyticPoints = remainingCatalytic
            rollRewards()
        }
        player.gotrTotalSearches = (player.gotrTotalSearches + rolls).coerceAtMost(MAX_SEARCHES)
        val remaining = minOf(remainingElemental, remainingCatalytic)
        mes("You can find $remaining more rewards in the rift.")
    }

    private fun ProtectedAccess.rollRewards() {
        rollRare()
        rollMain()
    }

    private fun ProtectedAccess.rollMain() {
        val roll = random.of(MAIN_TOTAL)
        var cursor = 0
        fun next(weight: Int): Boolean {
            cursor += weight
            return roll < cursor
        }
        when {
            next(4) -> giveRune("obj.airrune", 400..500)
            next(4) -> giveRune("obj.waterrune", 400..500)
            next(4) -> giveRune("obj.earthrune", 400..500)
            next(4) -> giveRune("obj.firerune", 400..500)
            next(4) -> giveRune("obj.mindrune", 250..400)
            next(4) -> giveRune("obj.bodyrune", 80..150)
            next(10) -> giveRune("obj.chaosrune", 61..150)
            next(10) -> giveRune("obj.cosmicrune", 20..30)
            next(10) -> giveRune("obj.naturerune", 28..150)
            next(10) -> giveRune("obj.lawrune", 5..120)
            next(10) -> giveRune("obj.deathrune", 5..120)
            next(10) -> giveRune("obj.bloodrune", 5..120)
            next(15) -> givePouch()
            next(16) -> giveTalisman()
            next(18) -> give("obj.abyssal_pearl", random.of(14, 16))
            next(5) -> {
                give("obj.gotr_intricate_pouch", 1)
                rollIntricateSpecial()
            }
            next(1) -> give("obj.abyssal_ashes", 1)
            next(1) -> give("obj.abyssal_needle", 1)
        }
    }

    private fun ProtectedAccess.rollRare() {
        if (random.of(200) == 0) {
            give("obj.catalytic_talisman", 1)
        }
        if (!CollectionLog.hasObtained(player, "obj.abyssal_needle") && random.of(300) == 0) {
            give("obj.abyssal_needle", 1)
        }
        if (random.of(700) == 0) {
            give("obj.abyssal_lantern_normal", 1)
        }
        if (random.of(400) == 0) {
            give(random.pick(DYES), 1)
        }
        if (random.of(4000) == 0) {
            give(PET, 1)
        }
    }

    private fun ProtectedAccess.rollIntricateSpecial() {
        if (random.of(200) == 0) {
            give("obj.blood_essence_inactive", 1)
        }
        if (!CollectionLog.hasObtained(player, "obj.gotr_tarnished_locket") && random.of(40) == 0) {
            give("obj.gotr_tarnished_locket", 1)
        }
        if (!CollectionLog.hasObtained(player, "obj.gotr_lost_bag") && random.of(60) == 0) {
            give("obj.gotr_lost_bag", 1)
        }
    }

    private fun ProtectedAccess.giveRune(rune: String, amount: IntRange) {
        give(rune, random.of(amount))
    }

    private fun ProtectedAccess.givePouch() {
        give(random.pick(POUCHES), 1)
    }

    private fun ProtectedAccess.giveTalisman() {
        val roll = random.of(TALISMAN_TOTAL)
        var cursor = 0
        fun next(weight: Int): Boolean {
            cursor += weight
            return roll < cursor
        }
        val talisman =
            when {
                next(48) -> "obj.air_talisman"
                next(48) -> "obj.water_talisman"
                next(48) -> "obj.earth_talisman"
                next(48) -> "obj.fire_talisman"
                next(64) -> "obj.mind_talisman"
                next(64) -> "obj.body_talisman"
                next(64) -> "obj.chaos_talisman"
                next(64) -> "obj.cosmic_talisman"
                next(64) -> "obj.nature_talisman"
                next(16) -> "obj.elemental_talisman"
                next(16) -> "obj.law_talisman"
                next(16) -> "obj.death_talisman"
                else -> return
            }
        give(talisman, 1)
    }

    private fun ProtectedAccess.give(obj: String, count: Int) {
        CollectionLog.grant(player, obj, count)
        if (!player.invAddOrDrop(repo, obj, count)) {
            return
        }
        val name = ServerCacheManager.getItem(obj.asRSCM(RSCMType.OBJ))?.name ?: obj
        mes("You found some loot: $count x $name.")
    }

    private companion object {
        const val REWARD_RIFT = "loc.gotr_reward_rift"
        const val MAIN_TOTAL = 140
        const val TALISMAN_TOTAL = 560
        const val MAX_SEARCHES = 65_535
        const val PET = "obj.skillpetrunecrafting_gotr"

        val DYES =
            listOf("obj.abyssal_red_dye", "obj.abyssal_green_dye", "obj.abyssal_blue_dye")

        val POUCHES =
            listOf(
                "obj.rcu_pouch_small",
                "obj.rcu_pouch_medium",
                "obj.rcu_pouch_large",
                "obj.rcu_pouch_giant",
            )
    }
}
