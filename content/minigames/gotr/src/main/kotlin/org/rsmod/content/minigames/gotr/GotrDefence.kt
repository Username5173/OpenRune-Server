package org.rsmod.content.minigames.gotr

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.MoveRestrict
import dev.openrune.types.NpcMode
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.rsmod.api.random.GameRandom
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.route.RayCastValidator
import org.rsmod.api.route.RouteFactory
import org.rsmod.game.MapClock
import org.rsmod.game.entity.Npc
import org.rsmod.game.headbar.Headbar
import org.rsmod.game.hit.Hitmark
import org.rsmod.game.loc.LocAngle
import org.rsmod.game.loc.LocInfo
import org.rsmod.game.loc.LocShape
import org.rsmod.game.seq.EntitySeq
import org.rsmod.map.CoordGrid
import org.rsmod.routefinder.loc.LocLayerConstants

@Singleton
internal class GotrDefence
@Inject
constructor(
    private val locs: LocRepository,
    private val npcs: NpcRepository,
    private val clock: MapClock,
    private val random: GameRandom,
    private val routes: RouteFactory,
    private val ray: RayCastValidator,
) {
    private val barriers = SITES.associateWith { Barrier(it) }
    private val creatures = mutableListOf<Fighter>()
    private val guardians = mutableListOf<Fighter>()
    private var nextWave = 0
    private var wave = 0
    private var intensified = false
    private var guardianLimit = GotrDefenceRules.GUARDIAN_LIMIT
    private var running = false
    private var broadcast: ((String) -> Unit)? = null

    fun guardianCount(): Int = guardians.count { it.hp > 0 }

    fun sayGreatGuardian(text: String) {
        greatGuardian()?.say(text)
    }

    fun sleepGreatGuardian() {
        greatGuardian()?.anim(SLEEP_SEQ)
    }

    fun loopGreatGuardianSleep() {
        greatGuardian()?.anim(SLEEP_LOOP_SEQ)
    }

    fun wakeGreatGuardian() {
        greatGuardian()?.anim(WAKEUP_SEQ)
    }

    fun guardianLimit(): Int = guardianLimit

    fun setGuardianLimit(memberCount: Int) {
        guardianLimit =
            minOf(GotrDefenceRules.GUARDIAN_LIMIT, maxOf(1, memberCount) + 1)
    }

    fun beginRound() {
        clearFighters(creatures)
        nextWave = 0
        wave = 0
        intensified = false
        running = true
    }

    fun stopCreatures() {
        running = false
        for (fighter in creatures + guardians) {
            die(fighter)
        }
        creatures.clear()
        guardians.clear()
    }

    fun reset() {
        running = false
        clearFighters(creatures)
        clearFighters(guardians)
        for (barrier in barriers.values) {
            barrier.visual?.let { locs.del(it, Int.MAX_VALUE) }
            removeNpc(barrier.carrier)
            barrier.visual = null
            barrier.carrier = null
            barrier.tier = 0
            barrier.hp = 0
            barrier.broken = false
            replaceTile(barrier, INACTIVE_TILE)
        }
    }

    fun tick(
        elapsedActiveTicks: Int,
        powerPercent: Int,
        memberCount: Int,
        maxPower: Int,
        broadcast: (String) -> Unit,
    ): Int {
        this.broadcast = broadcast
        try {
            return tick(elapsedActiveTicks, powerPercent, memberCount, maxPower)
        } finally {
            this.broadcast = null
        }
    }

    private fun tick(
        elapsedActiveTicks: Int,
        powerPercent: Int,
        memberCount: Int,
        maxPower: Int,
    ): Int {
        if (!running || memberCount <= 0) {
            return 0
        }
        if (!intensified && powerPercent >= 60) {
            intensified = true
            for (barrier in barriers.values.filter { it.tier > 0 }) {
                damageBarrier(barrier, 50)
            }
        }
        if (elapsedActiveTicks >= nextWave) {
            spawnBatch(memberCount)
            nextWave = nextWaveTick(elapsedActiveTicks)
        }
        for (guardian in guardians.toList()) {
            if (guardian.hp <= 0 || !guardian.risen) {
                continue
            }
            val target = creatures.filter { it.hp > 0 }.minByOrNull { distance(guardian.npc, it.npc) }
            if (target != null) {
                fight(guardian, target)
            } else {
                walkTowards(guardian, guardian.post)
            }
        }
        var powerDamage = 0
        val great = greatGuardian()
        for (creature in creatures.toList()) {
            if (creature.hp <= 0) {
                continue
            }
            val retaliation = creature.retaliation?.takeIf { it.hp > 0 && it in guardians }
            if (retaliation != null) {
                fight(creature, retaliation)
                continue
            }
            val greatDistance = great?.let { distance(creature.npc, it) } ?: Int.MAX_VALUE
            val clearToGreat = great != null && (inRange(creature, great) || clearApproach(creature.npc, great))
            val barrier =
                barriers.values
                    .asSequence()
                    .filter { it.tier > 0 && !clearToGreat }
                    .map {
                        it to
                            rectangleDistance(
                                creature.npc.coords.x,
                                creature.npc.coords.z,
                                creature.npc.size,
                                it.site.wall.x,
                                it.site.wall.z,
                                it.site.size,
                            )
                    }
                    .filter { (_, distance) -> distance < greatDistance }
                    .minByOrNull { (_, distance) -> distance }
                    ?.first
            if (barrier != null) {
                val carrier = barrier.carrier
                if (carrier != null && inRange(creature, carrier)) {
                    if (clock.cycle >= creature.nextAttack) {
                        attackAnimation(creature, carrier)
                        damageBarrier(barrier, rollDamage(creature))
                    }
                } else if (carrier != null) {
                    walkTowards(creature, carrier)
                }
            } else if (great != null) {
                if (inRange(creature, great)) {
                    if (clock.cycle >= creature.nextAttack) {
                        attackAnimation(creature, great)
                        val species = creature.species ?: continue
                        val drain = drainOf(species, maxPower)
                        great.showHitmark(hitmark(drain * 2 - random.of(2)))
                        powerDamage += drain
                    }
                } else {
                    walkTowards(creature, great)
                }
            }
        }
        creatures.removeAll { it.hp <= 0 }
        guardians.removeAll { it.hp <= 0 }
        return powerDamage
    }

    fun tickRisingGuardians() {
        for (guardian in guardians.toList()) {
            if (guardian.hp <= 0 || guardian.risen || clock.cycle < guardian.risingUntil) {
                continue
            }
            guardian.risen = true
            guardian.npc.pendingSequence = EntitySeq.NULL
            guardian.npc.infoProtocol.setSequence(-1, RISEN_RESET_DELAY)
            guardian.post = randomPost()
            walkTowards(guardian, guardian.post)
        }
    }

    fun isCellTile(coords: CoordGrid): Boolean = barriers.keys.any { it.tile == coords }

    fun siteTileForBarrier(coords: CoordGrid): CoordGrid? =
        barriers.values.firstOrNull { it.visual?.coords == coords }?.site?.tile

    fun barrierTier(coords: CoordGrid): Int? =
        barriers.values.firstOrNull { it.site.tile == coords }?.tier

    fun barrierHealth(coords: CoordGrid): Int? =
        barriers.values.firstOrNull { it.site.tile == coords }?.hp

    fun needsRepair(coords: CoordGrid): Boolean =
        barriers.values.firstOrNull { it.site.tile == coords }?.broken == true

    fun repair(coords: CoordGrid): Boolean {
        val barrier = barriers.values.firstOrNull { it.site.tile == coords && it.broken } ?: return false
        barrier.broken = false
        replaceTile(barrier, INACTIVE_TILE)
        return true
    }

    fun placeCell(coords: CoordGrid, tier: Int): GotrDefenceRules.CellUse? {
        val barrier = barriers.values.firstOrNull { it.site.tile == coords } ?: return null
        if (barrier.broken) {
            return null
        }
        val beforeHp = barrier.hp
        val use = GotrDefenceRules.useCell(barrier.tier, barrier.hp, tier)
        val changed = barrier.tier != use.tier
        barrier.tier = use.tier
        barrier.hp = use.hitpoints
        if (changed) {
            barrier.visual?.let { locs.del(it, Int.MAX_VALUE) }
            val suffix = if (barrier.site.size == 3) "_3x3" else ""
            barrier.visual =
                locs.add(
                    barrier.site.wall,
                    "loc.gotr_barrier_tier${use.tier}$suffix",
                    Int.MAX_VALUE,
                    LocAngle[barrier.site.wallAngle],
                    LocShape[barrier.site.wallShape],
                )
            val npcType =
                "npc.gotr_barrier_npc_tier${use.tier}" + if (barrier.site.size == 3) "_large" else ""
            val previous = barrier.carrier
            if (previous != null) {
                previous.transmog(
                    checkNotNull(ServerCacheManager.getNpc(npcType.asRSCM(RSCMType.NPC))),
                    Int.MAX_VALUE,
                )
            } else {
                barrier.carrier = spawnNpc(npcType, barrier.site.wall)
            }
            replaceTile(barrier, "loc.gotr_cell_tile_tier${use.tier}")
        }
        showHealth(
            barrier.carrier,
            barrier.hp,
            GotrDefenceRules.BARRIER_HITPOINTS[barrier.tier - 1],
            large = true,
        )
        val healed = (barrier.hp - beforeHp).coerceAtLeast(0)
        if (healed > 0) {
            barrier.carrier?.showHitmark(healHitmark(healed))
        }
        return use
    }

    fun assemble(tier: Int, catalytic: Boolean, start: CoordGrid): Boolean {
        if (guardianCount() >= guardianLimit()) {
            return false
        }
        val symbols = if (catalytic) CATALYTIC_GUARDIANS else ELEMENTAL_GUARDIANS
        val npc = spawnNpc(symbols[tier - 1], start.translateZ(2))
        val fighter =
            Fighter(
                npc = npc,
                hp = GotrDefenceRules.GUARDIAN_HITPOINTS[tier - 1],
                maxHit = tier + 2,
                attackTicks = 4,
                range = if (catalytic) 7 else 1,
                catalytic = catalytic,
                species = null,
                risingUntil = clock.cycle + RISE_TICKS,
            )
        npc.baseHitpointsLvl = fighter.hp
        npc.hitpoints = fighter.hp
        npc.anim("seq.rift_guardian_spawn")
        fighter.nextAttack = clock.cycle + RISE_TICKS
        guardians += fighter
        return true
    }

    fun spawnBatch(memberCount: Int) {
        val kinds = batchKinds(memberCount, wave, intensified)
        wave++
        for (species in kinds) {
            spawnCreature(species)
        }
    }

    fun forceWave(count: Int) {
        if (!running) {
            return
        }
        repeat(count.coerceIn(1, 50)) {
            val roll = random.of(100)
            val species =
                when {
                    roll < if (intensified) 25 else 8 -> Species.GUARDIAN
                    roll < if (intensified) 50 else 20 -> Species.WALKER
                    else -> Species.LEECH
                }
            spawnCreature(species)
        }
    }

    private fun batchKinds(players: Int, waveIndex: Int, surged: Boolean): List<Species> {
        val size = batchSize(players, waveIndex)
        val boost = if (surged) 1.25 else 1.0
        val firstGuardian = if (players >= 20) 2 else 4
        val guardians =
            if (waveIndex >= firstGuardian) {
                maxOf(1, Math.round(size * 0.12 * boost).toInt())
            } else {
                0
            }
        val walkers =
            maxOf(
                if (waveIndex >= 2) 1 else 0,
                Math.round(size * 0.15 * boost).toInt(),
            )
        val special = minOf(size, guardians + walkers)
        val kinds = mutableListOf<Species>()
        repeat(minOf(guardians, size)) { kinds += Species.GUARDIAN }
        repeat((special - kinds.size).coerceAtLeast(0)) { kinds += Species.WALKER }
        while (kinds.size < size) {
            kinds += Species.LEECH
        }
        return kinds
    }

    private fun batchSize(players: Int, waveIndex: Int): Int {
        val base = minOf(15, 1 + maxOf(0, players - 1) / 25)
        val growth = minOf(1.3, 0.45 + players / 400.0)
        return minOf(30, base + Math.round(waveIndex * growth).toInt())
    }

    private fun spawnCreature(species: Species) {
        val coords = CoordGrid(3613 + random.of(5), 9522 + random.of(4), 0)
        val npc = spawnNpc(species.symbol, coords)
        npc.baseHitpointsLvl = species.hp
        npc.hitpoints = species.hp
        creatures +=
            Fighter(npc, species.hp, species.maxHit, species.attackTicks, 1, false, species)
    }

    private fun fight(attacker: Fighter, target: Fighter) {
        if (!inRange(attacker, target.npc)) {
            walkTowards(attacker, target.npc)
            return
        }
        if (clock.cycle < attacker.nextAttack) {
            return
        }
        attackAnimation(attacker, target.npc)
        val damage = rollDamage(attacker).coerceAtMost(target.hp)
        target.hp -= damage
        if (attacker.species == null) {
            target.retaliation = attacker
        }
        target.npc.showHitmark(hitmark(damage))
        showHealth(target.npc, target.hp, target.npc.baseHitpointsLvl)
        if (target.hp <= 0) {
            die(target)
        } else if (damage > 0) {
            target.npc.anim(target.species?.defend ?: "seq.rift_guardian_defend_melee")
        }
    }

    private fun rollDamage(attacker: Fighter): Int =
        if (random.of(100) < HIT_CHANCE) random.of(attacker.maxHit) + 1 else 0

    private fun drainOf(species: Species, maxPower: Int): Int =
        maxOf(species.drain, Math.round(species.drain * maxPower / 250.0).toInt())

    private fun attackAnimation(fighter: Fighter, target: Npc) {
        fighter.npc.abortRoute()
        fighter.npc.faceNpc(target)
        fighter.npc.anim(
            fighter.species?.attack
                ?: if (fighter.catalytic) "seq.rift_guardian_attack_ranged"
                else "seq.rift_guardian_attack_melee"
        )
        fighter.nextAttack = clock.cycle + fighter.attackTicks
    }

    private fun damageBarrier(barrier: Barrier, damage: Int) {
        barrier.hp = (barrier.hp - damage).coerceAtLeast(0)
        barrier.carrier?.let { it.showHitmark(hitmark(damage)) }
        showHealth(
            barrier.carrier,
            barrier.hp,
            GotrDefenceRules.BARRIER_HITPOINTS[barrier.tier - 1],
            large = true,
        )
        if (barrier.hp > 0) {
            return
        }
        barrier.visual?.let { locs.del(it, Int.MAX_VALUE) }
        removeNpc(barrier.carrier)
        barrier.visual = null
        barrier.carrier = null
        barrier.tier = 0
        barrier.broken = true
        broadcast?.invoke("<col=ef1020>A barrier has been destroyed!</col>")
        replaceTile(barrier, "loc.gotr_cell_tile_broken_repairable")
    }

    private fun inRange(fighter: Fighter, target: Npc): Boolean =
        distance(fighter.npc, target) <= fighter.range &&
            (fighter.range == 1 || ray.hasLineOfSight(fighter.npc.coords, target.coords))

    private fun clearApproach(source: Npc, target: Npc): Boolean {
        val x =
            when {
                source.coords.x + source.size <= target.coords.x -> target.coords.x - source.size
                source.coords.x >= target.coords.x + target.size -> target.coords.x + target.size
                else -> source.coords.x
            }
        val z =
            when {
                source.coords.z + source.size <= target.coords.z -> target.coords.z - source.size
                source.coords.z >= target.coords.z + target.size -> target.coords.z + target.size
                else -> source.coords.z
            }
        return ray.hasLineOfWalk(
            source.coords,
            CoordGrid(x, z, source.coords.level),
            srcWidth = source.size,
            srcLength = source.size,
            destWidth = source.size,
            destLength = source.size,
        )
    }

    private fun distance(a: Npc, b: Npc): Int =
        rectangleDistance(a.coords.x, a.coords.z, a.size, b.coords.x, b.coords.z, b.size)

    private fun walkTowards(fighter: Fighter, target: Npc) {
        if (clock.cycle < fighter.nextRoute) {
            return
        }
        fighter.nextRoute = clock.cycle + 4
        val route = routes.create(fighter.npc.avatar, target.avatar)
        fighter.npc.walk(route.map { CoordGrid(it.x, it.z, it.level) })
    }

    private fun walkTowards(fighter: Fighter, target: CoordGrid) {
        if (clock.cycle < fighter.nextRoute || fighter.npc.coords == target) {
            return
        }
        fighter.nextRoute = clock.cycle + 4
        val route = routes.create(fighter.npc.avatar, target)
        fighter.npc.walk(route.map { CoordGrid(it.x, it.z, it.level) })
    }

    private fun die(fighter: Fighter) {
        fighter.hp = 0
        fighter.npc.abortRoute()
        fighter.npc.anim(fighter.species?.death ?: "seq.rift_guardian_death")
        fighter.npc.lifecycleDelCycle = clock.cycle + 4
        if (fighter.species == null) {
            locs.add(
                fighter.npc.coords,
                FALLEN_GUARDIAN,
                FALLEN_GUARDIAN_TICKS,
                LocAngle.North,
                LocShape.CentrepieceStraight,
            )
        }
    }

    private fun spawnNpc(symbol: String, coords: CoordGrid): Npc {
        val npc = Npc(symbol, coords)
        npc.mode = NpcMode.None
        npc.ignoreCombatInteractions = true
        npc.moveRestrict = MoveRestrict.PassThru
        npcs.add(npc, Int.MAX_VALUE)
        npc.respawns = false
        return npc
    }

    private fun greatGuardian(): Npc? =
        npcs.findAll(GREAT_GUARDIAN_TILE).firstOrNull {
            it.type.id == "npc.gotr_great_guardian".asRSCM(RSCMType.NPC)
        }

    private fun clearFighters(fighters: MutableList<Fighter>) {
        for (fighter in fighters) {
            removeNpc(fighter.npc)
        }
        fighters.clear()
    }

    private fun removeNpc(npc: Npc?) {
        if (npc?.isSlotAssigned == true) {
            npcs.del(npc, Int.MAX_VALUE)
        }
    }

    private fun replaceTile(barrier: Barrier, symbol: String) {
        locs.findExact(barrier.site.tile, LocShape.GroundDecor)?.let { locs.del(it, Int.MAX_VALUE) }
        val layer = LocLayerConstants.of(LocShape.GroundDecor.id)
        val entity =
            org.rsmod.game.loc.LocEntity(
                symbol.asRSCM(RSCMType.LOC),
                LocShape.GroundDecor.id,
                barrier.site.tileAngle,
            )
        locs.add(LocInfo(layer, barrier.site.tile, entity), Int.MAX_VALUE)
    }

    private fun showHealth(npc: Npc?, hp: Int, max: Int, large: Boolean = false) {
        if (npc == null) {
            return
        }
        npc.hitpoints = hp.coerceAtLeast(1)
        val type =
            checkNotNull(
                ServerCacheManager.getHealthBar(
                    (if (large) "headbar.health_50" else "headbar.health_30")
                        .asRSCM(RSCMType.HEADBAR)
                )
            )
        val fill = (hp * type.segments / max.coerceAtLeast(1)).coerceIn(0, type.segments)
        npc.showHeadbar(Headbar.fromNoSource(type.id, type.id, fill, fill, 0, 0))
    }

    private fun hitmark(damage: Int): Hitmark {
        val type =
            (if (damage == 0) "hitmark.zero_damage_tint" else "hitmark.regular_damage_tint")
                .asRSCM(RSCMType.HITMARK)
        return Hitmark.fromNoSource(type, type, type, damage, 0)
    }

    private fun healHitmark(damage: Int): Hitmark {
        val type = "hitmark.heal".asRSCM(RSCMType.HITMARK)
        return Hitmark.fromNoSource(type, type, type, damage, 0)
    }

    private fun nextWaveTick(elapsed: Int): Int =
        (elapsed / GotrRules.WAVE_TICKS + 1) * GotrRules.WAVE_TICKS

    private fun randomPost(): CoordGrid =
        CoordGrid(
            POST_MIN_X + random.of(POST_MAX_X - POST_MIN_X + 1),
            POST_MIN_Z + random.of(POST_MAX_Z - POST_MIN_Z + 1),
            0,
        )

    private fun rectangleDistance(
        ax: Int,
        az: Int,
        aSize: Int,
        bx: Int,
        bz: Int,
        bSize: Int,
    ): Int {
        val dx = maxOf(bx - (ax + aSize - 1), ax - (bx + bSize - 1), 0)
        val dz = maxOf(bz - (az + aSize - 1), az - (bz + bSize - 1), 0)
        return maxOf(dx, dz)
    }

    private data class Fighter(
        val npc: Npc,
        var hp: Int,
        val maxHit: Int,
        val attackTicks: Int,
        val range: Int,
        val catalytic: Boolean,
        val species: Species?,
        var nextAttack: Int = 0,
        var nextRoute: Int = 0,
        var retaliation: Fighter? = null,
        var risingUntil: Int = 0,
        var risen: Boolean = false,
        var post: CoordGrid = CoordGrid.NULL,
    )

    private data class Site(
        val tile: CoordGrid,
        val tileAngle: Int,
        val wall: CoordGrid,
        val size: Int,
        val wallShape: Int,
        val wallAngle: Int,
    )

    private data class Barrier(
        val site: Site,
        var tier: Int = 0,
        var hp: Int = 0,
        var broken: Boolean = false,
        var visual: LocInfo? = null,
        var carrier: Npc? = null,
    )

    private enum class Species(
        val symbol: String,
        val hp: Int,
        val maxHit: Int,
        val drain: Int,
        val attackTicks: Int,
        val stem: String,
    ) {
        LEECH("npc.gotr_abyssal_leech", 5, 2, 1, 2, "leech"),
        WALKER("npc.gotr_abyssal_walker", 30, 4, 3, 4, "walker"),
        GUARDIAN("npc.gotr_abyssal_pyramid", 50, 6, 3, 4, "pyramid");

        val attack: String
            get() = "seq.gotr_abyssal_${stem}_attack"

        val defend: String
            get() = "seq.gotr_abyssal_${stem}_defend"

        val death: String
            get() = "seq.gotr_abyssal_${stem}_death"
    }

    private companion object {
        const val INACTIVE_TILE = "loc.gotr_cell_tile_inactive"
        const val FALLEN_GUARDIAN = "loc.gotr_fallen_guardian"
        const val FALLEN_GUARDIAN_TICKS = 28
        const val HIT_CHANCE = 60
        const val RISE_TICKS = 4
        const val RISEN_RESET_DELAY = 95
        const val POST_MIN_X = 3605
        const val POST_MAX_X = 3626
        const val POST_MIN_Z = 9512
        const val POST_MAX_Z = 9517
        const val SLEEP_SEQ = "seq.portal_guardian_sleep"
        const val SLEEP_LOOP_SEQ = "seq.portal_guardian_sleep_loop"
        const val WAKEUP_SEQ = "seq.portal_guardian_wakeup"
        val GREAT_GUARDIAN_TILE = CoordGrid(3613, 9501, 0)

        val ELEMENTAL_GUARDIANS =
            listOf(
                "npc.gotr_guardian_air",
                "npc.gotr_guardian_water",
                "npc.gotr_guardian_earth",
                "npc.gotr_guardian_fire",
            )
        val CATALYTIC_GUARDIANS =
            listOf(
                "npc.gotr_guardian_mind",
                "npc.gotr_guardian_chaos",
                "npc.gotr_guardian_death",
                "npc.gotr_guardian_blood",
            )

        val SITES =
            listOf(
                Site(CoordGrid(3608, 9503, 0), 3, CoordGrid(3605, 9502, 0), 3, 10, 1),
                Site(CoordGrid(3609, 9507, 0), 3, CoordGrid(3607, 9507, 0), 2, 11, 1),
                Site(CoordGrid(3611, 9509, 0), 0, CoordGrid(3610, 9510, 0), 2, 11, 1),
                Site(CoordGrid(3615, 9510, 0), 0, CoordGrid(3614, 9511, 0), 3, 10, 0),
                Site(CoordGrid(3619, 9509, 0), 0, CoordGrid(3619, 9510, 0), 2, 11, 2),
                Site(CoordGrid(3621, 9507, 0), 1, CoordGrid(3622, 9507, 0), 2, 11, 2),
                Site(CoordGrid(3622, 9503, 0), 1, CoordGrid(3623, 9502, 0), 3, 10, 3),
            )
    }
}
