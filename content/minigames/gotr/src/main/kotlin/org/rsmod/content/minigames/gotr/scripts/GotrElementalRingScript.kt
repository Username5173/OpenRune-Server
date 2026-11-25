package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import kotlin.math.min
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.hook.ItemTeleportCaster
import org.rsmod.api.player.hook.TeleportStyle
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.output.UpdateInventory.resendSlot
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeld5
import org.rsmod.api.script.onOpHeldSubOp
import org.rsmod.api.script.onOpHeldU
import org.rsmod.api.script.onOpWorn2
import org.rsmod.api.script.onOpWorn3
import org.rsmod.api.script.onOpWorn4
import org.rsmod.api.script.onOpWorn5
import org.rsmod.api.script.onOpWorn6
import org.rsmod.api.script.onPlayerLogin
import org.rsmod.api.utils.format.formatAmount
import org.rsmod.content.minigames.gotr.gotrRingCharges
import org.rsmod.content.minigames.gotr.gotrRingLastDestination
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid
import org.rsmod.map.zone.ZoneKey
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrElementalRingScript
@Inject
constructor(private val caster: ItemTeleportCaster, private val locs: LocRepository) : PluginScript() {
    override fun ScriptContext.startup() {
        onPlayerLogin { player.syncRings(player.gotrRingCharges) }
        onOpHeld3(UNCHARGED) { openMenu() }
        onOpHeld3(CHARGED) { openMenu() }
        onOpHeld4(CHARGED) { lastDestination() }
        onOpHeld5(CHARGED) { uncharge(it.slot) }
        onOpHeldSubOp(CHARGED) {
            if (it.op.slot == RUB_OP) {
                val destination = it.subop + 1
                if (destination in 1..DESTINATIONS.size) {
                    teleport(destination)
                }
            }
        }
        onOpWorn2(CHARGED) { lastDestination() }
        onOpWorn3(CHARGED) { teleport(1) }
        onOpWorn4(CHARGED) { teleport(2) }
        onOpWorn5(CHARGED) { teleport(3) }
        onOpWorn6(CHARGED) { teleport(4) }
        for (rune in CHARGE_RUNES) {
            onOpHeldU(rune, UNCHARGED) { charge(it.secondSlot) }
            onOpHeldU(rune, CHARGED) { charge(it.secondSlot) }
        }
    }

    private suspend fun ProtectedAccess.openMenu() {
        player.syncRings(player.gotrRingCharges)
        if (player.gotrRingCharges <= 0) {
            noCharges()
            return
        }
        val choice =
            choice4(
                "Air Altar",
                1,
                "Water Altar",
                2,
                "Earth Altar",
                3,
                "Fire Altar",
                4,
                "Where would you like to teleport to?",
            )
        teleport(choice)
    }

    private suspend fun ProtectedAccess.lastDestination() {
        player.syncRings(player.gotrRingCharges)
        val destination = player.gotrRingLastDestination
        if (destination !in 1..DESTINATIONS.size) {
            openMenu()
            return
        }
        teleport(destination)
    }

    private suspend fun ProtectedAccess.teleport(destination: Int) {
        player.syncRings(player.gotrRingCharges)
        if (player.gotrRingCharges <= 0) {
            noCharges()
            return
        }
        val target = landing(DESTINATIONS[destination - 1])
        val style = STYLES[destination - 1]
        var spent = false
        var remaining = player.gotrRingCharges
        with(caster) {
            cast(TeleportType.Standard, target, style) {
                if (player.gotrRingCharges <= 0) {
                    false
                } else {
                    remaining = player.gotrRingCharges - 1
                    player.gotrRingCharges = remaining
                    player.gotrRingLastDestination = destination
                    player.syncRings(remaining)
                    spent = true
                    true
                }
            }
        }
        if (spent && remaining in 1..LOW_CHARGES_AT) {
            val noun = if (remaining == 1) "charge" else "charges"
            mes("<col=ef1020>Your ring of elements has $remaining $noun remaining.")
        }
    }

    private fun ProtectedAccess.landing(base: CoordGrid): CoordGrid =
        mapFindSquareLineOfWalk(base, minRadius = 0, maxRadius = LANDING_RADIUS) ?: base

    private suspend fun ProtectedAccess.noCharges() {
        objbox(UNCHARGED, "Your ring of the elements has no charges remaining.")
    }

    private suspend fun ProtectedAccess.charge(slot: Int) {
        val ring = inv[slot] ?: return
        if (ring.id != UNCHARGED_ID && ring.id != CHARGED_ID) {
            return
        }
        val room = MAX_CHARGES - player.gotrRingCharges
        if (room <= 0) {
            mes("Your Ring of the Elements is fully charged.")
            return
        }
        val maxAffordable = CHARGE_RUNES.minOf { inv.physicalCount(it) }
        if (maxAffordable <= 0) {
            objbox(
                UNCHARGED,
                "You require at least one air, water, earth, fire and law rune to charge your " +
                    "Ring of the Elements.",
            )
            return
        }
        val max = min(room, maxAffordable)
        val requested =
            min(
                countDialog("How many charges would you like to add? (0 - ${max.formatAmount})"),
                max,
            )
        if (requested <= 0) {
            return
        }
        if (CHARGE_RUNES.any { inv.physicalCount(it) < requested }) {
            return
        }
        val txn =
            player.invTransaction(inv) {
                val selected = select(inv)
                for (rune in CHARGE_RUNES) {
                    delete(selected, rune.asRSCM(RSCMType.OBJ), requested)
                }
            }
        if (!txn.success) {
            return
        }
        player.gotrRingCharges += requested
        player.syncRings(player.gotrRingCharges)
        objbox(CHARGED, "You charge your Ring of the Elements.")
    }

    private suspend fun ProtectedAccess.uncharge(slot: Int) {
        val charges = player.gotrRingCharges
        if (charges <= 0) {
            noCharges()
            return
        }
        if (!isAtBank()) {
            mesbox("The Ring of the Elements has $charges charges. You can uncharge it at a bank.")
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
        val txn =
            player.invTransaction(inv) {
                val selected = select(inv)
                delete(selected, CHARGED_ID, 1, slot)
                add(selected, UNCHARGED_ID, 1, slot = slot)
                for (rune in CHARGE_RUNES) {
                    add(selected, rune.asRSCM(RSCMType.OBJ), charges)
                }
            }
        if (!txn.success) {
            return
        }
        player.gotrRingCharges = 0
        player.syncRings(0)
        objbox(UNCHARGED, "You uncharge your Ring of the Elements.")
    }

    private fun Player.syncRings(charges: Int) {
        val target = if (charges > 0) CHARGED else UNCHARGED
        for (container in listOf(inv, worn)) {
            for (slot in container.indices) {
                val obj = container[slot] ?: continue
                if (obj.id != UNCHARGED_ID && obj.id != CHARGED_ID) {
                    continue
                }
                if (obj.id != target.asRSCM(RSCMType.OBJ)) {
                    container[slot] = InvObj(target, obj.count)
                    resendSlot(container, slot)
                }
            }
        }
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
        const val RUB_OP = 3
        const val LANDING_RADIUS = 2
        const val LOW_CHARGES_AT = 5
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
                CoordGrid(2980, 3278, 0),
                CoordGrid(3165, 3160, 0),
                CoordGrid(3286, 3468, 0),
                CoordGrid(3314, 3276, 0),
            )

        val STYLES =
            listOf("air", "water", "earth", "fire").map { element ->
                TeleportStyle(
                    startAnim = "seq.human_castteleport",
                    endAnim = "seq.human_castteleport_reverse",
                    spotanim = "spotanim.teleport_casting_$element",
                    spotanimHeight = 92,
                    sound = "synth.teleport_all",
                )
            }
    }
}
