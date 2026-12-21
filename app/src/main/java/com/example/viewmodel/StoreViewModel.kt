package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppRoute(val title: String) {
    DASHBOARD("الرئيسية"),
    POS("الكاشير"),
    PURCHASES("المشتريات"),
    WAREHOUSES("المخازن"),
    SUPPLIERS("حسابات الموردين"),
    CUSTOMERS("حسابات العملاء"),
    CASHBOXES("الصناديق"),
    EXPENSES("المصروفات التشغيلية"),
    REPORTS("التقارير والأرباح"),
    ITEMS("مجموعات الأصناف"),
    BARCODE_PRINT("طباعة باركود أصناف"),
    TRANSFERS("التحويلات المخزنية"),
    STOCK("الجرد والتسويات"),
    ANNUAL_INVENTORY("الجرد السنوي"),
    MOVEMENT("حركة الأصناف"),
    SALES("فواتير البيع"),
    ACTIVITY("ملخص النشاط"),
    FX_ACCOUNTS("حساب الفوارق للعملات"),
    EXPIRED_GOODS("بضايع انتهت الصلاحية"),
    SETTINGS("الإعدادات")
}

data class StoreUiState(
    val db: StoreDatabase,
    val version: Long = 0L
)

data class CartItem(
    val itemId: Long,
    val name: String,
    val qty: Double,
    val price: Double,
    val cost: Double,
    val unit: String
)

data class PurchaseDraftLine(
    val itemId: Long,
    val qty: Double,
    val cost: Double,
    val expiryDate: String,
    val total: Double
)

class StoreViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StoreRepository(application)

    private val _uiState = MutableStateFlow(StoreUiState(repository.load(), 0L))
    val uiState: StateFlow<StoreUiState> = _uiState.asStateFlow()

    val db: StoreDatabase get() = _uiState.value.db

    private val _navStack = MutableStateFlow<List<AppRoute>>(listOf(AppRoute.DASHBOARD))
    val navStack: StateFlow<List<AppRoute>> = _navStack.asStateFlow()

    val currentRoute: AppRoute get() = _navStack.value.lastOrNull() ?: AppRoute.DASHBOARD

    // Sub-screen navigation states (so Back returns strictly to previous sub-screen)
    private val _activeSettingsSubPage = MutableStateFlow<String?>(null)
    val activeSettingsSubPage: StateFlow<String?> = _activeSettingsSubPage.asStateFlow()

    private val _activeCashboxId = MutableStateFlow<Long?>(null)
    val activeCashboxId: StateFlow<Long?> = _activeCashboxId.asStateFlow()

    private val _activeItemGroupId = MutableStateFlow<String?>(null)
    val activeItemGroupId: StateFlow<String?> = _activeItemGroupId.asStateFlow()

    private val _activeExpenseAccountId = MutableStateFlow<Long?>(null)
    val activeExpenseAccountId: StateFlow<Long?> = _activeExpenseAccountId.asStateFlow()

    private val _activeSupplierFolderId = MutableStateFlow<String?>(null)
    val activeSupplierFolderId: StateFlow<String?> = _activeSupplierFolderId.asStateFlow()
    private val _activeSupplierId = MutableStateFlow<Long?>(null)
    val activeSupplierId: StateFlow<Long?> = _activeSupplierId.asStateFlow()

    private val _activeCustomerFolderId = MutableStateFlow<String?>(null)
    val activeCustomerFolderId: StateFlow<String?> = _activeCustomerFolderId.asStateFlow()
    private val _activeCustomerId = MutableStateFlow<Long?>(null)
    val activeCustomerId: StateFlow<Long?> = _activeCustomerId.asStateFlow()

    // POS State
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    // Purchase Draft State
    private val _purchaseDraft = MutableStateFlow<List<PurchaseDraftLine>>(emptyList())
    val purchaseDraft: StateFlow<List<PurchaseDraftLine>> = _purchaseDraft.asStateFlow()

    private val _fxPaymentLines = MutableStateFlow<List<FxDraftLine>>(emptyList())
    val fxPaymentLines: StateFlow<List<FxDraftLine>> = _fxPaymentLines.asStateFlow()

    // Toast feedback
    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    // Receipt preview dialog
    private val _previewSale = MutableStateFlow<SaleModel?>(null)
    val previewSale: StateFlow<SaleModel?> = _previewSale.asStateFlow()

    // Quick pay dialog triggers from dashboard
    private val _quickPayAccountTrigger = MutableStateFlow<Pair<String, Long>?>(null)
    val quickPayAccountTrigger: StateFlow<Pair<String, Long>?> = _quickPayAccountTrigger.asStateFlow()

    // App Lock State
    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    init {
        processExpiredLots()
        val s = db.settings
        if (s.appLockEnabled && s.appPin.length >= 4) {
            _isLocked.value = true
        }
    }

    fun showToast(msg: String) {
        _toast.value = msg
    }

    fun clearToast() {
        _toast.value = null
    }

    fun unlockApp(pin: String): Boolean {
        return if (pin == db.settings.appPin) {
            _isLocked.value = false
            true
        } else {
            showToast("رمز القفل غير صحيح")
            false
        }
    }

    fun openSaleReceipt(sale: SaleModel?) {
        _previewSale.value = sale
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun nowTimestamp(): String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date())

    fun nowTime(): String = SimpleDateFormat("HH:mm", Locale.US).format(Date())

    private fun commit(persistToDisk: Boolean = true) {
        val currentDb = _uiState.value.db
        repository.normalize(currentDb)
        if (persistToDisk) {
            repository.save(currentDb)
        }
        _uiState.value = StoreUiState(currentDb, _uiState.value.version + 1L)
    }

    // ========== Navigation ==========

    fun navigateTo(route: AppRoute) {
        if (route == AppRoute.SETTINGS) {
            _activeSettingsSubPage.value = null
        } else if (route == AppRoute.CASHBOXES) {
            _activeCashboxId.value = null
        } else if (route == AppRoute.ITEMS) {
            _activeItemGroupId.value = null
        } else if (route == AppRoute.EXPENSES) {
            _activeExpenseAccountId.value = null
        } else if (route == AppRoute.SUPPLIERS) {
            _activeSupplierFolderId.value = null
            _activeSupplierId.value = null
        } else if (route == AppRoute.CUSTOMERS) {
            _activeCustomerFolderId.value = null
            _activeCustomerId.value = null
        }

        val stack = _navStack.value.toMutableList()
        if (stack.lastOrNull() != route) {
            stack.add(route)
            _navStack.value = stack
        }
        processExpiredLots()
    }

    fun navigateBack(): Boolean {
        val cur = currentRoute
        // First handle sub-screen depth inside the active route
        when (cur) {
            AppRoute.SETTINGS -> {
                if (_activeSettingsSubPage.value != null) {
                    _activeSettingsSubPage.value = null
                    return true
                }
            }
            AppRoute.CASHBOXES -> {
                if (_activeCashboxId.value != null) {
                    _activeCashboxId.value = null
                    return true
                }
            }
            AppRoute.ITEMS -> {
                if (_activeItemGroupId.value != null) {
                    _activeItemGroupId.value = null
                    return true
                }
            }
            AppRoute.EXPENSES -> {
                if (_activeExpenseAccountId.value != null) {
                    _activeExpenseAccountId.value = null
                    return true
                }
            }
            AppRoute.SUPPLIERS -> {
                if (_activeSupplierId.value != null) {
                    _activeSupplierId.value = null
                    return true
                }
                if (_activeSupplierFolderId.value != null) {
                    _activeSupplierFolderId.value = null
                    return true
                }
            }
            AppRoute.CUSTOMERS -> {
                if (_activeCustomerId.value != null) {
                    _activeCustomerId.value = null
                    return true
                }
                if (_activeCustomerFolderId.value != null) {
                    _activeCustomerFolderId.value = null
                    return true
                }
            }
            else -> {}
        }

        val stack = _navStack.value.toMutableList()
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            _navStack.value = stack
            return true
        }
        return false
    }

    fun openSettingsSubPage(key: String?) {
        _activeSettingsSubPage.value = key
    }

    fun setActiveCashbox(id: Long?) {
        _activeCashboxId.value = id
    }

    fun setActiveItemGroup(id: String?) {
        _activeItemGroupId.value = id
    }

    fun setActiveExpenseAccount(id: Long?) {
        _activeExpenseAccountId.value = id
    }

    fun openAccountFolder(kind: String, folderId: String?) {
        if (kind == "supplier") {
            _activeSupplierFolderId.value = folderId
            _activeSupplierId.value = null
        } else {
            _activeCustomerFolderId.value = folderId
            _activeCustomerId.value = null
        }
    }

    fun openAccountLedger(kind: String, accountId: Long?) {
        if (kind == "supplier") {
            _activeSupplierId.value = accountId
        } else {
            _activeCustomerId.value = accountId
        }
    }

    fun quickOpenAccountForPayment(kind: String, accountId: Long) {
        val targetRoute = if (kind == "supplier") AppRoute.SUPPLIERS else AppRoute.CUSTOMERS
        val folderId = if (kind == "supplier") {
            db.suppliers.find { it.id == accountId }?.folderId ?: db.supplierFolders.firstOrNull()?.id
        } else {
            db.customers.find { it.id == accountId }?.folderId ?: db.customerFolders.firstOrNull()?.id
        }
        navigateTo(targetRoute)
        openAccountFolder(kind, folderId)
        openAccountLedger(kind, accountId)
        _quickPayAccountTrigger.value = kind to accountId
    }

    fun clearQuickPayTrigger() {
        _quickPayAccountTrigger.value = null
    }

    // ========== Movement & Expiry Lots ==========

    private fun addMovement(type: String, itemId: Long, wh: Long, inQty: Double, outQty: Double, note: String) {
        db.movements.add(0, MovementModel(nowTimestamp(), type, itemId, wh, inQty, outQty, note))
    }

    fun processExpiredLots() {
        val today = todayKey()
        var changed = false
        for (p in db.purchases) {
            if (p.expiryDate.isEmpty() || p.expiryDate >= today) continue
            val left = p.remainingQty
            if (left <= 0) continue
            val item = db.items.find { it.id == p.itemId } ?: continue
            val stockInWh = db.qtyInWh(item, p.wh)
            val q = minOf(left, stockInWh)
            if (q <= 0) continue
            val amount = round2(q * p.cost)
            item.stock[p.wh.toString()] = stockInWh - q
            p.remainingQty = left - q
            db.expiryLosses.add(
                ExpiryLossModel(
                    id = "EXP-${p.id}-${System.currentTimeMillis().toString().takeLast(5)}",
                    date = isoDay(p.expiryDate),
                    purchaseId = p.id,
                    itemId = item.id,
                    itemName = item.name,
                    wh = p.wh,
                    qty = q,
                    unitCost = p.cost,
                    amount = amount,
                    ref = p.ref
                )
            )
            addMovement("انتهاء صلاحية", item.id, p.wh, 0.0, q, "بضاعة منتهية - ${p.ref}")
            changed = true
        }
        if (changed) commit()
    }

    private fun consumePurchaseLots(itemId: Long, warehouseId: Long, quantity: Double): List<LotAllocation> {
        var left = quantity
        val allocations = mutableListOf<LotAllocation>()
        val lots = db.purchases
            .filter { it.itemId == itemId && it.wh == warehouseId && it.remainingQty > 0 }
            .sortedBy { it.expiryDate.ifEmpty { "9999-12-31" } }
        for (lot in lots) {
            if (left <= 0) break
            val available = lot.remainingQty
            val take = minOf(available, left)
            lot.remainingQty = available - take
            allocations.add(LotAllocation(lot.id, take))
            left -= take
        }
        return allocations
    }

    private fun restorePurchaseLots(allocations: List<LotAllocation>) {
        for (a in allocations) {
            val lot = db.purchases.find { it.id == a.purchaseId }
            if (lot != null) {
                lot.remainingQty += a.qty
            }
        }
    }

    // ========== POS & Sales ==========

    fun addToCart(itemId: Long, warehouseId: Long) {
        val item = db.items.find { it.id == itemId } ?: return
        val available = db.qtyInWh(item, warehouseId)
        val list = _cart.value.toMutableList()
        val idx = list.indexOfFirst { it.itemId == itemId }
        val nextQty = (if (idx >= 0) list[idx].qty else 0.0) + 1.0
        if (!db.settings.negative && nextQty > available) {
            showToast("الكمية تتجاوز رصيد المخزن")
            return
        }
        if (idx >= 0) {
            list[idx] = list[idx].copy(qty = nextQty)
        } else {
            list.add(CartItem(item.id, item.name, 1.0, item.price, item.cost, item.unit))
        }
        _cart.value = list
    }

    fun addBarcodeOrSearchToCart(query: String, warehouseId: Long): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return false
        val exact = db.items.find { it.barcode.trim().equals(q, ignoreCase = true) }
        if (exact != null) {
            val avail = db.qtyInWh(exact, warehouseId)
            val inCart = _cart.value.find { it.itemId == exact.id }?.qty ?: 0.0
            if (!db.settings.negative && avail <= inCart) {
                showToast("لا توجد كمية متاحة إضافية من ${exact.name}")
                return false
            }
            addToCart(exact.id, warehouseId)
            showToast("تمت إضافة ${exact.name}")
            return true
        }
        val matches = db.items.filter {
            it.name.contains(q, ignoreCase = true) && (db.settings.negative || db.qtyInWh(it, warehouseId) > 0)
        }
        if (matches.size == 1) {
            addToCart(matches[0].id, warehouseId)
            showToast("تمت إضافة ${matches[0].name}")
            return true
        } else if (matches.size > 1) {
            showToast("توجد عدة نتائج؛ اختر الصنف من القائمة")
        } else {
            showToast("لم يتم العثور على صنف بهذا الاسم أو الباركود")
        }
        return false
    }

    fun updateCartQty(itemId: Long, delta: Double, warehouseId: Long) {
        val item = db.items.find { it.id == itemId } ?: return
        val avail = db.qtyInWh(item, warehouseId)
        val list = _cart.value.toMutableList()
        val idx = list.indexOfFirst { it.itemId == itemId }
        if (idx < 0) return
        val newQty = list[idx].qty + delta
        if (newQty <= 0) {
            list.removeAt(idx)
        } else {
            if (delta > 0 && !db.settings.negative && newQty > avail) {
                showToast("المخزون لا يكفي")
                return
            }
            list[idx] = list[idx].copy(qty = newQty)
        }
        _cart.value = list
    }

    fun removeFromCart(itemId: Long) {
        _cart.value = _cart.value.filterNot { it.itemId == itemId }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun completeSale(
        warehouseId: Long,
        customerId: Long,
        cashboxId: Long,
        payType: String, // "cash", "partial", "credit"
        discount: Double,
        paidCurrency: String,
        paidEnteredInput: Double
    ): SaleModel? {
        val currentCart = _cart.value
        if (currentCart.isEmpty()) {
            showToast("السلة فارغة")
            return null
        }
        val subtotal = currentCart.sumOf { it.qty * it.price }
        val disc = maxOf(0.0, discount)
        val total = maxOf(0.0, subtotal - disc)
        val baseCurrency = db.settings.currency
        val isBaseCur = paidCurrency == baseCurrency
        val paidEntered = when {
            payType == "credit" -> 0.0
            payType == "cash" && isBaseCur -> total
            else -> maxOf(0.0, paidEnteredInput)
        }
        val exchangeRate = db.currencyRate(paidCurrency)
        val paidBase = paidEntered * exchangeRate
        val change = maxOf(0.0, paidBase - total)
        val collected = minOf(total, paidBase)

        if (paidBase < 0) {
            showToast("تحقق من المبلغ المدفوع")
            return null
        }
        if (payType == "cash" && !isBaseCur && paidEntered <= 0) {
            showToast("أدخل المبلغ المدفوع بهذه العملة")
            return null
        }
        if (payType == "partial" && paidBase <= 0) {
            showToast("أدخل المبلغ المدفوع")
            return null
        }
        val cust = db.customers.find { it.id == customerId } ?: db.customers.firstOrNull()
        if (cust == null) {
            showToast("اختر العميل")
            return null
        }
        if (payType == "credit" && cust.id == 1L) {
            showToast("اختر عميلاً للفاتورة الآجلة")
            return null
        }
        for (r in currentCart) {
            val item = db.items.find { it.id == r.itemId } ?: continue
            if (!db.settings.negative && r.qty > db.qtyInWh(item, warehouseId)) {
                showToast("المخزون لا يكفي للصنف ${item.name}")
                return null
            }
        }

        val saleId = "INV-${System.currentTimeMillis().toString().takeLast(8)}"
        val dateStr = nowTimestamp()
        val keyStr = todayKey()
        val lines = currentCart.mapNotNull { r ->
            val item = db.items.find { it.id == r.itemId } ?: return@mapNotNull null
            val alloc = consumePurchaseLots(item.id, warehouseId, r.qty)
            item.stock[warehouseId.toString()] = db.qtyInWh(item, warehouseId) - r.qty
            addMovement("بيع", item.id, warehouseId, 0.0, r.qty, saleId)
            SaleItem(item.id, item.name, r.qty, item.price, item.cost, r.qty * item.price, alloc)
        }
        val totalCost = lines.sumOf { it.cost * it.qty }
        val due = maxOf(0.0, total - collected)
        val sale = SaleModel(
            id = saleId,
            date = dateStr,
            key = keyStr,
            customerId = cust.id,
            customer = cust.name,
            warehouse = warehouseId,
            items = lines,
            subtotal = subtotal,
            discount = disc,
            total = total,
            paid = collected,
            due = due,
            paidEntered = paidEntered,
            paidCurrency = paidCurrency,
            exchangeRate = exchangeRate,
            change = change,
            cost = totalCost,
            profit = total - totalCost,
            status = "مكتملة"
        )

        cust.balance += due
        cust.transactions.add(
            AccountTransaction(
                date = keyStr,
                type = "فاتورة بيع",
                ref = saleId,
                note = "إجمالي ${formatMoney(total, baseCurrency)} - المدفوع ${formatMoney(collected, baseCurrency)}",
                debit = due,
                credit = 0.0,
                balance = cust.balance
            )
        )
        db.sales.add(sale)

        if (!isBaseCur && paidEntered > 0) {
            val lot = db.currencyLotsFor(cashboxId, paidCurrency)
            val costRate = if (lot.units > 0) lot.rate else exchangeRate
            val units = paidEntered
            val book = units * costRate
            val g = round2(units * (exchangeRate - costRate))
            db.cash.add(
                CashTransaction(
                    date = dateStr,
                    type = "قبض عملة بالكاشير",
                    ref = "${formatNum(units, 4)} $paidCurrency × $exchangeRate - فاتورة $saleId",
                    amount = book,
                    boxId = cashboxId,
                    currency = paidCurrency,
                    units = units,
                    cost = book,
                    saleRate = exchangeRate,
                    invoiceId = saleId
                )
            )
            if (g != 0.0) {
                db.cash.add(
                    CashTransaction(
                        date = dateStr,
                        type = if (g > 0) "فارق صرف لكم" else "فارق صرف عليكم",
                        ref = "فاتورة $saleId",
                        amount = g,
                        boxId = cashboxId,
                        currency = baseCurrency,
                        fxCurrency = paidCurrency,
                        invoiceId = saleId
                    )
                )
            }
            if (change > 0) {
                db.cash.add(
                    CashTransaction(
                        date = dateStr,
                        type = "مرتجع زيادة عملة",
                        ref = "مرتجع زيادة عملة على رقم الفاتورة $saleId",
                        amount = -change,
                        boxId = cashboxId,
                        currency = baseCurrency,
                        invoiceId = saleId
                    )
                )
            }
        } else if (collected > 0) {
            db.cash.add(
                CashTransaction(
                    date = dateStr,
                    type = "قبض بيع",
                    ref = saleId,
                    amount = collected,
                    boxId = cashboxId,
                    currency = baseCurrency,
                    invoiceId = saleId
                )
            )
        }

        _cart.value = emptyList()
        commit()
        showToast("تم حفظ الفاتورة $saleId")
        _previewSale.value = sale
        return sale
    }

    fun cancelSale(saleId: String) {
        val s = db.sales.find { it.id == saleId } ?: return
        if (db.salesReturns.any { it.invoiceId == s.id }) {
            showToast("لا يمكن إلغاء فاتورة عليها مرتجع")
            return
        }
        if (s.status == "ملغاة") return
        for (x in s.items) {
            val item = db.items.find { it.id == x.itemId } ?: continue
            item.stock[s.warehouse.toString()] = db.qtyInWh(item, s.warehouse) + x.qty
            restorePurchaseLots(x.lotAllocations)
            addMovement("عكس بيع", item.id, s.warehouse, x.qty, 0.0, "إلغاء ${s.id}")
        }
        val c = db.customers.find { it.id == s.customerId }
        if (c != null) {
            c.balance -= s.due
            c.transactions.add(
                AccountTransaction(
                    date = nowTimestamp(),
                    type = "إلغاء فاتورة",
                    ref = s.id,
                    note = "عكس مديونية الفاتورة الملغاة",
                    debit = 0.0,
                    credit = s.due,
                    balance = c.balance
                )
            )
        }
        s.status = "ملغاة"
        db.cash.filter { it.ref == s.id || it.invoiceId == s.id }.forEach { tx ->
            tx.amount = 0.0
            if (tx.units != null) {
                tx.units = 0.0
                tx.cost = 0.0
            }
        }
        commit()
        showToast("تم إلغاء الفاتورة وعكس المخزون")
    }

    fun saveSalesReturn(
        invoiceId: String,
        returnQtys: Map<Long, Double>,
        method: String, // "cash" or "credit"
        boxId: Long,
        dateStr: String
    ): Boolean {
        val s = db.sales.find { it.id == invoiceId }
        if (s == null || s.status == "ملغاة") {
            showToast("الفاتورة غير صالحة")
            return false
        }
        val lines = s.items.mapNotNull { x ->
            val q = returnQtys[x.itemId] ?: 0.0
            if (q > 0) x to q else null
        }
        if (lines.isEmpty()) {
            showToast("أدخل كمية للإرجاع")
            return false
        }
        for ((x, q) in lines) {
            val avail = x.qty - db.returnedQtyOf(s.id, x.itemId)
            if (q > avail + 1e-9) {
                showToast("الكمية تتجاوز المتاح للإرجاع: ${x.name}")
                return false
            }
        }
        val total = lines.sumOf { (x, q) -> q * x.price }
        val cost = lines.sumOf { (x, q) -> q * x.cost }
        val applied = minOf(total, maxOf(0.0, s.due))
        val cashPart = if (method == "cash") total - applied else 0.0
        if (cashPart > 0 && cashPart > db.baseCashOf(boxId) + 1e-9) {
            showToast("رصيد الصندوق غير كافٍ لصرف المرتجع نقداً")
            return false
        }
        val retId = "RET-${System.currentTimeMillis().toString().takeLast(8)}"
        for ((x, q) in lines) {
            val item = db.items.find { it.id == x.itemId }
            if (item != null) {
                item.stock[s.warehouse.toString()] = db.qtyInWh(item, s.warehouse) + q
                addMovement("مرتجع بيع", item.id, s.warehouse, q, 0.0, "$retId - ${s.id}")
            }
            for (a in x.lotAllocations) {
                val lot = db.purchases.find { it.id == a.purchaseId }
                if (lot != null && x.qty > 0) {
                    lot.remainingQty += a.qty * q / x.qty
                }
            }
        }
        val cust = db.customers.find { it.id == s.customerId }
        if (cust != null) {
            cust.balance -= total
            cust.transactions.add(
                AccountTransaction(
                    date = dateStr,
                    type = "مرتجع مبيعات",
                    ref = retId,
                    note = "مرتجع من فاتورة ${s.id}",
                    debit = 0.0,
                    credit = total,
                    balance = cust.balance
                )
            )
            if (cashPart > 0) {
                cust.balance += cashPart
                val bName = db.cashboxes.find { it.id == boxId }?.name ?: ""
                cust.transactions.add(
                    AccountTransaction(
                        date = dateStr,
                        type = "صرف مرتجع نقداً",
                        ref = retId,
                        note = "من $bName",
                        debit = cashPart,
                        credit = 0.0,
                        balance = cust.balance
                    )
                )
            }
        }
        if (cashPart > 0) {
            db.cash.add(
                CashTransaction(
                    date = dateStr,
                    type = "مرتجع مبيعات",
                    ref = "$retId - فاتورة ${s.id}",
                    amount = -cashPart,
                    boxId = boxId,
                    currency = db.settings.currency
                )
            )
        }
        s.due = maxOf(0.0, s.due - applied)
        db.salesReturns.add(
            SaleReturnModel(
                id = retId,
                date = dateStr,
                invoiceId = s.id,
                customerId = s.customerId,
                customer = s.customer,
                warehouse = s.warehouse,
                items = lines.map { (x, q) -> SaleReturnItem(x.itemId, x.name, q, x.price, x.cost, q * x.price) },
                total = total,
                cost = cost,
                method = method,
                applied = applied,
                cashPart = cashPart,
                boxId = if (cashPart > 0) boxId else null
            )
        )
        commit()
        showToast("تم حفظ الفاتورة المرتجعة $retId")
        return true
    }

    // ========== Items & Groups & Barcode ==========

    fun addItemGroup(name: String, unit: String): Boolean {
        val n = name.trim()
        val u = unit.trim()
        if (n.isEmpty()) {
            showToast("أدخل اسم المجموعة")
            return false
        }
        if (db.itemGroups.any { it.name.equals(n, ignoreCase = true) }) {
            showToast("هذه المجموعة موجودة بالفعل")
            return false
        }
        db.itemGroups.add(ItemGroup("grp-${System.currentTimeMillis()}", n, u.ifEmpty { "حبة" }))
        commit()
        showToast("تمت إضافة المجموعة")
        return true
    }

    fun saveItem(
        editId: Long?,
        name: String,
        barcode: String,
        category: String,
        unit: String,
        cost: Double,
        margin: Double,
        openingQty: Double,
        minStock: Double
    ): Boolean {
        val n = name.trim()
        if (n.isEmpty()) {
            showToast("أدخل اسم الصنف")
            return false
        }
        val cat = category.trim().ifEmpty { "عام" }
        val u = unit.trim().ifEmpty { "حبة" }
        val price = calcSalePrice(cost, margin)
        if (editId != null && editId != 0L) {
            val item = db.items.find { it.id == editId } ?: return false
            item.name = n
            item.barcode = barcode.trim()
            item.category = cat
            item.unit = u
            item.cost = cost
            item.margin = margin
            item.price = price
            item.min = minStock
        } else {
            val newId = System.currentTimeMillis()
            val mainWhId = db.warehouses.firstOrNull()?.id ?: 1L
            val newItem = ItemModel(
                id = newId,
                name = n,
                barcode = barcode.trim(),
                category = cat,
                unit = u,
                cost = cost,
                margin = margin,
                price = price,
                min = minStock,
                stock = mutableMapOf(mainWhId.toString() to openingQty)
            )
            db.items.add(newItem)
            if (openingQty != 0.0) {
                addMovement("رصيد افتتاحي", newId, mainWhId, openingQty, 0.0, "إضافة صنف")
            }
        }
        commit()
        showToast("تم حفظ الصنف")
        return true
    }

    fun ensureItemBarcode(itemId: Long): String {
        val item = db.items.find { it.id == itemId } ?: return ""
        if (item.barcode.trim().isEmpty()) {
            var code: String
            var salt = 0
            do {
                code = "29" + (System.currentTimeMillis() + salt).toString().takeLast(11)
                salt++
            } while (db.items.any { it.barcode == code })
            item.barcode = code
            commit()
            showToast("تم إنشاء باركود تلقائي للصنف وحفظه")
        }
        return item.barcode.trim()
    }

    // ========== Warehouses, Transfers & Stock ==========

    fun addWarehouse(name: String, location: String): Boolean {
        val n = name.trim()
        if (n.isEmpty()) {
            showToast("أدخل اسم المخزن")
            return false
        }
        if (db.warehouses.any { it.name.trim().equals(n, ignoreCase = true) }) {
            showToast("هذا المخزن موجود مسبقاً")
            return false
        }
        var id = System.currentTimeMillis()
        while (db.warehouses.any { it.id == id }) id++
        db.warehouses.add(WarehouseItem(id, n, location.trim()))
        commit()
        showToast("تم إنشاء المخزن وحفظه بنجاح")
        return true
    }

    fun renameWarehouse(id: Long, newName: String) {
        val n = newName.trim()
        if (n.isEmpty()) return
        db.warehouses.find { it.id == id }?.name = n
        commit()
        showToast("تم تعديل اسم المخزن")
    }

    fun makeTransfer(fromWh: Long, toWh: Long, itemId: Long, qty: Double): Boolean {
        if (fromWh == toWh) {
            showToast("اختر مخزنين مختلفين")
            return false
        }
        if (qty <= 0) {
            showToast("أدخل كمية صحيحة")
            return false
        }
        val item = db.items.find { it.id == itemId } ?: return false
        val avail = db.qtyInWh(item, fromWh)
        if (qty > avail) {
            showToast("الرصيد غير كافٍ في المخزن المصدر")
            return false
        }
        item.stock[fromWh.toString()] = avail - qty
        item.stock[toWh.toString()] = db.qtyInWh(item, toWh) + qty
        db.transfers.add(TransferModel(nowTimestamp(), itemId, fromWh, toWh, qty))
        addMovement("تحويل صادر", itemId, fromWh, 0.0, qty, "إلى ${db.whName(toWh)}")
        addMovement("تحويل وارد", itemId, toWh, qty, 0.0, "من ${db.whName(fromWh)}")
        commit()
        showToast("تم التحويل بنجاح")
        return true
    }

    fun adjustStock(whId: Long, itemId: Long, actual: Double): Boolean {
        if (actual < 0) {
            showToast("أدخل رصيداً صحيحاً")
            return false
        }
        val item = db.items.find { it.id == itemId } ?: return false
        val old = db.qtyInWh(item, whId)
        val diff = actual - old
        item.stock[whId.toString()] = actual
        if (diff > 0) addMovement("تسوية واردة", itemId, whId, diff, 0.0, "جرد مخزني")
        if (diff < 0) addMovement("تسوية منصرفة", itemId, whId, 0.0, -diff, "جرد مخزني")
        commit()
        showToast("تم حفظ نتيجة الجرد")
        return true
    }

    // ========== Purchases & Purchase Returns ==========

    fun addPurchaseLine(itemId: Long, qty: Double, cost: Double, expiryDate: String, invoiceDate: String): Boolean {
        val item = db.items.find { it.id == itemId }
        if (item == null) {
            showToast("اختر الصنف")
            return false
        }
        if (qty <= 0 || cost < 0) {
            showToast("تحقق من الكمية وتكلفة الوحدة")
            return false
        }
        val effInvDate = invoiceDate.ifEmpty { todayKey() }
        if (expiryDate.isNotEmpty() && expiryDate < effInvDate) {
            showToast("تاريخ الانتهاء لا يمكن أن يسبق تاريخ فاتورة الشراء")
            return false
        }
        val list = _purchaseDraft.value.toMutableList()
        list.add(PurchaseDraftLine(itemId, qty, cost, expiryDate, qty * cost))
        _purchaseDraft.value = list
        showToast("تمت إضافة الصنف إلى الفاتورة")
        return true
    }

    fun removePurchaseLine(index: Int) {
        val list = _purchaseDraft.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _purchaseDraft.value = list
        }
    }

    fun clearPurchaseDraft() {
        _purchaseDraft.value = emptyList()
    }

    fun addFxPaymentLine(currency: String, units: Double, sellRate: Double): Boolean {
        if (currency.isEmpty()) {
            showToast("لا توجد عملة أجنبية مسجلة في الإعدادات")
            return false
        }
        if (units <= 0 || sellRate <= 0) {
            showToast("أدخل الكمية وسعر البيع")
            return false
        }
        val list = _fxPaymentLines.value.toMutableList()
        list.add(FxDraftLine(currency, units, sellRate))
        _fxPaymentLines.value = list
        return true
    }

    fun removeFxPaymentLine(index: Int) {
        val list = _fxPaymentLines.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _fxPaymentLines.value = list
        }
    }

    fun completePurchase(
        invoiceDateInput: String,
        warehouseId: Long,
        supplierId: Long?,
        refInput: String,
        cashPaid: Double,
        boxId: Long
    ): Boolean {
        val draft = _purchaseDraft.value
        if (draft.isEmpty()) {
            showToast("أضف صنفاً واحداً على الأقل إلى الفاتورة")
            return false
        }
        if (db.warehouses.none { it.id == warehouseId }) {
            showToast("اختر المخزن")
            return false
        }
        val invoiceDate = invoiceDateInput.ifEmpty { todayKey() }
        val supplier = supplierId?.let { id -> db.suppliers.find { it.id == id } }
        if (supplierId != null && supplierId != 0L && supplier == null) {
            showToast("المورد المحدد غير موجود")
            return false
        }
        if (draft.any { it.expiryDate.isNotEmpty() && it.expiryDate < invoiceDate }) {
            showToast("يوجد تاريخ انتهاء يسبق تاريخ الفاتورة")
            return false
        }
        val invoiceTotal = draft.sumOf { it.total }
        if (cashPaid < 0) {
            showToast("تحقق من المبلغ المدفوع")
            return false
        }
        val box = db.cashboxes.find { it.id == boxId }
        val fxSim = db.simulateFxLines(boxId, _fxPaymentLines.value)
        val shortfallLine = fxSim.find { it.shortfall }
        if (shortfallLine != null) {
            showToast("رصيد العملة في الصندوق غير كافٍ: ${shortfallLine.currency}")
            return false
        }
        val fxTot = fxSim.sumOf { it.baseValue }
        val paid = cashPaid + fxTot
        if (paid > invoiceTotal + 0.005) {
            showToast("إجمالي المدفوع يتجاوز إجمالي الفاتورة")
            return false
        }
        val due = maxOf(0.0, invoiceTotal - paid)
        if ((cashPaid > 0 || fxSim.isNotEmpty()) && box == null) {
            showToast("اختر الصندوق")
            return false
        }
        if (due > 0 && supplier == null) {
            showToast("اختر المورد حتى يتم تسجيل المبلغ المتبقي ديناً في حسابه")
            return false
        }
        val ref = refInput.trim().ifEmpty { "PUR-${System.currentTimeMillis().toString().takeLast(8)}" }
        val baseCurrency = db.settings.currency

        draft.forEachIndexed { idx, x ->
            val item = db.items.find { it.id == x.itemId } ?: return@forEachIndexed
            item.stock[warehouseId.toString()] = db.qtyInWh(item, warehouseId) + x.qty
            item.cost = x.cost
            item.price = calcSalePrice(item.cost, item.margin)
            db.purchases.add(
                PurchaseModel(
                    id = System.currentTimeMillis() + idx,
                    date = invoiceDate,
                    ref = ref,
                    itemId = item.id,
                    wh = warehouseId,
                    qty = x.qty,
                    cost = x.cost,
                    total = x.total,
                    supplierId = supplier?.id,
                    expiryDate = x.expiryDate,
                    remainingQty = x.qty,
                    invoiceTotal = invoiceTotal,
                    paidAmount = paid,
                    dueAmount = due,
                    boxId = if (paid > 0) boxId else null
                )
            )
            addMovement(
                "شراء / وارد",
                item.id,
                warehouseId,
                x.qty,
                0.0,
                ref + if (x.expiryDate.isNotEmpty()) " - انتهاء ${x.expiryDate}" else ""
            )
        }

        if (supplier != null) {
            supplier.balance += due
            supplier.transactions.add(
                AccountTransaction(
                    date = invoiceDate,
                    type = "فاتورة شراء",
                    ref = ref,
                    debit = invoiceTotal,
                    credit = paid,
                    balance = supplier.balance,
                    note = if (paid > 0) {
                        "إجمالي الفاتورة ${formatMoney(invoiceTotal, baseCurrency)}، المدفوع ${formatMoney(paid, baseCurrency)}، المتبقي ${formatMoney(due, baseCurrency)}"
                    } else "فاتورة آجلة بالكامل"
                )
            )
        }
        if (cashPaid > 0) {
            db.cash.add(
                CashTransaction(
                    date = invoiceDate,
                    type = "صرف مشتريات",
                    ref = "مدفوع فاتورة شراء $ref" + (supplier?.let { " - ${it.name}" } ?: ""),
                    amount = -cashPaid,
                    boxId = boxId,
                    currency = baseCurrency
                )
            )
        }
        for (l in fxSim) {
            db.cash.add(
                CashTransaction(
                    date = invoiceDate,
                    type = "صرف عملة لسداد مشتريات",
                    ref = "$ref - ${l.currency} ${l.units} × ${l.sellRate}",
                    amount = -l.baseValue,
                    boxId = boxId,
                    currency = l.currency,
                    units = -l.units,
                    cost = l.costOut
                )
            )
            val d = round2(l.gain)
            if (d != 0.0) {
                db.cash.add(
                    CashTransaction(
                        date = invoiceDate,
                        type = if (d > 0) "فارق صرف لكم" else "فارق صرف عليكم",
                        ref = "$ref - ${l.currency}",
                        amount = d,
                        boxId = boxId,
                        currency = baseCurrency,
                        fxCurrency = l.currency
                    )
                )
            }
        }

        _purchaseDraft.value = emptyList()
        _fxPaymentLines.value = emptyList()
        processExpiredLots()
        commit()
        showToast("تم حفظ الفاتورة وتسجيل حركات الصندوق والعملات")
        return true
    }

    fun savePurchaseReturn(
        ref: String,
        returnQtys: Map<Long, Double>,
        method: String, // "cash" or "credit"
        boxId: Long,
        dateStr: String
    ): Boolean {
        val lines = db.purchases.filter { it.ref == ref }
        if (lines.isEmpty()) {
            showToast("فاتورة غير صالحة")
            return false
        }
        val sel = lines.mapNotNull { p ->
            val q = returnQtys[p.id] ?: 0.0
            val item = db.items.find { it.id == p.itemId }
            if (q > 0 && item != null) Triple(p, item, q) else null
        }
        if (sel.isEmpty()) {
            showToast("أدخل كمية للإرجاع")
            return false
        }
        for ((p, item, q) in sel) {
            val avail = minOf(p.remainingQty, db.qtyInWh(item, p.wh))
            if (q > avail + 1e-9) {
                showToast("الكمية تتجاوز المتاح للإرجاع: ${item.name}")
                return false
            }
        }
        val total = sel.sumOf { (p, _, q) -> q * p.cost }
        val supId = lines.firstOrNull()?.supplierId
        val sup = supId?.let { id -> db.suppliers.find { it.id == id } }
        val debtCap = maxOf(0.0, sup?.balance ?: 0.0)
        val dueLeft = db.purchaseDueLeft(ref)
        val applied = if (method == "credit") total else minOf(total, dueLeft, debtCap)
        val cashPart = if (method == "credit") 0.0 else total - applied
        if (cashPart > 0 && db.cashboxes.none { it.id == boxId }) {
            showToast("اختر الصندوق الذي يستلم النقد")
            return false
        }
        val retId = "PRT-${System.currentTimeMillis().toString().takeLast(8)}"
        for ((p, item, q) in sel) {
            p.remainingQty -= q
            item.stock[p.wh.toString()] = db.qtyInWh(item, p.wh) - q
            addMovement("مرتجع شراء", item.id, p.wh, 0.0, q, "$retId - $ref")
        }
        if (sup != null) {
            sup.balance -= applied
            sup.transactions.add(
                AccountTransaction(
                    date = dateStr,
                    type = "مرتجع مشتريات",
                    ref = retId,
                    note = "من فاتورة $ref",
                    debit = applied,
                    credit = 0.0,
                    balance = sup.balance
                )
            )
        }
        if (cashPart > 0) {
            db.cash.add(
                CashTransaction(
                    date = dateStr,
                    type = "مرتجع مشتريات",
                    ref = "$retId - $ref",
                    amount = cashPart,
                    boxId = boxId,
                    currency = db.settings.currency
                )
            )
        }
        db.purchaseReturns.add(
            PurchaseReturnModel(
                id = retId,
                date = dateStr,
                ref = ref,
                supplierId = supId,
                supplier = sup?.name ?: "—",
                items = sel.map { (p, i, q) -> PurchaseReturnItem(i.id, i.name, q, p.cost, q * p.cost) },
                total = total,
                applied = applied,
                cashPart = cashPart,
                method = method,
                boxId = if (cashPart > 0) boxId else null
            )
        )
        commit()
        showToast("تم حفظ مرتجع المشتريات $retId")
        return true
    }

    // ========== Cashboxes & Cash Operations ==========

    fun addCashbox(name: String, opening: Double): Boolean {
        val n = name.trim()
        if (n.isEmpty() || opening < 0) {
            showToast("تحقق من اسم الصندوق والرصيد")
            return false
        }
        db.cashboxes.add(CashboxModel(System.currentTimeMillis(), n, opening))
        commit()
        showToast("تم إنشاء الصندوق")
        return true
    }

    fun renameCashbox(id: Long, newName: String) {
        val n = newName.trim()
        if (n.isEmpty()) return
        db.cashboxes.find { it.id == id }?.name = n
        commit()
        showToast("تم تعديل الصندوق")
    }

    fun addCashReceipt(boxId: Long, amount: Double, note: String): Boolean {
        if (amount <= 0) {
            showToast("أدخل مبلغاً صحيحاً")
            return false
        }
        db.cash.add(
            CashTransaction(
                date = nowTimestamp(),
                type = "سند قبض",
                ref = note.ifBlank { "سند قبض" },
                amount = amount,
                boxId = boxId,
                currency = db.settings.currency
            )
        )
        commit()
        showToast("تم تسجيل سند القبض")
        return true
    }

    fun saveCashboxTransfer(
        srcId: Long,
        dstId: Long,
        dateStr: String,
        amountsByCurrency: Map<String, Double>
    ): Boolean {
        val src = db.cashboxes.find { it.id == srcId }
        val dst = db.cashboxes.find { it.id == dstId }
        if (src == null || dst == null || srcId == dstId) {
            showToast("اختر صندوقاً مختلفاً")
            return false
        }
        val moves = amountsByCurrency.filterValues { it > 0 }
        if (moves.isEmpty()) {
            showToast("أدخل مبلغاً واحداً على الأقل")
            return false
        }
        val base = db.settings.currency
        for ((cur, amt) in moves) {
            val avail = if (cur == base) db.baseCashOf(srcId) else db.unitsOf(srcId, cur)
            if (amt > avail + 1e-9) {
                showToast("الرصيد غير كافٍ: $cur")
                return false
            }
        }
        for ((cur, amt) in moves) {
            if (cur == base) {
                db.cash.add(CashTransaction(dateStr, "ترحيل صادر", "إلى ${dst.name}", -amt, srcId, cur))
                db.cash.add(CashTransaction(dateStr, "ترحيل وارد", "من ${src.name}", amt, dstId, cur))
            } else {
                val lot = db.currencyLotsFor(srcId, cur)
                val cost = lot.rate * amt
                db.cash.add(CashTransaction(dateStr, "ترحيل صادر", "إلى ${dst.name}", -cost, srcId, cur, units = -amt, cost = cost))
                db.cash.add(CashTransaction(dateStr, "ترحيل وارد", "من ${src.name}", cost, dstId, cur, units = amt, cost = cost))
            }
        }
        commit()
        showToast("تم تسجيل الترحيل بين الصندوقين")
        return true
    }

    fun saveCurrencyExchange(
        boxId: Long,
        isSell: Boolean,
        cur: String,
        amount: Double,
        rate: Double,
        dateStr: String
    ): Boolean {
        if (amount <= 0 || rate <= 0) {
            showToast("أدخل المبلغ وسعر الصرف")
            return false
        }
        val base = db.settings.currency
        if (isSell) {
            val lot = db.currencyLotsFor(boxId, cur)
            if (amount > lot.units + 1e-9) {
                showToast("رصيد $cur في الصندوق غير كافٍ")
                return false
            }
            val cost = lot.rate * amount
            val received = amount * rate
            val gain = round2(received - cost)
            db.cash.add(CashTransaction(dateStr, "بيع عملة", "$cur × $rate", -received, boxId, cur, units = -amount, cost = cost))
            db.cash.add(CashTransaction(dateStr, "بيع عملة – مستلم", "$cur × $rate", received, boxId, base))
            if (gain != 0.0) {
                db.cash.add(
                    CashTransaction(
                        date = dateStr,
                        type = if (gain > 0) "فارق صرف لكم" else "فارق صرف عليكم",
                        ref = cur,
                        amount = gain,
                        boxId = boxId,
                        currency = base,
                        fxCurrency = cur
                    )
                )
            }
        } else {
            if (amount > db.baseCashOf(boxId) + 1e-9) {
                showToast("رصيد النقد في الصندوق غير كافٍ")
                return false
            }
            db.cash.add(CashTransaction(dateStr, "شراء عملة – مدفوع", "$cur × $rate", -amount, boxId, base))
            db.cash.add(CashTransaction(dateStr, "شراء عملة – مستلم", "$cur × $rate", amount, boxId, cur, units = amount / rate, cost = amount))
        }
        commit()
        showToast("تم حفظ سند الصرف")
        return true
    }

    fun saveHawala(
        boxId: Long,
        dirIn: Boolean, // true: إرسال (يدخل النقد للصندوق), false: استلام (يخرج النقد)
        accountKey: String, // "c:id" or "s:id"
        dateStr: String,
        sender: String,
        receiver: String,
        refNo: String,
        agent: String,
        fee: Double,
        lines: List<Triple<String, Double, Double>> // (currency, amount, rate)
    ): Boolean {
        val parts = accountKey.split(":")
        if (parts.size != 2) {
            showToast("اختر الحساب")
            return false
        }
        val kind = parts[0]
        val accId = parts[1].toLongOrNull() ?: return false
        val base = db.settings.currency
        val activeLines = lines.filter { it.second > 0 }
        if (activeLines.isEmpty() && fee <= 0) {
            showToast("أدخل مبلغاً")
            return false
        }
        if (!dirIn) {
            for ((cur, amt, _) in activeLines) {
                val avail = if (cur == base) db.baseCashOf(boxId) else db.unitsOf(boxId, cur)
                if (amt > avail + 1e-9) {
                    showToast("رصيد $cur غير كافٍ")
                    return false
                }
            }
        }
        val ref = listOfNotNull(
            refNo.trim().takeIf { it.isNotEmpty() }?.let { "رقم $it" },
            sender.trim().takeIf { it.isNotEmpty() }?.let { "من: $it" },
            receiver.trim().takeIf { it.isNotEmpty() }?.let { "إلى: $it" },
            agent.trim().takeIf { it.isNotEmpty() }?.let { "عبر: $it" }
        ).joinToString(" - ").ifEmpty { "حوالة داخلية" }

        val typeLabel = if (dirIn) "حوالة واردة" else "حوالة صادرة"
        var totalValue = 0.0

        for ((cur, amt, r) in activeLines) {
            if (cur == base) {
                totalValue += amt
                db.cash.add(CashTransaction(dateStr, typeLabel, ref, if (dirIn) amt else -amt, boxId, cur))
            } else {
                val v = amt * r
                totalValue += v
                if (dirIn) {
                    db.cash.add(CashTransaction(dateStr, typeLabel, ref, v, boxId, cur, units = amt, cost = v))
                } else {
                    val lot = db.currencyLotsFor(boxId, cur)
                    val cost = lot.rate * amt
                    val g = round2(v - cost)
                    db.cash.add(CashTransaction(dateStr, typeLabel, ref, -v, boxId, cur, units = -amt, cost = cost))
                    if (g != 0.0) {
                        db.cash.add(
                            CashTransaction(
                                date = dateStr,
                                type = if (g > 0) "فارق صرف لكم" else "فارق صرف عليكم",
                                ref = ref,
                                amount = g,
                                boxId = boxId,
                                currency = base,
                                fxCurrency = cur
                            )
                        )
                    }
                }
            }
        }
        if (fee > 0) {
            db.cash.add(CashTransaction(dateStr, "عمولة حوالة", ref, fee, boxId, base))
        }
        if (totalValue > 0) {
            // Exact formula from HTML line 804: (kind==='c'?1:-1)*(dir==='out'?1:-1)
            val effect = (if (kind == "c") 1.0 else -1.0) * (if (!dirIn) 1.0 else -1.0)
            if (kind == "c") {
                val cust = db.customers.find { it.id == accId }
                if (cust != null) {
                    cust.balance += effect * totalValue
                    cust.transactions.add(
                        AccountTransaction(
                            date = dateStr,
                            type = "حوالة",
                            ref = ref,
                            note = ref,
                            debit = if (effect > 0) totalValue else 0.0,
                            credit = if (effect < 0) totalValue else 0.0,
                            balance = cust.balance
                        )
                    )
                }
            } else {
                val sup = db.suppliers.find { it.id == accId }
                if (sup != null) {
                    sup.balance += effect * totalValue
                    sup.transactions.add(
                        AccountTransaction(
                            date = dateStr,
                            type = "حوالة",
                            ref = ref,
                            note = ref,
                            debit = if (effect > 0) totalValue else 0.0,
                            credit = if (effect < 0) totalValue else 0.0,
                            balance = sup.balance
                        )
                    )
                }
            }
        }
        commit()
        showToast("تم تسجيل الحوالة")
        return true
    }

    // ========== Accounts (Customers & Suppliers) ==========

    fun saveAccountFolder(kind: String, name: String, editId: String? = null): Boolean {
        val n = name.trim()
        if (n.isEmpty()) {
            showToast("اكتب اسم المجلد")
            return false
        }
        val folders = if (kind == "supplier") db.supplierFolders else db.customerFolders
        if (!editId.isNullOrEmpty()) {
            folders.find { it.id == editId }?.name = n
        } else {
            folders.add(AccountFolder("${kind.take(3)}-${System.currentTimeMillis()}", n))
        }
        commit()
        showToast("تم حفظ المجلد")
        return true
    }

    fun saveAccount(
        kind: String,
        editId: Long?,
        name: String,
        phone: String,
        opening: Double,
        creditLimit: Double,
        folderId: String,
        messageMethod: String,
        messageTiming: String
    ): Boolean {
        val n = name.trim()
        if (n.isEmpty() || opening < 0 || creditLimit < 0) {
            showToast("أدخل اسم الحساب وتحقق من المبالغ")
            return false
        }
        if (kind == "supplier") {
            if (editId != null) {
                val a = db.suppliers.find { it.id == editId }
                if (a != null) {
                    a.name = n
                    a.phone = phone.trim()
                    a.creditLimit = creditLimit
                }
            } else {
                val tx = mutableListOf<AccountTransaction>()
                if (opening > 0) {
                    tx.add(AccountTransaction(todayKey(), "رصيد افتتاحي", "افتتاحي", "رصيد افتتاحي", opening, 0.0, opening))
                }
                db.suppliers.add(
                    SupplierModel(
                        id = System.currentTimeMillis(),
                        name = n,
                        phone = phone.trim(),
                        balance = opening,
                        creditLimit = creditLimit,
                        folderId = folderId.ifEmpty { db.supplierFolders.first().id },
                        messageMethod = messageMethod,
                        messageTiming = messageTiming,
                        transactions = tx
                    )
                )
            }
        } else {
            if (editId != null) {
                val a = db.customers.find { it.id == editId }
                if (a != null) {
                    a.name = n
                    a.phone = phone.trim()
                    a.creditLimit = creditLimit
                }
            } else {
                val tx = mutableListOf<AccountTransaction>()
                if (opening > 0) {
                    tx.add(AccountTransaction(todayKey(), "رصيد افتتاحي", "افتتاحي", "رصيد افتتاحي", 0.0, opening, opening))
                }
                db.customers.add(
                    CustomerModel(
                        id = System.currentTimeMillis(),
                        name = n,
                        phone = phone.trim(),
                        balance = opening,
                        creditLimit = creditLimit,
                        folderId = folderId.ifEmpty { db.customerFolders.first().id },
                        messageMethod = messageMethod,
                        messageTiming = messageTiming,
                        transactions = tx
                    )
                )
            }
        }
        commit()
        showToast("تم حفظ الحساب")
        return true
    }

    fun saveAccountTransaction(
        kind: String,
        accountId: Long,
        type: String, // "debit" or "credit"
        amount: Double,
        dateStr: String,
        boxId: Long,
        note: String
    ): Boolean {
        if (amount <= 0 || dateStr.isEmpty()) {
            showToast("أدخل مبلغاً وتاريخاً صحيحين")
            return false
        }
        val debit = if (type == "debit") amount else 0.0
        val credit = if (type == "credit") amount else 0.0
        if (type == "credit") {
            if (db.cashboxes.none { it.id == boxId }) {
                showToast("اختر الصندوق")
                return false
            }
            if (kind == "supplier" && amount > db.cashboxBalance(boxId)) {
                showToast("رصيد الصندوق غير كافٍ للسداد")
                return false
            }
        }
        if (kind == "supplier") {
            val a = db.suppliers.find { it.id == accountId } ?: return false
            a.balance = a.balance + debit - credit
            if (type == "credit") {
                db.cash.add(
                    CashTransaction(
                        date = dateStr,
                        type = "صرف",
                        ref = "سداد للمورد ${a.name}" + if (note.isNotBlank()) " - $note" else "",
                        amount = -amount,
                        boxId = boxId,
                        currency = db.settings.currency
                    )
                )
                db.supplierPayments.add(
                    SupplierPaymentModel(dateStr, "SUP-PAY-${System.currentTimeMillis().toString().takeLast(6)}", accountId, amount, boxId, note)
                )
            }
            a.transactions.add(
                AccountTransaction(
                    date = dateStr,
                    type = if (type == "debit") "مديونية" else "تسديد",
                    note = note.ifBlank { "معاملة حساب" },
                    debit = debit,
                    credit = credit,
                    balance = a.balance
                )
            )
        } else {
            val a = db.customers.find { it.id == accountId } ?: return false
            a.balance = a.balance + debit - credit
            if (type == "credit") {
                db.cash.add(
                    CashTransaction(
                        date = dateStr,
                        type = "قبض",
                        ref = "تحصيل من العميل ${a.name}" + if (note.isNotBlank()) " - $note" else "",
                        amount = amount,
                        boxId = boxId,
                        currency = db.settings.currency
                    )
                )
            }
            a.transactions.add(
                AccountTransaction(
                    date = dateStr,
                    type = if (type == "debit") "مديونية" else "تسديد",
                    note = note.ifBlank { "معاملة حساب" },
                    debit = debit,
                    credit = credit,
                    balance = a.balance
                )
            )
        }
        commit()
        showToast("تم تسجيل المعاملة وتحديث الرصيد")
        return true
    }

    // ========== Operating Expenses ==========

    fun saveExpenseAccount(name: String, editId: Long? = null): Boolean {
        val n = name.trim()
        if (n.isEmpty()) {
            showToast("أدخل اسم الحساب")
            return false
        }
        if (editId != null) {
            val a = db.expenseAccounts.find { it.id == editId } ?: return false
            if (a.fixed != null) {
                showToast("حساب ثابت لا يمكن تعديله")
                return false
            }
            a.name = n
        } else {
            db.expenseAccounts.add(ExpenseAccountModel(System.currentTimeMillis(), n))
        }
        commit()
        showToast("تم حفظ حساب المصروفات")
        return true
    }

    fun saveOperatingExpense(
        accountId: Long,
        dateStr: String,
        timeStr: String,
        amount: Double,
        boxId: Long,
        beneficiary: String,
        ref: String,
        note: String
    ): Boolean {
        val acct = db.expenseAccounts.find { it.id == accountId }
        val box = db.cashboxes.find { it.id == boxId }
        if (acct == null || acct.fixed != null || dateStr.isEmpty() || amount <= 0 || box == null) {
            showToast("أدخل التاريخ والمبلغ واختر الصندوق والحساب")
            return false
        }
        if (amount > db.cashboxBalance(boxId)) {
            showToast("رصيد الصندوق غير كافٍ")
            return false
        }
        val expId = "EXP-${System.currentTimeMillis().toString().takeLast(8)}"
        db.operatingExpenses.add(
            ExpenseModel(
                id = expId,
                date = dateStr,
                time = timeStr,
                category = acct.name,
                accountId = accountId,
                amount = amount,
                boxId = boxId,
                beneficiary = beneficiary.trim(),
                ref = ref.trim(),
                note = note.trim()
            )
        )
        val cashDate = "${isoDay(dateStr)} $timeStr".trim()
        db.cash.add(
            CashTransaction(
                date = cashDate,
                type = "مصروف تشغيلي",
                ref = "$expId - ${acct.name}" + if (beneficiary.isNotBlank()) " - ${beneficiary.trim()}" else "",
                amount = -amount,
                boxId = boxId,
                currency = db.settings.currency,
                expenseId = expId
            )
        )
        commit()
        showToast("تم حفظ المصروف وخصمه من الصندوق")
        return true
    }

    // ========== Settings ==========

    fun updateProfileSettings(store: String, owner: String, phone: String, address: String, email: String) {
        db.settings.store = store.trim().ifEmpty { db.settings.store }
        db.settings.owner = owner.trim()
        db.settings.phone = phone.trim()
        db.settings.address = address.trim()
        db.settings.email = email.trim()
        commit()
        showToast("تم حفظ الملف الشخصي")
    }

    fun setBaseCurrency(newBase: String) {
        val target = db.currencies.find { it.name == newBase } ?: return
        val factor = if (target.rate > 0) target.rate else 1.0
        db.currencies.forEach { c ->
            c.rate = if (c.name == newBase) 1.0 else c.rate / factor
        }
        db.settings.currency = newBase
        commit()
        showToast("تم تحديث العملة الأساسية")
    }

    fun addCurrency(name: String, rate: Double): Boolean {
        val n = name.trim()
        if (n.isEmpty() || rate <= 0) {
            showToast("أدخل اسم العملة وسعر صرف صحيحاً")
            return false
        }
        if (db.currencies.any { it.name == n }) {
            showToast("العملة موجودة مسبقاً")
            return false
        }
        db.currencies.add(CurrencyItem(n, rate))
        commit()
        showToast("تمت إضافة العملة")
        return true
    }

    fun editCurrencyRate(name: String, rate: Double): Boolean {
        if (rate <= 0) {
            showToast("سعر الصرف غير صحيح")
            return false
        }
        db.currencies.find { it.name == name }?.rate = rate
        commit()
        showToast("تم تحديث سعر الصرف")
        return true
    }

    fun deleteCurrency(name: String): Boolean {
        if (name == db.settings.currency) {
            showToast("لا يمكن حذف عملة التطبيق الأساسية")
            return false
        }
        db.currencies.removeAll { it.name == name }
        commit()
        showToast("تم حذف العملة")
        return true
    }

    fun addMeasureUnit(unit: String): Boolean {
        val u = unit.trim()
        if (u.isEmpty()) return false
        if (db.measureUnits.any { it.equals(u, ignoreCase = true) }) {
            showToast("وحدة القياس موجودة بالفعل")
            return false
        }
        db.measureUnits.add(u)
        commit()
        showToast("تمت إضافة الوحدة")
        return true
    }

    fun removeMeasureUnit(unit: String): Boolean {
        if (db.items.any { it.unit == unit } || db.itemGroups.any { it.unit == unit }) {
            showToast("لا يمكن حذف وحدة مستخدمة في الأصناف أو المجموعات")
            return false
        }
        db.measureUnits.remove(unit)
        commit()
        showToast("تم حذف الوحدة")
        return true
    }

    fun updateAppearanceSettings(language: String, themeColor: String, darkMode: Boolean, compactUi: Boolean) {
        db.settings.language = language
        db.settings.themeColor = themeColor
        db.settings.darkMode = darkMode
        db.settings.compactUi = compactUi
        commit()
        showToast("تم تطبيق اللون واللغة والمظهر")
    }

    fun updatePrintSettings(paper: String, orientation: String, header: Boolean, printDate: Boolean) {
        db.settings.printPaper = paper
        db.settings.printOrientation = orientation
        db.settings.printStoreHeader = header
        db.settings.printDate = printDate
        commit()
        showToast("تم حفظ إعدادات الطباعة")
    }

    fun updateMessageSettings(waPhone: String, sendInv: Boolean, sendPay: Boolean) {
        db.settings.waPhone = waPhone.trim()
        db.settings.sendInvoiceWhatsApp = sendInv
        db.settings.sendPaymentWhatsApp = sendPay
        commit()
        showToast("تم حفظ إعدادات الرسائل")
    }

    fun updateAppLockSettings(enabled: Boolean, pin: String) {
        db.settings.appLockEnabled = enabled
        if (pin.length >= 4) db.settings.appPin = pin
        commit()
        showToast(if (enabled) "تم تفعيل قفل التطبيق" else "تم إيقاف قفل التطبيق")
    }

    fun updateAiSettings(aiEnabled: Boolean, lowStock: Boolean, expiry: Boolean, profit: Boolean) {
        db.settings.aiEnabled = aiEnabled
        db.settings.lowStockAlerts = lowStock
        db.settings.expiryAlerts = expiry
        db.settings.profitAlerts = profit
        commit()
        showToast("تم حفظ إعدادات التنبيهات")
    }

    fun updateSupportPhone(phone: String) {
        db.settings.supportPhone = phone.filter { it.isDigit() }
        commit()
        showToast("تم حفظ الرقم")
    }

    fun exportBackupJson(): String = repository.toJson(db)

    fun importBackupJson(json: String): Boolean {
        val loaded = repository.fromJson(json) ?: run {
            showToast("ملف النسخة الاحتياطية غير صالح")
            return false
        }
        repository.save(loaded)
        _uiState.value = StoreUiState(loaded, _uiState.value.version + 1L)
        showToast("تمت استعادة البيانات بنجاح")
        return true
    }

    fun deleteAllData() {
        val fresh = repository.deleteAllAndReset()
        _cart.value = emptyList()
        _purchaseDraft.value = emptyList()
        _fxPaymentLines.value = emptyList()
        _uiState.value = StoreUiState(fresh, _uiState.value.version + 1L)
        showToast("تم حذف جميع بيانات المتجر وإعادة التهيئة")
    }
}
