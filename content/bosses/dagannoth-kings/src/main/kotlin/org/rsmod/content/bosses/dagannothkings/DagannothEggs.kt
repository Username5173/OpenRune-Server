package org.rsmod.content.bosses.dagannothkings

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.hunt.HuntVis
import jakarta.inject.Inject
import org.rsmod.annotations.InternalApi
import org.rsmod.api.hunt.Hunt
import org.rsmod.api.npc.aggression.AggressionTolerance
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.script.onAiTimer
import org.rsmod.api.script.onEvent
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.npc.NpcStateEvents
import org.rsmod.map.zone.ZoneKey
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class DagannothEggs
@Inject
constructor(
    private val hunt: Hunt,
    private val npcs: NpcRepository,
    private val world: WorldRepository,
    private val tolerance: AggressionTolerance,
) : PluginScript() {

    override fun ScriptContext.startup() {
        for (egg in EGGS) {
            onAiTimer(egg) { tick(npc) }
        }
        onEvent<NpcStateEvents.Respawn> {
            if (npc.type.id in EGG_IDS) {
                npc.aiTimer(EGG_TIMER)
            }
        }
    }

    private fun tick(npc: Npc) {
        if (!npc.isVisible) {
            return
        }
        when (npc.visType.id) {
            EGG1_ID -> hatchEgg1(npc)
            EGG2_ID -> hatchEgg2(npc)
            EGG3_ID -> npcs.despawn(npc, EGG_RESPAWN_TICKS)
        }
    }

    private fun hatchEgg1(npc: Npc) {
        val players =
            hunt.findPlayers(npc.coords, HATCH_RANGE, HuntVis.Off).filter {
                it.coords.level == npc.coords.level && npc.isWithinDistance(it, HATCH_RANGE)
            }
        if (players.none()) {
            return
        }
        val adults = nearbyAdults(npc)
        if (adults.isEmpty()) {
            return
        }
        val trigger =
            players.firstOrNull { player ->
                adults.any { adult -> !tolerance.isTolerant(adult, player) }
            } ?: return
        world.soundArea(npc.coords, "synth.dagganoth_egg_open", loops = 15, radius = 5)
        hatch(npc, EGG2, EGG1_TICKS)
        npc.facePlayer(trigger)
    }

    private fun hatchEgg2(npc: Npc) {
        npc.resetFaceEntity()
        hatch(npc, EGG3, EGG3_TICKS)
        spawnCritter(npc)
    }

    private fun nearbyAdults(egg: Npc): List<Npc> {
        val zone = ZoneKey.from(egg.coords)
        return npcs
            .findAll(zone, zoneRadius = ADULT_SEARCH_ZONE_RADIUS)
            .filter { adult ->
                adult.visType.id in ADULT_IDS &&
                    adult.isVisible &&
                    adult.hitpoints > 0 &&
                    adult.coords.level == egg.coords.level &&
                    adult.coords.chebyshevDistance(egg.coords) <= ADULT_SEARCH_RANGE
            }
            .toList()
    }

    @OptIn(InternalApi::class)
    private fun hatch(npc: Npc, next: String, delay: Int = 0) {
        val type = checkNotNull(ServerCacheManager.getNpc(next.asRSCM(RSCMType.NPC)))
        npc.transmog(type, Int.MAX_VALUE)
        npc.assignUid()
        npc.aiTimer = delay
    }

    private fun spawnCritter(egg: Npc) {
        val type = checkNotNull(ServerCacheManager.getNpc(SPAWN.asRSCM(RSCMType.NPC)))
        val critter = Npc(type, egg.coords)
        npcs.add(critter, Int.MAX_VALUE)
        critter.respawns = false
    }

    private companion object {
        const val EGG1 = "npc.dungeon_dagganoth_egg1"
        const val EGG2 = "npc.dungeon_dagganoth_egg2"
        const val EGG3 = "npc.dungeon_dagganoth_egg3"
        const val SPAWN = "npc.dagganoth_critter"

        const val ADULT_LIGHTER = "npc.dungeon_dagganoth_lighter"
        const val ADULT_LIGHTER_DEEPER = "npc.dungeon_dagganoth_lighter_deeper"
        const val ADULT_MAINROOM = "npc.dungeon_dagganoth_mainroom"
        const val ADULT_MAINROOM_DEEPER = "npc.dungeon_dagganoth_mainroom_deeper"

        const val HATCH_RANGE = 4
        const val ADULT_SEARCH_RANGE = 10
        const val ADULT_SEARCH_ZONE_RADIUS = 2
        const val EGG1_TICKS = 4
        const val EGG3_TICKS = 2
        const val EGG_RESPAWN_TICKS = 500
        const val EGG_TIMER = 1

        val EGGS = listOf(EGG1, EGG2, EGG3)
        val ADULT_TYPES = listOf(ADULT_LIGHTER, ADULT_LIGHTER_DEEPER, ADULT_MAINROOM, ADULT_MAINROOM_DEEPER)

        val EGG1_ID = EGG1.asRSCM(RSCMType.NPC)
        val EGG2_ID = EGG2.asRSCM(RSCMType.NPC)
        val EGG3_ID = EGG3.asRSCM(RSCMType.NPC)
        val EGG_IDS = setOf(EGG1_ID, EGG2_ID, EGG3_ID)
        val ADULT_IDS = ADULT_TYPES.map { it.asRSCM(RSCMType.NPC) }.toSet()
    }
}
