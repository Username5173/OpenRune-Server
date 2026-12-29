package org.rsmod.content.drops.tables.monsters

import dtx.core.ArgMap
import dtx.impl.chance.MultiChanceTable
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.rsmod.api.droptable.DropRateBoosts
import org.rsmod.api.droptable.DropRollItem
import org.rsmod.game.entity.Player

class SkotizoDropTableTest {
    @Test
    fun `ties pick the base piece first`() {
        val counts = mapOf("obj.cata_totem1" to 2, "obj.cata_totem2" to 2, "obj.cata_totem3" to 2)
        assertEquals("obj.cata_totem1", leastOwnedTotemPiece(counts))
    }

    @Test
    fun `the piece with the fewest owned is chosen`() {
        val counts = mapOf("obj.cata_totem1" to 4, "obj.cata_totem2" to 1, "obj.cata_totem3" to 3)
        assertEquals("obj.cata_totem2", leastOwnedTotemPiece(counts))
    }

    @Test
    fun `missing pieces count as zero`() {
        val counts = mapOf("obj.cata_totem1" to 1, "obj.cata_totem2" to 1)
        assertEquals("obj.cata_totem3", leastOwnedTotemPiece(counts))
    }

    @Test
    fun `elite clue chance uses combat achievements and clue rate boosts`() {
        val tertiaries =
            skotizoDropTable.tableEntries.last() as MultiChanceTable<Player, DropRollItem>
        val clueEntry = tertiaries.tableEntries.first()
        val player = mockk<Player>(relaxed = true)
        val previous = DropRateBoosts.clueScrollBoostPercent
        try {
            DropRateBoosts.clueScrollBoostPercent = { _, _ -> 0 }
            assertEquals(25.0, clueEntry.chanceFor(player, ArgMap.Empty), 1e-9)

            DropRateBoosts.clueScrollBoostPercent = { _, _ -> 25 }
            assertEquals(100.0 / 3, clueEntry.chanceFor(player, ArgMap.Empty), 1e-9)
        } finally {
            DropRateBoosts.clueScrollBoostPercent = previous
        }
    }
}
