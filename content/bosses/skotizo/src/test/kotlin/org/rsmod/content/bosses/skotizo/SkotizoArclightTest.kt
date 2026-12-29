package org.rsmod.content.bosses.skotizo

import dev.openrune.ServerCacheManager
import dev.openrune.types.InventoryServerType
import java.nio.file.Files
import java.nio.file.Path
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.invtx.InvTransactions
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

@ResourceLock("ServerCacheManager")
@Execution(ExecutionMode.SAME_THREAD)
class SkotizoArclightTest {
    private val player = Player()

    @Test
    fun `creation replaces darklight with a charged arclight in a full inventory`() {
        val inv = inventory(2, "obj.darklight" to 1, "obj.cata_shard" to 5)

        assertTrue(SkotizoArclight.createArclight(player, inv))

        val sword = inv[0]!!
        assertEquals("obj.arclight", sword.gameval)
        assertEquals(1, sword.count)
        assertEquals(1_000, SkotizoArclight.charges(sword))
        assertEquals(2, inv[1]!!.count)
        assertEquals(2, inv.objs.count { it != null })
    }

    @Test
    fun `creation without three shards leaves the inventory untouched`() {
        val inv = inventory(2, "obj.darklight" to 1, "obj.cata_shard" to 2)
        val before = snapshot(inv)

        assertFalse(SkotizoArclight.createArclight(player, inv))

        assertEquals(before, snapshot(inv))
    }

    @Test
    fun `one two or three shards grant 333 666 or 1000 charges`() {
        for ((count, gain) in listOf(1 to 333, 2 to 666, 3 to 1_000)) {
            val inv = inventory(2)
            inv[0] = chargedArclight(1_000)
            inv[1] = InvObj("obj.cata_shard", count)

            val outcome = SkotizoArclight.chargeArclight(player, inv, shardSlot = 1, swordSlot = 0)

            assertEquals(SkotizoArclight.ChargeOutcome(count, 1_000 + gain), outcome)
            assertNull(inv[1])
            assertEquals(1_000 + gain, SkotizoArclight.charges(inv[0]))
            assertEquals("obj.arclight", inv[0]!!.gameval)
        }
    }

    @Test
    fun `charging an inactive arclight activates it but caps at 10000`() {
        val inv = inventory(2)
        inv[0] = InvObj("obj.arclight_inactive", 1, SkotizoArclight.varsWithCharges(9_990))
        inv[1] = InvObj("obj.cata_shard", 10)

        val outcome = SkotizoArclight.chargeArclight(player, inv, shardSlot = 1, swordSlot = 0)

        assertEquals(SkotizoArclight.ChargeOutcome(3, 10_000), outcome)
        assertEquals(7, inv[1]!!.count)
        assertEquals("obj.arclight", inv[0]!!.gameval)
        assertEquals(10_000, SkotizoArclight.charges(inv[0]))
    }

    @Test
    fun `charging activates an inactive arclight from zero charges`() {
        val inv = inventory(2)
        inv[0] = InvObj("obj.arclight_inactive", 1, SkotizoArclight.varsWithCharges(0))
        inv[1] = InvObj("obj.cata_shard", 1)

        val outcome = SkotizoArclight.chargeArclight(player, inv, shardSlot = 1, swordSlot = 0)

        assertEquals(SkotizoArclight.ChargeOutcome(1, 333), outcome)
        assertNull(inv[1])
        assertEquals("obj.arclight", inv[0]!!.gameval)
        assertEquals(333, SkotizoArclight.charges(inv[0]))
    }

    @Test
    fun `charging starts from the existing charges and keeps the remainder`() {
        val inv = inventory(2)
        inv[0] = chargedArclight(1_000)
        inv[1] = InvObj("obj.cata_shard", 5)

        val outcome = SkotizoArclight.chargeArclight(player, inv, shardSlot = 1, swordSlot = 0)

        assertEquals(SkotizoArclight.ChargeOutcome(3, 2_000), outcome)
        assertEquals(2, inv[1]!!.count)
        assertEquals(2_000, SkotizoArclight.charges(inv[0]))
    }

    @Test
    fun `a fully charged arclight consumes no shards`() {
        val inv = inventory(2)
        inv[0] = chargedArclight(10_000)
        inv[1] = InvObj("obj.cata_shard", 5)
        val before = snapshot(inv)

        assertNull(SkotizoArclight.chargeArclight(player, inv, shardSlot = 1, swordSlot = 0))
        assertEquals(before, snapshot(inv))
    }

    @Test
    fun `charges warn at 100 and degrade to inactive at zero`() {
        val warning = SkotizoArclight.consumeCharge(chargedArclight(101))!!
        assertEquals(100, warning.remaining)
        assertTrue(warning.warning)
        assertFalse(warning.degraded)
        assertEquals("obj.arclight", warning.obj.gameval)

        val degraded = SkotizoArclight.consumeCharge(chargedArclight(1))!!
        assertEquals(0, degraded.remaining)
        assertTrue(degraded.degraded)
        assertEquals("obj.arclight_inactive", degraded.obj.gameval)

        assertNull(SkotizoArclight.consumeCharge(InvObj("obj.arclight_inactive")))
    }

    @Test
    fun `check reports remaining charges`() {
        assertEquals(
            "Your Arclight has 333 charges remaining.",
            SkotizoArclight.checkMessage(chargedArclight(333)),
        )
        assertEquals(
            "Your Arclight has 0 charges remaining.",
            SkotizoArclight.checkMessage(InvObj("obj.arclight_inactive")),
        )
    }

    private fun chargedArclight(charges: Int): InvObj =
        InvObj("obj.arclight", 1, SkotizoArclight.varsWithCharges(charges))

    private fun inventory(size: Int, vararg objs: Pair<String, Int>): Inventory {
        val inv = Inventory(InventoryServerType(size = size), arrayOfNulls(size))
        objs.forEachIndexed { slot, (type, count) -> inv[slot] = InvObj(type, count) }
        player.inv = inv
        return inv
    }

    private fun snapshot(inv: Inventory): List<Triple<Int, Int, Int>?> =
        inv.objs.map { obj -> obj?.let { Triple(it.id, it.count, it.vars) } }

    companion object {
        private val RESTORED = mutableListOf<() -> Unit>()

        @JvmStatic
        @BeforeAll
        fun cache() {
            val root =
                generateSequence(Path.of("").toAbsolutePath()) { it.parent }
                    .first { Files.isRegularFile(it.resolve("game.yml")) }
            val revision =
                Files.readAllLines(root.resolve("game.yml"))
                    .first { it.startsWith("revision:") }
                    .substringAfter(':')
                    .trim()
                    .substringBefore('.')
                    .toInt()
            ServerCacheManager.init(revision).close()
            val field =
                Class.forName("org.rsmod.api.invtx.InvTransactionsScriptKt")
                    .getDeclaredField("cachedInventoryTransactions")
                    .apply { isAccessible = true }
            val previous = field.get(null)
            RESTORED += { field.set(null, previous) }
            field.set(null, InvTransactions.from())
        }

        @JvmStatic
        @AfterAll
        fun restore() {
            RESTORED.asReversed().forEach { it() }
            RESTORED.clear()
        }
    }
}
