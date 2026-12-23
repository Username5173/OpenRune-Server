package org.rsmod.content.bosses.kalphitequeen

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.map.Direction

class KalphiteQueenParityTest {

    @Test
    fun `projectile end times match captured packet logs`() {
        assertEquals(190, KalphiteQueen.magicEndTime(secondForm = false, distance = 12))
        assertEquals(175, KalphiteQueen.magicEndTime(secondForm = false, distance = 11))
        assertEquals(85, KalphiteQueen.magicEndTime(secondForm = false, distance = 5))
        assertEquals(55, KalphiteQueen.magicEndTime(secondForm = false, distance = 3))
        assertEquals(46, KalphiteQueen.magicEndTime(secondForm = true, distance = 12))
        assertEquals(22, KalphiteQueen.magicEndTime(secondForm = true, distance = 4))

        assertEquals(106, KalphiteQueen.rangedEndTime(distance = 12))
        assertEquals(42, KalphiteQueen.rangedEndTime(distance = 4))
        assertEquals(34, KalphiteQueen.rangedEndTime(distance = 3))
    }

    @Test
    fun `magic chains advance start time by the travel duration`() {
        val firstMagicD3 = 45 + KalphiteQueen.magicTravelTime(secondForm = false, distance = 3)
        assertEquals(55, firstMagicD3)
        assertEquals(80, firstMagicD3 + KalphiteQueen.magicTravelTime(false, 4))
        assertEquals(19, 10 + KalphiteQueen.magicTravelTime(secondForm = true, distance = 3))
    }

    @Test
    fun `projectile hit delays match captured impacts`() {
        assertEquals(2, KalphiteQueen.magicHitDelay(55))
        assertEquals(1, KalphiteQueen.magicHitDelay(22))
        assertEquals(1, KalphiteQueen.rangedHitDelay(34))
        assertEquals(3, KalphiteQueen.rangedHitDelay(98))
    }

    @Test
    fun `cocoon rotation selects the captured worker exit direction`() {
        assertEquals(Direction.West, kqWorkerDirection(LocAngle.West))
        assertEquals(Direction.North, kqWorkerDirection(LocAngle.North))
        assertEquals(Direction.East, kqWorkerDirection(LocAngle.East))
        assertEquals(Direction.South, kqWorkerDirection(LocAngle.South))
    }

    @Test
    fun `tattered head is granted once from the 256th kill onwards`() {
        assertFalse(shouldGrantTatteredHead(kills = 255, alreadyClaimed = false))
        assertTrue(shouldGrantTatteredHead(kills = 256, alreadyClaimed = false))
        assertTrue(shouldGrantTatteredHead(kills = 300, alreadyClaimed = false))
        assertFalse(shouldGrantTatteredHead(kills = 256, alreadyClaimed = true))
        assertFalse(shouldGrantTatteredHead(kills = 300, alreadyClaimed = true))
    }
}
