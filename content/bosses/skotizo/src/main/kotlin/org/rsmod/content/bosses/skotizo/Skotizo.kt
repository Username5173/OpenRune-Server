package org.rsmod.content.bosses.skotizo

import jakarta.inject.Inject
import org.rsmod.api.bosses.dsl.*
import org.rsmod.api.bosses.runtime.BossCombat
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.BossPluginScript
import org.rsmod.api.bosses.spec.Condition
import org.rsmod.api.bosses.spec.Effect
import org.rsmod.api.bosses.spec.HitType
import org.rsmod.api.bosses.spec.ProjectileConfig
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.script.onEvent
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.npc.NpcStateEvents
import org.rsmod.game.hit.Hit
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
                    +random(
                        magic,
                        weight = MAGIC_WEIGHT,
                        requires = Condition.Custom { npc, target -> magicInRange(npc, target) },
                    )
                }
            }
        }

    override fun ScriptContext.startup() {
        BossCombat.register(
            this,
            spec,
            deps,
            onModifyHit = { onModifyHit(npc, hit) },
            onCombatTick = { target -> arena.onCombatTick(npc, target) },
            onHit = { onHit(npc, hit) },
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

    private fun onModifyHit(npc: Npc, hit: org.rsmod.game.hit.HitBuilder) {
        val state = arena.stateOf(npc) ?: return
        if (hit.isFromPlayer) {
            val percent = arena.damageReduction(state, hit)
            if (percent < 100) hit.damage = hit.damage * percent / 100
        }
    }

    private fun onHit(npc: Npc, hit: Hit) {
        if (npc.hitpoints > 0) return
        val state = arena.stateOf(npc) ?: return
        if (state.deathHandled) return
        val player = hit.resolvePlayerSource(deps.playerList) ?: return
        val count = player.vars["varp.total_cata_boss_kills"] + 1
        VarPlayerIntMapSetter.set(player, "varp.total_cata_boss_kills", count)
        player.mes("Your Skotizo kill count is: <col=ff0000>$count</col>.")
        arena.onBossDeath(state)
    }

    private fun magicInRange(npc: Npc, target: Player?): Boolean {
        if (target == null) return false
        val maxX = npc.coords.x + npc.size - 1
        val maxZ = npc.coords.z + npc.size - 1
        val dx = maxOf(npc.coords.x - target.coords.x, 0, target.coords.x - maxX)
        val dz = maxOf(npc.coords.z - target.coords.z, 0, target.coords.z - maxZ)
        return maxOf(dx, dz) <= MAGIC_RANGE
    }

    private fun melee(): Effect =
        sequence(
            anim(MELEE_ANIM),
            sound(MELEE_SOUND, radius = SOUND_RADIUS, delay = 20),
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
                onImpact = sound(MAGIC_IMPACT_SOUND, radius = SOUND_RADIUS, at = CurrentTarget),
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
        const val MAGIC_RANGE = 10
        const val MELEE_WEIGHT = 3
        const val MAGIC_WEIGHT = 1
        const val SOUND_RADIUS = 10

        const val MELEE_ANIM = "seq.demon_update_attack_lesser"
        const val MAGIC_ANIM = "seq.demon_casting"
        const val MELEE_SOUND = "synth.demon_attack"
        const val MAGIC_CAST_SOUND = "synth.telegrab_cast_and_fire"
        const val MAGIC_PROJECTILE = "spotanim.hh_hellfire_burst"
        const val MAGIC_IMPACT = "spotanim.hh_hellfire_hit"
        const val MAGIC_IMPACT_SOUND = "synth.telegrab_hit"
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
                minFlight = 70,
            )
    }
}
