package org.rsmod.content.minigames.gotr

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.rsmod.api.random.GameRandom
import org.rsmod.map.CoordGrid

class GotrRulesTest {
    @Test
    fun `target scales with players and overflow threshold`() {
        assertEquals(250, GotrRules.targetFor(1))
        assertEquals(5_000, GotrRules.targetFor(20))
        assertEquals(5_200, GotrRules.targetFor(21))
        assertEquals(7_400, GotrRules.targetFor(32))
        assertEquals(10_200, GotrRules.targetFor(46))
    }

    @Test
    fun `points round up with the energy remainder`() {
        assertEquals(0, GotrRules.pointsFor(0, fixedRoll(0)))
        assertEquals(0, GotrRules.pointsFor(99, fixedRoll(99)))
        assertEquals(1, GotrRules.pointsFor(99, fixedRoll(98)))
        assertEquals(1, GotrRules.pointsFor(100, fixedRoll(0)))
        assertEquals(1, GotrRules.pointsFor(173, fixedRoll(73)))
        assertEquals(2, GotrRules.pointsFor(173, fixedRoll(72)))
        assertEquals(10, GotrRules.pointsFor(1_000, fixedRoll(0)))
    }

    @Test
    fun `temple and arena bounds do not overlap the lobby`() {
        assertTrue(GotrRules.isInTemple(CoordGrid(3615, 9470)))
        assertFalse(GotrRules.isInArena(CoordGrid(3615, 9470)))
        assertTrue(GotrRules.isInArena(CoordGrid(3615, 9484)))
        assertTrue(GotrRules.isInArena(CoordGrid(3600, 9529)))
        assertFalse(GotrRules.isInArena(CoordGrid(3599, 9500)))
        assertFalse(GotrRules.isInTemple(CoordGrid(3200, 3200)))
    }

    @Test
    fun `barrier exit keeps the player on the clicked side`() {
        assertEquals(CoordGrid(3613, 9484, 0), GotrRules.barrierExit(CoordGrid(3613, 9482, 0)))
        assertEquals(CoordGrid(3617, 9484, 0), GotrRules.barrierExit(CoordGrid(3617, 9482, 0)))
        assertEquals(CoordGrid(3613, 9481, 0), GotrRules.barrierExit(CoordGrid(3613, 9484, 0)))
    }

    @Test
    fun `first two portal rotations exclude weak altars`() {
        assertEquals(GotrRules.MEDIUM_ELEMENTAL_RUNES, GotrRules.elementalPortalPool(0))
        assertEquals(GotrRules.MEDIUM_ELEMENTAL_RUNES, GotrRules.elementalPortalPool(1))
        assertEquals(GotrRules.ELEMENTAL_RUNES, GotrRules.elementalPortalPool(2))
        assertFalse("obj.airrune" in GotrRules.elementalPortalPool(1))
        assertFalse("obj.mindrune" in GotrRules.catalyticPortalPool(1))
        assertFalse("obj.bodyrune" in GotrRules.catalyticPortalPool(1))
    }

    private fun fixedRoll(value: Int): GameRandom =
        object : GameRandom {
            override fun of(maxExclusive: Int): Int = value.coerceIn(0, maxExclusive - 1)

            override fun of(minInclusive: Int, maxInclusive: Int): Int =
                value.coerceIn(minInclusive, maxInclusive)

            override fun randomDouble(): Double = 0.0
        }
}
