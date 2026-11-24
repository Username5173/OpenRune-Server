package org.rsmod.content.minigames.gotr

import org.rsmod.api.random.GameRandom
import org.rsmod.map.CoordGrid

internal object GotrRules {
    const val LOBBY_TICKS = 50
    const val PREPARATION_TICKS = 201
    const val CLOSING_TICKS = 32
    const val ENDED_TICKS = 54
    const val FIRST_ATTACK_TICKS = 201
    const val WAVE_TICKS = 76
    const val FIRST_PORTAL_TICKS = 202
    const val PORTAL_ROTATION_TICKS = 33
    const val FIRST_HUGE_PORTAL_TICKS = 266
    const val HUGE_PORTAL_CADENCE_TICKS = 230
    const val HUGE_PORTAL_OPEN_TICKS = 44
    val HUGE_PORTAL_BOTTOM_TILE = CoordGrid(3593, 9503, 0)
    const val INTENSIFY_PERCENT = 60
    const val TARGET_PER_PLAYER = 250
    const val OVERFLOW_THRESHOLD = 20
    const val TARGET_PER_PLAYER_OVERFLOW = 200
    const val START_POWER_DIVISOR = 10
    const val PAYOUT_MIN_ENERGY = 300
    const val RECHARGE_XP_CAP = 2_500
    const val RECHARGE_ENERGY_CAP = 450
    const val XP_PER_LEVEL_ON_CLOSE = 45
    const val ENERGY_PER_POINT = 100
    const val PER_TYPE_ENERGY_CAP = 1_000
    const val TOTAL_ENERGY_CAP = 1_200
    const val TOTAL_ENERGY_CAP_YEW = 1_320
    const val MAX_SEARCHES = 65_535
    const val RC_XP_PER_STONE = 5.0
    const val ENERGY_PER_STONE = 2
    const val POLY_ENERGY_PER_STONE = 3

    val LOBBY_ARRIVAL: CoordGrid = CoordGrid(3615, 9481, 0)
    val ARENA_ARRIVAL: CoordGrid = CoordGrid(3615, 9484, 0)
    val BARRIER: CoordGrid = CoordGrid(3613, 9483, 0)

    val ELEMENTAL_RUNES =
        listOf("obj.airrune", "obj.waterrune", "obj.earthrune", "obj.firerune")
    val CATALYTIC_RUNES =
        listOf(
            "obj.mindrune",
            "obj.chaosrune",
            "obj.deathrune",
            "obj.bloodrune",
            "obj.bodyrune",
            "obj.cosmicrune",
            "obj.naturerune",
            "obj.lawrune",
        )
    val MEDIUM_ELEMENTAL_RUNES = listOf("obj.waterrune", "obj.earthrune", "obj.firerune")
    val MEDIUM_CATALYTIC_RUNES =
        listOf(
            "obj.cosmicrune",
            "obj.chaosrune",
            "obj.naturerune",
            "obj.lawrune",
            "obj.deathrune",
            "obj.bloodrune",
        )

    fun elementalPortalPool(rotation: Int): List<String> =
        if (rotation < 2) MEDIUM_ELEMENTAL_RUNES else ELEMENTAL_RUNES

    fun catalyticPortalPool(rotation: Int): List<String> =
        if (rotation < 2) MEDIUM_CATALYTIC_RUNES else CATALYTIC_RUNES

    const val TEMPLE_MIN_X = 3584
    const val TEMPLE_MAX_X = 3647
    const val TEMPLE_MIN_Z = 9408
    const val TEMPLE_MAX_Z = 9535
    const val ARENA_MIN_X = 3600
    const val ARENA_MAX_X = 3635
    const val ARENA_MIN_Z = 9484
    const val ARENA_MAX_Z = 9529

    fun targetFor(members: Int): Int {
        val count = members.coerceAtLeast(1)
        val normal = minOf(count, OVERFLOW_THRESHOLD) * TARGET_PER_PLAYER
        val overflow = maxOf(count - OVERFLOW_THRESHOLD, 0) * TARGET_PER_PLAYER_OVERFLOW
        return normal + overflow
    }

    fun pointsFor(energy: Int, random: GameRandom): Int {
        val whole = energy / ENERGY_PER_POINT
        val remainder = energy % ENERGY_PER_POINT
        val roundUp = remainder > 0 && random.of(ENERGY_PER_POINT) < remainder
        return whole + if (roundUp) 1 else 0
    }

    fun isInTemple(coords: CoordGrid): Boolean =
        coords.level == 0 &&
            coords.x in TEMPLE_MIN_X..TEMPLE_MAX_X &&
            coords.z in TEMPLE_MIN_Z..TEMPLE_MAX_Z

    fun isInArena(coords: CoordGrid): Boolean =
        coords.level == 0 &&
            coords.x in ARENA_MIN_X..ARENA_MAX_X &&
            coords.z in ARENA_MIN_Z..ARENA_MAX_Z

    fun barrierExit(coords: CoordGrid): CoordGrid =
        CoordGrid(coords.x.coerceIn(3613, 3617), if (isInArena(coords)) LOBBY_ARRIVAL.z else ARENA_ARRIVAL.z, 0)
}
