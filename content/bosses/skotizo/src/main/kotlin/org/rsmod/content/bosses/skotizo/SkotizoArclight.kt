package org.rsmod.content.bosses.skotizo

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.inv.isAnyType
import org.rsmod.game.inv.isType
import org.rsmod.utils.bits.getBits
import org.rsmod.utils.bits.withBits

internal object SkotizoArclight {
    const val DARKLIGHT = "obj.darklight"
    const val ARCLIGHT = "obj.arclight"
    const val ARCLIGHT_INACTIVE = "obj.arclight_inactive"
    const val ANCIENT_SHARD = "obj.cata_shard"
    const val CHARGE_VAR = "varobj.charges_16383"
    const val SHARDS_TO_CREATE = 3
    const val MAX_SHARDS_PER_USE = 3
    const val INITIAL_CHARGES = 1_000
    const val MAX_CHARGES = 10_000
    const val LOW_CHARGE_WARNING = 100
    const val FULL_MESSAGE = "Your Arclight is already fully charged."
    const val DEGRADED_MESSAGE =
        "<col=ff0000>Your arclight has degraded. You can recharge it with ancient shards.</col>"
    const val LOW_CHARGES_MESSAGE = "Your Arclight has 100 charges remaining."

    private val DARKLIGHT_ID: Int by lazy { DARKLIGHT.asRSCM(RSCMType.OBJ) }
    val ARCLIGHT_ID: Int by lazy { ARCLIGHT.asRSCM(RSCMType.OBJ) }
    private val ANCIENT_SHARD_ID: Int by lazy { ANCIENT_SHARD.asRSCM(RSCMType.OBJ) }

    private val chargeBits: IntRange
        get() = checkNotNull(ServerCacheManager.getVarObj(CHARGE_VAR)).bits

    fun chargeGain(shards: Int): Int =
        when (shards.coerceIn(0, MAX_SHARDS_PER_USE)) {
            1 -> 333
            2 -> 666
            3 -> 1_000
            else -> 0
        }

    fun varsWithCharges(charges: Int): Int =
        0.withBits(chargeBits, charges.coerceIn(0, MAX_CHARGES))

    fun charges(obj: InvObj?): Int =
        if (obj == null || !obj.isAnyType(ARCLIGHT, ARCLIGHT_INACTIVE)) {
            0
        } else {
            obj.vars.getBits(chargeBits)
        }

    fun checkMessage(obj: InvObj?): String = "Your Arclight has ${charges(obj)} charges remaining."

    fun canCreate(inv: Inventory): Boolean =
        inv.contains(DARKLIGHT) && inv.count(ANCIENT_SHARD) >= SHARDS_TO_CREATE

    fun createArclight(player: Player, inv: Inventory): Boolean {
        if (!canCreate(inv)) return false
        val darklightSlot = inv.indexOfFirst { it?.isType(DARKLIGHT) == true }
        if (darklightSlot < 0) return false
        val result =
            player.invTransaction(inv) {
                val from = select(inv)
                delete(from, DARKLIGHT_ID, 1, slot = darklightSlot)
                delete(from, ANCIENT_SHARD_ID, SHARDS_TO_CREATE)
                add(
                    from,
                    ARCLIGHT_ID,
                    1,
                    vars = varsWithCharges(INITIAL_CHARGES),
                    slot = darklightSlot,
                )
            }
        return result.success
    }

    fun chargeArclight(
        player: Player,
        inv: Inventory,
        shardSlot: Int,
        swordSlot: Int,
    ): ChargeOutcome? {
        val sword = inv[swordSlot] ?: return null
        if (!sword.isAnyType(ARCLIGHT, ARCLIGHT_INACTIVE)) return null
        val current = charges(sword)
        if (current >= MAX_CHARGES) return null
        val shard = inv[shardSlot] ?: return null
        if (!shard.isType(ANCIENT_SHARD) || shard.count <= 0) return null
        val used = minOf(MAX_SHARDS_PER_USE, shard.count)
        val total = minOf(MAX_CHARGES, current + chargeGain(used))
        if (total <= current) return null
        val vars = sword.vars.withBits(chargeBits, total)
        val result =
            player.invTransaction(inv) {
                val from = select(inv)
                delete(from, ANCIENT_SHARD_ID, used, slot = shardSlot)
                delete(from, sword.id, 1, slot = swordSlot)
                add(from, ARCLIGHT_ID, 1, vars = vars, slot = swordSlot)
            }
        if (!result.success) return null
        return ChargeOutcome(shards = used, charges = total)
    }

    fun consumeCharge(obj: InvObj?): ChargeUse? {
        if (obj == null || !obj.isType(ARCLIGHT)) return null
        val current = charges(obj)
        val remaining = (current - 1).coerceAtLeast(0)
        val vars = obj.vars.withBits(chargeBits, remaining)
        val next =
            if (remaining == 0) {
                InvObj(ARCLIGHT_INACTIVE, obj.count, vars)
            } else {
                obj.copy(vars = vars)
            }
        return ChargeUse(
            obj = next,
            remaining = remaining,
            degraded = remaining == 0,
            warning = remaining == LOW_CHARGE_WARNING,
        )
    }

    data class ChargeOutcome(val shards: Int, val charges: Int)

    data class ChargeUse(
        val obj: InvObj,
        val remaining: Int,
        val degraded: Boolean,
        val warning: Boolean,
    )
}
