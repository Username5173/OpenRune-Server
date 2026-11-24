package org.rsmod.content.skills.runecrafting.items

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.firemakingLvl
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.script.onOpWorn3
import org.rsmod.api.script.onOpWorn4
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class AbyssalLanternScript : PluginScript() {
    override fun ScriptContext.startup() {
        val unlit = checkNotNull(ServerCacheManager.getItem(AbyssalLantern.UNLIT.asRSCM(RSCMType.OBJ)))
        for (log in AbyssalLantern.LOGS) {
            onOpHeldU(log.obj, AbyssalLantern.UNLIT) {
                light(log, unlit, it.secondSlot)
            }
            for (lit in AbyssalLantern.LOGS) {
                onOpHeldU(log.obj, lit.lit) {
                    objbox(lit.lit, ALREADY_LIT)
                }
            }
            onOpHeld3(log.lit) { extinguish(log, unlit, it.slot) }
            onOpWorn3(log.lit) { extinguishWorn(log, unlit, it.slot) }
            onOpHeld4(log.lit) {
                val obj = inv[it.slot] ?: return@onOpHeld4
                objbox(obj, log.inspect)
            }
            onOpWorn4(log.lit) { objbox(it.obj, log.inspect) }
        }
    }

    private suspend fun ProtectedAccess.light(
        log: AbyssalLantern.LogType,
        unlit: ItemServerType,
        lanternSlot: Int,
    ) {
        if (AbyssalLantern.isAnyLit(player)) {
            mes(ALREADY_LIT_BANNER)
            return
        }
        if (!inv.contains(AbyssalLantern.TINDERBOX)) {
            mes("You need a tinderbox to light the abyssal lantern.")
            return
        }
        val level = AbyssalLantern.requiredFiremaking(log)
        if (player.firemakingLvl < level) {
            mes("You need a Firemaking level of $level to light this.")
            return
        }
        if (inv.count(log.obj) < LOGS_REQUIRED) {
            mes(log.needSix)
            return
        }
        val lit = ServerCacheManager.getItem(log.lit.asRSCM(RSCMType.OBJ)) ?: return
        val txn =
            player.invTransaction(inv) {
                val selected = select(inv)
                delete(selected, log.obj.asRSCM(RSCMType.OBJ), LOGS_REQUIRED)
                delete(selected, unlit.id, 1, lanternSlot)
                add(selected, lit.id, 1, slot = lanternSlot)
            }
        if (!txn.success) {
            return
        }
        anim("seq.gotr_light_lantern")
        soundSynth("synth.skill_light_candle")
        mes(log.success)
    }

    private fun ProtectedAccess.extinguish(
        log: AbyssalLantern.LogType,
        unlit: ItemServerType,
        slot: Int,
    ) {
        val lit = ServerCacheManager.getItem(log.lit.asRSCM(RSCMType.OBJ)) ?: return
        if (inv[slot]?.id != lit.id) {
            return
        }
        if (invReplaceSlot(inv, slot, 1, unlit).failure) {
            return
        }
        mes("You extinguish the abyssal lantern.")
    }

    private fun ProtectedAccess.extinguishWorn(
        log: AbyssalLantern.LogType,
        unlit: ItemServerType,
        slot: Int,
    ) {
        val lit = ServerCacheManager.getItem(log.lit.asRSCM(RSCMType.OBJ)) ?: return
        if (player.worn[slot]?.id != lit.id) {
            return
        }
        if (invReplaceSlot(player.worn, slot, 1, unlit).failure) {
            return
        }
        mes("You extinguish the abyssal lantern.")
    }

    private companion object {
        const val LOGS_REQUIRED = 6
        const val ALREADY_LIT = "The lantern is already lit. I should extinguish it first."
        const val ALREADY_LIT_BANNER =
            "You cannot light the abyssal lantern as you already have one lit."
    }
}
