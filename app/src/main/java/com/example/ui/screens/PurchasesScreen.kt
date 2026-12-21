package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.HintBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.StoreDropdown
import com.example.ui.components.StorePanel
import com.example.ui.theme.*
import com.example.viewmodel.StoreViewModel
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

@Composable
fun PurchasesScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val draft by viewModel.purchaseDraft.collectAsState()
    val fxLines by viewModel.fxPaymentLines.collectAsState()

    val baseCurrency = db.settings.currency
    val foreignList = remember(db.currencies, uiState.version) { db.foreignCurrencies() }

    var invoiceDate by remember { mutableStateOf(viewModel.todayKey()) }
    var selectedWhId by remember(db.warehouses) { mutableStateOf(db.warehouses.firstOrNull()?.id ?: 1L) }
    var selectedSupplierId by remember { mutableStateOf<Long?>(null) }
    var refInput by remember { mutableStateOf("") }

    var lineItemId by remember(db.items) { mutableStateOf(db.items.firstOrNull()?.id ?: 0L) }
    var lineQty by remember { mutableStateOf("1") }
    var lineCost by remember {
        mutableStateOf(db.items.firstOrNull()?.cost?.let { formatNum(it, 2).replace(",", "") } ?: "0")
    }
    var lineExpiry by remember { mutableStateOf("") }

    var selectedFxCurrency by remember(foreignList) {
        mutableStateOf(foreignList.firstOrNull()?.name ?: "")
    }
    var fxUnitsInput by remember { mutableStateOf("") }
    var fxSellRateInput by remember(foreignList) {
        mutableStateOf(foreignList.firstOrNull()?.rate?.toString() ?: "")
    }

    var cashPaidInput by remember { mutableStateOf("0") }
    var selectedBoxId by remember(db.cashboxes) { mutableStateOf(db.cashboxes.firstOrNull()?.id ?: 1L) }

    var showReturnDialog by remember { mutableStateOf(false) }

    val draftTotal = draft.sumOf { it.total }
    val simulatedFx = remember(fxLines, selectedBoxId, uiState.version) {
        db.simulateFxLines(selectedBoxId, fxLines)
    }
    val fxTotalBase = simulatedFx.sumOf { it.baseValue }
    val cashPaid = maxOf(0.0, cashPaidInput.toDoubleOrNull() ?: 0.0)
    val totalPaid = cashPaid + fxTotalBase
    val dueAmount = maxOf(0.0, draftTotal - totalPaid)
    val payStatusText = when {
        totalPaid <= 0.0 -> "غير مدفوعة"
        dueAmount <= 0.0 -> "مدفوعة بالكامل"
        else -> "مدفوعة جزئياً"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            OutlinedButton(
                onClick = { showReturnDialog = true },
                modifier = Modifier.testTag("open_purchase_return_btn")
            ) {
                Text("↩ مرتجع مشتريات", fontSize = 11.sp)
            }
        }

        // Purchase Invoice Form Panel
        StorePanel {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = invoiceDate,
                    onValueChange = { invoiceDate = it },
                    label = { Text("تاريخ فاتورة الشراء", fontSize = 11.sp) },
                    placeholder = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                StoreDropdown(
                    label = "المخزن",
                    items = db.warehouses,
                    selectedItem = db.warehouses.find { it.id == selectedWhId } ?: db.warehouses.firstOrNull(),
                    itemLabel = { it.name },
                    onSelect = { selectedWhId = it.id },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))

            val supplierOptions = remember(db.suppliers, uiState.version) {
                listOf<SupplierModel?>(null) + db.suppliers
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoreDropdown(
                    label = "المورد",
                    items = supplierOptions,
                    selectedItem = supplierOptions.find { it?.id == selectedSupplierId },
                    itemLabel = { it?.name ?: "بدون مورد (شراء نقدي)" },
                    onSelect = { selectedSupplierId = it?.id },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = refInput,
                    onValueChange = { refInput = it },
                    label = { Text("رقم فاتورة المورد", fontSize = 11.sp) },
                    placeholder = { Text("تلقائي إذا فارغ") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))
            HintBanner(
                "أضف جميع الأصناف التابعة لنفس فاتورة المورد قبل الحفظ. يمكن تحديد تاريخ انتهاء مستقل لكل صنف/دفعة. اترك التاريخ فارغاً للأصناف التي لا تنتهي صلاحيتها."
            )
            Spacer(Modifier.height(10.dp))

            // Add Draft Line
            StoreDropdown(
                label = "الصنف",
                items = db.items,
                selectedItem = db.items.find { it.id == lineItemId } ?: db.items.firstOrNull(),
                itemLabel = { "${it.name} (${it.unit})" },
                onSelect = {
                    lineItemId = it.id
                    lineCost = formatNum(it.cost, 2).replace(",", "")
                }
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = lineQty,
                    onValueChange = { lineQty = it },
                    label = { Text("الكمية", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lineCost,
                    onValueChange = { lineCost = it },
                    label = { Text("تكلفة الوحدة", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lineExpiry,
                    onValueChange = { lineExpiry = it },
                    label = { Text("تاريخ الانتهاء", fontSize = 11.sp) },
                    placeholder = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val q = lineQty.toDoubleOrNull() ?: 0.0
                    val c = lineCost.toDoubleOrNull() ?: 0.0
                    if (viewModel.addPurchaseLine(lineItemId, q, c, lineExpiry.trim(), invoiceDate.trim())) {
                        lineQty = "1"
                        lineExpiry = ""
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_purchase_line_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة الصنف إلى الفاتورة")
            }

            Spacer(Modifier.height(10.dp))

            // Draft Table
            if (draft.isEmpty()) {
                Text(
                    "لم تتم إضافة أصناف إلى الفاتورة بعد",
                    color = MutedText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                draft.forEachIndexed { idx, line ->
                    val item = db.items.find { it.id == line.itemId }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${idx + 1}. ${item?.name ?: "—"}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "كمية: ${formatNum(line.qty)} × ${formatMoney(line.cost, baseCurrency)}" +
                                        if (line.expiryDate.isNotEmpty()) " | انتهاء: ${line.expiryDate}" else "",
                                    fontSize = 11.sp,
                                    color = MutedText
                                )
                            }
                            Text(
                                formatMoney(line.total, baseCurrency),
                                fontWeight = FontWeight.ExtraBold,
                                color = NavBlue,
                                fontSize = 13.sp
                            )
                            IconButton(onClick = { viewModel.removePurchaseLine(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = LossRed)
                            }
                        }
                    }
                }
            }

            // Draft Totals Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("عدد الأصناف", fontSize = 13.sp, color = MutedText)
                        Text("${draft.size}", fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("إجمالي فاتورة الشراء", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text(formatMoney(draftTotal, baseCurrency), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = NavBlue)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Multi-currency Payment Panel matching HTML #fffdf7
            StorePanel(
                containerColor = Color(0xFFFFFDF7),
                borderColor = AccountGoldBorder
            ) {
                Text("الدفع بالعملات", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Text(
                    "تُخصم العملة من الصندوق المختار بسعر تكلفة الكاشير (المتوسط المرجح)، ويُحسب فرق الصرف مقارنةً بسعر البيع.",
                    fontSize = 11.sp,
                    color = MutedText
                )
                Spacer(Modifier.height(8.dp))

                if (foreignList.isEmpty()) {
                    Text("لا توجد عملات أجنبية مسجلة في الإعدادات", fontSize = 12.sp, color = MutedText)
                } else {
                    val activeCur = foreignList.find { it.name == selectedFxCurrency } ?: foreignList.first()
                    val lot = remember(selectedBoxId, activeCur.name, uiState.version) {
                        db.currencyLotsFor(selectedBoxId, activeCur.name)
                    }
                    StoreDropdown(
                        label = "العملة",
                        items = foreignList,
                        selectedItem = activeCur,
                        itemLabel = { it.name },
                        onSelect = {
                            selectedFxCurrency = it.name
                            fxSellRateInput = it.rate.toString()
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "رصيد الصندوق: ${formatNum(lot.units, 4)} ${activeCur.name} — سعر الكاشير: ${if (lot.rate > 0) formatNum(lot.rate, 4) else "—"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NavBlueDark
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fxUnitsInput,
                            onValueChange = { fxUnitsInput = it },
                            label = { Text("الكمية (${activeCur.name})", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fxSellRateInput,
                            onValueChange = { fxSellRateInput = it },
                            label = { Text("سعر البيع ($baseCurrency)", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val u = fxUnitsInput.toDoubleOrNull() ?: 0.0
                            val r = fxSellRateInput.toDoubleOrNull() ?: 0.0
                            if (viewModel.addFxPaymentLine(activeCur.name, u, r)) {
                                fxUnitsInput = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("＋ إضافة دفعة عملة")
                    }
                }

                if (simulatedFx.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    simulatedFx.forEachIndexed { idx, sim ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${sim.currency}: ${formatNum(sim.units, 4)} × ${formatNum(sim.sellRate, 4)} = ${formatMoney(sim.baseValue, baseCurrency)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("تكلفة الكاشير: ${formatMoney(sim.costOut, baseCurrency)}", fontSize = 11.sp, color = MutedText)
                                    Text(
                                        (if (sim.gain >= 0) "لكم " else "عليكم ") + formatMoney(abs(sim.gain), baseCurrency),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sim.gain >= 0) ProfitGreen else LossRed
                                    )
                                    if (sim.shortfall) StatusPill("رصيد غير كافٍ", "bad")
                                }
                            }
                            IconButton(onClick = { viewModel.removeFxPaymentLine(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = LossRed)
                            }
                        }
                        HorizontalDivider()
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("إجمالي الدفع بالعملات", fontWeight = FontWeight.Bold)
                        Text(formatMoney(fxTotalBase, baseCurrency), fontWeight = FontWeight.ExtraBold, color = NavBlue)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Cashbox & Cash Paid & Due
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cashPaidInput,
                    onValueChange = { cashPaidInput = it },
                    label = { Text("المبلغ المدفوع ($baseCurrency)", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                StoreDropdown(
                    label = "الصندوق",
                    items = db.cashboxes,
                    selectedItem = db.cashboxes.find { it.id == selectedBoxId } ?: db.cashboxes.firstOrNull(),
                    itemLabel = { it.name },
                    onSelect = { selectedBoxId = it.id },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = formatMoney(dueAmount, baseCurrency),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("المبلغ المتبقي (دين للمورد)", fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = payStatusText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("حالة الفاتورة", fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))
            HintBanner("سيُخصم المبلغ المدفوع من الصندوق المحدد، ويُسجل المتبقي ديناً في حساب المورد. يجب اختيار مورد عند وجود مبلغ متبقٍ.")
            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.clearPurchaseDraft() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("تفريغ الأصناف")
                }
                Button(
                    onClick = {
                        if (viewModel.completePurchase(
                                invoiceDateInput = invoiceDate.trim(),
                                warehouseId = selectedWhId,
                                supplierId = selectedSupplierId,
                                refInput = refInput,
                                cashPaid = cashPaid,
                                boxId = selectedBoxId
                            )
                        ) {
                            refInput = ""
                            cashPaidInput = "0"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("complete_purchase_btn")
                ) {
                    Text("حفظ فاتورة الشراء كاملة", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Purchase History Panel
        StorePanel {
            Text("سجل فواتير المشتريات", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            val recentPurchases = remember(db.purchases, uiState.version) { db.purchases.reversed().take(100) }
            if (recentPurchases.isEmpty()) {
                Text("لا توجد مشتريات", color = MutedText, fontSize = 12.sp)
            } else {
                recentPurchases.forEach { p ->
                    val item = db.items.find { it.id == p.itemId }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item?.name ?: "—"} (${p.ref})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                "${p.date} | ${db.whName(p.wh)} | كمية: ${formatNum(p.qty)} × ${formatMoney(p.cost, baseCurrency)}" +
                                    if (p.expiryDate.isNotEmpty()) " | انتهاء: ${p.expiryDate}" else "",
                                fontSize = 11.sp,
                                color = MutedText
                            )
                        }
                        Text(formatMoney(p.total, baseCurrency), fontWeight = FontWeight.ExtraBold, color = NavBlue, fontSize = 13.sp)
                    }
                    HorizontalDivider()
                }
            }
        }

        // Purchase Returns Panel
        StorePanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مرتجعات المشتريات", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                OutlinedButton(onClick = { showReturnDialog = true }) {
                    Text("↩ مرتجع مشتريات", fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            val rets = remember(db.purchaseReturns, uiState.version) { db.purchaseReturns.reversed() }
            if (rets.isEmpty()) {
                Text("لا توجد مرتجعات مشتريات", color = MutedText, fontSize = 12.sp)
            } else {
                rets.forEach { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${r.id} — فاتورة ${r.ref}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${r.date} | المورد: ${r.supplier} | خصم من الدين: ${formatMoney(r.applied, baseCurrency)}", fontSize = 11.sp, color = MutedText)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatMoney(r.total, baseCurrency), fontWeight = FontWeight.Bold, color = LossRed, fontSize = 13.sp)
                            if (r.cashPart > 0) {
                                Text("نقداً: ${formatMoney(r.cashPart, baseCurrency)}", fontSize = 11.sp, color = ProfitGreen)
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }

        // Expiry Lots Tracking Panel
        StorePanel {
            Text("متابعة تواريخ انتهاء الأصناف", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text("يعرض الدفعات التي لها تاريخ انتهاء وما زالت كميتها متبقية في المخزون.", fontSize = 11.sp, color = MutedText)
            Spacer(Modifier.height(8.dp))
            val today = viewModel.todayKey()
            val expiryLots = remember(db.purchases, uiState.version) {
                db.purchases.filter { it.expiryDate.isNotEmpty() && it.remainingQty > 0 }
                    .sortedBy { it.expiryDate }
            }
            if (expiryLots.isEmpty()) {
                Text("لا توجد دفعات بتاريخ انتهاء مسجلة", color = MutedText, fontSize = 12.sp)
            } else {
                val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
                expiryLots.forEach { lot ->
                    val itemName = db.items.find { it.id == lot.itemId }?.name ?: "—"
                    val daysLeft = remember(lot.expiryDate, today) {
                        runCatching {
                            val d1 = sdf.parse(lot.expiryDate)?.time ?: 0L
                            val d0 = sdf.parse(today)?.time ?: 0L
                            ceil((d1 - d0) / 86400000.0).toInt()
                        }.getOrDefault(999)
                    }
                    val (statusLabel, statusType) = when {
                        daysLeft < 0 -> "منتهي الصلاحية" to "bad"
                        daysLeft == 0 -> "ينتهي اليوم" to "bad"
                        daysLeft <= 30 -> "متبقي $daysLeft يوم" to "warn"
                        else -> "ساري" to "ok"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(itemName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("فاتورة ${lot.ref} | انتهاء: ${lot.expiryDate} | متبقي: ${formatNum(lot.remainingQty)}", fontSize = 11.sp, color = MutedText)
                        }
                        StatusPill(statusLabel, statusType)
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    if (showReturnDialog) {
        PurchaseReturnDialog(
            viewModel = viewModel,
            db = db,
            onDismiss = { showReturnDialog = false }
        )
    }
}

@Composable
fun PurchaseReturnDialog(
    viewModel: StoreViewModel,
    db: StoreDatabase,
    onDismiss: () -> Unit
) {
    val invoices = remember(db.purchases) { db.purchaseInvoices() }
    if (invoices.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("مرتجع مشتريات") },
            text = { Text("لا توجد فواتير شراء للإرجاع") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("حسناً") } }
        )
        return
    }

    var selectedRef by remember { mutableStateOf(invoices.first().ref) }
    var dateStr by remember { mutableStateOf(viewModel.todayKey()) }
    var method by remember { mutableStateOf("cash") } // "cash" or "credit"
    var boxId by remember { mutableStateOf(db.cashboxes.firstOrNull()?.id ?: 1L) }
    val returnQtys = remember(selectedRef) { mutableStateMapOf<Long, String>() }

    val selectedInv = invoices.find { it.ref == selectedRef } ?: invoices.first()
    val lines = selectedInv.lines
    val baseCurrency = db.settings.currency

    val total = lines.sumOf { p ->
        val item = db.items.find { it.id == p.itemId }
        val avail = minOf(p.remainingQty, item?.let { db.qtyInWh(it, p.wh) } ?: 0.0)
        val q = (returnQtys[p.id]?.toDoubleOrNull() ?: 0.0).coerceIn(0.0, maxOf(0.0, avail))
        q * p.cost
    }
    val supId = lines.firstOrNull()?.supplierId
    val sup = supId?.let { id -> db.suppliers.find { it.id == id } }
    val debtCap = maxOf(0.0, sup?.balance ?: 0.0)
    val dueLeft = db.purchaseDueLeft(selectedInv.ref)
    val applied = if (method == "credit") total else minOf(total, dueLeft, debtCap)
    val cashPart = if (method == "credit") 0.0 else total - applied

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مرتجع مشتريات", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = dateStr,
                    onValueChange = { dateStr = it },
                    label = { Text("التاريخ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                StoreDropdown(
                    label = "فاتورة الشراء",
                    items = invoices,
                    selectedItem = selectedInv,
                    itemLabel = { "${it.ref} — ${it.date}" },
                    onSelect = { selectedRef = it.ref }
                )
                StoreDropdown(
                    label = "طريقة الاسترداد",
                    items = listOf("cash" to "نقداً من المورد (بعد خصم الدين)", "credit" to "خصم كامل من رصيد المورد"),
                    selectedItem = if (method == "cash") "cash" to "نقداً من المورد (بعد خصم الدين)" else "credit" to "خصم كامل من رصيد المورد",
                    itemLabel = { it.second },
                    onSelect = { method = it.first }
                )
                StoreDropdown(
                    label = "الصندوق الذي يستلم النقد",
                    items = db.cashboxes,
                    selectedItem = db.cashboxes.find { it.id == boxId } ?: db.cashboxes.firstOrNull(),
                    itemLabel = { it.name },
                    onSelect = { boxId = it.id }
                )

                HorizontalDivider()
                lines.forEach { p ->
                    val item = db.items.find { it.id == p.itemId }
                    val avail = minOf(p.remainingQty, item?.let { db.qtyInWh(it, p.wh) } ?: 0.0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(item?.name ?: "—", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("المتاح: ${formatNum(avail)} | التكلفة: ${formatMoney(p.cost, baseCurrency)}", fontSize = 10.sp, color = MutedText)
                        }
                        OutlinedTextField(
                            value = returnQtys[p.id] ?: "0",
                            onValueChange = { returnQtys[p.id] = it },
                            enabled = avail > 0,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SoftBlueTint, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("قيمة المرتجع: ${formatMoney(total, baseCurrency)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("يُخصم من دين المورد: ${formatMoney(applied, baseCurrency)}", fontSize = 12.sp)
                        Text(
                            if (cashPart > 0) "يُسترد نقداً من المورد إلى الصندوق: ${formatMoney(cashPart, baseCurrency)}"
                            else "لا يوجد استرداد نقدي",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cashPart > 0) ProfitGreen else MutedText
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                onClick = {
                    val map = returnQtys.mapValues { (_, v) -> v.toDoubleOrNull() ?: 0.0 }
                    if (viewModel.savePurchaseReturn(selectedInv.ref, map, method, boxId, dateStr)) {
                        onDismiss()
                    }
                }
            ) {
                Text("حفظ السند")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
