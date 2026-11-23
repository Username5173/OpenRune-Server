package org.rsmod.content.bosses.skotizo

import dev.openrune.types.ItemServerType
import dev.openrune.util.Wearpos
import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc2
import org.rsmod.api.script.onOpNpcU
import org.rsmod.game.entity.Npc
import org.rsmod.game.inv.isAnyType
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class SkotizoAltars
@Inject
constructor(private val arena: SkotizoArena) : PluginScript() {

    override fun ScriptContext.startup() {
        for (type in ALTAR_TYPES) {
            onOpNpc2(type) { event ->
                val demonbane =
                    player.worn[Wearpos.RightHand.slot].isAnyType(
                        DEMONBANE_WEAPONS[0],
                        DEMONBANE_WEAPONS[1],
                    )
                attackAltar(event.npc, demonbane)
            }
            onOpNpcU(type) { event ->
                if (!event.objType.isDemonbane()) return@onOpNpcU
                attackAltar(event.npc, demonbane = true)
            }
        }
    }

    private suspend fun ProtectedAccess.attackAltar(
        npc: Npc,
        demonbane: Boolean,
    ) {
        val state = arena.stateOf(player)?.second ?: return
        val altar = state.altars.firstOrNull { it.npc.slotId == npc.slotId } ?: return
        val damage = if (demonbane) altar.hitpoints else OTHER_WEAPON_DAMAGE
        arena.damageAltar(state, altar, player, damage)
    }

    private fun ItemServerType.isDemonbane(): Boolean =
        DEMONBANE_WEAPONS.any { isType(it) }

    private companion object {
        const val OTHER_WEAPON_DAMAGE = 10
        val DEMONBANE_WEAPONS = arrayOf("obj.arclight", "obj.emberlight")

        val ALTAR_TYPES =
            listOf(
                "npc.cata_boss_altar_open_n",
                "npc.cata_boss_altar_open_e",
                "npc.cata_boss_altar_open_s",
                "npc.cata_boss_altar_open_w",
            )
    }
}
