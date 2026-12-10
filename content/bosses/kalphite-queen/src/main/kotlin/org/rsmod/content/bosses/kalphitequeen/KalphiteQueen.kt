package org.rsmod.content.bosses.kalphitequeen

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.NpcServerType
import dev.or2.central.account.Rights
import jakarta.inject.Inject
import java.util.IdentityHashMap
import kotlin.math.max
import org.rsmod.api.bosses.dsl.*
import org.rsmod.api.bosses.runtime.BossCombat
import org.rsmod.api.bosses.runtime.BossDeps
import org.rsmod.api.bosses.runtime.BossPluginScript
import org.rsmod.api.bosses.runtime.clearOwnedLocs
import org.rsmod.api.bosses.runtime.clearOwnedNpcs
import org.rsmod.api.bosses.runtime.encounter
import org.rsmod.api.bosses.runtime.interrupt
import org.rsmod.api.bosses.runtime.runAbility
import org.rsmod.api.bosses.runtime.spawnOwnedLoc
import org.rsmod.api.bosses.runtime.spawnOwnedNpc
import org.rsmod.api.combat.commons.player.finishNpcHit
import org.rsmod.api.npc.events.NpcHitEvents
import org.rsmod.api.player.isValidTarget
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.stat.hitpoints
import org.rsmod.api.player.stat.statSub
import org.rsmod.api.script.onCommand
import org.rsmod.api.script.onEvent
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.entity.Npc
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.npc.NpcStateEvents
import org.rsmod.game.entity.player.PlayerUid
import org.rsmod.game.hit.HitType
import org.rsmod.game.proj.ProjAnim
import org.rsmod.map.CoordGrid
import org.rsmod.map.util.Bounds
import org.rsmod.map.zone.ZoneKey
import org.rsmod.plugin.scripts.ScriptContext

class KalphiteQueen @Inject constructor(deps: BossDeps) : BossPluginScript(deps) {

    private lateinit var queenType: NpcServerType
    private lateinit var flyingType: NpcServerType

    private val transitionUntil = IdentityHashMap<Npc, Int>()
    private val revertTokens = IdentityHashMap<Npc, Int>()
    private val combatTokens = IdentityHashMap<Npc, Int>()

    override val spec =
        boss("npc.kalphite_queen", "npc.kalphite_flyingqueen") {
            stats(attackRate = ATTACK_RATE)

            val meleeFirst =
                ability("melee_first") {
                    faceTarget()
                    anim("seq.kalphite_update_queen_jaws_attack")
                    hit {
                        damage((0..MAX_HIT).roll())
                        type(Melee)
                    }
                }
            val meleeSecond =
                ability("melee_second") {
                    faceTarget()
                    anim("seq.kalphite_update_flying_queen_stinger_attack")
                    hit {
                        damage((0..MAX_HIT).roll())
                        type(Melee)
                    }
                }

            val magicFirst = ability("magic_first", external(EXT_MAGIC_FIRST))
            val magicSecond = ability("magic_second", external(EXT_MAGIC_SECOND))
            val rangedFirst = ability("ranged_first", external(EXT_RANGED_FIRST))
            val rangedSecond = ability("ranged_second", external(EXT_RANGED_SECOND))

            phase(
                "first",
                transmog = "npc.kalphite_queen",
                attackRate = ATTACK_RATE,
            ) {
                weightedSelectorRandom {
                    +random(meleeFirst, weight = 1, requires = WithinMeleeRange)
                    +random(magicFirst, weight = 1)
                    +random(rangedFirst, weight = 1)
                }
            }

            phase(
                "second",
                transmog = "npc.kalphite_flyingqueen",
                attackRate = ATTACK_RATE,
            ) {
                weightedSelectorRandom {
                    +random(meleeSecond, weight = 1, requires = WithinMeleeRange)
                    +random(magicSecond, weight = 1)
                    +random(rangedSecond, weight = 1)
                }
            }

            ability("phase_two") {
                interrupt()
                anim("seq.kalphite_update_queen_death")
                sound("synth.kalthite_queen_death", radius = SOUND_RADIUS)
                wait(PHASE_TWO_DEATH_TICKS)
                sound("synth.kalphite_crack_open", radius = SOUND_RADIUS)
                external(EXT_SPAWN_LEGS)
                spotanim("spotanim.kalphite_update_flying_queen_emerge_spotanim")
                transitionTo("second")
                headIcon(HEAD_ICON_SLOT, HEAD_ICON_GRAPHIC, HEAD_ICON_MELEE)
                anim("seq.kalphite_update_flying_queen_emerging")
                wait(PHASE_TWO_EMERGE_TICKS)
                external(EXT_CLEAR_LEGS)
                external(EXT_PHASE_TWO_FINISH)
            }
        }

    override fun ScriptContext.startup() {
        queenType = ServerCacheManager.getNpc(NPC_QUEEN.asRSCM(RSCMType.NPC))!!
        flyingType = ServerCacheManager.getNpc(NPC_FLYING_QUEEN.asRSCM(RSCMType.NPC))!!

        BossCombat.register(
            this,
            spec,
            deps,
            onModifyHit = { onFirstFormHit() },
            onHit = { onQueenImpact() },
        )

        onEvent<NpcStateEvents.Create> { if (npc.type.id == queenType.id) initQueen(npc) }
        onEvent<NpcStateEvents.Respawn> { if (npc.type.id == queenType.id) initQueen(npc) }
        onEvent<NpcStateEvents.Delete> { forget(npc) }

        onCommand("kqrevert") {
            desc = "Revert the Kalphite Queen to first form after N ticks"
            requiredRights = Rights.ADMINISTRATOR
            cheat { scheduleRevert(this) }
        }
        onCommand("kqresetfight") {
            desc = "Fully reset the Kalphite Queen fight after N ticks"
            requiredRights = Rights.ADMINISTRATOR
            cheat { scheduleReset(this) }
        }
        onCommand("kqcocoon") {
            desc = "Force the nearest Kalphite cocoon to hatch a worker"
            requiredRights = Rights.ADMINISTRATOR
            cheat { forceCocoon(this) }
        }
        onCommand("kqphase") {
            desc = "Force the Kalphite Queen phase"
            requiredRights = Rights.ADMINISTRATOR
            invalidArgs = "Use as ::kqphase first|second"
            cheat { setPhase(this) }
        }

        deps.extensionRegistry.register(EXT_MAGIC_FIRST) { castMagic(it.npc, it.target, false) }
        deps.extensionRegistry.register(EXT_MAGIC_SECOND) { castMagic(it.npc, it.target, true) }
        deps.extensionRegistry.register(EXT_RANGED_FIRST) { castRanged(it.npc, it.target, false) }
        deps.extensionRegistry.register(EXT_RANGED_SECOND) { castRanged(it.npc, it.target, true) }
        deps.extensionRegistry.register(EXT_SPAWN_LEGS) { context ->
            deps.spawnOwnedLoc(
                context.npc,
                context.npc.coords,
                LOC_EMERGING_LEGS,
                angle = 0,
                blockPlayersOnly = false,
            )
        }
        deps.extensionRegistry.register(EXT_CLEAR_LEGS) { context ->
            deps.clearOwnedLocs(context.npc)
        }
        deps.extensionRegistry.register(EXT_PHASE_TWO_FINISH) { context ->
            completeTransition(context.npc)
        }
    }

    private fun scheduleRevert(cheat: Cheat) =
        with(cheat) {
            val ticks = args.firstOrNull()?.toIntOrNull() ?: DEBUG_TIMER_TICKS
            val queen = findQueen(player.coords)
            if (queen == null) {
                player.mes("No Kalphite Queen nearby.")
                return@with
            }
            deps.worldQueues.add(ticks.coerceAtLeast(1)) { revertToFirst(queen) }
            player.mes("Kalphite Queen will revert in $ticks ticks.")
        }

    private fun scheduleReset(cheat: Cheat) =
        with(cheat) {
            val ticks = args.firstOrNull()?.toIntOrNull() ?: DEBUG_TIMER_TICKS
            val queen = findQueen(player.coords)
            if (queen == null) {
                player.mes("No Kalphite Queen nearby.")
                return@with
            }
            deps.worldQueues.add(ticks.coerceAtLeast(1)) { resetFight(queen) }
            player.mes("Kalphite Queen fight will reset in $ticks ticks.")
        }

    private fun setPhase(cheat: Cheat) =
        with(cheat) {
            val phase = args.firstOrNull()?.lowercase() ?: return@with
            if (phase != PHASE_FIRST && phase != PHASE_SECOND) {
                player.mes("Use as ::kqphase first|second")
                return@with
            }
            val queen = findQueen(player.coords)
            if (queen == null) {
                player.mes("No Kalphite Queen nearby.")
                return@with
            }
            deps.encounter(queen).transitionTo(phase, deps.mapClock.cycle)
            if (phase == PHASE_SECOND) {
                queen.hitpoints = queen.baseHitpointsLvl
                queen.setHeadIcon(HEAD_ICON_SLOT, HEAD_ICON_GRAPHIC, HEAD_ICON_MELEE)
            } else {
                queen.setHeadIcon(HEAD_ICON_SLOT, HEAD_ICON_GRAPHIC, HEAD_ICON_MAGIC_MISSILES)
            }
            player.mes("Kalphite Queen phase set to $phase.")
        }

    private fun forceCocoon(cheat: Cheat) =
        with(cheat) {
            val queen = findQueen(player.coords)
            if (queen == null) {
                player.mes("No Kalphite Queen nearby.")
                return@with
            }
            if (hatchCocoon(queen)) {
                player.mes("Hatched a Kalphite worker from a cocoon.")
            } else {
                player.mes("No Kalphite cocoon found near the queen.")
            }
        }

    private fun findQueen(origin: CoordGrid): Npc? =
        deps.npcRepo
            .findAll(ZoneKey.from(origin), DEBUG_ZONE_RADIUS)
            .filter { it.isType(NPC_QUEEN) }
            .minByOrNull { it.coords.chebyshevDistance(origin) }

    private fun initQueen(npc: Npc) {
        transitionUntil.remove(npc)
        revertTokens.remove(npc)
        combatTokens.remove(npc)
        npc.setHeadIcon(HEAD_ICON_SLOT, HEAD_ICON_GRAPHIC, HEAD_ICON_MAGIC_MISSILES)
        bumpCombat(npc)
    }

    private fun forget(npc: Npc) {
        transitionUntil.remove(npc)
        revertTokens.remove(npc)
        combatTokens.remove(npc)
    }

    private fun NpcHitEvents.Modify.onFirstFormHit() {
        if (!hit.isFromPlayer) return
        val encounter = deps.encounter(npc)
        val until = transitionUntil[npc]
        if (until != null) {
            if (deps.mapClock.cycle < until) {
                hit.damage = 0
                return
            }
            completeTransition(npc)
        }
        if (npc.visType.id != queenType.id) {
            if (encounter.currentPhaseName != PHASE_SECOND) {
                encounter.transitionTo(PHASE_SECOND, deps.mapClock.cycle)
            }
            return
        }
        if (encounter.currentPhaseName != PHASE_FIRST) {
            encounter.transitionTo(PHASE_FIRST, deps.mapClock.cycle)
        }

        val attacker = hit.sourceUid?.let { PlayerUid(it).resolve(deps.playerList) } ?: return
        bumpCombat(npc)
        val damage = hit.damage
        if (damage > 0) {
            rollCocoon(npc)
        }
        if (npc.hitpoints <= 1 || damage >= npc.hitpoints) {
            hit.damage = max(npc.hitpoints - 1, 0)
            transitionUntil[npc] = deps.mapClock.cycle + PHASE_TWO_TOTAL_TICKS
            deps.worldQueues.add(PHASE_TWO_TOTAL_TICKS) { completeTransition(npc) }
            deps.worldQueues.add(0) { deps.runAbility(npc, attacker, ABILITY_PHASE_TWO) }
        }
    }

    private fun NpcHitEvents.Impact.onQueenImpact() {
        if (npc.hitpoints <= 0) return
        bumpCombat(npc)
    }

    private fun castMagic(npc: Npc, target: Player, secondForm: Boolean) {
        bumpCombat(npc)
        npc.facePlayer(target)
        npc.anim(if (secondForm) SEQ_MAGIC_SECOND else SEQ_MAGIC_FIRST)
        npc.spotanim(if (secondForm) SPOT_MAGIC_SECOND else SPOT_MAGIC_FIRST)
        deps.worldRepo.soundArea(
            npc,
            if (secondForm) SYNTH_MAGIC_SECOND else SYNTH_MAGIC_FIRST,
            radius = SOUND_RADIUS,
        )

        val targets = magicTargets(npc, target)
        var previous = npc.coords.translate(MAGIC_OFFSET_X, MAGIC_OFFSET_Z)
        var startTime = if (secondForm) MAGIC_START_SECOND else MAGIC_START_FIRST
        val endHeight = if (secondForm) MAGIC_END_SECOND else MAGIC_END_FIRST
        val startHeight = if (secondForm) MAGIC_START_HEIGHT_SECOND else MAGIC_START_HEIGHT_FIRST
        val angle = MAGIC_ANGLE
        val progress = if (secondForm) MAGIC_PROGRESS_SECOND else MAGIC_PROGRESS_FIRST
        var totalDistance = 0

        for ((index, victim) in targets.withIndex()) {
            val distance = Bounds(previous).distanceTo(Bounds(victim.coords))
            val endTime = startTime + max(MAGIC_STEP * distance, 1)
            val proj =
                ProjAnim(
                    spotanim = GLOW_TRAVEL_ID,
                    startHeight = if (index == 0) startHeight else endHeight,
                    endHeight = endHeight,
                    startTime = startTime,
                    endTime = endTime,
                    angle = angle,
                    progress = progress,
                    sourceIndex = npc.slotId + 1,
                    targetIndex = -(victim.slotId + 1),
                    startCoord = previous,
                    endCoord = victim.coords,
                )
            deps.worldRepo.projAnim(proj)
            victim.spotanim(SPOT_MAGIC_IMPACT, height = GLOW_IMPACT_HEIGHT, delay = endTime)
            deps.worldRepo.soundArea(
                victim.coords,
                SYNTH_MAGIC_IMPACT,
                delay = endTime,
                radius = SOUND_RADIUS,
            )

            if (index == 0) {
                totalDistance += distance + 1
            }
            val hitDelay = max(totalDistance / 5, 1)
            if (index > 0) {
                totalDistance += distance + 1
            }
            val damage = deps.random.of(MAX_HIT + 1)
            victim.finishNpcHit(npc, hitDelay, HitType.Magic, damage, deps.playerHitModifier)
            previous = victim.coords
            startTime = endTime
        }
    }

    private fun castRanged(npc: Npc, target: Player, secondForm: Boolean) {
        bumpCombat(npc)
        npc.facePlayer(target)
        npc.anim(if (secondForm) SEQ_RANGED_SECOND else SEQ_RANGED_FIRST)
        deps.worldRepo.soundArea(npc, SYNTH_SPINES, radius = SOUND_RADIUS)

        val spotanim =
            (if (secondForm) SPOT_SPINE_SECOND else SPOT_SPINE_FIRST)
                .asRSCM(RSCMType.SPOTANIM)
        val source = npc.coords.translate(MAGIC_OFFSET_X, MAGIC_OFFSET_Z)
        val startTime = if (secondForm) RANGED_START_SECOND else RANGED_START_FIRST
        val startHeight = if (secondForm) RANGED_START_HEIGHT_SECOND else RANGED_START_HEIGHT_FIRST
        val angle = if (secondForm) RANGED_ANGLE_SECOND else RANGED_ANGLE_FIRST
        val progress = if (secondForm) RANGED_PROGRESS_SECOND else RANGED_PROGRESS_FIRST

        for (victim in rangedTargets(npc, target)) {
            val distance = Bounds(source).distanceTo(Bounds(victim.coords))
            val endTime = startTime + max(RANGED_STEP * distance, 1)
            val proj =
                ProjAnim(
                    spotanim = spotanim,
                    startHeight = startHeight,
                    endHeight = RANGED_END_HEIGHT,
                    startTime = startTime,
                    endTime = endTime,
                    angle = angle,
                    progress = progress,
                    sourceIndex = npc.slotId + 1,
                    targetIndex = -(victim.slotId + 1),
                    startCoord = source,
                    endCoord = victim.coords,
                )
            deps.worldRepo.projAnim(proj)

            val damage = deps.random.of(MAX_HIT + 1)
            if (damage > 0) {
                victim.statSub("stat.prayer", 1, 0)
            }
            victim.finishNpcHit(
                npc,
                proj.serverCycles,
                HitType.Ranged,
                damage,
                deps.playerHitModifier,
            )
        }
    }

    private fun magicTargets(npc: Npc, primary: Player): List<Player> {
        val candidates =
            deps.playerList
                .filter { it.isValidTarget() }
                .filter { it.coords.chebyshevDistance(npc.coords) <= MAGIC_RANGE }
                .sortedBy { it.coords.chebyshevDistance(npc.coords) }
        if (primary !in candidates) {
            return listOf(primary) + candidates
        }
        return listOf(primary) + candidates.filter { it !== primary }
    }

    private fun rangedTargets(npc: Npc, primary: Player): List<Player> {
        val candidates =
            deps.playerList
                .filter { it.isValidTarget() }
                .filter { it.coords.chebyshevDistance(primary.coords) <= RANGED_SPLASH_RANGE }
                .sortedBy { it.coords.chebyshevDistance(primary.coords) }
        if (primary !in candidates) {
            return listOf(primary) + candidates
        }
        return (listOf(primary) + candidates.filter { it !== primary }).take(RANGED_MAX_TARGETS)
    }

    private fun rollCocoon(npc: Npc) {
        if (deps.random.of(COCOON_ROLL) != 0) return
        hatchCocoon(npc)
    }

    private fun hatchCocoon(npc: Npc): Boolean {
        val cocoon = findCocoon(npc) ?: return false
        deps.worldRepo.locAnim(cocoon, SEQ_EGG_OPEN)
        deps.spawnOwnedNpc(npc, NPC_WORKER, cocoon.coords, duration = WORKER_LIFETIME)?.apply {
            anim(SEQ_HATCHING)
            faceSquare(npc.coords)
        }
        return true
    }

    private fun findCocoon(npc: Npc): org.rsmod.game.loc.LocInfo? {
        val zone = ZoneKey.from(npc.coords)
        val cocoonIds =
            setOfNotNull(
                ServerCacheManager.getObject(COCOON.asRSCM(RSCMType.LOC))?.id,
                ServerCacheManager.getObject(COCOON_UPDATE.asRSCM(RSCMType.LOC))?.id,
            )
        return sequence {
                for (dx in -COCOON_ZONE_RADIUS..COCOON_ZONE_RADIUS) {
                    for (dz in -COCOON_ZONE_RADIUS..COCOON_ZONE_RADIUS) {
                        yieldAll(
                            deps.locRepo.findAll(
                                ZoneKey(zone.x + dx, zone.z + dz, zone.level),
                            ),
                        )
                    }
                }
            }
            .filter { it.id in cocoonIds }
            .filter { it.coords.chebyshevDistance(npc.coords) <= COCOON_RANGE }
            .firstOrNull()
    }

    private fun completeTransition(npc: Npc) {
        if (transitionUntil.remove(npc) == null) return
        if (!npc.isSlotAssigned || npc.hitpoints <= 0) return
        if (npc.visType.id != flyingType.id) return
        npc.hitpoints = npc.baseHitpointsLvl
        npc.setHeadIcon(HEAD_ICON_SLOT, HEAD_ICON_GRAPHIC, HEAD_ICON_MELEE)
        startRevertTimer(npc)
        bumpCombat(npc)
    }

    private fun startRevertTimer(npc: Npc) {
        val token = (revertTokens[npc] ?: 0) + 1
        revertTokens[npc] = token
        deps.worldQueues.add(REVERT_TICKS) {
            if (revertTokens[npc] != token) return@add
            if (!npc.isSlotAssigned || npc.hitpoints <= 0) return@add
            if (npc.visType.id != flyingType.id) return@add
            revertToFirst(npc)
        }
    }

    private fun revertToFirst(npc: Npc) {
        revertTokens.remove(npc)
        transitionUntil.remove(npc)
        deps.encounter(npc).transitionTo(PHASE_FIRST, deps.mapClock.cycle)
        npc.setHeadIcon(HEAD_ICON_SLOT, HEAD_ICON_GRAPHIC, HEAD_ICON_MAGIC_MISSILES)
        bumpCombat(npc)
    }

    private fun bumpCombat(npc: Npc) {
        val token = (combatTokens[npc] ?: 0) + 1
        combatTokens[npc] = token
        deps.worldQueues.add(RESET_TICKS) {
            if (combatTokens[npc] != token) return@add
            if (!npc.isSlotAssigned || npc.hitpoints <= 0) return@add
            resetFight(npc)
        }
    }

    private fun resetFight(npc: Npc) {
        deps.interrupt(npc)
        deps.clearOwnedNpcs(npc)
        deps.clearOwnedLocs(npc)
        revertTokens.remove(npc)
        transitionUntil.remove(npc)
        deps.encounter(npc).transitionTo(PHASE_FIRST, deps.mapClock.cycle)
        npc.copyCurrentStats(queenType)
        npc.setHeadIcon(HEAD_ICON_SLOT, HEAD_ICON_GRAPHIC, HEAD_ICON_MAGIC_MISSILES)
        bumpCombat(npc)
    }

    private companion object {
        private const val NPC_QUEEN = "npc.kalphite_queen"
        private const val NPC_FLYING_QUEEN = "npc.kalphite_flyingqueen"
        private const val NPC_WORKER = "npc.kalphite_worker_chamber"

        private const val PHASE_FIRST = "first"
        private const val PHASE_SECOND = "second"
        private const val ABILITY_PHASE_TWO = "phase_two"

        private const val ATTACK_RATE = 4
        private const val MAX_HIT = 31
        private const val MAGIC_RANGE = 10
        private const val RANGED_SPLASH_RANGE = 5
        private const val RANGED_MAX_TARGETS = 5
        private const val MAGIC_OFFSET_X = 2
        private const val MAGIC_OFFSET_Z = 2
        private const val SOUND_RADIUS = 16
        private const val GLOW_IMPACT_HEIGHT = 124

        private const val COCOON_ROLL = 20
        private const val COCOON_RANGE = 10
        private const val COCOON_ZONE_RADIUS = 2
        private const val WORKER_LIFETIME = 500
        private const val RESET_TICKS = 500
        private const val REVERT_TICKS = 2000
        private const val DEBUG_TIMER_TICKS = 10
        private const val DEBUG_ZONE_RADIUS = 2
        private const val PHASE_TWO_DEATH_TICKS = 4
        private const val PHASE_TWO_EMERGE_TICKS = 13
        private const val PHASE_TWO_TOTAL_TICKS = PHASE_TWO_DEATH_TICKS + PHASE_TWO_EMERGE_TICKS

        private const val HEAD_ICON_SLOT = 0
        private const val HEAD_ICON_GRAPHIC = 440
        private const val HEAD_ICON_MELEE = 0
        private const val HEAD_ICON_MAGIC_MISSILES = 6

        private const val SEQ_MAGIC_FIRST = "seq.kalphite_lightning"
        private const val SEQ_MAGIC_SECOND = "seq.kalphite_queen_lightning"
        private const val SEQ_RANGED_FIRST = "seq.kalphite_update_queen_ranged_attack"
        private const val SEQ_RANGED_SECOND = "seq.kalphite_update_flying_queen_ranged_attack"
        private const val SEQ_EGG_OPEN = "seq.kalphite_egg_open"
        private const val SEQ_HATCHING = "seq.kalphite_hatching"

        private const val SPOT_MAGIC_FIRST = "spotanim.kalphite_glow"
        private const val SPOT_MAGIC_SECOND = "spotanim.kalphite_queen_glow"
        private const val GLOW_TRAVEL_ID = 280
        private const val MAGIC_START_FIRST = 45
        private const val MAGIC_START_SECOND = 10
        private const val MAGIC_START_HEIGHT_FIRST = 65
        private const val MAGIC_START_HEIGHT_SECOND = 63
        private const val MAGIC_END_FIRST = 43
        private const val MAGIC_END_SECOND = 31
        private const val MAGIC_ANGLE = 10
        private const val MAGIC_PROGRESS_FIRST = 144
        private const val MAGIC_PROGRESS_SECOND = 170
        private const val MAGIC_STEP = 10
        private const val SPOT_MAGIC_IMPACT = "spotanim.kalphite_glow_impact"

        private const val RANGED_START_FIRST = 30
        private const val RANGED_START_SECOND = 10
        private const val RANGED_START_HEIGHT_FIRST = 30
        private const val RANGED_START_HEIGHT_SECOND = 50
        private const val RANGED_END_HEIGHT = 31
        private const val RANGED_ANGLE_FIRST = 20
        private const val RANGED_ANGLE_SECOND = 10
        private const val RANGED_PROGRESS_FIRST = 255
        private const val RANGED_PROGRESS_SECOND = 170
        private const val RANGED_STEP = 10
        private const val SPOT_SPINE_FIRST = "spotanim.kalphite_spine"
        private const val SPOT_SPINE_SECOND = "spotanim.kalphite_queen_spine"

        private const val SYNTH_MAGIC_FIRST = "synth.kalthite_lightning"
        private const val SYNTH_MAGIC_SECOND = "synth.kalthite_lightning_glow"
        private const val SYNTH_MAGIC_IMPACT = "synth.kalthite_lightning_impact"
        private const val SYNTH_SPINES = "synth.kalphite_queen_spines"

        private const val LOC_EMERGING_LEGS = "loc.kalphite_update_queen_emerging_legs"
        private const val COCOON = "loc.kalphite_egg"
        private const val COCOON_UPDATE = "loc.kalphite_chamber_egg_update"

        private const val EXT_MAGIC_FIRST = "kq.magic_first"
        private const val EXT_MAGIC_SECOND = "kq.magic_second"
        private const val EXT_RANGED_FIRST = "kq.ranged_first"
        private const val EXT_RANGED_SECOND = "kq.ranged_second"
        private const val EXT_SPAWN_LEGS = "kq.spawn_legs"
        private const val EXT_CLEAR_LEGS = "kq.clear_legs"
        private const val EXT_PHASE_TWO_FINISH = "kq.phase_two_finish"
    }
}
