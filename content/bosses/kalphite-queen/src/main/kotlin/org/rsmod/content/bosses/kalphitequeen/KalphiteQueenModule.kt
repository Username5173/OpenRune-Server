package org.rsmod.content.bosses.kalphitequeen

import jakarta.inject.Inject
import org.rsmod.api.death.NpcDeathKillContext
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.api.invtx.invAddOrDrop
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.plugin.module.PluginModule

class KalphiteQueenModule : PluginModule() {
    override fun bind() {
        addSetBinding<NpcDeathKillHook>(KalphiteQueenKillHook::class.java)
    }
}

class KalphiteQueenKillHook @Inject constructor(private val objRepo: ObjRepository) : NpcDeathKillHook {

    override val priority: Int = 11

    override fun onKill(context: NpcDeathKillContext) {
        if (!context.npc.isType(FLYING_QUEEN)) return
        if (context.hero.vars[TATTERED_HEAD_VARBIT] == 1) return
        val kills = context.hero.vars[TOTAL_KILLS_VARP]
        if (kills < TATTERED_HEAD_KILL) return
        context.hero.invAddOrDrop(
            objRepo,
            TATTERED_HEAD,
            count = 1,
            coords = context.dropCoords,
        )
        VarPlayerIntMapSetter.set(context.hero, TATTERED_HEAD_VARBIT, 1)
    }

    private companion object {
        private const val FLYING_QUEEN = "npc.kalphite_flyingqueen"
        private const val TATTERED_HEAD = "obj.poh_pitydrop_kalphitequeen"
        private const val TATTERED_HEAD_VARBIT = "varbit.kalphite_tattered_head_received"
        private const val TOTAL_KILLS_VARP = "varp.total_kalphite_kills"
        private const val TATTERED_HEAD_KILL = 255
    }
}
