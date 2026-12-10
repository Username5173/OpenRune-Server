package org.rsmod.content.quest.area.alkharid.templeoftheeye

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import java.util.WeakHashMap
import org.rsmod.api.player.hook.PlayerPostTickHook
import org.rsmod.game.MapClock
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.hit.Hitmark

public class TempleOfTheEyeTutorialBattleHook
@Inject
constructor(
    private val quest: TempleOfTheEye,
    private val clock: MapClock,
) : PlayerPostTickHook {
    private val states = WeakHashMap<Player, BattleState>()

    override fun onPostTick(player: Player) {
        if (!quest.isTutorial(player)) {
            states.remove(player)
            return
        }
        if (quest.tutorialStage(player) < Tutorial.MORE_CREATURES) {
            return
        }
        val creatures = quest.findSceneNpcs(player, Tutorial.CREATURE_TYPES)
        if (creatures.isEmpty()) {
            return
        }
        val guardians = quest.findSceneNpcs(player, Tutorial.GUARDIAN_TYPES)
        val barrier =
            quest.findSceneNpc(player, Tutorial.BARRIER_NPC_TIER2)
                ?: quest.findSceneNpc(player, Tutorial.BARRIER_NPC_TIER1)
        val cycle = clock.cycle
        for ((index, guardian) in guardians.withIndex()) {
            if ((cycle + index) % GUARDIAN_ATTACK_TICKS != 0) {
                continue
            }
            val target =
                creatures.minByOrNull { it.coords.chebyshevDistance(guardian.coords) } ?: continue
            if (guardian.coords.chebyshevDistance(target.coords) > GUARDIAN_RANGE) {
                continue
            }
            guardian.faceNpc(target)
            guardian.anim(guardianAttack(guardian))
            target.showHitmark(zeroHitmark())
            target.showTutorialHealth(CREATURE_HITPOINTS, CREATURE_HITPOINTS)
        }
        if (barrier == null) {
            return
        }
        val state = states.getOrPut(player) { BattleState() }
        if (state.barrierUid != barrier.uid.packed) {
            state.barrierUid = barrier.uid.packed
            state.barrierHp = Tutorial.BARRIER_HITPOINTS
        }
        for ((index, creature) in creatures.withIndex()) {
            if ((cycle + index) % CREATURE_ATTACK_TICKS != 0) {
                continue
            }
            if (creature.coords.chebyshevDistance(barrier.coords) > CREATURE_RANGE) {
                continue
            }
            creature.faceNpc(barrier)
            creature.anim(creatureAttack(creature))
            barrier.showHitmark(damageHitmark(BARRIER_DAMAGE))
            state.barrierHp = (state.barrierHp - BARRIER_DAMAGE).coerceAtLeast(1)
            barrier.showTutorialHealth(
                state.barrierHp,
                Tutorial.BARRIER_HITPOINTS,
                large = true,
            )
        }
    }

    private fun guardianAttack(npc: Npc): String =
        if (npc.visType.internalName == Tutorial.WEAK_CATALYTIC) {
            "seq.rift_guardian_attack_ranged"
        } else {
            "seq.rift_guardian_attack_melee"
        }

    private fun creatureAttack(npc: Npc): String =
        when (npc.visType.internalName) {
            Tutorial.ABYSSAL_WALKER -> "seq.gotr_abyssal_walker_attack"
            Tutorial.ABYSSAL_PYRAMID -> "seq.gotr_abyssal_pyramid_attack"
            else -> "seq.gotr_abyssal_leech_attack"
        }

    private fun zeroHitmark(): Hitmark {
        val type = "hitmark.zero_damage_tint".asRSCM(RSCMType.HITMARK)
        return Hitmark.fromNoSource(type, type, type, 0, 0)
    }

    private fun damageHitmark(damage: Int): Hitmark {
        val type = "hitmark.regular_damage_tint".asRSCM(RSCMType.HITMARK)
        return Hitmark.fromNoSource(type, type, type, damage, 0)
    }

    private data class BattleState(
        var barrierUid: Int = 0,
        var barrierHp: Int = Tutorial.BARRIER_HITPOINTS,
    )

    private companion object {
        const val GUARDIAN_ATTACK_TICKS = 4
        const val CREATURE_ATTACK_TICKS = 8
        const val GUARDIAN_RANGE = 4
        const val CREATURE_RANGE = 8
        const val CREATURE_HITPOINTS = 30
        const val BARRIER_DAMAGE = 1
    }
}
