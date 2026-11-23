package org.rsmod.content.skills.runecrafting

import org.rsmod.events.UnboundEvent
import org.rsmod.game.entity.Player

/**
 * Published after a successful runecrafting action. Content that layers extra rewards on top of
 * runecrafting (Guardians of the Rift guardian stones, cells and portal talismans) listens for this
 * and must not change the rune output itself.
 */
public data class RunecraftCraftEvent(
    public val player: Player,
    public val rune: String,
    public val altarRune: String,
    public val guardianEssence: Int,
    public val combination: Boolean,
) : UnboundEvent
