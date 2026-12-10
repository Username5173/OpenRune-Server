package org.rsmod.content.quest.area.alkharid.templeoftheeye

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TempleOfTheEyeTutorialRulesTest {
    @Test
    fun `cell charging upgrades but never downgrades`() {
        assertEquals(1, TutorialRules.chargedCellTier(current = 0, altar = 1))
        assertEquals(2, TutorialRules.chargedCellTier(current = 0, altar = 2))
        assertEquals(2, TutorialRules.chargedCellTier(current = 1, altar = 2))
        assertEquals(2, TutorialRules.chargedCellTier(current = 2, altar = 1))
    }

    @Test
    fun `powering consumes exactly five stones`() {
        assertFalse(TutorialRules.canPower(4))
        assertTrue(TutorialRules.canPower(5))
        assertTrue(TutorialRules.canPower(6))
        assertEquals(0, TutorialRules.stonesAfterPower(0))
        assertEquals(0, TutorialRules.stonesAfterPower(5))
        assertEquals(1, TutorialRules.stonesAfterPower(6))
    }

    @Test
    fun `cell items map to their tiers`() {
        assertEquals(0, TutorialRules.cellTier(Tutorial.UNCHARGED_CELL))
        assertEquals(1, TutorialRules.cellTier(Tutorial.WEAK_CELL))
        assertEquals(2, TutorialRules.cellTier(Tutorial.MEDIUM_CELL))
        assertEquals(Tutorial.UNCHARGED_CELL, TutorialRules.cellItem(0))
        assertEquals(Tutorial.WEAK_CELL, TutorialRules.cellItem(1))
        assertEquals(Tutorial.MEDIUM_CELL, TutorialRules.cellItem(2))
    }

    @Test
    fun `tutorial runecraft experience totals the osrs 4210`() {
        val xp =
            Tutorial.XP_BARRIER +
                Tutorial.XP_GUARDIAN * 2 +
                Tutorial.XP_MIND_ALTAR_ESSENCE * 5 +
                Tutorial.XP_BARRIER_RECHARGE +
                Tutorial.XP_POWER +
                Tutorial.XP_WATER_ALTAR_ESSENCE * 5 +
                Tutorial.XP_POWER +
                Tutorial.XP_MEDIUM_GUARDIAN +
                Tutorial.XP_WATER_ALTAR_ESSENCE * 5 +
                Tutorial.XP_MEDIUM_BARRIER +
                Tutorial.XP_FINAL_POWER
        assertEquals(4_210.0, xp)
    }

    @Test
    fun `abyssal creatures escalate with the tutorial stage`() {
        assertEquals(-1, TutorialRules.creatureTier(Tutorial.CELL_PLACED))
        assertEquals(0, TutorialRules.creatureTier(Tutorial.MORE_CREATURES))
        assertEquals(0, TutorialRules.creatureTier(Tutorial.SEE_FELIX))
        assertEquals(0, TutorialRules.creatureTier(Tutorial.RUNIC_ENERGY))
        assertEquals(1, TutorialRules.creatureTier(Tutorial.SHOW_ESSENCE))
        assertEquals(1, TutorialRules.creatureTier(Tutorial.WATER_PORTAL - 1))
        assertEquals(2, TutorialRules.creatureTier(Tutorial.WATER_PORTAL))
        assertEquals(2, TutorialRules.creatureTier(Tutorial.MORE_POWER))
        assertEquals(2, TutorialRules.creatureTier(Tutorial.TALISMAN_RETURN))
        assertEquals(3, TutorialRules.creatureTier(Tutorial.CHARGE_BARRIER))
        assertEquals(3, TutorialRules.creatureTier(Tutorial.CLOSE_RIFT))
    }
}
