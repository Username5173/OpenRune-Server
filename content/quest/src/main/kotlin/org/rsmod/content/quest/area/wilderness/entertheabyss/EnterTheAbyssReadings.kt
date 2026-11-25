package org.rsmod.content.quest.area.wilderness.entertheabyss

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.content.quest.manager.Quest
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player

/**
 * Records a rune essence mine teleport for the Enter the Abyss scrying orb.
 *
 * The cache keeps the five possible readings in the `rcu_essencespot_*` varbits of
 * `varp.abyssal_warp`, separate from the miniquest stage in `varp.abyssal_miniquest`.
 */
public object EnterTheAbyssReadings {
    private const val MINIQUEST_STAGE = "varp.abyssal_miniquest"
    private const val COLLECTING_STAGE = 2
    private const val READY_STAGE = 3
    private const val REQUIRED_READINGS = 3

    private const val EMPTY_ORB = "obj.scrying_orb_empty"
    private const val FULL_ORB = "obj.scrying_orb_full"

    private val EMPTY_ORB_TYPE: ItemServerType by lazy {
        requireNotNull(ServerCacheManager.getItem(EMPTY_ORB.asRSCM(RSCMType.OBJ)))
    }
    private val FULL_ORB_TYPE: ItemServerType by lazy {
        requireNotNull(ServerCacheManager.getItem(FULL_ORB.asRSCM(RSCMType.OBJ)))
    }

    private val SOURCES: Map<Int, String> =
        mapOf(
            "npc.aubury".asRSCM(RSCMType.NPC) to "varbit.rcu_essencespot_aubury",
            "npc.head_wizard".asRSCM(RSCMType.NPC) to "varbit.rcu_essencespot_wizardstower",
            "npc.ardounge_wizard".asRSCM(RSCMType.NPC) to "varbit.rcu_essencespot_cromperty",
            "npc.gnome_brimstail".asRSCM(RSCMType.NPC) to "varbit.rcu_essencespot_brimstail",
            "npc.guild_wizard".asRSCM(RSCMType.NPC) to "varbit.rcu_essencespot_wizardsguild",
        )

    private val SPOT_VARBITS: List<String> =
        listOf(
            "varbit.rcu_essencespot_wizardstower",
            "varbit.rcu_essencespot_aubury",
            "varbit.rcu_essencespot_cromperty",
            "varbit.rcu_essencespot_brimstail",
            "varbit.rcu_essencespot_wizardsguild",
        )

    public fun readingCount(player: Player): Int = SPOT_VARBITS.count { player.vars[it] == 1 }

    public fun record(access: ProtectedAccess, teleporter: Npc) {
        val player = access.player
        if (player.vars[MINIQUEST_STAGE] != COLLECTING_STAGE) return
        if (!player.inv.contains(EMPTY_ORB)) return

        val spot = SOURCES[teleporter.type.id] ?: return
        if (player.vars[spot] != 0) return

        VarPlayerIntMapSetter.set(player, spot, 1)
        if (SPOT_VARBITS.count { player.vars[it] == 1 } < REQUIRED_READINGS) return

        chargeOrb(access)
        Quest.get("miniquest_entertheabyss")?.setQuestStage(access, READY_STAGE)
    }

    private fun chargeOrb(access: ProtectedAccess) {
        val inventory = access.inv
        val slot = inventory.indexOfFirst { it?.id == EMPTY_ORB_TYPE.id }
        if (slot < 0) return
        access.invReplaceSlot(inventory, slot, 1, FULL_ORB_TYPE)
    }
}
