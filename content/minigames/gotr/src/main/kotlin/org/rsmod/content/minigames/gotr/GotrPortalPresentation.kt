package org.rsmod.content.minigames.gotr

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.map.CoordGrid

@Singleton
internal class GotrPortalPresentation
@Inject
constructor(private val locs: LocRepository, private val world: WorldRepository) {
    private var active: Set<String> = emptySet()
    private var nextPulse = Int.MIN_VALUE

    fun sync(elementalRune: String?, catalyticRune: String?, open: Boolean, cycle: Int) {
        val next =
            if (!open) {
                emptySet()
            } else {
                setOfNotNull(normalize(elementalRune), normalize(catalyticRune))
                    .filterTo(linkedSetOf()) { it in PLACEMENTS }
            }
        if (next == active && cycle < nextPulse) {
            return
        }
        for ((rune, coords) in PLACEMENTS) {
            val type = "loc.gotr_portal_$rune".asRSCM(RSCMType.LOC)
            val loc = locs.findAll(coords).firstOrNull { it.id == type } ?: continue
            world.locAnim(loc, if (rune in next) ACTIVE_ANIM else INACTIVE_ANIM)
        }
        active = next
        nextPulse = cycle + 3
    }

    private fun normalize(rune: String?): String? =
        rune?.removePrefix("obj.")?.removeSuffix("rune")

    private companion object {
        const val INACTIVE_ANIM = "seq.statue_runestone01_inactive"
        const val ACTIVE_ANIM = "seq.statue_runestone01_active"

        val PLACEMENTS =
            mapOf(
                "air" to CoordGrid(3617, 9494, 0),
                "water" to CoordGrid(3623, 9500, 0),
                "earth" to CoordGrid(3623, 9505, 0),
                "fire" to CoordGrid(3617, 9511, 0),
                "mind" to CoordGrid(3612, 9494, 0),
                "body" to CoordGrid(3608, 9496, 0),
                "cosmic" to CoordGrid(3621, 9496, 0),
                "chaos" to CoordGrid(3606, 9500, 0),
                "nature" to CoordGrid(3621, 9509, 0),
                "law" to CoordGrid(3608, 9509, 0),
                "death" to CoordGrid(3606, 9505, 0),
                "blood" to CoordGrid(3612, 9511, 0),
            )
    }
}
