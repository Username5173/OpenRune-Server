package org.rsmod.content.bosses.kalphitequeen

import dev.openrune.ServerCacheManager
import jakarta.inject.Inject
import org.rsmod.api.death.NpcDeathKillContext
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.api.droptable.DropRollItem
import org.rsmod.api.player.events.LootSource
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.player.vars.boolVarp
import org.rsmod.content.drops.LootDelivery
import org.rsmod.game.entity.Player
import org.rsmod.plugin.module.PluginModule

// OSRS Kalphite Queen killcount varp. The cache dump has no gameval symbol for it.
internal const val KQ_KILLCOUNT_VARP_ID = 1516
internal const val KQ_TATTERED_HEAD_KILL = 256

internal fun shouldGrantTatteredHead(kills: Int, alreadyClaimed: Boolean): Boolean =
    !alreadyClaimed && kills >= KQ_TATTERED_HEAD_KILL

private var Player.tatteredHeadClaimed by boolVarp("varp.kalphite_tattered_head_claimed")

class KalphiteQueenModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcDeathKillHook>(KalphiteQueenKillHook::class.java)
    }
}

class KalphiteQueenKillHook @Inject constructor(private val loot: LootDelivery) : NpcDeathKillHook {

    override val priority: Int = 11

    override fun onKill(context: NpcDeathKillContext) {
        if (!context.npc.isVisType(FLYING_QUEEN)) return
        val hero = context.hero
        val varp = ServerCacheManager.getVarp(KQ_KILLCOUNT_VARP_ID) ?: return
        val kills = hero.vars[varp] + 1
        VarPlayerIntMapSetter.set(hero, varp, kills)
        hero.mes("Your Kalphite Queen kill count is: <col=ff0000>$kills</col>.")
        if (!shouldGrantTatteredHead(kills, hero.tatteredHeadClaimed)) return
        hero.tatteredHeadClaimed = true
        loot.give(
            player = hero,
            source = LootSource.Npc(context.npc),
            drops = listOf(DropRollItem(TATTERED_HEAD, 1)),
            destination = null,
            coords = context.dropCoords,
            lootTrackerEventId = context.lootTrackerEventId,
        )
    }

    private companion object {
        private const val FLYING_QUEEN = "npc.kalphite_flyingqueen"
        private const val TATTERED_HEAD = "obj.poh_pitydrop_kalphitequeen"
    }
}
