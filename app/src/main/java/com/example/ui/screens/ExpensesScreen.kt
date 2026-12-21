package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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

// ==================== EXPENSES SCREEN ====================

@Composable
fun ExpensesScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val cur = db.settings.currency
    val activeAccountId by viewModel.activeExpenseAccountId.collectAsState()
    val activeAccount = db.expenseAccounts.find { it.id == activeAccountId }

    var sortMode by remember { mutableStateOf("name") }
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }

    var showAccountModal by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<ExpenseAccountModel?>(null) }
    var showExpenseModal by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (activeAccount == null || activeAccount.fixed == null) {
                FloatingActionButton(
                    onClick = {
                        if (activeAccount == null) {
                            editingAccount = null
                            showAccountModal = true
                        } else {
                            showExpenseModal = true
                        }
                    },
                    containerColor = AccountGoldAccent,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("expense_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "إضافة")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            if (activeAccount == null) {
                // Expense Accounts Home
                RoyalPageHeader(
                    title = "حسابات المصروفات التشغيلية",
                    subtitle = "تصنيف ومتابعة مصروفات المتجر",
                    gradientColors = listOf(AccountBlueStart, AccountBlueEnd),
                    onBack = onBack,
                    trailingAction = {
                        IconButton(onClick = {
                            val list = db.operatingExpenses.sortedBy { it.date }
                            val tot = list.sumOf { it.amount }
                            val lines = buildList {
                                add("${db.settings.store} — كشف المصروفات التشغيلية")
                                add("--------------------------------------")
                                list.forEach { e ->
                                    val bName = db.cashboxes.find { it.id == e.boxId }?.name ?: "—"
                                    add("${e.id} | ${e.date} | ${e.category} | $bName | ${formatMoney(e.amount, cur)}")
                                }
                                add("--------------------------------------")
                                add("الإجمالي: ${formatMoney(tot, cur)}")
                            }
                            printNativeReport(context, "كشف_المصروفات", lines)
                        }) {
                            Icon(Icons.Default.Print, contentDescription = "طباعة", tint = Color.White)
                        }
                    }
                )

                val today = viewModel.todayKey()
                val month = today.take(7)
                val todayTotal = db.operatingExpenses.filter { it.date == today }.sumOf { it.amount }
                val monthTotal = db.operatingExpenses.filter { it.date.startsWith(month) }.sumOf { it.amount }
                val totalAll = db.operatingExpenses.sumOf { it.amount }

                val shownAccounts = remember(db.expenseAccounts, db.operatingExpenses, sortMode, dateFrom, dateTo, uiState.version) {
                    db.expenseAccounts.filter { it.fixed == null }.let { accts ->
                        when (sortMode) {
                            "high" -> accts.sortedByDescending { db.expenseAccountBalance(it.id, dateFrom, dateTo) }
                            "low" -> accts.sortedBy { db.expenseAccountBalance(it.id, dateFrom, dateTo) }
                            else -> accts.sortedBy { it.name }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricStatCard("مصروفات اليوم", formatMoney(todayTotal, cur), valueColor = LossRed, modifier = Modifier.weight(1f))
                        MetricStatCard("مصروفات الشهر", formatMoney(monthTotal, cur), modifier = Modifier.weight(1f))
                        MetricStatCard("إجمالي المصروفات", formatMoney(totalAll, cur), modifier = Modifier.weight(1f))
                    }

                    StoreDropdown(
                        label = "ترتيب حسب",
                        items = listOf("name" to "الاسم", "high" to "الرصيد الأعلى", "low" to "الرصيد الأقل"),
                        selectedItem = when (sortMode) {
                            "high" -> "high" to "الرصيد الأعلى"
                            "low" -> "low" to "الرصيد الأقل"
                            else -> "name" to "الاسم"
                        },
                        itemLabel = { it.second },
                        onSelect = { sortMode = it.first }
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateFrom,
                            onValueChange = { dateFrom = it },
                            label = { Text("من تاريخ", fontSize = 11.sp) },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dateTo,
                            onValueChange = { dateTo = it },
                            label = { Text("إلى تاريخ", fontSize = 11.sp) },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (shownAccounts.isEmpty()) {
                        StorePanel { Text("لا توجد حسابات مصروفات بعد", color = MutedText) }
                    } else {
                        shownAccounts.forEach { acct ->
                            val bal = db.expenseAccountBalance(acct.id, dateFrom, dateTo)
                            val count = db.expLinesFor(acct, dateFrom, dateTo).size
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setActiveExpenseAccount(acct.id) }
                                    .testTag("expense_account_${acct.id}"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AccountGoldBorder),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(acct.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("$count عملية", fontSize = 11.sp, color = MutedText)
                                    }
                                    Text(formatMoney(bal, cur), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = LossRed)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(72.dp))
                }
            } else {
                // Expense Account Detail Ledger
                var detailSort by remember { mutableStateOf("dateDesc") }
                val rows = remember(activeAccount, dateFrom, dateTo, detailSort, uiState.version) {
                    val list = db.expLinesFor(activeAccount, dateFrom, dateTo)
                    if (detailSort == "dateDesc") list.sortedByDescending { it.date } else list.sortedBy { it.date }
                }
                val total = rows.sumOf { it.amount }

                RoyalPageHeader(
                    title = activeAccount.name,
                    subtitle = "كشف حساب المصروفات",
                    gradientColors = listOf(AccountBlueStart, AccountBlueEnd),
                    onBack = { viewModel.setActiveExpenseAccount(null) },
                    trailingAction = {
                        IconButton(onClick = {
                            val lines = buildList {
                                add("${db.settings.store} — ${activeAccount.name}")
                                add("الإجمالي: ${formatMoney(total, cur)}")
                                add("--------------------------------------")
                                rows.forEach { r ->
                                    add("${r.date} | ${r.label} | ${formatMoney(r.amount, cur)} | ${r.note.ifBlank { r.ref }}")
                                }
                            }
                            printNativeReport(context, "مصروف_${activeAccount.name}", lines)
                        }) {
                            Icon(Icons.Default.Print, contentDescription = "طباعة", tint = Color.White)
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricStatCard("إجمالي المصروفات", formatMoney(total, cur), valueColor = LossRed, modifier = Modifier.weight(1f))
                        MetricStatCard("عدد العمليات", "${rows.size}", modifier = Modifier.weight(0.8f))
                        MetricStatCard("الرصيد التراكمي", formatMoney(total, cur), modifier = Modifier.weight(1f))
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StoreDropdown(
                            label = "ترتيب حسب",
                            items = listOf("dateDesc" to "التاريخ الأحدث", "dateAsc" to "التاريخ الأقدم"),
                            selectedItem = if (detailSort == "dateDesc") "dateDesc" to "التاريخ الأحدث" else "dateAsc" to "التاريخ الأقدم",
                            itemLabel = { it.second },
                            onSelect = { detailSort = it.first },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dateFrom,
                            onValueChange = { dateFrom = it },
                            label = { Text("من تاريخ", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dateTo,
                            onValueChange = { dateTo = it },
                            label = { Text("إلى تاريخ", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (activeAccount.fixed == null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showExpenseModal = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                                modifier = Modifier.weight(1.4f).heightIn(min = 48.dp)
                            ) { Text("＋ تسجيل مصروف تشغيلي", fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = {
                                    editingAccount = activeAccount
                                    showAccountModal = true
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("✎ تعديل الحساب", fontSize = 12.sp) }
                        }
                    }

                    StorePanel {
                        if (rows.isEmpty()) {
                            Text("لا توجد مصروفات في هذه الفترة", color = MutedText, fontSize = 12.sp)
                        } else {
                            var running = 0.0
                            rows.forEach { e ->
                                running += e.amount
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1.3f)) {
                                        Text(e.label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(e.note.ifBlank { e.ref.ifBlank { "—" } }, fontSize = 11.sp, color = MutedText)
                                        Text("${e.date} ${e.time}".trim(), fontSize = 10.sp, color = MutedText)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatMoney(e.amount, cur), fontWeight = FontWeight.ExtraBold, color = LossRed, fontSize = 13.sp)
                                        Text("تراكمي: ${formatMoney(running, cur)}", fontSize = 11.sp, color = NavBlueDark)
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                    Spacer(Modifier.height(72.dp))
                }
            }
        }
    }

    // Add / Edit Expense Account Modal
    if (showAccountModal) {
        var name by remember(editingAccount) { mutableStateOf(editingAccount?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showAccountModal = false },
            title = { Text(if (editingAccount != null) "تعديل حساب مصروف تشغيلي" else "إضافة حساب مصروف تشغيلي", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الحساب *") },
                    placeholder = { Text("مثال: الكهرباء") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                    onClick = {
                        if (viewModel.saveExpenseAccount(name, editingAccount?.id)) {
                            showAccountModal = false
                        }
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAccountModal = false }) { Text("إلغاء") }
            }
        )
    }

    // Record Operating Expense Modal
    if (showExpenseModal) {
        val nonFixed = db.expenseAccounts.filter { it.fixed == null }
        var expAcctId by remember(activeAccountId) {
            mutableStateOf(activeAccountId ?: nonFixed.firstOrNull()?.id ?: 1L)
        }
        var dateStr by remember { mutableStateOf(viewModel.todayKey()) }
        var timeStr by remember { mutableStateOf(viewModel.nowTime()) }
        var amountInput by remember { mutableStateOf("") }
        var boxId by remember(db.cashboxes) { mutableStateOf(db.cashboxes.firstOrNull()?.id ?: 1L) }
        var beneficiary by remember { mutableStateOf("") }
        var ref by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showExpenseModal = false },
            title = { Text("تسجيل مصروف تشغيلي جديد", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = dateStr,
                            onValueChange = { dateStr = it },
                            label = { Text("التاريخ *") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = timeStr,
                            onValueChange = { timeStr = it },
                            label = { Text("الوقت") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("المبلغ * ($cur)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    StoreDropdown(
                        label = "الصندوق الذي تم الصرف منه *",
                        items = db.cashboxes,
                        selectedItem = db.cashboxes.find { it.id == boxId } ?: db.cashboxes.firstOrNull(),
                        itemLabel = { "${it.name} (${formatMoney(db.cashboxBalance(it.id), cur)})" },
                        onSelect = { boxId = it.id }
                    )
                    StoreDropdown(
                        label = "الحساب (نوع المصروف) *",
                        items = nonFixed,
                        selectedItem = nonFixed.find { it.id == expAcctId } ?: nonFixed.firstOrNull(),
                        itemLabel = { it.name },
                        onSelect = { expAcctId = it.id }
                    )
                    OutlinedTextField(
                        value = beneficiary,
                        onValueChange = { beneficiary = it },
                        label = { Text("اسم المستفيد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ref,
                        onValueChange = { ref = it },
                        label = { Text("رقم الفاتورة / المرجع") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("البيان والتفاصيل") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        if (viewModel.saveOperatingExpense(expAcctId, dateStr, timeStr, amt, boxId, beneficiary, ref, note)) {
                            showExpenseModal = false
                        }
                    }
                ) { Text("حفظ سند الصرف") }
            },
            dismissButton = {
                TextButton(onClick = { showExpenseModal = false }) { Text("إلغاء") }
            }
        )
    }
}

// ==================== ACTIVITY SUMMARY SCREEN ====================

@Composable
fun ActivityScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val cur = db.settings.currency
    val today = viewModel.todayKey()

    val liveSales = remember(db.sales, uiState.version) { db.sales.filter { it.status != "ملغاة" } }
    val todaySales = liveSales.filter { it.key == today }
    val todaySalesSum = todaySales.sumOf { it.total }
    val lowStock = db.items.count { i -> val q = db.totalQtyOf(i); q > 0 && q <= i.min }
    val outStock = db.items.count { i -> db.totalQtyOf(i) <= 0 }
    val fxRows = db.cash.filter { it.type.startsWith("فارق صرف") }
    val fxGain = fxRows.filter { it.amount > 0 }.sumOf { it.amount }
    val fxLoss = -fxRows.filter { it.amount < 0 }.sumOf { it.amount }
    val fxNet = fxGain - fxLoss

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("activity_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = NavBlue)
            }
            Column {
                Text("ملخص النشاط", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text("أرقام اليوم والأصناف وفوارق العملات", fontSize = 11.sp, color = MutedText)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricStatCard("مبيعات اليوم", formatMoney(todaySalesSum, cur), valueColor = NavBlue, modifier = Modifier.weight(1f))
            MetricStatCard("فواتير اليوم", "${todaySales.size}", modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricStatCard("عدد الأصناف", "${db.items.size}", modifier = Modifier.weight(1f))
            MetricStatCard("أصناف منخفضة", "$lowStock", valueColor = GoldAccent, modifier = Modifier.weight(1f))
            MetricStatCard("أصناف انتهت", "$outStock", valueColor = LossRed, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricStatCard("فوارق العملات لكم", formatMoney(fxGain, cur), valueColor = ProfitGreen, modifier = Modifier.weight(1f))
            MetricStatCard("فوارق العملات عليكم", formatMoney(fxLoss, cur), valueColor = LossRed, modifier = Modifier.weight(1f))
        }
        MetricStatCard(
            label = "ناتج فوارق العملات",
            value = formatMoney(fxNet, cur),
            valueColor = if (fxNet >= 0) ProfitGreen else LossRed,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ==================== FIXED ACCOUNTS: FX & EXPIRED GOODS ====================

@Composable
fun FxAccountsScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    FixedAccountScreen(kind = "fx", viewModel = viewModel, onBack = onBack)
}

@Composable
fun ExpiredGoodsScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    FixedAccountScreen(kind = "expired", viewModel = viewModel, onBack = onBack)
}

@Composable
private fun FixedAccountScreen(kind: String, viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val cur = db.settings.currency
    val isFx = kind == "fx"
    val acct = db.expenseAccounts.find { it.fixed == kind }
        ?: ExpenseAccountModel(if (isFx) 900001L else 900002L, if (isFx) "حساب الفوارق للعملات" else "بضايع انتهت الصلاحية", kind)

    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }

    val rows = remember(db, dateFrom, dateTo, uiState.version) {
        db.expLinesFor(acct, dateFrom, dateTo).sortedBy { it.date }
    }
    val total = rows.sumOf { it.amount }
    val totalColor = if (isFx) (if (total >= 0) ProfitGreen else LossRed) else LossRed

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("fixed_${kind}_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = NavBlue)
            }
            Column {
                Text(acct.name, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (isFx) "ربح وخسارة فروق الصرف من الصناديق تُسجَّل تلقائياً"
                    else "البضاعة التي انتهت صلاحيتها تُرحَّل تلقائياً كخسارة وتُخصم من المخزن",
                    fontSize = 11.sp,
                    color = MutedText
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricStatCard(
                label = if (isFx) "صافي الفارق (لكم − عليكم)" else "إجمالي الخسارة",
                value = formatMoney(total, cur),
                valueColor = totalColor,
                modifier = Modifier.weight(1.3f)
            )
            MetricStatCard("عدد العمليات", "${rows.size}", modifier = Modifier.weight(0.7f))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = dateFrom,
                onValueChange = { dateFrom = it },
                label = { Text("من تاريخ", fontSize = 11.sp) },
                placeholder = { Text("YYYY-MM-DD") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = dateTo,
                onValueChange = { dateTo = it },
                label = { Text("إلى تاريخ", fontSize = 11.sp) },
                placeholder = { Text("YYYY-MM-DD") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        StorePanel {
            if (rows.isEmpty()) {
                Text("لا توجد عمليات في هذه الفترة", color = MutedText, fontSize = 12.sp)
            } else {
                var running = 0.0
                rows.forEach { l ->
                    running += l.amount
                    val amtColor = if (isFx) (if (l.amount >= 0) ProfitGreen else LossRed) else LossRed
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(l.label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                listOfNotNull(l.note.takeIf { it.isNotBlank() }, l.ref.takeIf { it.isNotBlank() })
                                    .joinToString(" — ").ifBlank { "—" },
                                fontSize = 11.sp,
                                color = MutedText
                            )
                            Text(l.date.ifBlank { "—" }, fontSize = 10.sp, color = MutedText)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatMoney(l.amount, cur), fontWeight = FontWeight.ExtraBold, color = amtColor, fontSize = 13.sp)
                            Text("تراكمي: ${formatMoney(running, cur)}", fontSize = 11.sp, color = NavBlueDark)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
