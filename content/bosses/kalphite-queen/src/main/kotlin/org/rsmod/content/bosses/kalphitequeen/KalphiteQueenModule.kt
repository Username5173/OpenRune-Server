package org.rsmod.content.bosses.kalphitequeen

import dev.openrune.ServerCacheManager
import jakarta.inject.Inject
import org.rsmod.api.death.NpcDeathKillContext
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.api.invtx.invAddOrDrop
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.plugin.module.PluginModule

// OSRS Kalphite Queen killcount varp. The cache dump has no gameval symbol for it.
internal const val KQ_KILLCOUNT_VARP_ID = 1516

class KalphiteQueenModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcDeathKillHook>(KalphiteQueenKillHook::class.java)
    }
}

class KalphiteQueenKillHook @Inject constructor(private val objRepo: ObjRepository) : NpcDeathKillHook {

    override val priority: Int = 11

    override fun onKill(context: NpcDeathKillContext) {
        if (!context.npc.isVisType(FLYING_QUEEN)) return
        val varp = ServerCacheManager.getVarp(KQ_KILLCOUNT_VARP_ID) ?: return
        val kills = context.hero.vars[varp] + 1
        VarPlayerIntMapSetter.set(context.hero, varp, kills)
        context.hero.mes("Your Kalphite Queen kill count is: <col=ff0000>$kills</col>.")
        if (kills != TATTERED_HEAD_KILL) return
        context.hero.invAddOrDrop(
            objRepo,
            TATTERED_HEAD,
            count = 1,
            coords = context.dropCoords,
        )
    }

    private companion object {
        private const val FLYING_QUEEN = "npc.kalphite_flyingqueen"
        private const val TATTERED_HEAD = "obj.poh_pitydrop_kalphitequeen"
        private const val TATTERED_HEAD_KILL = 256
    }
}
