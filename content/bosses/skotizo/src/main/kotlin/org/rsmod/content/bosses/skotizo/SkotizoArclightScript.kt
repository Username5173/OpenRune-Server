package org.rsmod.content.bosses.skotizo

import dev.openrune.util.Wearpos
import org.rsmod.api.player.events.AttackKind
import org.rsmod.api.player.events.PlayerAttackEvents
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.script.onOpWorn4
import org.rsmod.api.script.onPlayerAttackResult
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.isType
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class SkotizoArclightScript : PluginScript() {
    override fun ScriptContext.startup() {
        for (type in ARCLIGHT_TYPES) {
            onOpHeld3(type) { checkArclight(inv[it.slot]) }
            onOpWorn4(type) { checkArclight(it.obj) }
            onOpHeldU(SkotizoArclight.ANCIENT_SHARD, type) {
                chargeArclight(it.firstSlot, it.secondSlot)
            }
        }
        onPlayerAttackResult { onAttackResult(this) }
    }

    private fun ProtectedAccess.checkArclight(obj: InvObj?) {
        mes(SkotizoArclight.checkMessage(obj))
    }

    private fun ProtectedAccess.chargeArclight(shardSlot: Int, swordSlot: Int) {
        val sword = inv[swordSlot] ?: return
        if (SkotizoArclight.charges(sword) >= SkotizoArclight.MAX_CHARGES) {
            mes(SkotizoArclight.FULL_MESSAGE)
            return
        }
        val outcome = SkotizoArclight.chargeArclight(player, inv, shardSlot, swordSlot) ?: return
        val noun = if (outcome.shards == 1) "shard" else "shards"
        mes(
            "You add ${outcome.shards} ancient $noun to your Arclight. " +
                "It now has ${outcome.charges} charges."
        )
    }

    private fun onAttackResult(event: PlayerAttackEvents.AttackResult) {
        if (event.special) return
        if (event.kind != AttackKind.Melee) return
        if (event.weapon?.id != SkotizoArclight.ARCLIGHT_ID) return
        if (event.rolls.none { it.success }) return
        val worn = event.player.worn[Wearpos.RightHand.slot] ?: return
        if (!worn.isType(SkotizoArclight.ARCLIGHT)) return
        val use = SkotizoArclight.consumeCharge(worn) ?: return
        event.player.worn[Wearpos.RightHand.slot] = use.obj
        when {
            use.degraded -> event.player.mes(SkotizoArclight.DEGRADED_MESSAGE)
            use.warning -> event.player.mes(SkotizoArclight.LOW_CHARGES_MESSAGE)
        }
    }

    private companion object {
        val ARCLIGHT_TYPES = listOf(SkotizoArclight.ARCLIGHT, SkotizoArclight.ARCLIGHT_INACTIVE)
    }
}
