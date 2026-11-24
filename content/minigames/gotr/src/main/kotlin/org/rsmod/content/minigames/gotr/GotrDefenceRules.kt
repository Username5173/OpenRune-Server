package org.rsmod.content.minigames.gotr

internal object GotrDefenceRules {
    const val REPAIR_FRAGMENTS = 12
    const val REPAIR_ENERGY = 25
    const val GUARDIAN_LIMIT = 10

    val CELLS =
        listOf(
            "obj.gotr_cell_tier1",
            "obj.gotr_cell_tier2",
            "obj.gotr_cell_tier3",
            "obj.gotr_cell_tier4",
        )
    val BARRIER_HITPOINTS = listOf(50, 100, 200, 400)
    val GUARDIAN_HITPOINTS = listOf(10, 20, 30, 50)
    val HEALING = listOf(10, 25, 50, 100)
    val RECHARGE_ENERGY = listOf(2, 5, 9, 15)
    val PLACING_ENERGY = listOf(17, 20, 24, 30)
    val STRENGTHEN_ENERGY = listOf(0, 7, 13, 22)
    val GUARDIAN_ENERGY = listOf(6, 15, 27, 45)
    val BARRIER_XP = listOf(30.0, 100.0, 180.0, 250.0)

    data class CellUse(
        val tier: Int,
        val hitpoints: Int,
        val energy: Int,
        val verb: String,
    )

    fun useCell(barrierTier: Int, hitpoints: Int, cellTier: Int): CellUse {
        require(barrierTier in 0..4 && cellTier in 1..4)
        return when {
            barrierTier == 0 ->
                CellUse(
                    cellTier,
                    BARRIER_HITPOINTS[cellTier - 1],
                    PLACING_ENERGY[cellTier - 1],
                    "creates",
                )
            cellTier > barrierTier -> {
                val tier = barrierTier + 1
                CellUse(
                    tier,
                    BARRIER_HITPOINTS[tier - 1],
                    STRENGTHEN_ENERGY[cellTier - 1],
                    "strengthens",
                )
            }
            else ->
                CellUse(
                    barrierTier,
                    (hitpoints + HEALING[cellTier - 1])
                        .coerceAtMost(BARRIER_HITPOINTS[barrierTier - 1]),
                    RECHARGE_ENERGY[cellTier - 1],
                    "recharges",
                )
        }
    }
}
