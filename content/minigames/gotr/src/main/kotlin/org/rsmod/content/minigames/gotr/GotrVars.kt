package org.rsmod.content.minigames.gotr

import org.rsmod.api.player.vars.boolVarBit
import org.rsmod.api.player.vars.intVarBit
import org.rsmod.api.player.vars.intVarp
import org.rsmod.game.entity.Player

internal var Player.gotrElementalPoints by intVarp("varp.gotr_elemental_points")
internal var Player.gotrCatalyticPoints by intVarp("varp.gotr_catalytic_points")
internal var Player.gotrTotalSearches by intVarp("varp.gotr_total_searches")

internal var Player.gotrIsPlaying by boolVarBit("varbit.gotr_is_playing")
internal var Player.gotrPlayerFinished by boolVarBit("varbit.gotr_player_has_finished_game")
internal var Player.gotrMiningCount by intVarBit("varbit.gotr_mining_count")
internal var Player.gotrElementalEarned by intVarBit("varbit.gotr_elemental_earned_this_game")
internal var Player.gotrCatalyticEarned by intVarBit("varbit.gotr_catalytic_earned_this_game")
internal var Player.gotrPortalBottomVisible by boolVarBit("varbit.gotr_portal_bottom_visible")
internal var Player.gotrColourfulFadeDisabled by boolVarBit("varbit.gotr_colourful_fade_disabled")
internal var Player.gotrTalismanToggleAir by boolVarBit("varbit.gotr_talisman_toggle_air")
internal var Player.gotrTalismanToggleWater by boolVarBit("varbit.gotr_talisman_toggle_water")
internal var Player.gotrTalismanToggleEarth by boolVarBit("varbit.gotr_talisman_toggle_earth")
internal var Player.gotrTalismanToggleFire by boolVarBit("varbit.gotr_talisman_toggle_fire")
internal var Player.gotrTalismanToggleMind by boolVarBit("varbit.gotr_talisman_toggle_mind")
internal var Player.gotrTalismanToggleBody by boolVarBit("varbit.gotr_talisman_toggle_body")
internal var Player.gotrTalismanToggleCosmic by boolVarBit("varbit.gotr_talisman_toggle_cosmic")
internal var Player.gotrTalismanToggleChaos by boolVarBit("varbit.gotr_talisman_toggle_chaos")
internal var Player.gotrTalismanToggleNature by boolVarBit("varbit.gotr_talisman_toggle_nature")
internal var Player.gotrTalismanToggleLaw by boolVarBit("varbit.gotr_talisman_toggle_law")
internal var Player.gotrTalismanToggleDeath by boolVarBit("varbit.gotr_talisman_toggle_death")
internal var Player.gotrTalismanToggleBlood by boolVarBit("varbit.gotr_talisman_toggle_blood")
internal var Player.gotrTamaraLockOp by boolVarBit("varbit.gotr_tamara_lock_op")
internal var Player.gotrBookObtained by boolVarBit("varbit.gotr_book_obtained")
internal var Player.gotrUnlockedNeedle by boolVarBit("varbit.gotr_unlocked_needle")
internal var Player.gotrLocketObtained by boolVarBit("varbit.gotr_locket_obtained")
internal var Player.gotrBagObtained by boolVarBit("varbit.gotr_bag_obtained")
internal var Player.gotrRingCharges by intVarBit("varbit.ring_of_the_elements_charges")
internal var Player.gotrRingLastDestination by intVarBit("varbit.ring_of_elements_last_destination")

internal fun Player.resetGotrRound() {
    gotrMiningCount = 0
    gotrElementalEarned = 0
    gotrCatalyticEarned = 0
    gotrPlayerFinished = false
    gotrPortalBottomVisible = false
}
