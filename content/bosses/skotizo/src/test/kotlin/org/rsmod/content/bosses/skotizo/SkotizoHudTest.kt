package org.rsmod.content.bosses.skotizo

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test

class SkotizoHudTest {
    @Test
    fun `hud flags are ordered west east south north`() {
        assertArrayEquals(
            intArrayOf(1, 0, 0, 0),
            SkotizoArena.hudFlags(setOf(SkotizoArena.AltarDirection.WEST)),
        )
        assertArrayEquals(
            intArrayOf(0, 1, 0, 0),
            SkotizoArena.hudFlags(setOf(SkotizoArena.AltarDirection.EAST)),
        )
        assertArrayEquals(
            intArrayOf(0, 0, 1, 0),
            SkotizoArena.hudFlags(setOf(SkotizoArena.AltarDirection.SOUTH)),
        )
        assertArrayEquals(
            intArrayOf(0, 0, 0, 1),
            SkotizoArena.hudFlags(setOf(SkotizoArena.AltarDirection.NORTH)),
        )
    }

    @Test
    fun `all active flags are ones`() {
        assertArrayEquals(
            intArrayOf(1, 1, 1, 1),
            SkotizoArena.hudFlags(SkotizoArena.AltarDirection.entries.toSet()),
        )
    }
}
