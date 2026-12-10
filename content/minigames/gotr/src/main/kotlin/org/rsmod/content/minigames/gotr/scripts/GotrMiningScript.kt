package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.player.events.skilling.SkillingProductPrepareEvent
import org.rsmod.api.player.events.skilling.SkillingProductSource
import org.rsmod.api.random.GameRandom
import org.rsmod.api.script.onEvent
import org.rsmod.content.minigames.gotr.GotrGame
import org.rsmod.content.minigames.gotr.gotrIsPlaying
import org.rsmod.content.minigames.gotr.gotrMiningCount
import org.rsmod.content.minigames.gotr.gotrPlayerFinished
import org.rsmod.content.quest.area.alkharid.templeoftheeye.TempleOfTheEye
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrMiningScript
@Inject
constructor(
    private val game: GotrGame,
    private val random: GameRandom,
    private val temple: TempleOfTheEye,
) : PluginScript() {
    override fun ScriptContext.startup() {
        onEvent<SkillingProductPrepareEvent> {
            val source = product.source as? SkillingProductSource.Mining ?: return@onEvent
            val player = product.player
            val rock = RSCM.getReverseMapping(RSCMType.LOC, source.rock.id)
            if (temple.isTutorial(player)) {
                if (rock == TUTORIAL_ROCK) {
                    product.count = 1
                    product.depletes = false
                    product.grantsExperience = false
                }
                return@onEvent
            }
            if (!game.isMember(player) || !player.gotrIsPlaying || player.gotrPlayerFinished) {
                if (rock in YIELD_RANGES) {
                    product.cancelled = true
                    product.depletes = false
                }
                return@onEvent
            }
            val range = YIELD_RANGES[rock] ?: return@onEvent

            val yield = random.of(range)
            product.count =
                if (product.item == GUARDIAN_ESSENCE) {
                    minOf(yield, player.inv.freeSpace())
                } else {
                    yield
                }
            product.depletes = false
            if (product.count <= 0) {
                product.cancelled = true
                return@onEvent
            }

            if (player.gotrMiningCount >= FRAGMENT_XP_CAP) {
                product.grantsExperience = false
                return@onEvent
            }
            player.gotrMiningCount =
                (player.gotrMiningCount + product.count).coerceAtMost(FRAGMENT_XP_CAP)
        }
    }

    private companion object {
        const val GUARDIAN_ESSENCE = "obj.gotr_guardian_essence"
        const val FRAGMENT_XP_CAP = 250
        const val TUTORIAL_ROCK = "loc.gotr_essence_tier_1_large"

        val YIELD_RANGES =
            mapOf(
                "loc.gotr_essence_tier_1" to 1..3,
                "loc.gotr_essence_tier_1b" to 1..3,
                "loc.gotr_essence_tier_1_large" to 1..3,
                "loc.gotr_essence_tier_1_large_b" to 1..3,
                "loc.gotr_essence_tier_2" to 2..4,
                "loc.gotr_essence_tier_3" to 4..6,
                "loc.gotr_fallen_guardian" to 2..4,
            )
    }
}
