package org.rsmod.content.minigames.gotr

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.loc.LocInfo
import org.rsmod.game.loc.LocShape
import org.rsmod.map.CoordGrid

@Singleton
internal class GotrHugePortal @Inject constructor(private val locs: LocRepository) {
    private var bottom: LocInfo? = null

    fun open(site: CoordGrid) {
        locs.add(
            site,
            "loc.gotr_agility_portal_top",
            OPEN_TICKS,
            LocAngle.North,
            LocShape[10],
        )
        if (bottom == null) {
            bottom =
                locs.add(
                    BOTTOM_TILE,
                    "loc.gotr_agility_portal_bottom_parent",
                    Int.MAX_VALUE,
                    LocAngle.North,
                    LocShape[10],
                )
        }
    }

    fun reset() {
        bottom?.let { locs.del(it, Int.MAX_VALUE) }
        bottom = null
    }

    private companion object {
        const val OPEN_TICKS = 44
        val BOTTOM_TILE = CoordGrid(3593, 9503, 0)
    }
}
