package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc3
import org.rsmod.content.interfaces.omnishop.openOmnishop
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrTempleSuppliesScript @Inject constructor() : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc3(FELIX) { openShop() }
    }

    private fun ProtectedAccess.openShop() {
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
        openOmnishop("dbrow.gotr_reward_shop_$suffix")
    }

    private companion object {
        const val FELIX = "npc.gotr_reward_trader"
    }
}
