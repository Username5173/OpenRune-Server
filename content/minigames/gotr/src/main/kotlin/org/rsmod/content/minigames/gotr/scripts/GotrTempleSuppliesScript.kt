package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.shops.Shops
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.game.entity.Npc
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrTempleSuppliesScript @Inject constructor(private val shops: Shops) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc3(FELIX) { openShop(it.npc) }
    }

    private fun ProtectedAccess.openShop(npc: Npc) {
        val lawCompleted = QuestRequirements.hasCompleted(player, "quest_trollstronghold")
        val deathCompleted = QuestRequirements.hasCompleted(player, "quest_mourning2")
        val bloodCompleted = QuestRequirements.hasCompleted(player, "quest_sinsofthefather")
        val suffix =
            when {
                lawCompleted && deathCompleted && bloodCompleted -> "all"
                lawCompleted && deathCompleted -> "law_death"
                lawCompleted && bloodCompleted -> "law_blood"
                deathCompleted && bloodCompleted -> "death_blood"
                lawCompleted -> "law"
                deathCompleted -> "death"
                bloodCompleted -> "blood"
                else -> "none"
            }
        shops.open(player, npc, "Temple Supplies", "inv.gotr_reward_shop_$suffix", PEARL_CURRENCY)
    }

    private companion object {
        const val FELIX = "npc.gotr_reward_trader"
        const val PEARL_CURRENCY = "currency.abyssal_pearl"
    }
}
