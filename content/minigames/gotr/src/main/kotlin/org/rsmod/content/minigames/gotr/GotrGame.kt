package org.rsmod.content.minigames.gotr

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import jakarta.inject.Singleton
import java.util.Collections
import java.util.IdentityHashMap
import java.util.Locale
import org.rsmod.api.config.constants
import org.rsmod.api.player.midiJingle
import org.rsmod.api.player.music.MusicPlayer
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.stat.baseRunecraftingLvl
import org.rsmod.api.player.stat.statAdvance
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.repo.loc.LocRepository
import org.rsmod.api.table.MusicRow
import org.rsmod.api.random.GameRandom
import org.rsmod.content.skills.runecrafting.essencepouch.EssencePouch
import org.rsmod.content.skills.runecrafting.items.AbyssalLantern
import org.rsmod.game.MapClock
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerList
import org.rsmod.game.entity.util.PathingEntityCommon
import org.rsmod.game.inv.InvObj
import org.rsmod.map.CoordGrid
import org.rsmod.routefinder.collision.CollisionFlagMap

internal enum class GotrPhase {
    IDLE,
    LOBBY,
    PREPARATION,
    ACTIVE,
    CLOSING,
    ENDED,
}

internal sealed class GotrEnterResult {
    data object Allowed : GotrEnterResult()

    data class Denied(val message: String) : GotrEnterResult()
}

@Singleton
internal class GotrGame
@Inject
constructor(
    private val playerList: PlayerList,
    private val mapClock: MapClock,
    private val random: GameRandom,
    private val hud: GotrHud,
    private val collision: CollisionFlagMap,
    private val defence: GotrDefence,
    private val musicPlayer: MusicPlayer,
    private val portalPresentation: GotrPortalPresentation,
    private val hugePortal: GotrHugePortal,
    private val locs: LocRepository,
) {
    var phase: GotrPhase = GotrPhase.IDLE
        private set

    var power: Double = 0.0
        private set

    var roundPlayers: Int = 1
        private set

    private val members: MutableSet<Player> =
        Collections.newSetFromMap(IdentityHashMap<Player, Boolean>())
    private val joinedThisRound: MutableSet<Player> =
        Collections.newSetFromMap(IdentityHashMap<Player, Boolean>())
    private val altarVisits: MutableMap<Player, CoordGrid> = IdentityHashMap()
    private val fullRechargeEnergy: MutableMap<Player, Int> = IdentityHashMap()
    private val fullRechargeXp: MutableMap<Player, Int> = IdentityHashMap()

    private var lobbyStart = 0
    private var prepStart = 0
    private var activeStart = 0
    private var closingStart = 0
    private var endedStart = 0
    private var announcedPreparation = false
    private var portalsClosed = false
    private var guardianSlept = false
    private var announcedAttack = false
    private var intensified = false
    private var barrierLocked = false
    private var lastRoundFailed = false
    private var lastRoundMembers = 0
    private var currentElemental = GotrRules.ELEMENTAL_RUNES.first()
    private var currentCatalytic = GotrRules.CATALYTIC_RUNES.first()
    private var portalPairAnnounced = false
    private var portalsOpen = false
    private var portalRotations = 0
    private var nextPortalRotation = 0
    private var nextHugePortal = 0
    private var hugePortalClose = 0
    private var hugeDirection = 0
    private var powerLocked = false
    private var displayDirty = true

    fun memberCount(): Int = members.size

    fun target(): Int = GotrRules.targetFor(roundPlayers)

    fun powerPercent(): Int {
        val target = target()
        if (target <= 0) {
            return 0
        }
        return ((power / target) * 100).toInt().coerceIn(0, 100)
    }

    fun isMember(player: Player): Boolean = members.contains(player)

    fun visitAltar(player: Player, coords: CoordGrid) {
        if (members.contains(player)) {
            altarVisits[player] = coords
        }
    }

    fun isOnAltarVisit(player: Player): Boolean = altarVisits.containsKey(player)

    fun returnFromAltar(player: Player) {
        if (altarVisits.remove(player) == null) {
            return
        }
        PathingEntityCommon.telejump(player, collision, ALTAR_RETURN)
        if (player.coords != ALTAR_RETURN) {
            PathingEntityCommon.telejump(player, collision, GotrRules.ARENA_ARRIVAL)
        }
    }

    fun currentElementalRune(): String = currentElemental

    fun currentCatalyticRune(): String = currentCatalytic

    fun isPortalOpen(rune: String): Boolean {
        if (!portalsAvailable()) {
            return false
        }
        val symbol = if (rune.startsWith("obj.")) rune else "obj.${rune}rune"
        return symbol == currentElemental || symbol == currentCatalytic
    }

    fun portalsAvailable(): Boolean =
        when (phase) {
            GotrPhase.ACTIVE -> portalsOpen
            GotrPhase.CLOSING -> portalsOpen
            GotrPhase.ENDED -> portalsOpen && mapClock.cycle - endedStart < PORTALS_STAY_OPEN_TICKS
            else -> false
        }

    fun portalTicksRemaining(): Int =
        when (phase) {
            GotrPhase.PREPARATION -> (nextPortalRotation - mapClock.cycle).coerceAtLeast(0)
            GotrPhase.ACTIVE -> {
                if (portalsOpen) (nextPortalRotation - mapClock.cycle).coerceAtLeast(0) else 0
            }
            else -> -1
        }

    fun hugePortalTicksRemaining(): Int =
        if (hugePortalClose > mapClock.cycle) hugePortalClose - mapClock.cycle else -1

    fun isHugeRemainsPortalOpen(): Boolean = hugePortalClose > mapClock.cycle

    fun returnFromHugePortal(player: Player) {
        player.gotrPortalBottomVisible = false
        PathingEntityCommon.telejump(player, collision, HUGE_PORTAL_RETURN)
    }

    fun tryEnter(player: Player): GotrEnterResult {
        if (members.contains(player)) {
            return GotrEnterResult.Allowed
        }
        when (phase) {
            GotrPhase.IDLE -> beginLobby()
            GotrPhase.ENDED,
            GotrPhase.CLOSING ->
                return GotrEnterResult.Denied(WAIT_FOR_FINISH_MESSAGE)
            GotrPhase.ACTIVE ->
                return GotrEnterResult.Denied(ALREADY_GUARDED_MESSAGE)
            GotrPhase.LOBBY,
            GotrPhase.PREPARATION -> Unit
        }
        if (barrierLocked) {
            return GotrEnterResult.Denied(BARRIER_LOCKED_MESSAGE)
        }

        members += player
        if (joinedThisRound.add(player)) {
            player.resetGotrRound()
        }
        player.gotrIsPlaying = true
        player.gotrPlayerFinished = false

        if (phase == GotrPhase.PREPARATION && members.size > roundPlayers) {
            val oldTarget = target()
            val fraction = if (oldTarget > 0) power / oldTarget else 0.0
            roundPlayers = members.size
            power = fraction * target()
        }
        defence.setGuardianLimit(members.size)

        displayDirty = true
        hud.sync(player, hudState())
        playTrack(currentTrack(), listOf(player))
        return GotrEnterResult.Allowed
    }

    fun leave(player: Player) {
        altarVisits.remove(player)
        if (!members.remove(player) && !player.gotrIsPlaying) {
            hud.hideHud(player)
            return
        }
        joinedThisRound.remove(player)
        fullRechargeEnergy.remove(player)
        fullRechargeXp.remove(player)
        clearRoundItems(player)
        clearCells(player)
        player.gotrIsPlaying = false
        player.gotrPlayerFinished = false
        player.gotrMiningCount = 0
        player.gotrElementalEarned = 0
        player.gotrCatalyticEarned = 0
        player.gotrPortalBottomVisible = false
        hud.hideHud(player)
        defence.setGuardianLimit(members.size)
        displayDirty = true
    }

    fun logout(player: Player) {
        if (altarVisits.remove(player) != null) {
            PathingEntityCommon.telejump(player, collision, GotrRules.ARENA_ARRIVAL)
        }
        leave(player)
    }

    fun login(player: Player) {
        leave(player)
        if (GotrRules.isInArena(player.coords)) {
            PathingEntityCommon.telejump(player, collision, GotrRules.LOBBY_ARRIVAL)
        }
    }

    fun peekMessage(): String {
        val count = if (roundPlayers > 0) roundPlayers else lastRoundMembers
        return when (phase) {
            GotrPhase.IDLE -> "The rift is currently dormant."
            GotrPhase.LOBBY ->
                if (lastRoundMembers > 0) {
                    lastRoundMessage(count)
                } else {
                    "The rift will become active in ${(nextRoundTicks() * 0.6).toInt()} seconds."
                }
            GotrPhase.PREPARATION ->
                "Creatures from the Abyss are coming through the rift. There were " +
                    "${adventurers(count)} inside when it opened. Great Guardian power: " +
                    "${powerPercent()}%"
            GotrPhase.ACTIVE ->
                "The rift is wide open. Creatures are flooding through from the Abyss! There " +
                    "were ${adventurers(count)} inside when it opened. Great Guardian power: " +
                    "${powerPercent()}%"
            GotrPhase.CLOSING -> "The Great Guardian is closing the rift."
            GotrPhase.ENDED -> lastRoundMessage(count)
        }
    }

    fun toggleBarrierLock(player: Player) {
        barrierLocked = !barrierLocked
        player.gotrTamaraLockOp = barrierLocked
        player.mes(
            if (barrierLocked) {
                "You lock the barrier. Players can no longer join until the round ends."
            } else {
                "You unlock the barrier."
            },
        )
    }

    fun tick() {
        if (phase == GotrPhase.IDLE) {
            if (arenaPlayers().isEmpty()) {
                syncDisplays()
                return
            }
            beginLobby()
        }
        reconcileMembers()
        defence.tickRisingGuardians()
        for (player in playerList.toList()) {
            if (!player.gotrPortalBottomVisible) {
                continue
            }
            if (player.coords == GotrRules.HUGE_PORTAL_BOTTOM_TILE ||
                phase == GotrPhase.ENDED ||
                phase == GotrPhase.LOBBY
            ) {
                returnFromHugePortal(player)
            }
        }
        when (phase) {
            GotrPhase.LOBBY -> tickLobby()
            GotrPhase.PREPARATION -> tickPreparation()
            GotrPhase.ACTIVE -> tickActive()
            GotrPhase.CLOSING -> tickClosing()
            GotrPhase.ENDED -> tickEnded()
            GotrPhase.IDLE -> Unit
        }
        syncDisplays()
    }

    private fun beginLobby() {
        phase = GotrPhase.LOBBY
        lobbyStart = mapClock.cycle
        power = 0.0
        portalsOpen = false
        hugePortalClose = 0
        hugeDirection = 0
        barrierLocked = false
        portalsClosed = false
        guardianSlept = false
        setBarrierNoEntry(false)
        defence.loopGreatGuardianSleep()
        displayDirty = true
        broadcast("The rift will become active in 30 seconds.")
        playTrack(TRACK_LOBBY, templePlayers())
    }

    private fun setBarrierNoEntry(closed: Boolean) {
        val loc =
            locs
                .findAll(GotrRules.BARRIER)
                .firstOrNull { it.id in BARRIER_IDS }
                ?: return
        locs.change(
            loc,
            ServerCacheManager.getObject(
                (if (closed) "loc.gotr_barrier_noentry" else "loc.gotr_barrier")
                    .asRSCM(RSCMType.LOC)
            ) ?: return,
            Int.MAX_VALUE,
        )
    }

    private fun tickLobby() {
        val elapsed = mapClock.cycle - lobbyStart
        defence.loopGreatGuardianSleep()
        when (elapsed) {
            34 -> broadcast("The rift will become active in 10 seconds.")
            42 -> broadcast("The rift will become active in 5 seconds.")
            47 -> broadcast("3...")
            48 -> broadcast("2...")
            49 -> broadcast("1...")
        }
        if (elapsed >= GotrRules.LOBBY_TICKS) {
            beginPreparation()
        }
    }

    private fun beginPreparation() {
        if (members.isEmpty()) {
            phase = GotrPhase.IDLE
            return
        }
        phase = GotrPhase.PREPARATION
        prepStart = mapClock.cycle
        roundPlayers = members.size
        power = target() / GotrRules.START_POWER_DIVISOR.toDouble()
        defence.setGuardianLimit(roundPlayers)
        announcedPreparation = false
        announcedAttack = false
        intensified = false
        portalsOpen = false
        portalPairAnnounced = false
        portalRotations = 0
        currentElemental = GotrRules.ELEMENTAL_RUNES.first()
        currentCatalytic = GotrRules.CATALYTIC_RUNES.first()
        joinedThisRound.clear()
        defence.wakeGreatGuardian()
        defence.beginRound()
        fullRechargeEnergy.clear()
        fullRechargeXp.clear()
        nextPortalRotation = prepStart + GotrRules.FIRST_PORTAL_TICKS
        nextHugePortal = prepStart + GotrRules.FIRST_HUGE_PORTAL_TICKS
        for (player in members) {
            joinedThisRound += player
            player.resetGotrRound()
            clearRoundItems(player)
            player.gotrIsPlaying = true
            hud.sync(player, hudState())
        }
        broadcast("<col=ef1020>The rift becomes active!")
        displayDirty = true
        playTrack(TRACK_PREP, members)
    }

    private fun tickPreparation() {
        val elapsed = mapClock.cycle - prepStart
        if (!announcedPreparation && elapsed >= 1) {
            announcedPreparation = true
            broadcast("Creatures from the Abyss will attack in 120 seconds.")
        }
        if (powerPercent() >= 100) {
            beginClosing()
            return
        }
        if (elapsed >= GotrRules.PREPARATION_TICKS) {
            beginActive()
        }
    }

    private fun beginActive() {
        phase = GotrPhase.ACTIVE
        activeStart = prepStart + GotrRules.PREPARATION_TICKS
        if (!announcedAttack) {
            announcedAttack = true
            broadcast("<col=ef1020>Creatures from the Abyss begin their attack!</col>")
        }
        displayDirty = true
        playTrack(TRACK_ACTIVE, members)
    }

    private fun tickActive() {
        val elapsed = mapClock.cycle - activeStart
        if (!announcedAttack && elapsed >= 0) {
            announcedAttack = true
            broadcast("<col=ef1020>Creatures from the Abyss begin their attack!</col>")
        }
        if (!intensified && powerPercent() >= GotrRules.INTENSIFY_PERCENT) {
            intensified = true
            broadcast(
                "<col=ef1020>The rift burns intensely... More creatures from the Abyss are " +
                    "emerging!</col>",
            )
        }
        if (mapClock.cycle >= nextPortalRotation) {
            openPortalPair()
            nextPortalRotation = mapClock.cycle + GotrRules.PORTAL_ROTATION_TICKS
        }
        if (mapClock.cycle >= nextHugePortal) {
            openHugePortal()
            nextHugePortal = mapClock.cycle + GotrRules.HUGE_PORTAL_CADENCE_TICKS
        }
        if (hugePortalClose > 0 && mapClock.cycle >= hugePortalClose) {
            hugePortalClose = 0
            hugeDirection = 0
        }
        val damage = defence.tick(elapsed, powerPercent(), members.size, target(), ::broadcast)
        if (damage > 0) {
            power = (power - damage).coerceAtLeast(0.0)
        }
        if (powerLocked) {
            power = target().toDouble()
        }
        if (powerPercent() >= 100) {
            beginClosing()
            return
        }
        if (power <= 0.0) {
            beginFailure()
        }
    }

    private fun openPortalPair() {
        val elementalPool = GotrRules.elementalPortalPool(portalRotations)
        val catalyticPool = GotrRules.catalyticPortalPool(portalRotations)
        currentElemental = random.pick(elementalPool.filter { it != currentElemental })
        currentCatalytic = random.pick(catalyticPool.filter { it != currentCatalytic })
        portalRotations++
        portalPairAnnounced = true
        portalsOpen = true
        displayDirty = true
    }

    private fun openHugePortal() {
        val portal = random.pick(HUGE_REMAINS_PORTALS)
        hugeDirection = portal.second
        hugePortalClose = mapClock.cycle + GotrRules.HUGE_PORTAL_OPEN_TICKS
        hugePortal.open(portal.first)
        broadcast(
            "<col=ef1020>A portal to the huge guardian fragment mine has opened to the " +
                "${DIRECTION_NAMES[portal.second]}!</col>",
        )
        displayDirty = true
    }

    private fun beginClosing() {
        if (phase == GotrPhase.CLOSING || phase == GotrPhase.ENDED) {
            return
        }
        phase = GotrPhase.CLOSING
        closingStart = mapClock.cycle
        power = target().toDouble()
        hugePortalClose = 0
        hugeDirection = 0
        defence.stopCreatures()
        broadcast("<col=229628>The Great Guardian is fully charged.</col>")
        displayDirty = true
    }

    private fun tickClosing() {
        val elapsed = mapClock.cycle - closingStart
        when (elapsed) {
            2 -> defence.sayGreatGuardian(CLOSING_LINES[0])
            18 -> defence.sayGreatGuardian(CLOSING_LINES[1])
            27 -> defence.sayGreatGuardian(CLOSING_LINES[2])
        }
        if (elapsed < GotrRules.CLOSING_TICKS) {
            return
        }
        finishSuccess()
    }

    private fun finishSuccess() {
        phase = GotrPhase.ENDED
        endedStart = mapClock.cycle
        portalsClosed = false
        guardianSlept = false
        lastRoundFailed = false
        lastRoundMembers = roundPlayers
        defence.stopCreatures()
        defence.reset()
        hugePortal.reset()
        setBarrierNoEntry(true)
        broadcast("<col=229628>The Great Guardian successfully closed the rift!</col>")
        for (player in members) {
            payout(player)
            player.midiJingle("jingle.gotr_win_jingle")
            player.mes("The Portal Guardians will keep their rifts open for another 30 seconds.")
            player.gotrPlayerFinished = true
        }
        displayDirty = true
    }

    private fun beginFailure() {
        if (phase == GotrPhase.ENDED) {
            return
        }
        phase = GotrPhase.ENDED
        endedStart = mapClock.cycle
        portalsClosed = false
        guardianSlept = false
        lastRoundFailed = true
        lastRoundMembers = roundPlayers
        power = 0.0
        defence.stopCreatures()
        defence.reset()
        hugePortal.reset()
        setBarrierNoEntry(true)
        broadcast("<col=ef1020>The Great Guardian was defeated!</col>")
        for (player in members) {
            player.mes("The Portal Guardians will keep their rifts open for another 30 seconds.")
            player.gotrElementalEarned = 0
            player.gotrCatalyticEarned = 0
            player.gotrPlayerFinished = true
            player.midiJingle("jingle.gotr_lose_jingle")
        }
        displayDirty = true
    }

    private fun tickEnded() {
        val elapsed = mapClock.cycle - endedStart
        val sleepAt = if (lastRoundFailed) 1 else 3
        if (!guardianSlept && elapsed >= sleepAt) {
            guardianSlept = true
            defence.sleepGreatGuardian()
        } else if (guardianSlept) {
            defence.loopGreatGuardianSleep()
        }
        if (!portalsClosed && elapsed >= PORTALS_STAY_OPEN_TICKS) {
            portalsClosed = true
            val wasOpen = portalsOpen
            portalsOpen = false
            setBarrierNoEntry(false)
            if (wasOpen) {
                broadcast("The Portal Guardians close their rifts.")
            }
            displayDirty = true
        }
        if (elapsed >= GotrRules.ENDED_TICKS) {
            if (templePlayers().isEmpty()) {
                phase = GotrPhase.IDLE
                return
            }
            beginLobby()
        }
    }

    fun phase(): GotrPhase = phase

    fun isFullPower(): Boolean = powerPercent() >= 100

    fun togglePowerLock(): Boolean {
        powerLocked = !powerLocked
        if (powerLocked) {
            power = target().toDouble()
        }
        return powerLocked
    }

    fun rewardFullBarrierRecharge(player: Player, energy: Int, xp: Int) {
        val usedEnergy = fullRechargeEnergy.getOrDefault(player, 0)
        val usedXp = fullRechargeXp.getOrDefault(player, 0)
        val paidEnergy = minOf(energy, (GotrRules.RECHARGE_ENERGY_CAP - usedEnergy).coerceAtLeast(0))
        val paidXp = minOf(xp, (GotrRules.RECHARGE_XP_CAP - usedXp).coerceAtLeast(0))
        fullRechargeEnergy[player] = usedEnergy + paidEnergy
        fullRechargeXp[player] = usedXp + paidXp
        if (paidEnergy > 0 || paidXp > 0) {
            rewardCell(player, paidEnergy, paidEnergy, paidXp.toDouble())
        }
    }

    fun feedGuardianStones(player: Player, stoneObj: String, count: Int): Boolean {
        if (count <= 0 || !members.contains(player) || phase == GotrPhase.ENDED || phase == GotrPhase.LOBBY) {
            return false
        }
        val elemental = stoneObj == STONE_ELEMENTAL || stoneObj == STONE_POLYELEMENTAL
        val catalytic = stoneObj == STONE_CATALYTIC || stoneObj == STONE_POLYCATALYTIC
        if (!elemental && !catalytic) {
            return false
        }
        val poly = stoneObj == STONE_POLYELEMENTAL || stoneObj == STONE_POLYCATALYTIC
        val baseEnergy = if (poly) GotrRules.POLY_ENERGY_PER_STONE else GotrRules.ENERGY_PER_STONE

        player.statAdvance("stat.runecrafting", GotrRules.RC_XP_PER_STONE * count)
        val runGain = constants.run_max_energy / 100 * count
        player.runEnergy = minOf(constants.run_max_energy, player.runEnergy + runGain)
        awardEnergy(
            player,
            if (elemental) baseEnergy * count else 0,
            if (catalytic) baseEnergy * count else 0,
        )
        power = minOf(target().toDouble(), power + count)
        displayDirty = true
        return true
    }

    fun finishGuardianFeed(player: Player) {
        val specPercent = (player.vars["varp.sa_energy"] / 10).coerceIn(0, 100)
        val bonusPercent = (1 + specPercent / 10).coerceIn(1, 11)
        player.runEnergy =
            minOf(
                constants.run_max_energy,
                player.runEnergy + constants.run_max_energy * bonusPercent / 100,
            )
    }

    fun rewardCell(player: Player, elemental: Int, catalytic: Int, xp: Double) {
        awardEnergy(player, elemental, catalytic)
        if (xp > 0) {
            player.statAdvance("stat.runecrafting", xp)
        }
    }

    private fun awardEnergy(player: Player, elemental: Int, catalytic: Int) {
        val oldElemental = player.gotrElementalEarned
        val oldCatalytic = player.gotrCatalyticEarned
        val totalCap = AbyssalLantern.energyCap(player)
        val doubleChance = AbyssalLantern.energyDoubleChance(player)
        val doubled = doubleChance > 0 && random.of(100) < doubleChance
        val elementalGainBase = if (doubled) elemental * 2 else elemental
        val catalyticGainBase = if (doubled) catalytic * 2 else catalytic
        val oldTotal = oldElemental + oldCatalytic
        val remaining = (totalCap - oldTotal).coerceAtLeast(0)
        val desiredElemental =
            elementalGainBase.coerceIn(
                0,
                (GotrRules.PER_TYPE_ENERGY_CAP - oldElemental).coerceAtLeast(0),
            )
        val desiredCatalytic =
            catalyticGainBase.coerceIn(
                0,
                (GotrRules.PER_TYPE_ENERGY_CAP - oldCatalytic).coerceAtLeast(0),
            )
        val elementalGain = minOf(desiredElemental, if (desiredCatalytic > 0) remaining / 2 else remaining)
        val catalyticGain = minOf(desiredCatalytic, remaining - elementalGain)
        player.gotrElementalEarned = oldElemental + elementalGain
        player.gotrCatalyticEarned = oldCatalytic + catalyticGain
        if (remaining > 0 && elementalGain + catalyticGain == remaining) {
            player.mes(
                "You are fully attuned with runic energy and cannot earn anymore until the rift " +
                    "has been closed.",
            )
        }
    }

    private fun payout(player: Player): Boolean {
        val elementalEnergy = player.gotrElementalEarned
        val catalyticEnergy = player.gotrCatalyticEarned
        val total = elementalEnergy + catalyticEnergy
        if (total < GotrRules.PAYOUT_MIN_ENERGY) {
            player.mes("You did not contribute enough to attune any elemental or catalytic energy.")
            player.gotrElementalEarned = 0
            player.gotrCatalyticEarned = 0
            return false
        }

        val riftsClosed = player.vars["varp.total_gotr_kills"] + 1
        VarPlayerIntMapSetter.set(player, "varp.total_gotr_kills", riftsClosed)
        val elementalPoints = GotrRules.pointsFor(elementalEnergy, random)
        val catalyticPoints = GotrRules.pointsFor(catalyticEnergy, random)
        player.gotrElementalPoints =
            (player.gotrElementalPoints + elementalPoints).coerceIn(0, GotrRules.MAX_SEARCHES)
        player.gotrCatalyticPoints =
            (player.gotrCatalyticPoints + catalyticPoints).coerceIn(0, GotrRules.MAX_SEARCHES)

        val xp = player.baseRunecraftingLvl * GotrRules.XP_PER_LEVEL_ON_CLOSE
        player.statAdvance("stat.runecrafting", xp.toDouble())

        player.mes("Amount of rifts you have closed: <col=ff0000>$riftsClosed</col>.")
        player.mes(
            "Elemental energy attuned: <col=ef1020>$elementalPoints</col>. Catalytic energy " +
                "attuned: <col=ef1020>$catalyticPoints</col>.",
        )
        player.mes(
            "Total elemental energy: <col=ef1020>${player.gotrElementalPoints}</col>. Total " +
                "catalytic energy:  <col=ef1020>${player.gotrCatalyticPoints}</col>.",
        )
        player.mes(
            "You've been awarded ${"%,d".format(Locale.UK, xp)} bonus Runecraft XP for closing " +
                "the rift.",
        )

        player.gotrElementalEarned = 0
        player.gotrCatalyticEarned = 0
        return true
    }

    private fun clearRoundItems(player: Player) {
        val cleared = buildSet {
            add("obj.gotr_guardian_fragment".asRSCM(RSCMType.OBJ))
            add(EssencePouch.GUARDIAN_ESSENCE.asRSCM(RSCMType.OBJ))
            add(STONE_ELEMENTAL.asRSCM(RSCMType.OBJ))
            add(STONE_CATALYTIC.asRSCM(RSCMType.OBJ))
            add(STONE_POLYELEMENTAL.asRSCM(RSCMType.OBJ))
            add(STONE_POLYCATALYTIC.asRSCM(RSCMType.OBJ))
            for (rune in GotrRules.ELEMENTAL_RUNES + GotrRules.CATALYTIC_RUNES) {
                val suffix = rune.removePrefix("obj.").removeSuffix("rune")
                add("obj.gotr_portal_talisman_$suffix".asRSCM(RSCMType.OBJ))
            }
        }
        for (slot in player.inv.indices) {
            val obj = player.inv[slot] ?: continue
            if (obj.id in cleared) {
                player.inv[slot] = null
            }
        }
        EssencePouch.removeStoredForType(player, EssencePouch.GUARDIAN_ESSENCE, Int.MAX_VALUE)
    }

    private fun clearCells(player: Player) {
        val cleared = buildSet {
            add("obj.gotr_cell_uncharged".asRSCM(RSCMType.OBJ))
            for (cell in GotrDefenceRules.CELLS) {
                add(cell.asRSCM(RSCMType.OBJ))
            }
        }
        for (slot in player.inv.indices) {
            val obj = player.inv[slot] ?: continue
            if (obj.id in cleared) {
                player.inv[slot] = null
            }
        }
    }

    private fun reconcileMembers() {
        val online = playerList.toList()
        for (player in members.toList()) {
            if (online.none { it === player }) {
                members.remove(player)
                joinedThisRound.remove(player)
                continue
            }
            if (altarVisits.containsKey(player)) {
                continue
            }
            if (!isPlayingArea(player.coords)) {
                leave(player)
            }
        }
    }

    private fun isPlayingArea(coords: CoordGrid): Boolean =
        GotrRules.isInTemple(coords) && coords.z >= GotrRules.ARENA_MIN_Z

    private fun templePlayers(): List<Player> =
        playerList.filter { GotrRules.isInTemple(it.coords) }

    private fun arenaPlayers(): List<Player> =
        playerList.filter { isPlayingArea(it.coords) }

    private fun nextRoundTicks(): Int =
        when (phase) {
            GotrPhase.LOBBY -> (GotrRules.LOBBY_TICKS - (mapClock.cycle - lobbyStart)).coerceAtLeast(0)
            GotrPhase.ENDED -> (GotrRules.ENDED_TICKS - (mapClock.cycle - endedStart)).coerceAtLeast(0)
            else -> 0
        }

    private fun lastRoundMessage(count: Int): String =
        if (lastRoundFailed) {
            "The adventurers within are recovering from guarding the rift. There were " +
                "${adventurers(count)} inside when the rift opened."
        } else {
            "The rift was successfully closed. There were ${adventurers(count)} inside when " +
                "it opened."
        }

    private fun adventurers(count: Int): String =
        when {
            count >= 50 -> "lots of adventurers"
            count == 1 -> "1 adventurer"
            else -> "$count adventurers"
        }

    private fun hudState(): GotrHudState =
        GotrHudState(
            power = power.toInt(),
            maxPower = target(),
            elementalRune = currentElemental.takeIf { portalPairAnnounced },
            catalyticRune = currentCatalytic.takeIf { portalPairAnnounced },
            guardianCount = defence.guardianCount(),
            guardianLimit = defence.guardianLimit(),
            portalTicksRemaining = portalTicksRemaining(),
            hugePortalDirection = hugeDirection,
            hugePortalTicksRemaining = hugePortalTicksRemaining(),
        )

    private fun syncDisplays() {
        if (!displayDirty && mapClock.cycle % 2 != 0) {
            return
        }
        portalPresentation.sync(
            currentElemental,
            currentCatalytic,
            portalsAvailable(),
            mapClock.cycle,
        )
        val state = hudState()
        val sendHud = displayDirty || mapClock.cycle % 2 == 0
        for (player in playerList) {
            if (altarVisits.containsKey(player) || player.gotrPortalBottomVisible) {
                continue
            }
            hud.syncAtmosphere(player, GotrRules.isInTemple(player.coords))
            if (members.contains(player)) {
                if (sendHud) {
                    hud.sync(player, state)
                }
            } else {
                hud.hideHud(player)
            }
        }
        displayDirty = false
    }

    private fun broadcast(text: String) {
        for (player in playerList) {
            if (GotrRules.isInTemple(player.coords)) {
                player.mes(text)
            }
        }
    }

    private fun playTrack(track: String, players: Iterable<Player>) {
        val row = MusicRow.getRow(track)
        for (player in players) {
            musicPlayer.unlockAndPlay(player, row)
        }
    }

    private fun currentTrack(): String =
        when (phase) {
            GotrPhase.LOBBY -> TRACK_LOBBY
            GotrPhase.PREPARATION -> TRACK_PREP
            GotrPhase.ACTIVE,
            GotrPhase.CLOSING -> TRACK_ACTIVE
            else -> TRACK_LOBBY
        }

    fun forceJoin(player: Player) {
        PathingEntityCommon.telejump(player, collision, GotrRules.ARENA_ARRIVAL)
        if (phase == GotrPhase.IDLE) {
            beginLobby()
        }
        if (phase == GotrPhase.ENDED || phase == GotrPhase.CLOSING) {
            phase = GotrPhase.IDLE
            beginLobby()
        }
        val result = tryEnter(player)
        if (result is GotrEnterResult.Denied) {
            members += player
            player.gotrIsPlaying = true
            player.resetGotrRound()
            displayDirty = true
        }
    }

    fun forcePreparation() {
        if (members.isEmpty()) {
            return
        }
        when (phase) {
            GotrPhase.IDLE -> {
                beginLobby()
                beginPreparation()
            }
            GotrPhase.LOBBY -> beginPreparation()
            else -> Unit
        }
    }

    fun forceActive() {
        if (members.isEmpty() || phase == GotrPhase.ACTIVE) {
            return
        }
        if (phase != GotrPhase.PREPARATION) {
            forcePreparation()
            if (phase != GotrPhase.PREPARATION) {
                return
            }
        }
        prepStart = mapClock.cycle - GotrRules.PREPARATION_TICKS
        nextPortalRotation = mapClock.cycle + 1
        beginActive()
        displayDirty = true
    }

    fun forceWin() {
        if (members.isEmpty()) {
            return
        }
        power = target().toDouble()
        beginClosing()
        displayDirty = true
    }

    fun forceFail() {
        if (members.isEmpty()) {
            return
        }
        beginFailure()
        displayDirty = true
    }

    fun forcePower(value: Int) {
        power = value.coerceIn(0, target()).toDouble()
        displayDirty = true
    }

    fun forcePortals(elemental: String, catalytic: String): Boolean {
        val elementalRune = resolveRune(elemental, GotrRules.ELEMENTAL_RUNES)
        val catalyticRune = resolveRune(catalytic, GotrRules.CATALYTIC_RUNES)
        if (elementalRune == null || catalyticRune == null) {
            return false
        }
        if (phase != GotrPhase.ACTIVE) {
            forceActive()
            if (phase != GotrPhase.ACTIVE) {
                return false
            }
        }
        currentElemental = elementalRune
        currentCatalytic = catalyticRune
        portalRotations++
        portalPairAnnounced = true
        portalsOpen = true
        nextPortalRotation = mapClock.cycle + GotrRules.PORTAL_ROTATION_TICKS
        displayDirty = true
        return true
    }

    fun forceHugePortal(): Boolean {
        if (phase != GotrPhase.ACTIVE) {
            forceActive()
            if (phase != GotrPhase.ACTIVE) {
                return false
            }
        }
        openHugePortal()
        return true
    }

    fun forceWave(count: Int): Boolean {
        if (phase != GotrPhase.ACTIVE) {
            forceActive()
            if (phase != GotrPhase.ACTIVE) {
                return false
            }
        }
        defence.forceWave(count.coerceIn(1, 28))
        return true
    }

    private fun resolveRune(input: String, pool: List<String>): String? {
        val name = input.lowercase().removePrefix("obj.").removeSuffix("rune")
        return pool.firstOrNull { it.removePrefix("obj.").removeSuffix("rune") == name }
    }

    fun statusText(): String {
        val elemental = currentElemental.removePrefix("obj.").removeSuffix("rune")
        val catalytic = currentCatalytic.removePrefix("obj.").removeSuffix("rune")
        return "phase=$phase power=${power.toInt()}/${target()} (${powerPercent()}%) " +
            "members=${members.size} roundPlayers=$roundPlayers portals=$elemental/$catalytic " +
            "portalTicks=${portalTicksRemaining()} hugeTicks=${hugePortalTicksRemaining()} " +
            "guardians=${defence.guardianCount()}/${defence.guardianLimit()}"
    }

    companion object {
        private const val PORTALS_STAY_OPEN_TICKS = 51
        private val CLOSING_LINES =
            listOf(
                "Humans, I now have the power to close the rift. Thank you, brave ones.",
                "Now, for the final blow. Let the Scar be no more!",
                "Brace yourselves!",
            )
        private const val TRACK_LOBBY = "dbrow.music_temple_of_the_eye"
        private const val TRACK_PREP = "dbrow.music_gotr_prep"
        private const val TRACK_ACTIVE = "dbrow.music_gotr_minigame"

        private val BARRIER_IDS =
            setOf(
                "loc.gotr_barrier".asRSCM(RSCMType.LOC),
                "loc.gotr_barrier_closed".asRSCM(RSCMType.LOC),
                "loc.gotr_barrier_noentry".asRSCM(RSCMType.LOC),
            )

        private const val WAIT_FOR_FINISH_MESSAGE =
            "It looks like the adventurers within are just finishing up. You must wait until " +
                "they are done to join."
        private const val ALREADY_GUARDED_MESSAGE =
            "It looks like the rift is already being guarded. You must wait until they are done " +
                "to join."
        private const val BARRIER_LOCKED_MESSAGE =
            "The players on this world have selected to close the barrier once the rift opens " +
                "which means they might not require additional help."

        const val STONE_ELEMENTAL = "obj.gotr_guardian_stone_elemental"
        const val STONE_CATALYTIC = "obj.gotr_guardian_stone_catalytic"
        const val STONE_POLYELEMENTAL = "obj.gotr_guardian_stone_polyelemental"
        const val STONE_POLYCATALYTIC = "obj.gotr_guardian_stone_polycatalytic"

        private val HUGE_REMAINS_PORTALS =
            listOf(
                CoordGrid(3627, 9503, 0) to 1,
                CoordGrid(3627, 9493, 0) to 2,
                CoordGrid(3615, 9487, 0) to 3,
                CoordGrid(3603, 9493, 0) to 4,
            )

        val HUGE_PORTAL_RETURN = CoordGrid(3608, 9500, 0)
        val ALTAR_RETURN = CoordGrid(3615, 9491, 0)

        private val RETURN_LANDINGS =
            listOf(
                CoordGrid(3610, 9499, 0),
                CoordGrid(3610, 9495, 0),
                CoordGrid(3610, 9503, 0),
                CoordGrid(3613, 9497, 0),
                CoordGrid(3611, 9504, 0),
                CoordGrid(3616, 9496, 0),
                CoordGrid(3611, 9507, 0),
                CoordGrid(3614, 9498, 0),
                CoordGrid(3608, 9502, 0),
                CoordGrid(3618, 9499, 0),
                CoordGrid(3617, 9506, 0),
                CoordGrid(3618, 9498, 0),
                CoordGrid(3608, 9505, 0),
                CoordGrid(3616, 9497, 0),
            )

        private val DIRECTION_NAMES =
            mapOf(1 to "east", 2 to "south east", 3 to "south", 4 to "south west")
    }
}
