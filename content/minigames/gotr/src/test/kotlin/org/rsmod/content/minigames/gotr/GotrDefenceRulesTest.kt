package org.rsmod.content.minigames.gotr

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class GotrDefenceRulesTest {
    @Test
    fun `placing a cell builds a full hp barrier of its tier`() {
        val use = GotrDefenceRules.useCell(0, 0, 1)
        assertEquals(1, use.tier)
        assertEquals(50, use.hitpoints)
        assertEquals(17, use.energy)
        assertEquals("creates", use.verb)
    }

    @Test
    fun `placing an overcharged cell builds an overcharged barrier`() {
        val use = GotrDefenceRules.useCell(0, 0, 4)
        assertEquals(4, use.tier)
        assertEquals(400, use.hitpoints)
        assertEquals(30, use.energy)
    }

    @Test
    fun `strong cell raises a weak barrier by one tier`() {
        val use = GotrDefenceRules.useCell(1, 50, 3)
        assertEquals(2, use.tier)
        assertEquals(100, use.hitpoints)
        assertEquals(13, use.energy)
        assertEquals("strengthens", use.verb)
    }

    @Test
    fun `equal cell recharges the barrier`() {
        val use = GotrDefenceRules.useCell(2, 40, 2)
        assertEquals(2, use.tier)
        assertEquals(65, use.hitpoints)
        assertEquals(5, use.energy)
        assertEquals("recharges", use.verb)
    }

    @Test
    fun `higher cell still only raises one tier`() {
        val use = GotrDefenceRules.useCell(1, 50, 4)
        assertEquals(2, use.tier)
        assertEquals(100, use.hitpoints)
        assertEquals(22, use.energy)
    }

    @Test
    fun `overcharged cell cannot heal a full barrier past its cap`() {
        val use = GotrDefenceRules.useCell(4, 400, 4)
        assertEquals(4, use.tier)
        assertEquals(400, use.hitpoints)
        assertEquals(15, use.energy)
    }

    @Test
    fun `invalid tiers are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { GotrDefenceRules.useCell(0, 0, 0) }
        assertThrows(IllegalArgumentException::class.java) { GotrDefenceRules.useCell(5, 0, 1) }
    }
}
