package org.rsmod.content.drops.catacombs

import jakarta.inject.Inject
import org.rsmod.api.config.constants
import org.rsmod.api.config.refs.params
import org.rsmod.api.death.NpcDeathKillContext
import org.rsmod.api.death.NpcDeathKillHook
import org.rsmod.api.player.output.ClientScripts
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.obj.ObjRepository
import org.rsmod.content.interfaces.collectionlog.CollectionLog
import org.rsmod.game.entity.Player
import org.rsmod.map.CoordGrid

class CatacombsDropHook
@Inject
constructor(
    private val random: GameRandom,
    private val objRepo: ObjRepository,
) : NpcDeathKillHook {
    override fun onKill(context: NpcDeathKillContext) {
        val npc = context.npc
        val coords = npc.coords
        if (coords.level != 0 || !inCatacombsOrGiantsDen(coords)) return
        if (npc.visType.name.equals("Ghost", ignoreCase = true)) return

        val player = context.hero
        val hitpoints = maxOf(1, npc.visType.hitpoints)
        val superior = npc.visType.paramOrNull(params.slayer_superior) != null
        if (superior || roll(1, totemPieceDenominator(hitpoints))) {
            drop(context, player, leastOwnedPiece(player), coords)
        }
        if (roll(3, shardDenominator(hitpoints))) {
            drop(context, player, "obj.cata_shard", coords)
        }
    }

    private fun drop(
        context: NpcDeathKillContext,
        player: Player,
        obj: String,
        coords: CoordGrid,
    ) {
        CollectionLog.grant(player, obj, 1)
        val duration = player.lootDropDuration ?: constants.lootdrop_duration
        val spawned = objRepo.add(obj, coords, duration, player)
        ClientScripts.lootTrackerAddLoot(
            player,
            context.npc.id,
            context.lootTrackerEventId,
            spawned.type,
            spawned.count,
        )
    }

    private fun roll(numerator: Int, denominator: Int): Boolean {
        if (denominator <= 0) return false
        return random.of(denominator) < numerator
    }

    private fun leastOwnedPiece(player: Player): String {
        val bank = player.invMap.getOrPut("inv.bank")
        val counts = TOTEM_PIECES.associateWith { player.inv.count(it) + bank.count(it) }
        return TOTEM_PIECES.minBy { counts[it] ?: 0 }
    }

    private fun inCatacombsOrGiantsDen(coords: CoordGrid): Boolean =
        (coords.x in CATACOMBS_MIN_X..CATACOMBS_MAX_X &&
            coords.z in CATACOMBS_MIN_Z..CATACOMBS_MAX_Z) ||
            (coords.x in GIANTS_DEN_MIN_X..GIANTS_DEN_MAX_X &&
                coords.z in GIANTS_DEN_MIN_Z..GIANTS_DEN_MAX_Z)

    private companion object {
        const val CATACOMBS_MIN_X = 1600
        const val CATACOMBS_MAX_X = 1791
        const val CATACOMBS_MIN_Z = 9984
        const val CATACOMBS_MAX_Z = 10111
        const val GIANTS_DEN_MIN_X = 1408
        const val GIANTS_DEN_MAX_X = 1472
        const val GIANTS_DEN_MIN_Z = 9856
        const val GIANTS_DEN_MAX_Z = 9920
        val TOTEM_PIECES = listOf("obj.cata_totem1", "obj.cata_totem2", "obj.cata_totem3")
    }
}

internal fun totemPieceDenominator(hitpoints: Int): Int = 500 - minOf(hitpoints, 499)

internal fun shardDenominator(hitpoints: Int): Int = 2 * (500 - minOf(hitpoints, 400))
