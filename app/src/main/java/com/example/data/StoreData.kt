package com.example.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToInt

data class StoreSettings(
    var store: String = "متجر اليافعي",
    var owner: String = "",
    var phone: String = "",
    var address: String = "",
    var email: String = "",
    var currency: String = "ريال يمني",
    var opening: Double = 0.0,
    var negative: Boolean = false,
    var themeColor: String = "#07549B",
    var printPaper: String = "A4",
    var printOrientation: String = "portrait",
    var darkMode: Boolean = false,
    var compactUi: Boolean = false,
    var language: String = "ar",
    var waPhone: String = "",
    var supportPhone: String = "967773544574",
    var sendInvoiceWhatsApp: Boolean = false,
    var sendPaymentWhatsApp: Boolean = false,
    var printStoreHeader: Boolean = true,
    var printDate: Boolean = true,
    var appLockEnabled: Boolean = false,
    var appPin: String = "",
    var aiEnabled: Boolean = false,
    var lowStockAlerts: Boolean = true,
    var expiryAlerts: Boolean = true,
    var profitAlerts: Boolean = true
)

data class CurrencyItem(
    var name: String = "ريال يمني",
    var rate: Double = 1.0
)

data class WarehouseItem(
    var id: Long = 1L,
    var name: String = "المخزن الرئيسي",
    var location: String = "الرئيسي"
)

data class ItemGroup(
    var id: String = "grp-default",
    var name: String = "عام",
    var unit: String = "حبة"
)

data class ItemModel(
    var id: Long = 0L,
    var name: String = "",
    var barcode: String = "",
    var category: String = "عام",
    var unit: String = "حبة",
    var cost: Double = 0.0,
    var margin: Double = 0.0,
    var price: Double = 0.0,
    var min: Double = 5.0,
    var stock: MutableMap<String, Double> = mutableMapOf()
)

data class LotAllocation(
    var purchaseId: Long = 0L,
    var qty: Double = 0.0
)

data class SaleItem(
    var itemId: Long = 0L,
    var name: String = "",
    var qty: Double = 0.0,
    var price: Double = 0.0,
    var cost: Double = 0.0,
    var total: Double = 0.0,
    var lotAllocations: List<LotAllocation> = emptyList()
)

data class SaleModel(
    var id: String = "",
    var date: String = "",
    var key: String = "",
    var customerId: Long = 1L,
    var customer: String = "عميل نقدي",
    var warehouse: Long = 1L,
    var items: List<SaleItem> = emptyList(),
    var subtotal: Double = 0.0,
    var discount: Double = 0.0,
    var total: Double = 0.0,
    var paid: Double = 0.0,
    var due: Double = 0.0,
    var paidEntered: Double = 0.0,
    var paidCurrency: String = "ريال يمني",
    var exchangeRate: Double = 1.0,
    var change: Double = 0.0,
    var cost: Double = 0.0,
    var profit: Double = 0.0,
    var status: String = "مكتملة"
)

data class SaleReturnItem(
    var itemId: Long = 0L,
    var name: String = "",
    var qty: Double = 0.0,
    var price: Double = 0.0,
    var cost: Double = 0.0,
    var total: Double = 0.0
)

data class SaleReturnModel(
    var id: String = "",
    var date: String = "",
    var invoiceId: String = "",
    var customerId: Long = 1L,
    var customer: String = "",
    var warehouse: Long = 1L,
    var items: List<SaleReturnItem> = emptyList(),
    var total: Double = 0.0,
    var cost: Double = 0.0,
    var method: String = "cash",
    var applied: Double = 0.0,
    var cashPart: Double = 0.0,
    var boxId: Long? = null
)

data class PurchaseModel(
    var id: Long = 0L,
    var date: String = "",
    var ref: String = "",
    var itemId: Long = 0L,
    var wh: Long = 1L,
    var qty: Double = 0.0,
    var cost: Double = 0.0,
    var total: Double = 0.0,
    var supplierId: Long? = null,
    var expiryDate: String = "",
    var remainingQty: Double = 0.0,
    var invoiceTotal: Double = 0.0,
    var paidAmount: Double = 0.0,
    var dueAmount: Double = 0.0,
    var boxId: Long? = null
)

data class PurchaseReturnItem(
    var itemId: Long = 0L,
    var name: String = "",
    var qty: Double = 0.0,
    var cost: Double = 0.0,
    var total: Double = 0.0
)

data class PurchaseReturnModel(
    var id: String = "",
    var date: String = "",
    var ref: String = "",
    var supplierId: Long? = null,
    var supplier: String = "—",
    var items: List<PurchaseReturnItem> = emptyList(),
    var total: Double = 0.0,
    var applied: Double = 0.0,
    var cashPart: Double = 0.0,
    var method: String = "cash",
    var boxId: Long? = null
)

data class AccountFolder(
    var id: String = "",
    var name: String = ""
)

data class AccountTransaction(
    var date: String = "",
    var type: String = "",
    var ref: String = "",
    var note: String = "",
    var debit: Double = 0.0,
    var credit: Double = 0.0,
    var balance: Double = 0.0
)

data class CustomerModel(
    var id: Long = 1L,
    var name: String = "عميل نقدي",
    var phone: String = "",
    var balance: Double = 0.0,
    var creditLimit: Double = 0.0,
    var folderId: String = "cus-general",
    var messageMethod: String = "whatsapp",
    var messageTiming: String = "confirm",
    var transactions: MutableList<AccountTransaction> = mutableListOf()
)

data class SupplierModel(
    var id: Long = 0L,
    var name: String = "",
    var phone: String = "",
    var balance: Double = 0.0,
    var creditLimit: Double = 0.0,
    var folderId: String = "sup-general",
    var messageMethod: String = "whatsapp",
    var messageTiming: String = "confirm",
    var transactions: MutableList<AccountTransaction> = mutableListOf()
)

data class SupplierPaymentModel(
    var date: String = "",
    var ref: String = "",
    var supplierId: Long = 0L,
    var amount: Double = 0.0,
    var boxId: Long = 1L,
    var note: String = ""
)

data class TransferModel(
    var date: String = "",
    var itemId: Long = 0L,
    var from: Long = 1L,
    var to: Long = 1L,
    var qty: Double = 0.0
)

data class MovementModel(
    var date: String = "",
    var type: String = "",
    var itemId: Long = 0L,
    var wh: Long = 1L,
    var inQty: Double = 0.0,
    var outQty: Double = 0.0,
    var note: String = ""
)

data class CashboxModel(
    var id: Long = 1L,
    var name: String = "الصندوق الرئيسي",
    var opening: Double = 0.0
)

data class CashTransaction(
    var date: String = "",
    var type: String = "",
    var ref: String = "",
    var amount: Double = 0.0,
    var boxId: Long = 1L,
    var currency: String = "ريال يمني",
    var units: Double? = null,
    var cost: Double? = null,
    var saleRate: Double? = null,
    var fxCurrency: String? = null,
    var invoiceId: String? = null,
    var expenseId: String? = null
)

data class ExpenseAccountModel(
    var id: Long = 1L,
    var name: String = "",
    var fixed: String? = null
)

data class ExpenseModel(
    var id: String = "",
    var date: String = "",
    var time: String = "",
    var category: String = "",
    var accountId: Long = 1L,
    var amount: Double = 0.0,
    var boxId: Long = 1L,
    var beneficiary: String = "",
    var ref: String = "",
    var note: String = ""
)

data class ExpiryLossModel(
    var id: String = "",
    var date: String = "",
    var purchaseId: Long = 0L,
    var itemId: Long = 0L,
    var itemName: String = "",
    var wh: Long = 1L,
    var qty: Double = 0.0,
    var unitCost: Double = 0.0,
    var amount: Double = 0.0,
    var ref: String = ""
)

data class StoreDatabase(
    var settings: StoreSettings = StoreSettings(),
    var currencies: MutableList<CurrencyItem> = mutableListOf(
        CurrencyItem("ريال يمني", 1.0),
        CurrencyItem("سعودي", 140.0),
        CurrencyItem("دولار", 530.0)
    ),
    var measureUnits: MutableList<String> = mutableListOf(
        "حبة", "كرتون", "كيلو", "جرام", "لتر", "علبة", "كيس", "قطعة", "متر"
    ),
    var warehouses: MutableList<WarehouseItem> = mutableListOf(
        WarehouseItem(1L, "المخزن الرئيسي", "الرئيسي")
    ),
    var itemGroups: MutableList<ItemGroup> = mutableListOf(
        ItemGroup("grp-drinks", "مشروبات", "حبة"),
        ItemGroup("grp-food", "مواد غذائية", "كيس"),
        ItemGroup("grp-clean", "منظفات", "حبة")
    ),
    var items: MutableList<ItemModel> = mutableListOf(
        ItemModel(1L, "مياه شرب 500 مل", "100001", "مشروبات", "حبة", 80.0, 50.0, 120.0, 12.0, mutableMapOf("1" to 80.0)),
        ItemModel(2L, "عصير برتقال", "100002", "مشروبات", "حبة", 250.0, 40.0, 350.0, 8.0, mutableMapOf("1" to 35.0)),
        ItemModel(3L, "أرز 1 كيلو", "100003", "مواد غذائية", "كيس", 700.0, 21.43, 850.0, 10.0, mutableMapOf("1" to 42.0)),
        ItemModel(4L, "سكر 1 كيلو", "100004", "مواد غذائية", "كيس", 650.0, 23.08, 800.0, 10.0, mutableMapOf("1" to 30.0)),
        ItemModel(5L, "صابون غسيل", "100005", "منظفات", "حبة", 300.0, 33.33, 400.0, 6.0, mutableMapOf("1" to 22.0))
    ),
    var customerFolders: MutableList<AccountFolder> = mutableListOf(
        AccountFolder("cus-general", "العملاء")
    ),
    var supplierFolders: MutableList<AccountFolder> = mutableListOf(
        AccountFolder("sup-general", "الموردون")
    ),
    var customers: MutableList<CustomerModel> = mutableListOf(
        CustomerModel(1L, "عميل نقدي", "", 0.0, 0.0, "cus-general")
    ),
    var suppliers: MutableList<SupplierModel> = mutableListOf(),
    var supplierPayments: MutableList<SupplierPaymentModel> = mutableListOf(),
    var sales: MutableList<SaleModel> = mutableListOf(),
    var salesReturns: MutableList<SaleReturnModel> = mutableListOf(),
    var purchases: MutableList<PurchaseModel> = mutableListOf(),
    var purchaseReturns: MutableList<PurchaseReturnModel> = mutableListOf(),
    var transfers: MutableList<TransferModel> = mutableListOf(),
    var movements: MutableList<MovementModel> = mutableListOf(),
    var cashboxes: MutableList<CashboxModel> = mutableListOf(
        CashboxModel(1L, "الصندوق الرئيسي", 0.0)
    ),
    var cash: MutableList<CashTransaction> = mutableListOf(),
    var expenseAccounts: MutableList<ExpenseAccountModel> = mutableListOf(
        ExpenseAccountModel(1L, "الكهرباء"),
        ExpenseAccountModel(2L, "المياه"),
        ExpenseAccountModel(3L, "الإيجار"),
        ExpenseAccountModel(4L, "رواتب وأجور"),
        ExpenseAccountModel(5L, "مصروفات أخرى"),
        ExpenseAccountModel(900001L, "حساب الفوارق للعملات", "fx"),
        ExpenseAccountModel(900002L, "بضايع انتهت الصلاحية", "expired")
    ),
    var operatingExpenses: MutableList<ExpenseModel> = mutableListOf(),
    var expiryLosses: MutableList<ExpiryLossModel> = mutableListOf()
)

// ========== Exact Calculation Helpers Matching HTML ==========

fun calcSalePrice(cost: Double, margin: Double): Double {
    return ((cost * (1.0 + margin / 100.0)) * 100.0).roundToInt() / 100.0
}

fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0

fun formatNum(n: Double, maxDecimals: Int = 2): String {
    val pattern = if (maxDecimals <= 0) "#,##0" else "#,##0." + "#".repeat(maxDecimals)
    val df = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))
    return df.format(if (n.isFinite()) n else 0.0)
}

fun formatMoney(n: Double, currency: String): String {
    return "${formatNum(n, 2)} $currency"
}

fun StoreDatabase.qtyInWh(item: ItemModel, whId: Long): Double {
    return item.stock[whId.toString()] ?: 0.0
}

fun StoreDatabase.totalQtyOf(item: ItemModel): Double {
    return warehouses.sumOf { qtyInWh(item, it.id) }
}

fun StoreDatabase.whName(id: Long): String {
    return warehouses.find { it.id == id }?.name ?: "—"
}

fun StoreDatabase.currencyRate(name: String): Double {
    return currencies.find { it.name == name }?.rate ?: 1.0
}

fun StoreDatabase.foreignCurrencies(): List<CurrencyItem> {
    return currencies.filter { it.name != settings.currency }
}

fun StoreDatabase.cashboxBalance(boxId: Long): Double {
    val box = cashboxes.find { it.id == boxId }
    val txSum = cash.filter { it.boxId == boxId }.sumOf { it.amount }
    return (box?.opening ?: 0.0) + txSum
}

fun StoreDatabase.baseCashOf(boxId: Long): Double {
    val box = cashboxes.find { it.id == boxId }
    val base = settings.currency
    val txSum = cash.filter {
        it.boxId == boxId && it.units == null && (it.currency.isEmpty() || it.currency == base)
    }.sumOf { it.amount }
    return (box?.opening ?: 0.0) + txSum
}

fun StoreDatabase.unitsOf(boxId: Long, cur: String): Double {
    return cash.filter { it.boxId == boxId && it.currency == cur && it.units != null }
        .sumOf { it.units ?: 0.0 }
}

data class CurrencyLotState(
    var units: Double,
    var cost: Double,
    val rate: Double
)

fun StoreDatabase.currencyLotsFor(boxId: Long, cur: String): CurrencyLotState {
    var units = 0.0
    var cost = 0.0
    for (t in cash) {
        if (t.boxId != boxId || t.currency != cur || t.units == null) continue
        val u = t.units ?: 0.0
        if (u > 0) {
            units += u
            cost += (t.cost ?: 0.0)
        } else if (u < 0 && units > 0) {
            val avail = units
            val take = minOf(-u, avail)
            val out = cost * (take / avail)
            units = avail - take
            cost -= out
        }
    }
    val rate = if (units > 0) cost / units else 0.0
    return CurrencyLotState(units, cost, rate)
}

data class FxDraftLine(
    val currency: String,
    val units: Double,
    val sellRate: Double
)

data class SimulatedFxLine(
    val currency: String,
    val units: Double,
    val sellRate: Double,
    val shortfall: Boolean,
    val costOut: Double,
    val baseValue: Double,
    val gain: Double
)

fun StoreDatabase.simulateFxLines(boxId: Long, lines: List<FxDraftLine>): List<SimulatedFxLine> {
    val state = mutableMapOf<String, CurrencyLotState>()
    return lines.map { l ->
        val lot = state.getOrPut(l.currency) { currencyLotsFor(boxId, l.currency) }
        val avail = lot.units
        val shortfall = l.units > avail + 1e-9
        val take = minOf(l.units, avail)
        val costOut = if (avail > 0) lot.cost * (take / avail) else 0.0
        lot.units = avail - take
        lot.cost -= costOut
        val baseValue = l.units * l.sellRate
        SimulatedFxLine(
            currency = l.currency,
            units = l.units,
            sellRate = l.sellRate,
            shortfall = shortfall,
            costOut = costOut,
            baseValue = baseValue,
            gain = baseValue - costOut
        )
    }
}

fun StoreDatabase.returnedQtyOf(invoiceId: String, itemId: Long): Double {
    return salesReturns.filter { it.invoiceId == invoiceId }
        .sumOf { r -> r.items.filter { it.itemId == itemId }.sumOf { it.qty } }
}

data class PurchaseInvoiceSummary(
    val ref: String,
    val date: String,
    val lines: List<PurchaseModel>
)

fun StoreDatabase.purchaseInvoices(): List<PurchaseInvoiceSummary> {
    val map = LinkedHashMap<String, MutableList<PurchaseModel>>()
    for (p in purchases) {
        map.getOrPut(p.ref) { mutableListOf() }.add(p)
    }
    return map.entries.map { (ref, lines) ->
        PurchaseInvoiceSummary(ref, lines.firstOrNull()?.date ?: "", lines)
    }.reversed()
}

fun StoreDatabase.purchaseDueLeft(ref: String): Double {
    val lines = purchases.filter { it.ref == ref }
    val due = lines.firstOrNull()?.dueAmount ?: 0.0
    val used = purchaseReturns.filter { it.ref == ref }.sumOf { it.applied }
    return maxOf(0.0, due - used)
}

data class ExpenseLineView(
    val date: String,
    val time: String,
    val label: String,
    val amount: Double,
    val ref: String,
    val note: String
)

fun isoDay(d: String): String {
    if (Regex("^\\d{4}-\\d{2}-\\d{2}").containsMatchIn(d)) return d.take(10)
    val m = Regex("^(\\d{2})/(\\d{2})/(\\d{4})").find(d)
    return if (m != null) "${m.groupValues[3]}-${m.groupValues[2]}-${m.groupValues[1]}" else ""
}

fun StoreDatabase.expLinesFor(acct: ExpenseAccountModel, from: String = "", to: String = ""): List<ExpenseLineView> {
    val lines = when (acct.fixed) {
        "fx" -> cash.filter { it.type.startsWith("فارق صرف") }.map { t ->
            ExpenseLineView(
                date = isoDay(t.date),
                time = "",
                label = if (t.amount >= 0) "ربح صرف (لكم)" else "خسارة صرف (عليكم)",
                amount = t.amount,
                ref = t.ref,
                note = t.fxCurrency?.let { "العملة: $it" } ?: ""
            )
        }
        "expired" -> expiryLosses.map { l ->
            ExpenseLineView(
                date = l.date,
                time = "",
                label = "بضاعة منتهية الصلاحية",
                amount = l.amount,
                ref = "${l.itemName} - ${whName(l.wh)}",
                note = "كمية ${formatNum(l.qty)} × ${formatNum(l.unitCost)}"
            )
        }
        else -> operatingExpenses.filter { it.accountId == acct.id }.map { e ->
            ExpenseLineView(
                date = e.date,
                time = e.time,
                label = "مصروف تشغيلي",
                amount = e.amount,
                ref = e.ref,
                note = e.note.ifBlank { e.beneficiary }
            )
        }
    }
    return lines.filter { l ->
        (from.isEmpty() || l.date >= from) && (to.isEmpty() || l.date <= to)
    }
}

fun StoreDatabase.expenseAccountBalance(id: Long, from: String = "", to: String = ""): Double {
    val acct = expenseAccounts.find { it.id == id } ?: return 0.0
    return if (acct.fixed != null) {
        expLinesFor(acct, from, to).sumOf { it.amount }
    } else {
        operatingExpenses.filter {
            it.accountId == id && (from.isEmpty() || it.date >= from) && (to.isEmpty() || it.date <= to)
        }.sumOf { it.amount }
    }
}

// Repository with JSON persistence + Backup Export/Import
class StoreRepository(context: Context) {
    private val file = File(context.filesDir, "yaface_native_store_v2.json")
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(StoreDatabase::class.java)

    fun load(): StoreDatabase {
        try {
            if (file.exists()) {
                val json = file.readText()
                val loaded = adapter.fromJson(json)
                if (loaded != null) {
                    normalize(loaded)
                    return loaded
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val defaultDb = StoreDatabase()
        normalize(defaultDb)
        save(defaultDb)
        return defaultDb
    }

    fun normalize(db: StoreDatabase) {
        if (db.warehouses.isEmpty()) {
            db.warehouses.add(WarehouseItem(1L, "المخزن الرئيسي", "الرئيسي"))
        }
        if (db.cashboxes.isEmpty()) {
            db.cashboxes.add(CashboxModel(1L, "الصندوق الرئيسي", db.settings.opening))
        }
        if (db.customerFolders.isEmpty()) {
            db.customerFolders.add(AccountFolder("cus-general", "العملاء"))
        }
        if (db.supplierFolders.isEmpty()) {
            db.supplierFolders.add(AccountFolder("sup-general", "الموردون"))
        }
        if (db.customers.isEmpty()) {
            db.customers.add(CustomerModel(1L, "عميل نقدي", "", 0.0, 0.0, db.customerFolders.first().id))
        }
        if (db.measureUnits.isEmpty()) {
            db.measureUnits.addAll(listOf("حبة", "كرتون", "كيلو", "جرام", "لتر", "علبة", "كيس", "قطعة", "متر"))
        }
        if (db.currencies.isEmpty()) {
            db.currencies.add(CurrencyItem(db.settings.currency, 1.0))
        }
        val baseName = db.settings.currency.ifBlank { "ريال يمني" }
        if (db.currencies.none { it.name == baseName }) {
            db.currencies.add(0, CurrencyItem(baseName, 1.0))
        }
        db.currencies.forEach {
            if (it.name == baseName) it.rate = 1.0
            else if (it.rate <= 0) it.rate = 1.0
        }
        // Ensure fixed expense accounts
        if (db.expenseAccounts.none { it.fixed == "fx" }) {
            db.expenseAccounts.add(ExpenseAccountModel(900001L, "حساب الفوارق للعملات", "fx"))
        }
        if (db.expenseAccounts.none { it.fixed == "expired" }) {
            db.expenseAccounts.add(ExpenseAccountModel(900002L, "بضايع انتهت الصلاحية", "expired"))
        }
        // Ensure item groups from items
        val seenGroups = db.itemGroups.map { it.name.trim() }.toMutableSet()
        db.items.forEach { item ->
            val cat = item.category.trim().ifEmpty { "عام" }
            if (cat !in seenGroups) {
                db.itemGroups.add(ItemGroup("grp-${item.id}", cat, item.unit.ifEmpty { "حبة" }))
                seenGroups.add(cat)
            }
            if (item.margin == 0.0 && item.cost > 0 && item.price > 0) {
                item.margin = round2((item.price - item.cost) / item.cost * 100.0)
            }
        }
    }

    fun save(db: StoreDatabase) {
        try {
            file.writeText(adapter.toJson(db))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun toJson(db: StoreDatabase): String = adapter.toJson(db)

    fun fromJson(json: String): StoreDatabase? {
        return try {
            val parsed = adapter.fromJson(json)
            if (parsed != null) {
                normalize(parsed)
            }
            parsed
        } catch (_: Exception) {
            null
        }
    }

    fun deleteAllAndReset(): StoreDatabase {
        if (file.exists()) file.delete()
        val fresh = StoreDatabase(
            items = mutableListOf(),
            itemGroups = mutableListOf(),
            suppliers = mutableListOf(),
            customers = mutableListOf(CustomerModel(1L, "عميل نقدي", "", 0.0, 0.0, "cus-general"))
        )
        normalize(fresh)
        save(fresh)
        return fresh
    }
}
