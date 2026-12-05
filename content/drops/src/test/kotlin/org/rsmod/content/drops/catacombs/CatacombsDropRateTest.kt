package org.rsmod.content.drops.catacombs

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CatacombsDropRateTest {
    @Test
    fun `totem piece denominator is 500 minus hitpoints capped at 499`() {
        assertEquals(499, totemPieceDenominator(1))
        assertEquals(450, totemPieceDenominator(50))
        assertEquals(1, totemPieceDenominator(499))
        assertEquals(1, totemPieceDenominator(500))
    }

    @Test
    fun `shard denominator caps hitpoints at 400`() {
        assertEquals(998, shardDenominator(1))
        assertEquals(900, shardDenominator(50))
        assertEquals(200, shardDenominator(400))
        assertEquals(200, shardDenominator(500))
    }
}
