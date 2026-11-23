package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.hook.ItemTeleportCaster
import org.rsmod.api.player.hook.TeleportType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpHeld2
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrAmuletOfTheEyeScript @Inject constructor(private val caster: ItemTeleportCaster) :
    PluginScript() {
    override fun ScriptContext.startup() {
        for (amulet in AMULETS) {
            onOpHeld2(amulet) { teleport() }
        }
    }

    private suspend fun ProtectedAccess.teleport() {
        with(caster) { cast(TeleportType.Standard, DESTINATION) }
    }

    private companion object {
        val AMULETS =
            listOf(
                "obj.gotr_amulet_of_the_eye",
                "obj.gotr_amulet_of_the_eye_blue",
                "obj.gotr_amulet_of_the_eye_green",
                "obj.gotr_amulet_of_the_eye_red",
            )
        val DESTINATION = CoordGrid(3615, 9470, 0)
    }
}
