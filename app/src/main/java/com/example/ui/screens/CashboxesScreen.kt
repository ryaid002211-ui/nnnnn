package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.MetricStatCard
import com.example.ui.components.RoyalPageHeader
import com.example.ui.components.StoreDropdown
import com.example.ui.components.StorePanel
import com.example.ui.components.printNativeReport
import com.example.ui.theme.*
import com.example.viewmodel.StoreViewModel
import kotlin.math.abs

@Composable
fun CashboxesScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val activeCashboxId by viewModel.activeCashboxId.collectAsState()
    val activeBox = db.cashboxes.find { it.id == activeCashboxId }

    var showAddModal by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CashboxModel?>(null) }
    var receiptTargetBoxId by remember { mutableStateOf<Long?>(null) }
    var transferTargetBoxId by remember { mutableStateOf<Long?>(null) }
    var exchangeTargetBoxId by remember { mutableStateOf<Long?>(null) }
    var hawalaTargetBoxId by remember { mutableStateOf<Long?>(null) }

    if (activeBox == null) {
        CashboxesListView(
            db = db,
            version = uiState.version,
            onBack = onBack,
            onOpenBox = { viewModel.setActiveCashbox(it.id) },
            onAddBox = { showAddModal = true },
            onRenameBox = { renameTarget = it },
            onHawala = { hawalaTargetBoxId = it.id },
            onReceipt = { receiptTargetBoxId = it.id },
            onTransfer = { transferTargetBoxId = it.id }
        )
    } else {
        CashboxDetailView(
            box = activeBox,
            db = db,
            version = uiState.version,
            onBack = { viewModel.setActiveCashbox(null) },
            onOpenSale = { viewModel.openSaleReceipt(it) },
            onExchange = { exchangeTargetBoxId = activeBox.id },
            onReceipt = { receiptTargetBoxId = activeBox.id },
            onTransfer = { transferTargetBoxId = activeBox.id },
            onHawala = { hawalaTargetBoxId = activeBox.id }
        )
    }

    // Add Cashbox Dialog
    if (showAddModal) {
        var name by remember { mutableStateOf("") }
        var opening by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddModal = false },
            title = { Text("صندوق جديد", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم الصندوق") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opening,
                        onValueChange = { opening = it },
                        label = { Text("الرصيد الافتتاحي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val op = opening.toDoubleOrNull() ?: 0.0
                    if (viewModel.addCashbox(name, op)) {
                        showAddModal = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddModal = false }) { Text("إلغاء") }
            }
        )
    }

    // Rename Cashbox Dialog
    if (renameTarget != null) {
        var newName by remember(renameTarget) { mutableStateOf(renameTarget!!.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("تعديل اسم الصندوق", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("اسم الصندوق") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameCashbox(renameTarget!!.id, newName)
                    renameTarget = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("إلغاء") }
            }
        )
    }

    // Cash Receipt (سند قبض / توريد)
    if (receiptTargetBoxId != null) {
        val box = db.cashboxes.find { it.id == receiptTargetBoxId }
        var amount by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { receiptTargetBoxId = null },
            title = { Text("سند قبض — ${box?.name ?: ""}", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("مبلغ القبض / الإيداع (${db.settings.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("البيان / رقم السند") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (viewModel.addCashReceipt(receiptTargetBoxId!!, amt, note)) {
                            receiptTargetBoxId = null
                        }
                    }
                ) { Text("حفظ السند") }
            },
            dismissButton = {
                TextButton(onClick = { receiptTargetBoxId = null }) { Text("إلغاء") }
            }
        )
    }

    // Transfer Between Cashboxes
    if (transferTargetBoxId != null) {
        TransferCashboxDialog(
            srcBoxId = transferTargetBoxId!!,
            db = db,
            todayKey = viewModel.todayKey(),
            onSave = { dstId, dateStr, amounts ->
                if (viewModel.saveCashboxTransfer(transferTargetBoxId!!, dstId, dateStr, amounts)) {
                    transferTargetBoxId = null
                }
            },
            onDismiss = { transferTargetBoxId = null }
        )
    }

    // Currency Exchange Dialog
    if (exchangeTargetBoxId != null) {
        ExchangeCurrencyDialog(
            boxId = exchangeTargetBoxId!!,
            db = db,
            todayKey = viewModel.todayKey(),
            onToast = { viewModel.showToast(it) },
            onSave = { isSell, cur, amt, rate, dateStr ->
                if (viewModel.saveCurrencyExchange(exchangeTargetBoxId!!, isSell, cur, amt, rate, dateStr)) {
                    exchangeTargetBoxId = null
                }
            },
            onDismiss = { exchangeTargetBoxId = null }
        )
    }

    // Hawala Dialog
    if (hawalaTargetBoxId != null) {
        HawalaDialog(
            boxId = hawalaTargetBoxId!!,
            db = db,
            todayKey = viewModel.todayKey(),
            onToast = { viewModel.showToast(it) },
            onSave = { dirIn, acctKey, dateStr, sender, receiver, refNo, agent, fee, lines ->
                if (viewModel.saveHawala(hawalaTargetBoxId!!, dirIn, acctKey, dateStr, sender, receiver, refNo, agent, fee, lines)) {
                    hawalaTargetBoxId = null
                }
            },
            onDismiss = { hawalaTargetBoxId = null }
        )
    }
}

@Composable
private fun CashboxesListView(
    db: StoreDatabase,
    version: Long,
    onBack: () -> Unit,
    onOpenBox: (CashboxModel) -> Unit,
    onAddBox: () -> Unit,
    onRenameBox: (CashboxModel) -> Unit,
    onHawala: (CashboxModel) -> Unit,
    onReceipt: (CashboxModel) -> Unit,
    onTransfer: (CashboxModel) -> Unit
) {
    val cur = db.settings.currency
    var filterKey by remember { mutableStateOf<String?>(null) } // "owed" | "due" | "balance"

    val fxRows = remember(db.cash, version) { db.cash.filter { it.type.startsWith("فارق صرف") } }
    val fxGain = fxRows.filter { it.amount > 0 }.sumOf { it.amount }
    val fxLoss = -fxRows.filter { it.amount < 0 }.sumOf { it.amount }
    val total = remember(db.cashboxes, db.cash, version) { db.cashboxes.sumOf { db.cashboxBalance(it.id) } }
    val receipts = remember(db.cash, version) { db.cash.filter { it.amount > 0 }.sumOf { it.amount } }
    val payments = remember(db.cash, version) { -db.cash.filter { it.amount < 0 }.sumOf { it.amount } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        RoyalPageHeader(
            title = "الصناديق",
            subtitle = "إدارة الأرصدة والحركات النقدية",
            gradientColors = listOf(AccountBlueStart, AccountBlueEnd),
            onBack = onBack,
            trailingAction = {
                TextButton(
                    onClick = onAddBox,
                    modifier = Modifier.testTag("add_cashbox_btn")
                ) {
                    Text("＋ جديد", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 6 Summary Cards in 2 rows of 3
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricStatCard(
                    label = "عليكم",
                    value = formatMoney(payments, cur),
                    valueColor = LossRed,
                    selected = filterKey == "owed",
                    onClick = { filterKey = if (filterKey == "owed") null else "owed" },
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = "لكم",
                    value = formatMoney(receipts, cur),
                    valueColor = ProfitGreen,
                    selected = filterKey == "due",
                    onClick = { filterKey = if (filterKey == "due") null else "due" },
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = "الباقي",
                    value = formatMoney(total, cur),
                    valueColor = NavBlue,
                    selected = filterKey == "balance",
                    onClick = { filterKey = if (filterKey == "balance") null else "balance" },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricStatCard(
                    label = "صرف العملات لكم",
                    value = formatMoney(fxGain, cur),
                    valueColor = ProfitGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = "صرف العملات عليكم",
                    value = formatMoney(fxLoss, cur),
                    valueColor = LossRed,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = "الناتج الإجمالي للصرف",
                    value = formatMoney(fxGain - fxLoss, cur),
                    valueColor = NavBlueDark,
                    modifier = Modifier.weight(1f)
                )
            }

            // Expandable filter results breakdown
            if (filterKey != null) {
                val filterLabel = when (filterKey) {
                    "owed" -> "عليكم"
                    "due" -> "لكم"
                    else -> "الباقي"
                }
                val color = when (filterKey) {
                    "owed" -> LossRed
                    "due" -> ProfitGreen
                    else -> NavBlue
                }
                StorePanel {
                    Text("نواتج الصناديق: $filterLabel", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    var sum = 0.0
                    db.cashboxes.forEach { b ->
                        val txs = db.cash.filter { it.boxId == b.id }
                        val v = when (filterKey) {
                            "owed" -> -txs.filter { it.amount < 0 }.sumOf { it.amount }
                            "due" -> txs.filter { it.amount > 0 }.sumOf { it.amount }
                            else -> db.cashboxBalance(b.id)
                        }
                        sum += v
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(b.name, fontSize = 13.sp)
                            Text(formatMoney(v, cur), fontWeight = FontWeight.Bold, color = color, fontSize = 13.sp)
                        }
                        HorizontalDivider()
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الإجمالي", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        Text(formatMoney(sum, cur), fontWeight = FontWeight.ExtraBold, color = color, fontSize = 14.sp)
                    }
                }
            }

            // Cashboxes Header + Grid
            Text(
                "صناديق الصرافة (${db.cashboxes.size})",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (db.cashboxes.isEmpty()) {
                StorePanel {
                    Text("لا توجد صناديق. اضغط جديد للبدء.", color = MutedText)
                }
            } else {
                db.cashboxes.forEach { box ->
                    val bal = db.cashboxBalance(box.id)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBox(box) }
                            .testTag("cashbox_card_${box.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, AccountGoldBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = GoldAccent)
                                    Text(box.name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                }
                                Text(
                                    formatMoney(bal, cur),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = if (bal >= 0) ProfitGreen else LossRed
                                )
                            }
                            Text(
                                "اضغط على الصندوق لعرض تفاصيله وعملياته ←",
                                fontSize = 11.sp,
                                color = MutedText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CashboxActionChip("تعديل", modifier = Modifier.weight(1f)) { onRenameBox(box) }
                                CashboxActionChip("حوالة", modifier = Modifier.weight(1f)) { onHawala(box) }
                                CashboxActionChip("توريد", modifier = Modifier.weight(1f)) { onReceipt(box) }
                                CashboxActionChip("ترحيل", modifier = Modifier.weight(1f)) { onTransfer(box) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CashboxActionChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        border = BorderStroke(1.dp, AccountBlueStart.copy(alpha = 0.4f))
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun CashboxDetailView(
    box: CashboxModel,
    db: StoreDatabase,
    version: Long,
    onBack: () -> Unit,
    onOpenSale: (SaleModel) -> Unit,
    onExchange: () -> Unit,
    onReceipt: () -> Unit,
    onTransfer: () -> Unit,
    onHawala: () -> Unit
) {
    val context = LocalContext.current
    val base = db.settings.currency
    val currencies = remember(db.currencies, version) {
        if (db.currencies.isNotEmpty()) db.currencies else listOf(CurrencyItem(base, 1.0))
    }
    val boxMoves = remember(db.cash, box.id, version) {
        db.cash.filter { it.boxId == box.id }
    }

    var netBase = 0.0
    data class StripItem(val title: String, val mainText: String, val subText: String, val color: Color)

    val currencyStrips = currencies.map { c ->
        val isBase = c.name == base
        val vals: List<Double>
        val bal: Double
        val fmt: (Double) -> String
        if (isBase) {
            vals = boxMoves.filter { it.units == null && (it.currency.isEmpty() || it.currency == base) }.map { it.amount }
            bal = box.opening + vals.sum()
            fmt = { v -> formatMoney(v, base) }
            netBase += bal
        } else {
            vals = boxMoves.filter { it.currency == c.name && it.units != null }.map { it.units ?: 0.0 }
            bal = vals.sum()
            fmt = { v -> "${formatNum(v, 4)} ${c.name}" }
            netBase += bal * db.currencyLotsFor(box.id, c.name).rate
        }
        val pos = vals.filter { it > 0 }.sum()
        val neg = -vals.filter { it < 0 }.sum()
        val mainLabel = when {
            bal > 0 -> "لكم ${fmt(bal)}"
            bal < 0 -> "عليكم ${fmt(-bal)}"
            else -> "0"
        }
        StripItem(
            title = c.name,
            mainText = mainLabel,
            subText = "لكم: ${fmt(pos)} · عليكم: ${fmt(neg)}",
            color = if (bal >= 0) ProfitGreen else LossRed
        )
    }

    val fxMoves = boxMoves.filter { it.type.startsWith("فارق صرف") }
    val fxGainBox = fxMoves.filter { it.amount > 0 }.sumOf { it.amount }
    val fxLossBox = -fxMoves.filter { it.amount < 0 }.sumOf { it.amount }
    val fxStrip = StripItem(
        title = "فوارق الصرف",
        mainText = formatMoney(fxGainBox - fxLossBox, base),
        subText = "لكم: ${formatMoney(fxGainBox, base)} · عليكم: ${formatMoney(fxLossBox, base)}",
        color = if (fxGainBox >= fxLossBox) ProfitGreen else LossRed
    )
    val netStrip = StripItem(
        title = "الناتج لجميع العملات",
        mainText = formatMoney(abs(netBase), base),
        subText = if (netBase > 0) "لكم" else if (netBase < 0) "عليكم" else "متعادل",
        color = NavBlue
    )
    val allStrips = currencyStrips + fxStrip + netStrip

    val ledger = remember(boxMoves) { boxMoves.sortedBy { it.date } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        RoyalPageHeader(
            title = box.name,
            subtitle = "تفاصيل وعمليات الصندوق",
            gradientColors = listOf(AccountBlueStart, AccountBlueEnd),
            onBack = onBack,
            trailingAction = {
                IconButton(
                    onClick = {
                        val lines = buildList {
                            add("${db.settings.store} — كشف الصندوق: ${box.name}")
                            add("الرصيد الإجمالي: ${formatMoney(db.cashboxBalance(box.id), base)}")
                            add("--------------------------------------")
                            ledger.forEach { t ->
                                add("${t.date} | ${t.type} | ${formatMoney(t.amount, base)} | ${t.ref}")
                            }
                        }
                        printNativeReport(context, "صندوق_${box.name}", lines)
                    }
                ) {
                    Icon(Icons.Default.Print, contentDescription = "طباعة", tint = Color.White)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Currency Strips Panel
            StorePanel(borderColor = AccountGoldBorder) {
                Text("🏦 ${box.name}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allStrips.forEach { item ->
                        Card(
                            modifier = Modifier.widthIn(min = 165.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(item.title, fontSize = 11.sp, color = MutedText, fontWeight = FontWeight.Bold)
                                Text(item.mainText, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = item.color)
                                Text(item.subText, fontSize = 10.sp, color = MutedText)
                            }
                        }
                    }
                }
            }

            // 4 Quick Cashbox Operation Buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onExchange,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) { Text("💱 صرف عملات", fontSize = 11.sp, maxLines = 1) }
                Button(
                    onClick = onReceipt,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) { Text("＋ سند قبض", fontSize = 11.sp, maxLines = 1) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onTransfer,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavBlueDark),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) { Text("⇄ ترحيل", fontSize = 11.sp, maxLines = 1) }
                Button(
                    onClick = onHawala,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) { Text("💼 حوالة", fontSize = 11.sp, maxLines = 1) }
            }

            // Cashbox Ledger
            StorePanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("عمليات الصندوق", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text("${ledger.size} عملية", fontSize = 12.sp, color = MutedText)
                }
                Spacer(Modifier.height(8.dp))

                if (ledger.isEmpty()) {
                    Text("لا توجد عمليات مسجلة في هذا الصندوق", color = MutedText, fontSize = 12.sp)
                } else {
                    ledger.reversed().forEach { tx ->
                        val isIn = tx.amount >= 0
                        val invId = tx.invoiceId ?: Regex("INV-\\d+").find(tx.ref)?.value
                        val sale = invId?.let { id -> db.sales.find { it.id == id } }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (sale != null) Modifier.clickable { onOpenSale(sale) } else Modifier)
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.3f)) {
                                Text(tx.type.ifBlank { "عملية" }, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    if (sale != null) "فاتورة ${sale.id} (اضغط للمعاينة)" else tx.ref.ifBlank { "—" },
                                    fontSize = 11.sp,
                                    color = if (sale != null) NavBlue else MutedText,
                                    fontWeight = if (sale != null) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(tx.date, fontSize = 10.sp, color = MutedText)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    (if (isIn) "+" else "−") + formatMoney(abs(tx.amount), base),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isIn) ProfitGreen else LossRed,
                                    fontSize = 13.sp
                                )
                                if (tx.units != null && tx.units != 0.0) {
                                    val u = tx.units!!
                                    val c = abs(tx.cost ?: 0.0)
                                    val r = if (abs(u) > 0) c / abs(u) else 0.0
                                    Text(
                                        "${if (u > 0) "+" else "-"}${formatNum(abs(u), 4)} ${tx.currency} × ${formatNum(r, 4)}",
                                        fontSize = 10.sp,
                                        color = MutedText
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferCashboxDialog(
    srcBoxId: Long,
    db: StoreDatabase,
    todayKey: String,
    onSave: (Long, String, Map<String, Double>) -> Unit,
    onDismiss: () -> Unit
) {
    val srcBox = db.cashboxes.find { it.id == srcBoxId }
    val others = db.cashboxes.filter { it.id != srcBoxId }
    if (srcBox == null || others.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("ترحيل بين الصناديق") },
            text = { Text("لا يوجد صندوق آخر للترحيل إليه. أضف صندوقاً ثانياً أولاً.") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("حسناً") } }
        )
        return
    }
    var dstId by remember { mutableStateOf(others.first().id) }
    var dateStr by remember { mutableStateOf(todayKey) }
    val amounts = remember { mutableStateMapOf<String, String>() }
    val base = db.settings.currency

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("سند ترحيل إلى صندوق آخر", fontWeight = FontWeight.ExtraBold) },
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
                Text("من صندوق: ${srcBox.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                StoreDropdown(
                    label = "إلى صندوق",
                    items = others,
                    selectedItem = others.find { it.id == dstId } ?: others.first(),
                    itemLabel = { it.name },
                    onSelect = { dstId = it.id }
                )
                HorizontalDivider()
                db.currencies.forEach { c ->
                    val avail = if (c.name == base) db.baseCashOf(srcBoxId) else db.unitsOf(srcBoxId, c.name)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(c.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("الرصيد: ${formatNum(avail, 4)}", fontSize = 11.sp, color = MutedText)
                        }
                        OutlinedTextField(
                            value = amounts[c.name] ?: "",
                            onValueChange = { amounts[c.name] = it },
                            placeholder = { Text("0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                onClick = {
                    val map = amounts.mapValues { (_, v) -> v.toDoubleOrNull() ?: 0.0 }
                    onSave(dstId, dateStr, map)
                }
            ) { Text("حفظ السند") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun ExchangeCurrencyDialog(
    boxId: Long,
    db: StoreDatabase,
    todayKey: String,
    onToast: (String) -> Unit,
    onSave: (Boolean, String, Double, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val foreign = db.foreignCurrencies()
    if (foreign.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("صرف العملة") },
            text = { Text("أضف عملة أجنبية من الإعدادات أولاً") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("حسناً") } }
        )
        return
    }
    val base = db.settings.currency
    var isSell by remember { mutableStateOf(true) }
    var dateStr by remember { mutableStateOf(todayKey) }
    var selectedCur by remember { mutableStateOf(foreign.first().name) }
    var amountInput by remember { mutableStateOf("") }
    var rateInput by remember { mutableStateOf(foreign.first().rate.toString()) }

    val amt = amountInput.toDoubleOrNull() ?: 0.0
    val rate = rateInput.toDoubleOrNull() ?: 0.0
    val lot = db.currencyLotsFor(boxId, selectedCur)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("سند صرف العملة (بيع وشراء)", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isSell,
                        onClick = { isSell = true },
                        label = { Text("بيع عملة", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isSell,
                        onClick = { isSell = false },
                        label = { Text("شراء عملة", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dateStr,
                    onValueChange = { dateStr = it },
                    label = { Text("التاريخ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                StoreDropdown(
                    label = "العملة الأجنبية",
                    items = foreign,
                    selectedItem = foreign.find { it.name == selectedCur } ?: foreign.first(),
                    itemLabel = { it.name },
                    onSelect = {
                        selectedCur = it.name
                        rateInput = it.rate.toString()
                    }
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = {
                        Text(if (isSell) "المبلغ المباع (وحدات $selectedCur)" else "المبلغ المدفوع ($base)")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rateInput,
                    onValueChange = { rateInput = it },
                    label = {
                        Text(if (isSell) "سعر البيع ($base)" else "سعر الشراء ($base لكل وحدة)")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SoftBlueTint, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    if (isSell) {
                        val cost = lot.rate * minOf(amt, lot.units)
                        val received = amt * rate
                        val gain = received - cost
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("الرصيد المتاح: ${formatNum(lot.units, 4)} $selectedCur", fontSize = 11.sp, color = MutedText)
                            Text("المستلم من البيع: +${formatMoney(received, base)}", fontWeight = FontWeight.Bold, color = ProfitGreen, fontSize = 12.sp)
                            Text("تكلفة الكاشير: ${formatMoney(cost, base)}", fontSize = 11.sp)
                            Text(
                                "فارق الصرف: ${if (gain >= 0) "لكم" else "عليكم"} ${formatMoney(abs(gain), base)}",
                                fontWeight = FontWeight.Bold,
                                color = if (gain >= 0) ProfitGreen else LossRed,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        val u = if (rate > 0) amt / rate else 0.0
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("رصيد النقد بالصندوق: ${formatMoney(db.baseCashOf(boxId), base)}", fontSize = 11.sp, color = MutedText)
                            Text("المصروف من الصندوق: −${formatMoney(amt, base)}", color = LossRed, fontSize = 12.sp)
                            Text("العملة المضافة: +${formatNum(u, 4)} $selectedCur", fontWeight = FontWeight.Bold, color = ProfitGreen, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                onClick = { onSave(isSell, selectedCur, amt, rate, dateStr) }
            ) { Text("حفظ السند") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun HawalaDialog(
    boxId: Long,
    db: StoreDatabase,
    todayKey: String,
    onToast: (String) -> Unit,
    onSave: (Boolean, String, String, String, String, String, String, Double, List<Triple<String, Double, Double>>) -> Unit,
    onDismiss: () -> Unit
) {
    val accountOptions = remember(db.customers, db.suppliers) {
        db.customers.map { "c:${it.id}" to "${it.name} (عميل)" } +
            db.suppliers.map { "s:${it.id}" to "${it.name} (مورد)" }
    }
    if (accountOptions.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("حوالة داخلية") },
            text = { Text("أضف حساباً للعملاء أو الموردين أولاً") },
            confirmButton = { TextButton(onClick = onDismiss) { Text("حسناً") } }
        )
        return
    }
    val base = db.settings.currency
    var dirIn by remember { mutableStateOf(true) }
    var dateStr by remember { mutableStateOf(todayKey) }
    var acctKey by remember { mutableStateOf(accountOptions.first().first) }
    var sender by remember { mutableStateOf("") }
    var receiver by remember { mutableStateOf("") }
    var refNo by remember { mutableStateOf("") }
    var agent by remember { mutableStateOf("") }
    var feeInput by remember { mutableStateOf("0") }
    val curAmounts = remember { mutableStateMapOf<String, String>() }
    val curRates = remember {
        mutableStateMapOf<String, String>().apply {
            db.currencies.forEach { put(it.name, it.rate.toString()) }
        }
    }

    val totalValue = (feeInput.toDoubleOrNull() ?: 0.0) + db.currencies.sumOf { c ->
        val a = curAmounts[c.name]?.toDoubleOrNull() ?: 0.0
        val r = if (c.name == base) 1.0 else (curRates[c.name]?.toDoubleOrNull() ?: c.rate)
        a * r
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("سند إرسال واستلام حوالة داخلية", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = dirIn,
                        onClick = { dirIn = true },
                        label = { Text("📥 إرسال (وارد للصندوق)", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !dirIn,
                        onClick = { dirIn = false },
                        label = { Text("📤 استلام (صادر من الصندوق)", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dateStr,
                    onValueChange = { dateStr = it },
                    label = { Text("التاريخ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                StoreDropdown(
                    label = "الحساب",
                    items = accountOptions,
                    selectedItem = accountOptions.find { it.first == acctKey } ?: accountOptions.first(),
                    itemLabel = { it.second },
                    onSelect = { acctKey = it.first }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = sender,
                        onValueChange = { sender = it },
                        label = { Text("المرسل", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = receiver,
                        onValueChange = { receiver = it },
                        label = { Text("المستلم", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = refNo,
                        onValueChange = { refNo = it },
                        label = { Text("رقم الحوالة", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = agent,
                        onValueChange = { agent = it },
                        label = { Text("جهة الحوالة", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider()
                db.currencies.forEach { c ->
                    val isBase = c.name == base
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(c.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(0.9f))
                        OutlinedTextField(
                            value = curAmounts[c.name] ?: "",
                            onValueChange = { curAmounts[c.name] = it },
                            placeholder = { Text("المبلغ", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isBase) {
                            OutlinedTextField(
                                value = curRates[c.name] ?: c.rate.toString(),
                                onValueChange = { curRates[c.name] = it },
                                placeholder = { Text("الصرف", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(0.9f)
                            )
                        } else {
                            Text("1", fontSize = 12.sp, color = MutedText, modifier = Modifier.weight(0.9f))
                        }
                    }
                }
                OutlinedTextField(
                    value = feeInput,
                    onValueChange = { feeInput = it },
                    label = { Text("مبلغ العمولة ($base)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "ناتج الصرف + العمولة: ${formatMoney(totalValue, base)}",
                    fontWeight = FontWeight.ExtraBold,
                    color = NavBlue,
                    fontSize = 13.sp
                )
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                onClick = {
                    val lines = db.currencies.map { c ->
                        val a = curAmounts[c.name]?.toDoubleOrNull() ?: 0.0
                        val r = if (c.name == base) 1.0 else (curRates[c.name]?.toDoubleOrNull() ?: c.rate)
                        Triple(c.name, a, r)
                    }
                    onSave(dirIn, acctKey, dateStr, sender, receiver, refNo, agent, feeInput.toDoubleOrNull() ?: 0.0, lines)
                }
            ) { Text("حفظ السند") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
