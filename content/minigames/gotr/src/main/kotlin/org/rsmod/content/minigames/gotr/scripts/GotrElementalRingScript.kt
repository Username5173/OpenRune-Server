package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.player.hook.ItemTeleportCaster
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpHeld2
import org.rsmod.api.script.onOpHeldU
import org.rsmod.content.minigames.gotr.gotrRingCharges
import org.rsmod.content.minigames.gotr.gotrRingLastDestination
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrElementalRingScript @Inject constructor(private val caster: ItemTeleportCaster) :
    PluginScript() {
    override fun ScriptContext.startup() {
        onOpHeld2(UNCHARGED) { openMenu(it.slot) }
        onOpHeld2(CHARGED) { openMenu(it.slot) }
        for (rune in CHARGE_RUNES) {
            onOpHeldU(rune, UNCHARGED) { charge(it.secondSlot) }
            onOpHeldU(rune, CHARGED) { charge(it.secondSlot) }
        }
    }

    private suspend fun ProtectedAccess.openMenu(slot: Int) {
        val choice =
            choice5(
                "Last Destination.",
                0,
                "Air Altar.",
                1,
                "Water Altar.",
                2,
                "Earth Altar.",
                3,
                "Fire Altar.",
                4,
                "Where would you like to teleport to?",
            )
        val destination =
            if (choice == 0) {
                player.gotrRingLastDestination.takeIf { it in 1..DESTINATIONS.size }
                    ?: run {
                        mes("You have not yet used the ring.")
                        return
                    }
            } else {
                choice
            }
        teleport(destination)
    }

    private suspend fun ProtectedAccess.teleport(destination: Int) {
        if (player.gotrRingCharges <= 0) {
            mes("The ring has no charges left.")
            return
        }
        val target = DESTINATIONS[destination - 1]
        with(caster) {
            cast(TeleportType.Standard, target) {
                player.gotrRingCharges = (player.gotrRingCharges - 1).coerceAtLeast(0)
                player.gotrRingLastDestination = destination
                true
            }
        }
    }

    private fun ProtectedAccess.charge(slot: Int) {
        if (player.gotrRingCharges >= MAX_CHARGES) {
            mes("The ring is already fully charged.")
            return
        }
        if (CHARGE_RUNES.any { !inv.contains(it) }) {
            mes("You need one of each elemental rune and a law rune to charge the ring.")
            return
        }
        for (rune in CHARGE_RUNES) {
            if (invDel(inv, rune, 1).failure) {
                return
            }
        }
        player.gotrRingCharges++
        if (inv[slot]?.id == UNCHARGED_ID) {
            inv[slot] = InvObj(CHARGED, 1)
        }
        mes("You charge the ring.")
    }

    private companion object {
        const val UNCHARGED = "obj.ring_of_elements"
        const val CHARGED = "obj.ring_of_elements_charged"
        const val MAX_CHARGES = 10_000

        val UNCHARGED_ID = UNCHARGED.asRSCM(RSCMType.OBJ)

        val CHARGE_RUNES =
            listOf(
                "obj.airrune",
                "obj.waterrune",
                "obj.earthrune",
                "obj.firerune",
                "obj.lawrune",
            )

        val DESTINATIONS =
            listOf(
                CoordGrid(2983, 3288, 0),
                CoordGrid(3182, 3162, 0),
                CoordGrid(3302, 3477, 0),
                CoordGrid(3310, 3252, 0),
            )
    }
}
