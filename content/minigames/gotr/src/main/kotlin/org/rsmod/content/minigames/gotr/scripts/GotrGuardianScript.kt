package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.types.MoveRestrict
import dev.openrune.types.NpcMode
import jakarta.inject.Inject
import org.rsmod.api.player.dialogue.BaseMesAnims.neutral
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onEvent
import org.rsmod.api.script.onOpNpc1
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.minigames.gotr.GotrPhase
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.npc.NpcStateEvents
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrGuardianScript @Inject constructor(private val game: GotrGame) : PluginScript() {
    override fun ScriptContext.startup() {
        onEvent<NpcStateEvents.Spawn>(GREAT_GUARDIAN.asRSCM()) { makeStationary(npc) }
        onOpNpc1(GREAT_GUARDIAN) { interact(it.npc) }
    }

    private fun makeStationary(npc: Npc) {
        npc.abortRoute()
        npc.mode = NpcMode.None
        npc.moveRestrict = MoveRestrict.NoMove
    }

    private suspend fun ProtectedAccess.interact(npc: Npc) {
        if (!game.isMember(player)) {
            return
        }
        if (game.phase() == GotrPhase.LOBBY) {
            say(npc, "The Great Guardian seems to be resting. You should probably not disturb it.")
            return
        }

        val available = STONE_TYPES.sumOf { inv.count(it) }
        if (available <= 0) {
            val line =
                if (game.isFullPower()) {
                    "Thanks, adventurer. I am now fully powered up."
                } else {
                    "My power level is too low. Bring me guardian stones."
                }
            say(npc, line)
            return
        }

        var fed = 0
        for (stone in STONE_TYPES) {
            val count = inv.count(stone)
            if (count <= 0) {
                continue
            }
            if (invDel(inv, stone, count).failure) {
                continue
            }
            if (game.feedGuardianStones(player, stone, count)) {
                fed += count
            } else {
                invAdd(inv, stone, count)
            }
        }
        if (fed <= 0) {
            return
        }
        game.finishGuardianFeed(player)
        anim(FEED_ANIM)
        spotanim(FEED_SPOTANIM, height = FEED_SPOTANIM_HEIGHT)
    }

    private suspend fun ProtectedAccess.say(npc: Npc, line: String) {
        startDialogue(npc) {
            chatNpc(neutral, line)
        }
    }

    private companion object {
        const val GREAT_GUARDIAN = "npc.gotr_great_guardian"
        const val FEED_ANIM = "seq.human_runecraft_walkmerge"
        const val FEED_SPOTANIM = "spotanim.runecrafting"
        const val FEED_SPOTANIM_HEIGHT = 92

        val STONE_TYPES =
            listOf(
                GotrGame.STONE_ELEMENTAL,
                GotrGame.STONE_CATALYTIC,
                GotrGame.STONE_POLYELEMENTAL,
                GotrGame.STONE_POLYCATALYTIC,
            )
    }
}
