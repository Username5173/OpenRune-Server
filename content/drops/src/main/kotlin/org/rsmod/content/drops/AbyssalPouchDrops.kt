package org.rsmod.content.drops

import org.rsmod.game.entity.Player

internal fun Player.hasAbyssalPouch(obj: String): Boolean =
    inv.contains(obj) || invMap["inv.bank"]?.contains(obj) == true
