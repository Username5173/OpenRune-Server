package org.rsmod.content.bosses.kalphitequeen

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.instances.events.InstanceEndedEvent
import org.rsmod.api.instances.events.InstancePlayerJoinEvent
import org.rsmod.api.instances.events.InstancePlayerLeaveEvent
import org.rsmod.api.instances.events.instanceEventId
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.script.onEvent
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.loc.LocShape
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

@Singleton
class KalphiteQueenBraziers
@Inject
constructor(
    private val locRepo: LocRepository,
    private val instance: KalphiteQueenInstance,
) {
    fun refresh() {
        val lit = instance.instanceOccupants() > 0
        for ((coords, angle) in BRAZIERS) {
            val loc = if (lit) BRAZIER_ON else BRAZIER_OFF
            locRepo.add(coords, loc, Int.MAX_VALUE, angle, LocShape.CentrepieceStraight)
        }
    }

    fun debugState(): String =
        BRAZIERS.joinToString(" ") { (coords, _) ->
            val loc = locRepo.findExact(coords, LocShape.CentrepieceStraight)
            "$coords=${loc?.id}"
        }

    private companion object {
        private const val BRAZIER_ON = "loc.kalphite_ironman_brazier_multi_on"
        private const val BRAZIER_OFF = "loc.kalphite_ironman_brazier_multi_off"

        private val BRAZIERS =
            listOf(
                CoordGrid(3507, 9491, 2) to LocAngle.West,
                CoordGrid(3507, 9505, 2) to LocAngle.South,
            )
    }
}

class KalphiteQueenBrazierScript @Inject constructor(private val braziers: KalphiteQueenBraziers) :
    PluginScript() {
    override fun ScriptContext.startup() {
        val eventId = instanceEventId(KalphiteQueenInstance.KEY)
        onEvent<InstancePlayerJoinEvent>(eventId) { braziers.refresh() }
        onEvent<InstancePlayerLeaveEvent>(eventId) { braziers.refresh() }
        onEvent<InstanceEndedEvent>(eventId) { braziers.refresh() }
    }
}
