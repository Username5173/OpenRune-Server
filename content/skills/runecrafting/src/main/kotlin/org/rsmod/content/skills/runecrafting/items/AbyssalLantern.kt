package org.rsmod.content.skills.runecrafting.items

import dev.openrune.ParamTypes
import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.random.GameRandom
import org.rsmod.game.entity.Player

/**
 * The abyssal lantern's data and bonuses.
 *
 * Messages follow the wiki transcript. The Firemaking-level refusal is the light-source wording
 * (not captured), the oak/yew contribution effect follows the wiki article's table (the in-game
 * Inspect text and a 2026 wiki talk post describe a flat percentage and deny the cap), and the
 * rune rounding and once-per-craft bonus message follow the wiki talk page rather than a capture.
 * The wiki also says the rune bonuses apply to base runes only and stack with the Raiments.
 */
object AbyssalLantern {
    const val UNLIT = "obj.abyssal_lantern"
    const val BONUS_MESSAGE = "Your lantern gets you a bonus rune."
    const val TINDERBOX = "obj.tinderbox"

    private const val BLOOD_RUNE = "obj.bloodrune"
    private const val BASE_TALISMAN_DENOMINATOR = 250
    private const val BASE_ENERGY_CAP = 1_200
    private const val OAK_ENERGY_CAP = 1_260
    private const val YEW_ENERGY_CAP = 1_320

    val LOGS =
        listOf(
            LogType(
                obj = "obj.logs",
                lit = "obj.abyssal_lantern_normal",
                name = "logs",
                success = "You light the abyssal lantern with logs.",
                needSix = "You need six logs to light the abyssal lantern.",
                firemakingLevel = 1,
                talismanBoost = 10,
                inspect =
                    "When helping the Guardians of the Rift, the fire produced from this lantern " +
                        "increases your chance of finding portal talismans by 10%.",
            ),
            LogType(
                obj = "obj.blue_logs",
                lit = "obj.abyssal_lantern_normal_blue",
                name = "blue logs",
                success = "You light the abyssal lantern with blue logs.",
                needSix = "You need six blue to light the abyssal lantern.",
                firemakingLevel = 1,
                talismanBoost = 10,
                inspect =
                    "When helping the Guardians of the Rift, the fire produced from this lantern " +
                        "increases your chance of finding portal talismans by 10%.",
            ),
            LogType(
                obj = "obj.red_logs",
                lit = "obj.abyssal_lantern_normal_red",
                name = "red logs",
                success = "You light the abyssal lantern with red logs.",
                needSix = "You need six red to light the abyssal lantern.",
                firemakingLevel = 1,
                talismanBoost = 10,
                inspect =
                    "When helping the Guardians of the Rift, the fire produced from this lantern " +
                        "increases your chance of finding portal talismans by 10%.",
            ),
            LogType(
                obj = "obj.trail_logs_white",
                lit = "obj.abyssal_lantern_normal_white",
                name = "white logs",
                success = "You light the abyssal lantern with white logs.",
                needSix = "You need six white logs to light the abyssal lantern.",
                firemakingLevel = 1,
                talismanBoost = 10,
                inspect =
                    "When helping the Guardians of the Rift, the fire produced from this lantern " +
                        "increases your chance of finding portal talismans by 10%.",
            ),
            LogType(
                obj = "obj.trail_logs_purple",
                lit = "obj.abyssal_lantern_normal_purple",
                name = "purple logs",
                success = "You light the abyssal lantern with purple logs.",
                needSix = "You need six purple to light the abyssal lantern.",
                firemakingLevel = 1,
                talismanBoost = 10,
                inspect =
                    "When helping the Guardians of the Rift, the fire produced from this lantern " +
                        "increases your chance of finding portal talismans by 10%.",
            ),
            LogType(
                obj = "obj.green_logs",
                lit = "obj.abyssal_lantern_normal_green",
                name = "green logs",
                success = "You light the abyssal lantern with green logs.",
                needSix = "You need six green to light the abyssal lantern.",
                firemakingLevel = 1,
                talismanBoost = 10,
                inspect =
                    "When helping the Guardians of the Rift, the fire produced from this lantern " +
                        "increases your chance of finding portal talismans by 10%.",
            ),
            LogType(
                obj = "obj.oak_logs",
                lit = "obj.abyssal_lantern_oak",
                name = "oak logs",
                success = "You light the abyssal lantern with oak logs.",
                needSix = "You need six oak logs to light the abyssal lantern.",
                firemakingLevel = 15,
                inspect =
                    "When helping the Guardians of the Rift, the fire produced from this lantern " +
                        "increases your elemental and catalytic energy gained by 5%.",
                energyDoubleChance = 5,
                energyCap = OAK_ENERGY_CAP,
            ),
            LogType(
                obj = "obj.willow_logs",
                lit = "obj.abyssal_lantern_willow",
                name = "willow logs",
                success = "You light the abyssal lantern with willow logs.",
                needSix = "You need six willow logs to light the abyssal lantern.",
                firemakingLevel = 30,
                runeBonusPercent = 5,
                inspect =
                    "The fire produced from this lantern increases the amount of runes you craft " +
                        "by 5%.",
            ),
            LogType(
                obj = "obj.maple_logs",
                lit = "obj.abyssal_lantern_maple",
                name = "maple logs",
                success = "You light the abyssal lantern with maple logs.",
                needSix = "You need six maple logs to light the abyssal lantern.",
                firemakingLevel = 45,
                talismanBoost = 20,
                inspect =
                    "When helping the Guardians of the Rift, the fire produced from this lantern " +
                        "increases your chance of finding portal talismans by 20%.",
            ),
            LogType(
                obj = "obj.yew_logs",
                lit = "obj.abyssal_lantern_yew",
                name = "yew logs",
                success = "You light the abyssal lantern with yew logs.",
                needSix = "You need six yew logs to light the abyssal lantern.",
                firemakingLevel = 60,
                inspect =
                    "When helping the Guardians of the Rift, the fire produced from this lantern " +
                        "increases your elemental and catalytic energy gained by 10%.",
                energyDoubleChance = 10,
                energyCap = YEW_ENERGY_CAP,
            ),
            LogType(
                obj = "obj.blisterwood_logs",
                lit = "obj.abyssal_lantern_blisterwood",
                name = "blisterwood logs",
                success = "You light the abyssal lantern with blisterwood logs.",
                needSix = "You need six blisterwood logs to light the abyssal lantern.",
                firemakingLevel = 62,
                runeBonusPercent = 20,
                bloodOnly = true,
                inspect =
                    "The fire produced from this lantern increases the amount of blood runes you " +
                        "craft by 20%.",
            ),
            LogType(
                obj = "obj.magic_logs",
                lit = "obj.abyssal_lantern_magic",
                name = "magic logs",
                success = "You light the abyssal lantern with magic logs.",
                needSix = "You need six magic logs to light the abyssal lantern.",
                firemakingLevel = 75,
                runeBonusPercent = 10,
                inspect =
                    "The fire produced from this lantern increases the amount of runes you craft " +
                        "by 10%.",
            ),
            LogType(
                obj = "obj.redwood_logs",
                lit = "obj.abyssal_lantern_redwood",
                name = "redwood logs",
                success = "You light the abyssal lantern with redwood logs.",
                needSix = "You need six redwood logs to light the abyssal lantern.",
                firemakingLevel = 90,
                runeBonusPercent = 5,
                inspect =
                    "The fire from this lantern increases your elemental and catalytic energy " +
                        "gained by 5% (When helping the Guardians of the Rift), increases your " +
                        "runes crafted by 5% and your pouches will no longer degrade.",
                energyDoubleChance = 5,
                energyCap = OAK_ENERGY_CAP,
                pouchProtection = true,
            ),
        )

    val LIT_VARIANTS: Set<String> = LOGS.mapTo(mutableSetOf()) { it.lit }

    private val FIREMAKING_LEVEL by lazy { ParamTypes.byId<Int>(436) }

    fun forLit(lit: String): LogType? = LOGS.firstOrNull { it.lit == lit }

    fun forObj(obj: String): LogType? = LOGS.firstOrNull { it.obj == obj }

    fun worn(player: Player): LogType? = LOGS.firstOrNull { it.lit in player.worn }

    fun isAnyLit(player: Player): Boolean =
        LOGS.any { it.lit in player.inv || it.lit in player.worn }

    fun requiredFiremaking(log: LogType): Int {
        val type = ServerCacheManager.getItem(log.lit.asRSCM(RSCMType.OBJ)) ?: return log.firemakingLevel
        return type.paramOrNull(FIREMAKING_LEVEL)?.takeIf { it > 0 } ?: log.firemakingLevel
    }

    fun litType(log: LogType): ItemServerType? =
        ServerCacheManager.getItem(log.lit.asRSCM(RSCMType.OBJ))

    fun runeBonusPercent(player: Player, rune: String): Int {
        val log = worn(player) ?: return 0
        if (log.bloodOnly && rune != BLOOD_RUNE) {
            return 0
        }
        return log.runeBonusPercent
    }

    fun runeBonus(base: Int, percent: Int, random: GameRandom): Int {
        if (base <= 0 || percent <= 0) {
            return 0
        }
        val scaled = base * percent
        val whole = scaled / 100
        val remainder = scaled % 100
        return whole + if (remainder > 0 && random.of(100) < remainder) 1 else 0
    }

    fun bonusFor(player: Player, base: Int, rune: String, random: GameRandom): Int =
        runeBonus(base, runeBonusPercent(player, rune), random)

    fun ProtectedAccess.applyRuneBonus(base: Int, rune: String): Int {
        val bonus = bonusFor(player, base, rune, random)
        if (bonus > 0) {
            mes(BONUS_MESSAGE)
        }
        return bonus
    }

    fun talismanDenominator(player: Player): Int {
        val boost = worn(player)?.talismanBoost ?: 0
        return BASE_TALISMAN_DENOMINATOR * (100 - boost) / 100
    }

    fun energyDoubleChance(player: Player): Int = worn(player)?.energyDoubleChance ?: 0

    fun energyCap(player: Player): Int = worn(player)?.energyCap ?: BASE_ENERGY_CAP

    fun hasPouchProtection(player: Player): Boolean = worn(player)?.pouchProtection == true

    data class LogType(
        val obj: String,
        val lit: String,
        val name: String,
        val success: String,
        val needSix: String,
        val firemakingLevel: Int,
        val runeBonusPercent: Int = 0,
        val bloodOnly: Boolean = false,
        val talismanBoost: Int = 0,
        val energyDoubleChance: Int = 0,
        val energyCap: Int = BASE_ENERGY_CAP,
        val pouchProtection: Boolean = false,
        val inspect: String,
    )
}
