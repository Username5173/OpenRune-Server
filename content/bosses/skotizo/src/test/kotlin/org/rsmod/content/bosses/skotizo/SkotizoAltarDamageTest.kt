package org.rsmod.content.bosses.skotizo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SkotizoAltarDamageTest {

    @Test
    fun `no active altars means full damage`() {
        assertEquals(100, SkotizoArena.reductionPercent(0, demonbane = false))
        assertEquals(100, SkotizoArena.reductionPercent(0, demonbane = true))
    }

    @Test
    fun `demonbane reduces damage by 15 percent per altar`() {
        assertEquals(85, SkotizoArena.reductionPercent(1, demonbane = true))
        assertEquals(70, SkotizoArena.reductionPercent(2, demonbane = true))
        assertEquals(55, SkotizoArena.reductionPercent(3, demonbane = true))
        assertEquals(40, SkotizoArena.reductionPercent(4, demonbane = true))
    }

    @Test
    fun `other weapons reduce damage by 25 percent per altar`() {
        assertEquals(75, SkotizoArena.reductionPercent(1, demonbane = false))
        assertEquals(50, SkotizoArena.reductionPercent(2, demonbane = false))
        assertEquals(25, SkotizoArena.reductionPercent(3, demonbane = false))
        assertEquals(0, SkotizoArena.reductionPercent(4, demonbane = false))
    }

    @Test
    fun `reduction never goes below zero`() {
        assertEquals(0, SkotizoArena.reductionPercent(6, demonbane = false))
    }
}
