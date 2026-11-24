package org.rsmod.content.minigames.gotr.scripts

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.InvScope
import dev.openrune.types.InvStackType
import dev.openrune.types.InventoryServerType
import dev.openrune.types.InvStock
import dev.openrune.types.dbcol.DbHelper
import dev.openrune.types.util.UncheckedType
import jakarta.inject.Inject
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.delete
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.dialogue.Dialogue
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc1
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.script.onOpNpcU
import org.rsmod.api.shops.Shops
import org.rsmod.api.shops.operation.ShopOperationMap
import org.rsmod.content.interfaces.collectionlog.CollectionLog
import org.rsmod.content.quest.manager.QuestRequirements
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

internal class GotrTempleSuppliesScript
@Inject
constructor(private val shops: Shops, private val shopOps: ShopOperationMap) : PluginScript() {
    private val prices: Map<Int, Int> = loadPrices()
    private val shopInventories: Map<String, Inventory> =
        SHOP_SUFFIXES.associateWith { createInventory(it) }

    override fun ScriptContext.startup() {
        shopOps.costOf(PEARL_CURRENCY) { type -> prices[type.id] ?: type.cost }
        onOpNpc3(FELIX) { openShop() }
        onOpNpc1(FELIX) { startDialogue(it.npc) { felix() } }
        onOpNpcU(FELIX) {
            if (it.objType.internalName in DYE_ITEMS.values) {
                startDialogue(it.npc) { dye(it.invSlot, it.objType.internalName) }
            }
        }
    }

    private suspend fun Dialogue.felix() {
        val name = access.player.displayName
        chatNpc(neutral, "Hey, $name. Got any abyssal pearls you want to trade?")
        val sellable = sellables().isNotEmpty()
        val choice =
            if (sellable) {
                choice5(
                    "Let's see what you have.",
                    1,
                    "What's that rift guardian doing over there?",
                    2,
                    "Why are you selling things here?",
                    3,
                    "Could you tell me more about this place.",
                    4,
                    "I'd like to sell you something from the rewards rift.",
                    5,
                )
            } else {
                choice5(
                    "Let's see what you have.",
                    1,
                    "What's that rift guardian doing over there?",
                    2,
                    "Why are you selling things here?",
                    3,
                    "Could you tell me more about this place.",
                    4,
                    "I'm good, thanks.",
                    5,
                )
            }
        when (choice) {
            1 -> shopChoice()
            2 -> guardianLore()
            3 -> sellingLore()
            4 -> templeLore()
            5 -> if (sellable) sellChoice() else goodbye()
        }
    }

    private suspend fun Dialogue.shopChoice() {
        chatPlayer(neutral, "Let's see what you have.")
        chatNpc(
            neutral,
            "I have my general store, but I also have a small collection of lanterns " +
                "available, if that interests you?",
        )
        val choice =
            choice3(
                "Can I see your general items?",
                1,
                "Lanterns, you say?",
                2,
                "No thanks.",
                3,
            )
        when (choice) {
            1 -> access.openShop()
            2 -> lantern()
            else -> goodbye()
        }
    }

    private suspend fun Dialogue.lantern() {
        chatPlayer(neutral, "Lanterns, you say?")
        chatNpc(
            neutral,
            "Yes, powerful artefacts of The Abyss. We have accumulated a small collection of " +
                "them from all of the fighting.",
        )
        chatPlayer(neutral, "Do the wizards not use them in the fight against the abyss?")
        chatNpc(
            neutral,
            "Absolutely not. We know how powerful they are, yet their magic is too unknown to " +
                "us to risk using.",
        )
        chatPlayer(neutral, "Could I have one to aid in the fight?")
        chatNpc(
            neutral,
            "I'm afraid I can't just give you one. We're under strict instructions to only " +
                "provide lanterns to people who prove themselves as committed to the cause.",
        )
        chatPlayer(neutral, "How committed does one have to be?")
        chatNpc(
            neutral,
            "If you've fought the abyss enough to amass 1,500 abyssal pearls, that would be " +
                "enough.",
        )
        if (access.inv.count(PEARL) < LANTERN_COST) {
            chatPlayer(bored, "Ah, I don't have enough on me right now.")
            chatNpc(
                neutral,
                "That's alright. Feel free to come back when you have more pearls on you.",
            )
            return
        }
        chatNpc(
            neutral,
            "As long as you are aware of how powerful they are, and that I can trust you " +
                "won't lost it.",
        )
        val buy =
            choice2(
                "I understand how powerful these are, I'd like to buy one.",
                true,
                "I'm not sure I'm ready to buy one yet.",
                false,
            )
        if (!buy) {
            return
        }
        val txn =
            access.player.invTransaction(access.inv, autoCommit = false) {
                val inventory = select(access.inv)
                delete(inventory, PEARL_ID, LANTERN_COST)
                add(inventory, LANTERN_ID, 1)
            }
        if (!txn.success) {
            chatNpc(
                neutral,
                "I'd happily give it to you, but you don't have space for it. Come back when " +
                    "you do.",
            )
            return
        }
        txn.commitAll()
        CollectionLog.grant(access.player, LANTERN)
    }

    private suspend fun Dialogue.dye(slot: Int, obj: String) {
        val colour = DYE_ITEMS.entries.firstOrNull { it.value == obj }?.key ?: return
        val held = access.inv[slot]?.takeIf { it.id == obj.asRSCM(RSCMType.OBJ) } ?: return
        access.mes("You show the abyssal $colour dye to Felix.")
        chatPlayer(neutral, "I found this dye in the rewards rift...")
        chatNpc(neutral, "And you want me to change it to a different one?")
        if (choice2("Yes, but how did you know?", true, "No, I'd like to sell it to you.", false)) {
            swapDye(colour, held)
        } else {
            sellDye(colour, held)
        }
    }

    private suspend fun Dialogue.swapDye(colour: String, held: InvObj) {
        chatPlayer(neutral, "Well, yes, but how did you know?")
        chatNpc(
            neutral,
            "You'd be surprised at how often this happens. Lots of adventurers have been " +
                "pulling bottles of dye out of that rift, only to wish they'd got a different " +
                "one. I've ended up with plenty of spares.",
        )
        chatNpc(neutral, "So on that note, would you like me to swap your dye for you?")
        val other = DYE_ORDER.filter { it != colour }
        val target =
            when (choice3(
                "I'd like to swap my abyssal $colour dye for some abyssal ${other[0]} dye.",
                1,
                "I'd like to swap my abyssal $colour dye for some abyssal ${other[1]} dye.",
                2,
                "Actually, I've changed my mind.",
                3,
            )) {
                1 -> other[0]
                2 -> other[1]
                else -> {
                    chatPlayer(neutral, "Actually, I've changed my mind.")
                    chatNpc(
                        neutral,
                        "Not a problem. Feel free to come back if you change your mind.",
                    )
                    return
                }
            }
        chatPlayer(neutral, "I'd like to swap my abyssal $colour dye for some abyssal $target dye.")
        val txn =
            access.player.invTransaction(access.inv, autoCommit = false) {
                val inventory = select(access.inv)
                delete(inventory, held.id, 1)
                add(inventory, dyeId(target), 1)
            }
        if (!txn.success) {
            access.mes("You don't have enough inventory space.")
            return
        }
        txn.commitAll()
        access.mes("Felix exchanges your abyssal $colour dye for some abyssal $target dye.")
        chatPlayer(happy, "Thanks, Felix.")
        chatNpc(neutral, "Any time, ${access.player.displayName}.")
    }

    private suspend fun Dialogue.sellDye(colour: String, held: InvObj) {
        chatPlayer(neutral, "No, I'd like to sell it to you.")
        chatNpc(
            neutral,
            "Oh? Usually I trade them for other dyes, I suppose I could buy one from you " +
                "instead for my own research.",
        )
        chatNpc(neutral, "Which dye did you want to sell?")
        chatNpc(neutral, "An abyssal $colour dye? I can offer you 50 abyssal pearls for that.")
        if (!choice2("Yes.", true, "No.", false)) {
            returnDye()
            return
        }
        val txn =
            access.player.invTransaction(access.inv, autoCommit = false) {
                val inventory = select(access.inv)
                delete(inventory, held.id, 1)
                add(inventory, PEARL_ID, DYE_PRICE)
            }
        if (!txn.success) {
            access.mes("You don't have enough inventory space.")
            return
        }
        txn.commitAll()
        access.mes("You sell your abyssal $colour dye for $DYE_PRICE abyssal pearls.")
        chatNpc(neutral, "Come back if you have any more items from the rift to sell.")
    }

    private suspend fun Dialogue.sellChoice() {
        chatPlayer(neutral, "I'd like to sell you something from the rewards rift.")
        chatNpc(neutral, "Oh? Usually I sell items to you adventurers. What did you have in mind?")
        val items = sellables()
        if (items.isEmpty()) {
            return
        }
        val first = items[0]
        val choice =
            when (items.size) {
                1 ->
                    choice2(
                        first.label,
                        1,
                        "Nothing.",
                        2,
                    )
                2 ->
                    choice3(
                        first.label,
                        1,
                        items[1].label,
                        2,
                        "Nothing.",
                        3,
                    )
                3 ->
                    choice4(
                        first.label,
                        1,
                        items[1].label,
                        2,
                        items[2].label,
                        3,
                        "Nothing.",
                        4,
                    )
                else ->
                    choice5(
                        first.label,
                        1,
                        items[1].label,
                        2,
                        items[2].label,
                        3,
                        items[3].label,
                        4,
                        "Nothing.",
                        5,
                    )
            }
        val picked =
            when (choice) {
                1 -> first
                2 -> items.getOrNull(1)
                3 -> items.getOrNull(2)
                4 -> items.getOrNull(3)
                else -> null
            } ?: return
        val held = access.inv.firstOrNull { it != null && it.id == picked.id } ?: return
        if (picked.price == LANTERN_PRICE) {
            sellLantern(held)
        } else {
            sellDye(picked.colour ?: return, held)
        }
    }

    private suspend fun Dialogue.sellLantern(held: InvObj) {
        access.mes("You present the Abyssal lantern to Felix.")
        chatNpc(
            neutral,
            "An abyssal lantern? I can offer you $LANTERN_PRICE abyssal pearls for that.",
        )
        if (!choice2("Yes.", true, "No.", false)) {
            returnDye()
            return
        }
        val txn =
            access.player.invTransaction(access.inv, autoCommit = false) {
                val inventory = select(access.inv)
                delete(inventory, held.id, 1)
                add(inventory, PEARL_ID, LANTERN_PRICE)
            }
        if (!txn.success) {
            access.mes("You don't have enough inventory space.")
            return
        }
        txn.commitAll()
        access.mes("You sell your abyssal lantern for $LANTERN_PRICE abyssal pearls.")
        chatNpc(neutral, "Come back if you have any more items from the rift to sell.")
    }

    private suspend fun Dialogue.returnDye() {
        chatPlayer(neutral, "On second thoughts, I'll keep it for myself.")
        chatNpc(neutral, "Very well, come back if you change your mind.")
    }

    private suspend fun Dialogue.goodbye() {
        chatPlayer(neutral, "I'm good, thanks.")
        chatNpc(neutral, "Alright. See you later.")
    }

    private suspend fun Dialogue.guardianLore() {
        chatPlayer(neutral, "What's that rift guardian doing over there?")
        chatNpc(
            neutral,
            "They're great, aren't they? I don't know their name, if they even have one, so I " +
                "just call them Rifty.",
        )
        chatNpc(
            neutral,
            "That rift they have is a folded-space storage rift, just like the ones Traiborn " +
                "uses! Small on the outside, but big on the inside!",
        )
        chatPlayer(neutral, "But what's the rift for?")
        chatNpc(
            neutral,
            "The guardians use it to store things. If you help hold back the Abyss, they'll let " +
                "you take things from the rift in return.",
        )
        chatNpc(neutral, "Anyway, did you want to trade?")
        shopChoice()
    }

    private suspend fun Dialogue.sellingLore() {
        chatPlayer(neutral, "Why are you selling things here?")
        chatNpc(
            neutral,
            "Sedridor told us to make sure there was plenty of incentive for people to help us. " +
                "He also wants us to gather abyssal pearls for research purposes. I thought this " +
                "would be a good way of doing both!",
        )
        chatPlayer(neutral, "So you sell things in exchange for abyssal pearls?")
        chatNpc(
            neutral,
            "Exactly! I've got some interesting things from the Wizards' Tower, along with some " +
                "cool stuff the Guardians of the Rift gave us. Want to take a look?",
        )
        shopChoice()
    }

    private suspend fun Dialogue.templeLore() {
        chatPlayer(neutral, "Could you tell me more about this place.")
        chatNpc(
            neutral,
            "Well, I only really know what the Great Guardian told us. This is the Temple of " +
                "the Eye, or at least, what's left of it. It was built long ago to house the " +
                "Eye, a powerful Saradominist artefact.",
        )
        chatNpc(
            neutral,
            "Apparently, servants of some 'Fallen Empire' desired this artefact. However, in " +
                "their attempt to steal it, they accidently opened a rift into a deadly area of " +
                "the Abyss called the Scar.",
        )
        chatNpc(
            neutral,
            "Were it not for the Justiciar of the Lion, the rift would have endangered all of " +
                "Gielinor. She used the Eye to close it and then created the Guardians of the " +
                "Rift to protect this temple.",
        )
        chatNpc(
            neutral,
            "Of course, the rift is open again now, but with our help, the Guardians of the " +
                "Rift are keeping it under control.",
        )
        chatNpc(neutral, "Anyway, did you want to trade?")
        shopChoice()
    }

    private fun Dialogue.sellables(): List<Sellable> {
        val items = mutableListOf<Sellable>()
        for (colour in DYE_ORDER) {
            val obj = DYE_ITEMS.getValue(colour)
            if (access.inv.contains(obj)) {
                items += Sellable("Abyssal $colour dye", dyeId(colour), DYE_PRICE, colour)
            }
        }
        val lantern = LANTERNS.firstOrNull { access.inv.contains(it) }
        if (lantern != null) {
            items += Sellable("Abyssal lantern", lantern.asRSCM(RSCMType.OBJ), LANTERN_PRICE, null)
        }
        return items
    }

    private fun dyeId(colour: String): Int = DYE_ITEMS.getValue(colour).asRSCM(RSCMType.OBJ)

    private fun ProtectedAccess.openShop() {
        val lawCompleted = QuestRequirements.hasCompleted(player, "quest_trollstronghold")
        val deathCompleted = QuestRequirements.hasCompleted(player, "quest_mourning2")
        val bloodCompleted = QuestRequirements.hasCompleted(player, "quest_sinsofthefather")
        val suffix =
            when {
                lawCompleted && deathCompleted && bloodCompleted -> "all"
                lawCompleted && deathCompleted -> "law_death"
                lawCompleted && bloodCompleted -> "law_blood"
                deathCompleted && bloodCompleted -> "death_blood"
                lawCompleted -> "law"
                deathCompleted -> "death"
                bloodCompleted -> "blood"
                else -> "none"
            }
        val inventory = shopInventories.getValue(suffix)
        shops.open(
            player = player,
            title = "Temple Supplies",
            shopInv = inventory,
            sideInv = player.inv,
            currency = PEARL_CURRENCY,
            buyPercentage = 0.0,
            sellPercentage = 100.0,
            changePercentage = 0.0,
        )
    }

    @OptIn(UncheckedType::class)
    private fun createInventory(suffix: String): Inventory {
        val template =
            checkNotNull(ServerCacheManager.getInventory(TEMPLATE.asRSCM(RSCMType.INV))) {
                "Missing shop inventory template: $TEMPLATE"
            }
        val stock =
            shopStock("dbrow.gotr_reward_shop_$suffix".asRSCM(RSCMType.DBROW)).map { (obj, _) ->
                InvStock(obj, STOCK_COUNT, RESTOCK_CYCLES)
            }
        val type =
            template.copy(
                scope = InvScope.Shared,
                stack = InvStackType.Always,
                size = maxOf(template.size, stock.size),
                stock = stock,
                flags =
                    InventoryServerType.pack(
                        protect = false,
                        allStock = false,
                        restock = true,
                        runWeight = false,
                        dummyInv = false,
                        placeholders = false,
                    ),
            )
        val objs = arrayOfNulls<InvObj>(type.size)
        stock.forEachIndexed { slot, item -> objs[slot] = InvObj(item.obj, item.count) }
        return Inventory(type, objs)
    }

    private fun loadPrices(): Map<Int, Int> =
        shopStock(ALL_SHOPS.asRSCM(RSCMType.DBROW))
            .mapNotNull { (obj, price) -> price?.let { obj to it } }
            .toMap()

    private fun shopStock(shopRow: Int): List<Pair<Int, Int?>> {
        val stockRows = rawInts(shopRow, SHOP_STOCK)
        return stockRows.mapNotNull { row ->
            val obj = rawInts(row, STOCK_OBJ).firstOrNull() ?: return@mapNotNull null
            obj to rawInts(row, STOCK_COST).getOrNull(1)
        }
    }

    private fun rawInts(row: Int, column: String): List<Int> {
        val helper = DbHelper.row(row)
        val values =
            runCatching { helper.getColumn(column).column.values }.getOrNull()
                ?: ServerCacheManager
                    .getDbtable(helper.tableId)
                    ?.columns
                    ?.get(column.asRSCM() and 0xFFFF)
                    ?.values
        return values?.map { (it as Number).toInt() } ?: emptyList()
    }

    private data class Sellable(
        val label: String,
        val id: Int,
        val price: Int,
        val colour: String?,
    )

    private companion object {
        const val FELIX = "npc.gotr_reward_trader"
        const val PEARL_CURRENCY = "currency.abyssal_pearl"
        const val PEARL = "obj.abyssal_pearl"
        const val LANTERN = "obj.abyssal_lantern"
        const val DYE_PRICE = 50
        const val LANTERN_PRICE = 100
        const val LANTERN_COST = 1_500
        val PEARL_ID = PEARL.asRSCM(RSCMType.OBJ)
        val LANTERN_ID = LANTERN.asRSCM(RSCMType.OBJ)
        val LANTERNS =
            listOf(
                "obj.abyssal_lantern",
                "obj.abyssal_lantern_normal",
                "obj.abyssal_lantern_normal_blue",
                "obj.abyssal_lantern_normal_red",
                "obj.abyssal_lantern_normal_white",
                "obj.abyssal_lantern_normal_purple",
                "obj.abyssal_lantern_normal_green",
                "obj.abyssal_lantern_oak",
                "obj.abyssal_lantern_willow",
                "obj.abyssal_lantern_maple",
                "obj.abyssal_lantern_yew",
                "obj.abyssal_lantern_blisterwood",
                "obj.abyssal_lantern_magic",
                "obj.abyssal_lantern_redwood",
            )
        val DYE_ORDER = listOf("red", "green", "blue")
        val DYE_ITEMS =
            mapOf(
                "red" to "obj.abyssal_red_dye",
                "green" to "obj.abyssal_green_dye",
                "blue" to "obj.abyssal_blue_dye",
            )
        const val TEMPLATE = "inv.brew_reward_shop"
        const val STOCK_COUNT = 100
        const val RESTOCK_CYCLES = 100
        const val ALL_SHOPS = "dbrow.gotr_reward_shop_all"
        const val SHOP_STOCK = "dbcol.omnishop_shop_data:omnishop_shop_stock"
        const val STOCK_OBJ = "dbcol.omnishop_stock_data:omnishop_stock_obj"
        const val STOCK_COST = "dbcol.omnishop_stock_data:omnishop_stock_cost"

        val SHOP_SUFFIXES =
            listOf(
                "none",
                "law",
                "death",
                "blood",
                "law_death",
                "law_blood",
                "death_blood",
                "all",
            )
    }
}
