package org.rsmod.content.minigames.gotr

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.player.output.runClientScript
import org.rsmod.api.player.ui.ifCloseOverlay
import org.rsmod.api.player.ui.ifOpenOverlay
import org.rsmod.events.EventBus
import org.rsmod.game.entity.Player

internal data class GotrHudState(
    val power: Int,
    val maxPower: Int,
    val elementalRune: String?,
    val catalyticRune: String?,
    val guardianCount: Int,
    val guardianLimit: Int,
    val portalTicksRemaining: Int,
    val hugePortalDirection: Int = 0,
    val hugePortalTicksRemaining: Int = -1,
) {
    fun arguments(elementalEnergy: Int, catalyticEnergy: Int): Array<Int> =
        arrayOf(
            elementalEnergy.coerceAtLeast(0),
            catalyticEnergy.coerceAtLeast(0),
            power.coerceIn(0, maxPower.coerceAtLeast(1)),
            maxPower.coerceAtLeast(1),
            hugePortalDirection.takeIf { it in 1..4 } ?: 0,
            ELEMENTAL_INDEX[normalize(elementalRune)] ?: 0,
            CATALYTIC_INDEX[normalize(catalyticRune)] ?: 0,
            guardianCount.coerceAtLeast(0),
            guardianLimit.coerceAtLeast(0),
            portalTicksRemaining.coerceAtLeast(-1),
            hugePortalTicksRemaining.coerceAtLeast(-1),
        )

    companion object {
        private val ELEMENTAL_INDEX = mapOf("air" to 1, "water" to 2, "earth" to 3, "fire" to 4)
        private val CATALYTIC_INDEX =
            mapOf(
                "mind" to 1,
                "body" to 2,
                "cosmic" to 3,
                "chaos" to 4,
                "nature" to 5,
                "law" to 6,
                "death" to 7,
                "blood" to 8,
            )

        internal fun normalize(rune: String?): String? =
            rune?.removePrefix("obj.")?.removeSuffix("rune")
    }
}

@Singleton
internal class GotrHud @Inject constructor(private val eventBus: EventBus) {
    fun sync(player: Player, state: GotrHudState) {
        if (!player.ui.containsOverlay(HUD)) {
            player.ifOpenOverlay(HUD, HUD_TARGET, eventBus)
        }
        val arguments =
            state.arguments(
                player.vars["varbit.gotr_elemental_earned_this_game"],
                player.vars["varbit.gotr_catalytic_earned_this_game"],
            )
        player.runClientScript(HUD_UPDATE, *arguments)
    }

    fun syncAtmosphere(player: Player, insideTemple: Boolean) {
        if (!insideTemple) {
            if (player.ui.containsOverlay(ATMOSPHERE)) {
                player.ifCloseOverlay(ATMOSPHERE, eventBus)
            }
            return
        }
        val target = ServerCacheManager.fromComponent(ATMOSPHERE_TARGET)
        if (player.ui.getOverlayOrNull(target) == null) {
            player.ifOpenOverlay(ATMOSPHERE, ATMOSPHERE_TARGET, eventBus)
        }
    }

    fun hideHud(player: Player) {
        if (player.ui.containsOverlay(HUD)) {
            player.ifCloseOverlay(HUD, eventBus)
        }
    }

    fun showPortalOverlay(player: Player, model: Int, colour: Int) {
        if (!player.ui.containsOverlay(ATMOSPHERE)) {
            player.ifOpenOverlay(ATMOSPHERE, ATMOSPHERE_TARGET, eventBus)
        }
        player.runClientScript(PORTAL_FADE_SCRIPT, model, colour)
    }

    fun finishPortalOverlay(player: Player) {
        player.runClientScript(PORTAL_FADE_END_SCRIPT)
    }

    fun hideAtmosphere(player: Player) {
        if (player.ui.containsOverlay(ATMOSPHERE)) {
            player.ifCloseOverlay(ATMOSPHERE, eventBus)
        }
    }

    fun hide(player: Player) {
        hideHud(player)
        if (player.ui.containsOverlay(ATMOSPHERE)) {
            player.ifCloseOverlay(ATMOSPHERE, eventBus)
        }
    }

    companion object {
        const val HUD = "interface.gotr_hud"
        const val ATMOSPHERE = "interface.gotr_overlay"
        const val HUD_TARGET = "component.toplevel_osrs_stretch:overlay_hud"
        const val ATMOSPHERE_TARGET = "component.toplevel_osrs_stretch:overlay_atmosphere"
        val HUD_UPDATE: Int = "clientscript.[clientscript,gotr_hud_update]".asRSCM(RSCMType.CLIENTSCRIPT)
        const val PORTAL_FADE_SCRIPT = 5984
        const val PORTAL_FADE_END_SCRIPT = 5985
    }
}
