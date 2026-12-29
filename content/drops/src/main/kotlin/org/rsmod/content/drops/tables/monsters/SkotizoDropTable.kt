package org.rsmod.content.drops.tables.monsters

import dtx.impl.chance.RateBoostChanceRollable
import dtx.rs.RSDropTable
import dtx.rs.npcs
import org.rsmod.api.droptable.ClueTier
import org.rsmod.api.droptable.DropRateBoosts
import org.rsmod.api.droptable.DropRollItem
import org.rsmod.api.droptable.RegisterDropTable
import org.rsmod.api.droptable.clue
import org.rsmod.api.droptable.dropRollable
import org.rsmod.api.droptable.rsPlayerGuaranteedTable
import org.rsmod.api.droptable.rsPlayerTertiaryTable
import org.rsmod.api.droptable.rsPlayerWeightedTable
import org.rsmod.content.drops.brimstoneKeyRoll
import org.rsmod.content.drops.eliteClueDropDenominator
import org.rsmod.game.entity.Player

@field:RegisterDropTable
@JvmField
public val skotizoDropTable: RSDropTable<Player, DropRollItem> =
    RSDropTable(
        tableIdentifier = "Skotizo Drops",
        npcs = npcs("npc.cata_boss"),
        guaranteed =
            rsPlayerGuaranteedTable {
                add(clue(ClueTier.Hard))
            },
        mainTable =
            rsPlayerWeightedTable(total = 100) {
                name("Skotizo Drops")
                7 weight "obj.cert_rune_platebody" count 3
                7 weight "obj.cert_rune_platelegs" count 3
                7 weight "obj.cert_rune_plateskirt" count 3
                7 weight "obj.deathrune" count 500
                7 weight "obj.soulrune" count 450
                7 weight "obj.bloodrune" count 450
                7 weight "obj.cert_adamantite_ore" count 75
                7 weight "obj.cert_unidentified_snapdragon" count 20
                7 weight "obj.cert_unidentified_torstol" count 20
                7 weight "obj.cert_raw_anglerfish" count 60
                7 weight "obj.cert_runite_bar" count 20
                7 weight "obj.cert_plank_mahogany" count 150
                7 weight "obj.cert_battlestaff" count 25
                7 weight "obj.xbows_bolt_tips_onyx" count 40
                1 weight "obj.dragonshield_a" count 1
                1 weight
                    rsPlayerWeightedTable(total = 10) {
                        name("Skotizo gemstone table")
                        9 weight "obj.cert_uncut_dragonstone" count 10
                        1 weight "obj.uncut_onyx" count 1
                    }
                1 outOf 1 separate
                    rsPlayerWeightedTable {
                        75 weight "obj.cata_shard" count 1
                        15 weight "obj.cata_shard" count 2
                        5 weight "obj.cata_shard" count 3
                        4 weight "obj.cata_shard" count 4
                        1 weight "obj.cata_shard" count 5
                    }
                4 outOf 128 separate
                    rsPlayerWeightedTable {
                        1 weight "obj.cata_totem" count 1
                        3 weight "obj.cata_totem1" count 1 transformObj { player ->
                            leastOwnedTotemPiece(player)
                        }
                    }
            },
        tertiaries =
            rsPlayerTertiaryTable {
                onBuilder {
                    addEntry(
                        RateBoostChanceRollable(
                            numerator = 1,
                            denominator = ELITE_CLUE_BASE_DENOMINATOR,
                            rollable = dropRollable(clue(ClueTier.Elite)),
                            multiplier = { player, args ->
                                val caDenominator =
                                    player.eliteClueDropDenominator(ELITE_CLUE_BASE_DENOMINATOR)
                                val caMultiplier =
                                    ELITE_CLUE_BASE_DENOMINATOR.toDouble() /
                                        caDenominator.toDouble()
                                val boostPercent =
                                    DropRateBoosts.clueScrollBoostPercent(player, args)
                                        .coerceAtLeast(0)
                                caMultiplier * (1.0 + boostPercent / 100.0)
                            },
                        ),
                    )
                }
                1 outOf 10 weight "obj.arceuus_corpse_demon" count 1
                1 outOf 25 weight "obj.cata_boss_claw" count 1
                1 outOf 65 weight "obj.skotizopet" count 1
                1 outOf 200 weight "obj.jar_of_darkness" count 1
                onBuilder { brimstoneKeyRoll() }
            },
    )

private const val ELITE_CLUE_BASE_DENOMINATOR = 5

private val TOTEM_PIECES = listOf("obj.cata_totem1", "obj.cata_totem2", "obj.cata_totem3")

internal fun leastOwnedTotemPiece(counts: Map<String, Int>): String =
    TOTEM_PIECES.minBy { counts[it] ?: 0 }

private fun leastOwnedTotemPiece(player: Player): String {
    val bank = player.invMap.getOrPut("inv.bank")
    val counts = TOTEM_PIECES.associateWith { player.inv.count(it) + bank.count(it) }
    return leastOwnedTotemPiece(counts)
}
