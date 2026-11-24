package org.rsmod.content.skills.runecrafting.items

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpHeld1
import org.rsmod.api.script.onOpHeld2
import org.rsmod.api.script.onOpHeld3
import org.rsmod.api.script.onOpHeld4
import org.rsmod.api.script.onOpHeld5
import org.rsmod.api.script.onOpHeldU
import org.rsmod.game.inv.InvObj
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class RaimentsOfTheEyeDyeScript : PluginScript() {
    override fun ScriptContext.startup() {
        for (dye in DYES) {
            for (piece in PIECES) {
                registerDye(dye, piece)
            }
            onOpHeldU(dye.obj, BOOTS) { bootsRefusal() }
        }
        for (piece in PIECES) {
            for ((colour, symbol) in piece.variants) {
                registerRevert(piece, colour, symbol)
            }
        }
    }

    private fun ScriptContext.registerDye(dye: Dye, piece: Piece) {
        for (current in piece.currentItems) {
            onOpHeldU(dye.obj, current) {
                recolour(it.firstSlot, it.secondSlot, dye, piece)
            }
        }
    }

    private fun ScriptContext.registerRevert(piece: Piece, colour: String, symbol: String) {
        val type = ServerCacheManager.getItem(symbol.asRSCM(RSCMType.OBJ)) ?: return
        val plain = ServerCacheManager.getItem(piece.plain.asRSCM(RSCMType.OBJ)) ?: return
        val action: suspend ProtectedAccess.(Int) -> Unit = { slot -> revert(piece, colour, type, plain, slot) }
        when (type.interfaceOptions.indexOf("Revert") + 1) {
            1 -> onOpHeld1(symbol) { action(it.slot) }
            2 -> onOpHeld2(symbol) { action(it.slot) }
            3 -> onOpHeld3(symbol) { action(it.slot) }
            4 -> onOpHeld4(symbol) { action(it.slot) }
            5 -> onOpHeld5(symbol) { action(it.slot) }
        }
    }

    private suspend fun ProtectedAccess.recolour(
        dyeSlot: Int,
        pieceSlot: Int,
        dye: Dye,
        piece: Piece,
    ) {
        val current = inv[pieceSlot] ?: return
        if (!piece.isPiece(current.id)) {
            return
        }
        val currentName = ServerCacheManager.getItem(current.id)?.name ?: piece.display
        val target = piece.variants.getValue(dye.colour)
        val targetId = target.asRSCM(RSCMType.OBJ)
        if (current.id == targetId) {
            objbox(
                current,
                "It would be rather wasteful to use the ${dye.display} on an outfit which has " +
                    "already been dyed with it.",
            )
            return
        }
        val dyeObj = inv[dyeSlot] ?: InvObj(dye.obj, 1)
        doubleobjbox(
            current,
            dyeObj,
            "Are you sure you wish to recolour your $currentName? This will consume the " +
                "${dye.display} and replace any existing recolours.",
        )
        if (!choice2("Yes", true, "No", false, "Recolour your $currentName?")) {
            return
        }
        if (inv[dyeSlot]?.id != dye.id || inv[pieceSlot]?.id != current.id) {
            return
        }
        if (invDel(inv, dye.obj, 1, slot = dyeSlot).failure) {
            return
        }
        inv[pieceSlot] = InvObj(target, 1)
        objbox(target, "You successfully dye your $currentName.")
    }

    private suspend fun ProtectedAccess.revert(
        piece: Piece,
        colour: String,
        dyed: ItemServerType,
        plain: ItemServerType,
        slot: Int,
    ) {
        val display = "${piece.revertName} ($colour)"
        val dyedObj = InvObj(dyed, 1)
        objbox(
            dyedObj,
            "Are you sure you wish to revert your $display? The dye used will not be returned.",
        )
        if (!choice2("Yes", true, "No", false, "Revert your $display?")) {
            return
        }
        if (invReplaceSlot(inv, slot, 1, plain).failure) {
            return
        }
        objbox(dyedObj, "Your $display has been reverted.")
    }

    private suspend fun ProtectedAccess.bootsRefusal() {
        objbox(
            BOOTS,
            "You try to apply the dye to your boots, but for some reason they seem to repel the " +
                "liquid. You manage to return the dye to the bottle. Perhaps it would be better " +
                "used on something else?",
        )
    }

    private data class Dye(val obj: String, val colour: String, val display: String) {
        val id: Int = obj.asRSCM(RSCMType.OBJ)
    }

    private data class Piece(
        val plain: String,
        val display: String,
        val revertName: String,
        val variants: Map<String, String>,
    ) {
        val currentItems: List<String> = listOf(plain) + variants.values
        private val ids: Set<Int> = currentItems.mapTo(mutableSetOf()) { it.asRSCM(RSCMType.OBJ) }

        fun isPiece(id: Int): Boolean = id in ids
    }

    private companion object {
        const val BOOTS = "obj.boots_of_the_eye"

        val DYES =
            listOf(
                Dye("obj.abyssal_red_dye", "red", "Abyssal red dye"),
                Dye("obj.abyssal_green_dye", "green", "Abyssal green dye"),
                Dye("obj.abyssal_blue_dye", "blue", "Abyssal blue dye"),
            )

        val PIECES =
            listOf(
                Piece(
                    plain = "obj.hat_of_the_eye",
                    display = "Hat of the Eye",
                    revertName = "Hat of the eye",
                    variants =
                        mapOf(
                            "red" to "obj.hat_of_the_eye_red",
                            "green" to "obj.hat_of_the_eye_green",
                            "blue" to "obj.hat_of_the_eye_blue",
                        ),
                ),
                Piece(
                    plain = "obj.robe_top_of_the_eye",
                    display = "Robe top of the Eye",
                    revertName = "Robe top of the Eye",
                    variants =
                        mapOf(
                            "red" to "obj.robe_top_of_the_eye_red",
                            "green" to "obj.robe_top_of_the_eye_green",
                            "blue" to "obj.robe_top_of_the_eye_blue",
                        ),
                ),
                Piece(
                    plain = "obj.robe_bottom_of_the_eye",
                    display = "Robe bottoms of the Eye",
                    revertName = "Robe bottoms of the Eye",
                    variants =
                        mapOf(
                            "red" to "obj.robe_bottom_of_the_eye_red",
                            "green" to "obj.robe_bottom_of_the_eye_green",
                            "blue" to "obj.robe_bottom_of_the_eye_blue",
                        ),
                ),
            )
    }
}
