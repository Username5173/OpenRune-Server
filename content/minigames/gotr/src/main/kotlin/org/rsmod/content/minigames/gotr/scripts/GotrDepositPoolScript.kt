package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.ironman.IronmanRestrictions
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onOpLoc2
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrDepositPoolScript @Inject constructor() : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(DEPOSIT_POOL) { depositRunes() }
        onOpLoc2(DEPOSIT_POOL) {
            if (!IronmanRestrictions.blockUimBank(player)) {
                ifOpenMainModal(DEPOSIT_BOX)
            }
        }
    }

    private fun ProtectedAccess.depositRunes() {
        if (IronmanRestrictions.blockUimBank(player)) {
            return
        }
        var deposited = false
        for (rune in RUNES) {
            val count = inv.count(rune)
            if (count <= 0) {
                continue
            }
            if (invDel(inv, rune, count).success) {
                deposited = true
            }
        }
        if (deposited) {
            anim(DEPOSIT_ANIM)
            mes("You deposit all of your runes into the pool.")
        } else {
            mes("You have no runes to deposit into the pool.")
        }
    }

    private companion object {
        const val DEPOSIT_POOL = "loc.gotr_depositchest"
        const val DEPOSIT_BOX = "interface.bank_depositbox"
        const val DEPOSIT_ANIM = "seq.human_leverdown_walkmerge"

        val RUNES =
            listOf(
                "obj.airrune",
                "obj.waterrune",
                "obj.earthrune",
                "obj.firerune",
                "obj.mindrune",
                "obj.bodyrune",
                "obj.cosmicrune",
                "obj.chaosrune",
                "obj.naturerune",
                "obj.lawrune",
                "obj.deathrune",
                "obj.bloodrune",
                "obj.soulrune",
                "obj.wrathrune",
                "obj.astralrune",
                "obj.aetherrune",
                "obj.dustrune",
                "obj.mudrune",
                "obj.mistrune",
                "obj.smokerune",
                "obj.steamrune",
                "obj.lavarune",
                "obj.sunfirerune",
            )
    }
}
