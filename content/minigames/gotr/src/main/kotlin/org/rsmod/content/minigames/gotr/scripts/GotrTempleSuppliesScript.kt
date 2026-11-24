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
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.script.onOpNpc3
import org.rsmod.api.shops.Shops
import org.rsmod.api.shops.operation.ShopOperationMap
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
    }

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

    private companion object {
        const val FELIX = "npc.gotr_reward_trader"
        const val PEARL_CURRENCY = "currency.abyssal_pearl"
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
