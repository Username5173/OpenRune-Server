package org.rsmod.content.bosses.kalphitequeen

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.game.MapClock
import org.rsmod.game.entity.PlayerList

@Singleton
class KalphiteQueenLairState
@Inject
constructor(
    private val instance: KalphiteQueenInstance,
    private val playerList: PlayerList,
    private val worldClock: MapClock,
) {
    private var lastOccupiedCycle: Int = -1

    fun tick() {
        if (occupants() > 0) {
            lastOccupiedCycle = worldClock.cycle
        }
    }

    fun occupants(): Int = sharedOccupants() + instance.instanceOccupants()

    fun debugSummary(): String =
        "occupants=${occupants()} shared=${sharedOccupants()} " +
            "instances=${instance.instanceOccupants()} lastOccupied=$lastOccupiedCycle"

    fun peek(access: ProtectedAccess) =
        with(access) {
            val count = occupants()
            if (count == 0) {
                mes("You peek down and see no adventurers inside the lair.${emptySuffix()}")
                return
            }
            val noun = if (count == 1) "one adventurer" else "$count adventurers"
            mes("You peek down and see $noun inside the lair.")
        }

    fun listen(access: ProtectedAccess) =
        with(access) {
            val count = occupants()
            // UNVERIFIED: the exact listen wording; the peek wording is captured in-game.
            if (count == 0) {
                mes("You listen and hear no adventurers inside the lair.${emptySuffix()}")
                return
            }
            val noun = if (count == 1) "one adventurer" else "$count adventurers"
            mes("You listen and hear $noun inside the lair.")
        }

    private fun sharedOccupants(): Int =
        playerList.count { player ->
            val coords = player.coords
            coords.level == CHAMBER_LEVEL &&
                coords.x in CHAMBER_MIN_X..CHAMBER_MAX_X &&
                coords.z in CHAMBER_MIN_Z..CHAMBER_MAX_Z
        }

    private fun emptySuffix(): String {
        if (lastOccupiedCycle < 0) {
            return ""
        }
        val ticks = worldClock.cycle - lastOccupiedCycle
        val duration =
            if (ticks < TICKS_PER_MINUTE) {
                "less than a minute"
            } else {
                val minutes = ticks / TICKS_PER_MINUTE
                if (minutes == 1) "1 minute" else "$minutes minutes"
            }
        return " It has been empty for $duration."
    }

    private companion object {
        private const val CHAMBER_LEVEL = 0
        private const val CHAMBER_MIN_X = 3456
        private const val CHAMBER_MAX_X = 3519
        private const val CHAMBER_MIN_Z = 9472
        private const val CHAMBER_MAX_Z = 9535
        private const val TICKS_PER_MINUTE = 100
    }
}
