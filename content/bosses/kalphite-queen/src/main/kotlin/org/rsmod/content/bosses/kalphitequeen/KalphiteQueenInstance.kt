package org.rsmod.content.bosses.kalphitequeen

import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.instances.DEFAULT_EMPTY_INSTANCE_RECLAIM_TICKS
import org.rsmod.api.instances.DEFAULT_INSTANCE_GRACE_TICKS
import org.rsmod.api.instances.InstanceAccess
import org.rsmod.api.instances.InstanceArea
import org.rsmod.api.instances.InstanceManager
import org.rsmod.api.instances.InstanceNpc
import org.rsmod.api.instances.InstanceSession
import org.rsmod.api.instances.InstanceSpec
import org.rsmod.api.instances.RegionLocal
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.game.MapClock
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid

@Singleton
class KalphiteQueenInstance
@Inject
constructor(
    private val manager: InstanceManager,
    private val worldClock: MapClock,
) {

    fun session(player: Player): InstanceSession? =
        manager.sessionForPlayer(player)?.takeIf { it.key == KEY }

    fun instanceOccupants(): Int = manager.sessionsForKey(KEY).sumOf { it.occupants.size }

    suspend fun enter(access: ProtectedAccess): Boolean =
        with(access) {
            if (session(player) != null) {
                return false
            }
            val owned = player.uuid?.let { manager.sessionOwnedBy(KEY, it) }
            if (owned != null) {
                return apply(manager.join(player, owned, worldClock.cycle, forceAccess = true))
            }
            if (manager.sessionForPlayer(player) != null) {
                mes("You are already inside an instance.")
                return false
            }
            apply(manager.create(player, KEY, SPEC, InstanceAccess.Private, worldClock.cycle))
        }

    suspend fun leave(access: ProtectedAccess): Boolean =
        with(access) {
            val session = session(player) ?: return false
            val exit = manager.leave(player, session, worldClock.cycle)
            telejump(exit, TeleportType.Exempt)
            true
        }

    private fun ProtectedAccess.apply(result: InstanceManager.Result): Boolean =
        when (result) {
            is InstanceManager.Result.Created -> {
                telejump(result.enter, TeleportType.Exempt)
                manager.finalizeEntry(player, result.session, worldClock.cycle)
                true
            }
            is InstanceManager.Result.Joined -> {
                telejump(result.enter, TeleportType.Exempt)
                manager.finalizeEntry(player, result.session, worldClock.cycle)
                true
            }
            is InstanceManager.Result.Failed -> {
                mes(result.reason)
                false
            }
        }

    companion object {
        internal const val KEY = "kalphite_queen_ironman"
        private const val REGION = 13972

        private val SPEC =
            InstanceSpec(
                fee = 0,
                maxPlayers = 1,
                reclaimTicks = DEFAULT_EMPTY_INSTANCE_RECLAIM_TICKS,
                graceTicks = DEFAULT_INSTANCE_GRACE_TICKS,
                area =
                    InstanceArea.copyRegions(
                        regionIds = listOf(REGION),
                        enterCoord = RegionLocal(0, 54, 148, 52, 21),
                        exitCoord = CoordGrid(3508, 9497, 2),
                        npcSpawns =
                            listOf(
                                InstanceNpc("npc.kalphite_queen", CoordGrid(3474, 9496)),
                                InstanceNpc("npc.kalphite_lord_chamber", CoordGrid(3496, 9502)),
                                InstanceNpc("npc.kalphite_lord_chamber", CoordGrid(3495, 9489)),
                                InstanceNpc("npc.kalphite_larva", CoordGrid(3495, 9508)),
                                InstanceNpc("npc.kalphite_larva", CoordGrid(3484, 9510)),
                                InstanceNpc("npc.kalphite_larva", CoordGrid(3491, 9498)),
                                InstanceNpc("npc.kalphite_larva", CoordGrid(3475, 9504)),
                                InstanceNpc("npc.kalphite_larva", CoordGrid(3472, 9490)),
                                InstanceNpc("npc.kalphite_larva", CoordGrid(3493, 9492)),
                            ),
                    ),
                settingsRowId = 0,
                bossName = "Kalphite Queen",
                recordsKillTime = { false },
            )
    }
}
