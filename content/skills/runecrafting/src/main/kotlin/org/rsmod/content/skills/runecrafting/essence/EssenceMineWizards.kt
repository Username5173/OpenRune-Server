package org.rsmod.content.skills.runecrafting.essence

import org.rsmod.api.script.onOpNpc3
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class EssenceMineWizards : PluginScript() {
    override fun ScriptContext.startup() {
        onOpNpc3("npc.cromperty_pre_diary") { teleportToRuneEssenceMine(it.npc) }
        onOpNpc3("npc.cromperty_post_diary") { teleportToRuneEssenceMine(it.npc) }
        onOpNpc3("npc.gnome_brimstail_2op") { teleportToRuneEssenceMine(it.npc) }
        onOpNpc3("npc.guild_wizard_2op") { teleportToRuneEssenceMine(it.npc) }
    }
}
