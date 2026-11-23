package org.rsmod.content.minigames.gotr

import dev.openrune.types.MoveRestrict
import dev.openrune.types.NpcMode
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.route.RouteFactory
import org.rsmod.game.entity.Npc
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.loc.LocInfo
import org.rsmod.game.loc.LocShape
import org.rsmod.map.CoordGrid

@Singleton
internal class GotrDefence
@Inject
constructor(
    private val locs: LocRepository,
    private val npcs: NpcRepository,
    private val routes: RouteFactory,
) {
    private val barriers = SITES.associateWith { Barrier(it) }
    private val guardians = mutableListOf<Npc>()

    fun guardianCount(): Int = guardians.count { it.isSlotAssigned }

    fun guardianLimit(): Int = GotrDefenceRules.GUARDIAN_LIMIT

    fun reset() {
        for (barrier in barriers.values) {
            barrier.visual?.let { locs.del(it, Int.MAX_VALUE) }
            barrier.visual = null
            barrier.tier = 0
            barrier.hp = 0
            barrier.broken = false
            replaceTile(barrier, INACTIVE_TILE)
        }
        for (guardian in guardians) {
            if (guardian.isSlotAssigned) {
                npcs.del(guardian, Int.MAX_VALUE)
            }
        }
        guardians.clear()
    }

    fun isCellTile(coords: CoordGrid): Boolean = barriers.keys.any { it.tile == coords }

    fun needsRepair(coords: CoordGrid): Boolean =
        barriers.values.firstOrNull { it.site.tile == coords }?.broken == true

    fun repair(coords: CoordGrid): Boolean {
        val barrier = barriers.values.firstOrNull { it.site.tile == coords && it.broken } ?: return false
        barrier.broken = false
        replaceTile(barrier, INACTIVE_TILE)
        return true
    }

    fun placeCell(coords: CoordGrid, tier: Int): GotrDefenceRules.CellUse? {
        val barrier = barriers.values.firstOrNull { it.site.tile == coords } ?: return null
        if (barrier.broken) {
            return null
        }
        val use = GotrDefenceRules.useCell(barrier.tier, barrier.hp, tier)
        val changed = barrier.tier != use.tier
        barrier.tier = use.tier
        barrier.hp = use.hitpoints
        if (changed) {
            barrier.visual?.let { locs.del(it, Int.MAX_VALUE) }
            val suffix = if (barrier.site.size == 3) "_3x3" else ""
            barrier.visual =
                locs.add(
                    barrier.site.wall,
                    "loc.gotr_barrier_tier${use.tier}$suffix",
                    Int.MAX_VALUE,
                    LocAngle[barrier.site.wallAngle],
                    LocShape[barrier.site.wallShape],
                )
            replaceTile(barrier, "loc.gotr_cell_tile_tier${use.tier}")
        }
        return use
    }

    fun assemble(tier: Int, catalytic: Boolean): Boolean {
        if (guardianCount() >= guardianLimit()) {
            return false
        }
        val symbols = if (catalytic) CATALYTIC_GUARDIANS else ELEMENTAL_GUARDIANS
        val start = CoordGrid(if (catalytic) 3609 else 3620, 9491, 0)
        val npc = Npc(symbols[tier - 1], start)
        npc.mode = NpcMode.None
        npc.ignoreCombatInteractions = true
        npc.moveRestrict = MoveRestrict.PassThru
        npc.baseHitpointsLvl = GotrDefenceRules.GUARDIAN_HITPOINTS[tier - 1]
        npc.hitpoints = npc.baseHitpointsLvl
        npc.respawns = false
        npcs.add(npc, Int.MAX_VALUE)
        guardians += npc
        walkTowards(npc, CoordGrid(if (catalytic) 3606 else 3623, 9514, 0))
        return true
    }

    private fun walkTowards(npc: Npc, target: CoordGrid) {
        if (npc.coords == target) {
            return
        }
        val route = routes.create(npc.avatar, target)
        npc.walk(route.map { CoordGrid(it.x, it.z, it.level) })
    }

    private fun replaceTile(barrier: Barrier, symbol: String) {
        locs.findExact(barrier.site.tile, LocShape.GroundDecor)?.let { locs.del(it, Int.MAX_VALUE) }
        locs.add(
            barrier.site.tile,
            symbol,
            Int.MAX_VALUE,
            LocAngle[barrier.site.tileAngle],
            LocShape.GroundDecor,
        )
    }

    private data class Site(
        val tile: CoordGrid,
        val tileAngle: Int,
        val wall: CoordGrid,
        val size: Int,
        val wallShape: Int,
        val wallAngle: Int,
    )

    private data class Barrier(
        val site: Site,
        var tier: Int = 0,
        var hp: Int = 0,
        var broken: Boolean = false,
        var visual: LocInfo? = null,
    )

    private companion object {
        const val INACTIVE_TILE = "loc.gotr_cell_tile_inactive"

        val ELEMENTAL_GUARDIANS =
            listOf(
                "npc.gotr_guardian_air",
                "npc.gotr_guardian_water",
                "npc.gotr_guardian_earth",
                "npc.gotr_guardian_fire",
            )
        val CATALYTIC_GUARDIANS =
            listOf(
                "npc.gotr_guardian_mind",
                "npc.gotr_guardian_chaos",
                "npc.gotr_guardian_death",
                "npc.gotr_guardian_blood",
            )

        val SITES =
            listOf(
                Site(CoordGrid(3608, 9503, 0), 3, CoordGrid(3605, 9502, 0), 3, 10, 1),
                Site(CoordGrid(3609, 9507, 0), 3, CoordGrid(3607, 9507, 0), 2, 11, 1),
                Site(CoordGrid(3611, 9509, 0), 0, CoordGrid(3610, 9510, 0), 2, 11, 1),
                Site(CoordGrid(3615, 9510, 0), 0, CoordGrid(3614, 9511, 0), 3, 10, 0),
                Site(CoordGrid(3619, 9509, 0), 0, CoordGrid(3619, 9510, 0), 2, 11, 2),
                Site(CoordGrid(3621, 9507, 0), 1, CoordGrid(3622, 9507, 0), 2, 11, 2),
                Site(CoordGrid(3622, 9503, 0), 1, CoordGrid(3623, 9502, 0), 3, 10, 3),
            )
    }
}
