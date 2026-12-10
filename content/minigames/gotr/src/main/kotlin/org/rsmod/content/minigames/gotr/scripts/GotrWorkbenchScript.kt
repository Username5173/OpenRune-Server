package org.rsmod.content.minigames.gotr.scripts

import jakarta.inject.Inject
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.player.stat.craftingLvl
import org.rsmod.api.player.stat.statAdvance
import org.rsmod.api.script.onOpLoc1
import org.rsmod.api.script.onPlayerQueueWithArgs
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.quest.area.alkharid.templeoftheeye.TempleOfTheEye
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrWorkbenchScript
@Inject
constructor(private val game: GotrGame, private val temple: TempleOfTheEye) : PluginScript() {
    override fun ScriptContext.startup() {
        onOpLoc1(WORKBENCH) {
            if (game.isMember(player) || temple.isTutorial(player)) {
                startWorking()
            }
        }
        onPlayerQueueWithArgs<Unit>(QUEUE) { continueWorking() }
    }

    private suspend fun ProtectedAccess.startWorking() {
        if (inv.count(FRAGMENT) <= 0) {
            mesbox("You'll need at least one guardian fragment to craft guardian essence.")
            return
        }
        player.clearWeakQueue(QUEUE)
        anim(CHISEL_ANIM)
        player.weakQueue(QUEUE, CADENCE_TICKS, Unit)
    }

    private suspend fun ProtectedAccess.continueWorking() {
        if (!game.isMember(player) && !temple.isTutorial(player)) {
            resetAnim()
            return
        }
        if (inv.count(FRAGMENT) <= 0) {
            resetAnim()
            mes(NO_FRAGMENTS_MESSAGE)
            return
        }
        if (invDel(inv, FRAGMENT, 1).failure) {
            resetAnim()
            return
        }
        if (invAdd(inv, ESSENCE, 1).failure) {
            invAdd(inv, FRAGMENT, 1)
            resetAnim()
            mesbox("Your inventory is too full to hold any more essence.")
            return
        }
        player.statAdvance(
            "stat.crafting",
            xpPerEssence(),
            rate = 1.0,
            globalRate = 1.0,
        )
        if (temple.isTutorial(player) && inv.count(FRAGMENT) <= 0) {
            temple.tutorialHintAfterWorkbench(player)
        }
        anim(CHISEL_ANIM)
        player.weakQueue(QUEUE, CADENCE_TICKS + 1, Unit)
    }

    private fun ProtectedAccess.xpPerEssence(): Double =
        (player.craftingLvl / 10).coerceIn(1, 5).toDouble()

    private companion object {
        const val WORKBENCH = "loc.gotr_workbench"
        const val FRAGMENT = "obj.gotr_guardian_fragment"
        const val ESSENCE = "obj.gotr_guardian_essence"
        const val CHISEL_ANIM = "seq.gotr_chisel_essence"
        const val QUEUE = "queue.gotr_workbench_craft"
        const val CADENCE_TICKS = 1
        const val NO_FRAGMENTS_MESSAGE = "You have no more guardian fragments to combine."
    }
}
