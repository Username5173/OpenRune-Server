package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import kotlin.math.min
import org.rsmod.api.invtx.invAdd
import org.rsmod.api.player.hook.ItemTeleportCaster
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeld5
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.utils.format.formatAmount
import org.rsmod.content.minigames.gotr.gotrRingCharges
import org.rsmod.content.minigames.gotr.gotrRingLastDestination
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid
import org.rsmod.map.zone.ZoneKey
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrElementalRingScript
@Inject
constructor(private val caster: ItemTeleportCaster, private val locs: LocRepository) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpHeld3(UNCHARGED) { openMenu(it.slot) }
        onOpHeld3(CHARGED) { openMenu(it.slot) }
        onOpHeld4(CHARGED) { lastDestination(it.slot) }
        onOpHeld5(CHARGED) { uncharge(it.slot) }
        for (rune in CHARGE_RUNES) {
            onOpHeldU(rune, UNCHARGED) { charge(it.secondSlot) }
            onOpHeldU(rune, CHARGED) { charge(it.secondSlot) }
        }
    }

    private suspend fun ProtectedAccess.openMenu(slot: Int) {
        if (player.gotrRingCharges <= 0) {
            mes("Your ring of the elements has no charges remaining.")
            return
        }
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
        teleport(slot, destination)
    }

    private suspend fun ProtectedAccess.lastDestination(slot: Int) {
        val destination = player.gotrRingLastDestination
        if (destination !in 1..DESTINATIONS.size) {
            openMenu(slot)
            return
        }
        teleport(slot, destination)
    }

    private suspend fun ProtectedAccess.teleport(slot: Int, destination: Int) {
        if (player.gotrRingCharges <= 0) {
            mes("Your ring of the elements has no charges remaining.")
            return
        }
        val target = DESTINATIONS[destination - 1]
        with(caster) {
            cast(TeleportType.Standard, target) {
                val charges = (player.gotrRingCharges - 1).coerceAtLeast(0)
                player.gotrRingCharges = charges
                player.gotrRingLastDestination = destination
                if (charges == 0 && inv[slot]?.id == CHARGED_ID) {
                    inv[slot] = InvObj(UNCHARGED, 1)
                }
                true
            }
        }
    }

    private suspend fun ProtectedAccess.charge(slot: Int) {
        val room = MAX_CHARGES - player.gotrRingCharges
        if (room <= 0) {
            mes("Your Ring of the Elements is fully charged.")
            return
        }
        val maxAffordable = CHARGE_RUNES.minOf { inv.physicalCount(it) }
        if (maxAffordable <= 0) {
            mes(
                "You require at least one air, water, earth, fire and law rune to charge your " +
                    "Ring of the Elements."
            )
            return
        }
        val max = min(room, maxAffordable)
        val requested =
            min(countDialog("How many charges would you like to add? (0 - ${max.formatAmount})"), max)
        if (requested <= 0) {
            return
        }
        if (CHARGE_RUNES.any { inv.physicalCount(it) < requested }) {
            return
        }
        for (rune in CHARGE_RUNES) {
            if (invDel(inv, rune, requested, ignoreVirtualStorage = true).failure) {
                return
            }
        }
        player.gotrRingCharges += requested
        if (inv[slot]?.id == UNCHARGED_ID) {
            inv[slot] = InvObj(CHARGED, 1)
        }
        mes("You charge your Ring of the Elements.")
    }

    private suspend fun ProtectedAccess.uncharge(slot: Int) {
        val charges = player.gotrRingCharges
        if (charges <= 0) {
            mes("Your ring of the elements has no charges remaining.")
            return
        }
        if (!isAtBank()) {
            mes("The Ring of the Elements has $charges charges. You can uncharge it at a bank.")
            return
        }
        val confirmed =
            choice2(
                "Yes - uncharge it",
                true,
                "No - keep the charges",
                false,
                "Ring of Elements charges: $charges. Uncharge it?",
            )
        if (!confirmed) {
            return
        }
        val freeSlotsNeeded = CHARGE_RUNES.count { !inv.contains(it) }
        if (inv.freeSpace() < freeSlotsNeeded) {
            mes("You don't have enough inventory space.")
            return
        }
        if (inv[slot]?.id != CHARGED_ID) {
            return
        }
        for (rune in CHARGE_RUNES) {
            player.invAdd(inv, rune, charges, ignoreVirtualStorage = true)
        }
        player.gotrRingCharges = 0
        inv[slot] = InvObj(UNCHARGED, 1)
        mes("You uncharge your Ring of the Elements.")
    }

    private fun ProtectedAccess.isAtBank(): Boolean {
        if (player.ui.contains(BANK_MAIN)) {
            return true
        }
        val coords = player.coords
        for (dx in -1..1) {
            for (dz in -1..1) {
                val zone = ZoneKey.from(CoordGrid(coords.x + dx * 8, coords.z + dz * 8, coords.level))
                for (loc in locs.findAll(zone)) {
                    val type = ServerCacheManager.getObject(loc.id) ?: continue
                    if (type.isContentType(BANK_BOOTH) || type.isContentType(BANK_CHEST)) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private companion object {
        const val UNCHARGED = "obj.ring_of_elements"
        const val CHARGED = "obj.ring_of_elements_charged"
        const val MAX_CHARGES = 10_000
        const val BANK_MAIN = "interface.bankmain"
        const val BANK_BOOTH = "content.bank_booth"
        const val BANK_CHEST = "content.bank_chest"

        val UNCHARGED_ID = UNCHARGED.asRSCM(RSCMType.OBJ)
        val CHARGED_ID = CHARGED.asRSCM(RSCMType.OBJ)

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
