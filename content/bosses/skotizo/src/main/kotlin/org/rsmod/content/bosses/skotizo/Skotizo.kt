package org.rsmod.content.bosses.skotizo

import jakarta.inject.Inject
import org.rsmod.api.bosses.dsl.*
import org.rsmod.api.bosses.runtime.BossCombat
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.BossPluginScript
import org.rsmod.api.bosses.spec.Effect
import org.rsmod.api.bosses.spec.HitType
import org.rsmod.api.bosses.spec.ProjectileConfig
import org.rsmod.api.script.onEvent
import org.rsmod.game.entity.npc.NpcStateEvents
import org.rsmod.plugin.scripts.ScriptContext

class Skotizo
@Inject
constructor(
    deps: BossDeps,
    private val arena: SkotizoArena,
) : BossPluginScript(deps) {

    override val spec =
        boss(BOSS_NPC) {
            stats(attackRate = ATTACK_RATE)

            val melee = ability("melee", melee())
            val magic = ability("magic", magic())

            phase(PHASE_FIGHT) {
                weightedSelectorRandom {
                    +random(melee, weight = MELEE_WEIGHT, requires = WithinMeleeRange)
                    +random(magic, weight = MAGIC_WEIGHT)
                }
            }
            triggers {
                on(HpBelow(ADD_SPAWN_HP_FRACTION)) runs say(MINION_CHANT)
            }
        }

    override fun ScriptContext.startup() {
        BossCombat.register(
            this,
            spec,
            deps,
            onModifyHit = { onModifyHit(npc, hit) },
            onLethal = { npc -> arena.stateOf(npc)?.let(arena::destroy) },
        )
        onEvent<NpcStateEvents.Delete> {
            if (npc.isVisType("npc.cata_boss_minion") || npc.isVisType("npc.cata_boss_ankou")) {
                arena.stateOf(npc)?.let { state -> arena.onAddKilled(state, npc) }
            }
            if (npc.isVisType(BOSS_NPC)) {
                arena.stateOf(npc)?.let { state ->
                    arena.destroy(state)
                    arena.unregister(state.sessionId)
                }
            }
        }
    }

    private fun onModifyHit(
        npc: org.rsmod.game.entity.Npc,
        hit: org.rsmod.game.hit.HitBuilder,
    ) {
        val state = arena.stateOf(npc) ?: return
        if (hit.isFromPlayer) {
            val percent = arena.damageReduction(state, hit)
            if (percent < 100) hit.damage = hit.damage * percent / 100
        }
        if (npc.hitpoints in 1..ADD_SPAWN_HP && !state.addsSpawned) {
            if (!state.addsSpawnedOnce || deps.random.randomBoolean(RESUMMON_CHANCE_DENOM)) {
                arena.spawnAdds(state)
            }
        }
    }

    private fun melee(): Effect =
        sequence(
            anim(MELEE_ANIM),
            sound(MELEE_SOUND, radius = SOUND_RADIUS),
            hit {
                damage(Accuracy(Roll(0..MAX_HIT), meleeAttackType = MeleeAttackType.Stab))
                type(HitType.Melee)
            },
        )

    private fun magic(): Effect =
        sequence(
            anim(MAGIC_ANIM),
            sound(MAGIC_CAST_SOUND, radius = SOUND_RADIUS),
            projectile(
                spotanim = MAGIC_PROJECTILE,
                config = MAGIC_PROJECTILE_CONFIG,
                hit =
                    hit {
                        damage(Accuracy(Roll(0..MAX_HIT)))
                        type(HitType.Magic)
                        spotanim(MAGIC_IMPACT, height = MAGIC_IMPACT_HEIGHT)
                    },
            ),
        )

    private companion object {
        const val BOSS_NPC = "npc.cata_boss"
        const val PHASE_FIGHT = "fight"
        const val ATTACK_RATE = 6
        const val MAX_HIT = 38
        const val ADD_SPAWN_HP = 150
        const val ADD_SPAWN_HP_FRACTION = 1.0 / 3.0
        const val MINION_CHANT = "Gar mulno ful taglo!"
        const val RESUMMON_CHANCE_DENOM = 4
        const val MELEE_WEIGHT = 3
        const val MAGIC_WEIGHT = 1
        const val SOUND_RADIUS = 10

        const val MELEE_ANIM = "seq.demon_update_attack_lesser"
        const val MAGIC_ANIM = "seq.demon_casting"
        const val MELEE_SOUND = "synth.demon_attack"
        const val MAGIC_CAST_SOUND = "synth.telegrab_cast_and_fire"
        const val MAGIC_PROJECTILE = "spotanim.hh_hellfire_burst"
        const val MAGIC_IMPACT = "spotanim.hh_hellfire_hit"
        const val MAGIC_IMPACT_HEIGHT = 124

        val MAGIC_PROJECTILE_CONFIG =
            ProjectileConfig(
                startHeight = 300,
                endHeight = 124,
                startDelay = 30,
                travelTime = 0,
                angle = 16,
                progress = 226,
                stepMultiplier = 10,
            )
    }
}
