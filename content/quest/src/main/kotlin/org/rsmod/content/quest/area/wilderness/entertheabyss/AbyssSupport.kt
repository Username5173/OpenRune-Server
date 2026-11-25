package org.rsmod.content.quest.area.wilderness.entertheabyss

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.config.refs.params
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.righthand
import org.rsmod.api.player.stat.miningLvl
import org.rsmod.api.player.stat.woodcuttingLvl
import org.rsmod.game.type.getInvObj

/** The best axe the player carries or wields and has the Woodcutting level to use. */
internal fun ProtectedAccess.bestAxe(): ItemServerType? =
    bestTool("content.woodcutting_axe", player.woodcuttingLvl)

/** The best pickaxe the player carries or wields and has the Mining level to use. */
internal fun ProtectedAccess.bestPickaxe(): ItemServerType? =
    bestTool("content.mining_pickaxe", player.miningLvl)

private fun ProtectedAccess.bestTool(content: String, level: Int): ItemServerType? {
    val carried = inv.filterNotNull { true } + listOfNotNull(player.righthand)
    return carried
        .map { getInvObj(it) }
        .filter { it.isContentType(content) && level >= (it.paramOrNull(params.levelrequire) ?: 1) }
        .maxByOrNull { it.paramOrNull(params.levelrequire) ?: 1 }
}

/** The animation a tool plays when used, or [fallback] for tools without one. */
internal fun toolAnim(tool: ItemServerType, fallback: String): String {
    val seq = tool.paramOrNull(params.skill_anim) ?: return fallback
    return RSCM.getReverseMapping(RSCMType.SEQ, seq.id)
}
