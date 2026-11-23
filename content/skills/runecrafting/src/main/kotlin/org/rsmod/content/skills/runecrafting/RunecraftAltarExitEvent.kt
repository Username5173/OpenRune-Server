package org.rsmod.content.skills.runecrafting

import org.rsmod.events.UnboundEvent
import org.rsmod.game.entity.Player

public data class RunecraftAltarExitEvent(
    public val player: Player,
    public val altarRune: String,
    public var cancelled: Boolean = false,
) : UnboundEvent
