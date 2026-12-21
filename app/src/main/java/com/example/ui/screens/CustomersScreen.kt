package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun CustomersScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    AccountsScreen(kind = "customer", viewModel = viewModel, onBack = onBack)
}

data class AccountViewItem(
    val id: Long,
    val name: String,
    val phone: String,
    val balance: Double,
    val creditLimit: Double,
    val folderId: String,
    val messageMethod: String,
    val messageTiming: String,
    val transactions: List<AccountTransaction>
)

@Composable
fun AccountsScreen(kind: String, viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val isSupplier = kind == "supplier"
    val pluralLabel = if (isSupplier) "الموردين" else "العملاء"
    val singularLabel = if (isSupplier) "مورد" else "عميل"

    val activeFolderId by (if (isSupplier) viewModel.activeSupplierFolderId else viewModel.activeCustomerFolderId).collectAsState()
    val activeAccountId by (if (isSupplier) viewModel.activeSupplierId else viewModel.activeCustomerId).collectAsState()
    val quickPayTrigger by viewModel.quickPayAccountTrigger.collectAsState()

    val folders = if (isSupplier) db.supplierFolders else db.customerFolders
    val accounts = remember(db, uiState.version, isSupplier) {
        if (isSupplier) {
            db.suppliers.map {
                AccountViewItem(it.id, it.name, it.phone, it.balance, it.creditLimit, it.folderId, it.messageMethod, it.messageTiming, it.transactions)
            }
        } else {
            db.customers.map {
                AccountViewItem(it.id, it.name, it.phone, it.balance, it.creditLimit, it.folderId, it.messageMethod, it.messageTiming, it.transactions)
            }
        }
    }

    var showFolderModal by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<AccountFolder?>(null) }
    var showAccountModal by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountViewItem?>(null) }
    var showTxnModal by remember { mutableStateOf(false) }
    var txnDefaultType by remember { mutableStateOf("debit") }
    var showStatsDialog by remember { mutableStateOf(false) }
    var showQuickSearchDialog by remember { mutableStateOf(false) }

    LaunchedEffect(quickPayTrigger, kind, activeAccountId) {
        val trig = quickPayTrigger
        if (trig != null && trig.first == kind && activeAccountId == trig.second) {
            txnDefaultType = "credit"
            showTxnModal = true
            viewModel.clearQuickPayTrigger()
        }
    }

    val activeFolder = folders.find { it.id == activeFolderId }
    val activeAccount = accounts.find { it.id == activeAccountId }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            activeFolder == null -> {
                AccountFoldersHomeView(
                    kind = kind,
                    pluralLabel = pluralLabel,
                    db = db,
                    folders = folders,
                    accounts = accounts,
                    onBack = onBack,
                    onOpenFolder = { f -> viewModel.openAccountFolder(kind, f.id) },
                    onAddFolder = {
                        editingFolder = null
                        showFolderModal = true
                    },
                    onShowStats = { showStatsDialog = true },
                    onQuickSearch = { showQuickSearchDialog = true }
                )
            }
            activeAccount == null -> {
                FolderAccountsListView(
                    kind = kind,
                    singularLabel = singularLabel,
                    db = db,
                    folder = activeFolder,
                    allAccounts = accounts,
                    onBack = { viewModel.openAccountFolder(kind, null) },
                    onOpenAccount = { a -> viewModel.openAccountLedger(kind, a.id) },
                    onAddAccount = {
                        editingAccount = null
                        showAccountModal = true
                    }
                )
            }
            else -> {
                AccountLedgerView(
                    kind = kind,
                    db = db,
                    account = activeAccount,
                    onBack = { viewModel.openAccountLedger(kind, null) },
                    onEditAccount = {
                        editingAccount = activeAccount
                        showAccountModal = true
                    },
                    onOpenTxn = { tType ->
                        txnDefaultType = tType
                        showTxnModal = true
                    }
                )
            }
        }
    }

    // Add / Edit Folder Dialog
    if (showFolderModal) {
        var fName by remember(editingFolder) { mutableStateOf(editingFolder?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showFolderModal = false },
            title = { Text(if (editingFolder != null) "تعديل المجلد" else "إضافة مجلد جديد", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = fName,
                    onValueChange = { fName = it },
                    label = { Text("اسم المجلد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (viewModel.saveAccountFolder(kind, fName, editingFolder?.id)) {
                        showFolderModal = false
                    }
                }) { Text("حفظ المجلد") }
            },
            dismissButton = {
                TextButton(onClick = { showFolderModal = false }) { Text("إلغاء") }
            }
        )
    }

    // Add / Edit Account Dialog
    if (showAccountModal) {
        val ea = editingAccount
        var name by remember(ea) { mutableStateOf(ea?.name ?: "") }
        var phone by remember(ea) { mutableStateOf(ea?.phone ?: "") }
        var opening by remember(ea) { mutableStateOf("0") }
        var creditLimit by remember(ea) { mutableStateOf(ea?.creditLimit?.toString() ?: "0") }
        var msgMethod by remember(ea) { mutableStateOf(ea?.messageMethod ?: "whatsapp") }
        var msgTiming by remember(ea) { mutableStateOf(ea?.messageTiming ?: "confirm") }

        AlertDialog(
            onDismissRequest = { showAccountModal = false },
            title = { Text(if (ea != null) "تعديل بيانات الحساب" else "إضافة حساب $singularLabel جديد", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("الاسم *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم الهاتف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (ea == null) {
                            OutlinedTextField(
                                value = opening,
                                onValueChange = { opening = it },
                                label = { Text("الرصيد الافتتاحي", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = creditLimit,
                            onValueChange = { creditLimit = it },
                            label = { Text("سقف المديونية", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    StoreDropdown(
                        label = "طريقة إرسال الرسائل",
                        items = listOf("whatsapp" to "واتساب", "sms" to "SMS"),
                        selectedItem = if (msgMethod == "sms") "sms" to "SMS" else "whatsapp" to "واتساب",
                        itemLabel = { it.second },
                        onSelect = { msgMethod = it.first }
                    )
                    StoreDropdown(
                        label = "إرسال الرسائل",
                        items = listOf("auto" to "تلقائي", "confirm" to "بعد التأكيد", "never" to "لا ترسل"),
                        selectedItem = when (msgTiming) {
                            "auto" -> "auto" to "تلقائي"
                            "never" -> "never" to "لا ترسل"
                            else -> "confirm" to "بعد التأكيد"
                        },
                        itemLabel = { it.second },
                        onSelect = { msgTiming = it.first }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val op = opening.toDoubleOrNull() ?: 0.0
                    val lim = creditLimit.toDoubleOrNull() ?: 0.0
                    val fId = activeFolderId ?: folders.firstOrNull()?.id ?: ""
                    if (viewModel.saveAccount(kind, ea?.id, name, phone, op, lim, fId, msgMethod, msgTiming)) {
                        showAccountModal = false
                    }
                }) { Text("💾 حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAccountModal = false }) { Text("إلغاء") }
            }
        )
    }

    // Account Transaction Modal
    if (showTxnModal && activeAccount != null) {
        var txnType by remember(txnDefaultType) { mutableStateOf(txnDefaultType) }
        var amountInput by remember { mutableStateOf("") }
        var dateStr by remember { mutableStateOf(viewModel.todayKey()) }
        var boxId by remember(db.cashboxes) { mutableStateOf(db.cashboxes.firstOrNull()?.id ?: 1L) }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showTxnModal = false },
            title = {
                Text(
                    (if (txnType == "credit") "تسديد / استلام من " else "إضافة مديونية لـ ") + activeAccount.name,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StoreDropdown(
                        label = "نوع المعاملة",
                        items = listOf("debit" to "إضافة مبلغ على الحساب", "credit" to "تسديد / استلام مبلغ"),
                        selectedItem = if (txnType == "credit") "credit" to "تسديد / استلام مبلغ" else "debit" to "إضافة مبلغ على الحساب",
                        itemLabel = { it.second },
                        onSelect = { txnType = it.first }
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("المبلغ (${db.settings.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = { Text("التاريخ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    StoreDropdown(
                        label = "الصندوق",
                        items = db.cashboxes,
                        selectedItem = db.cashboxes.find { it.id == boxId } ?: db.cashboxes.firstOrNull(),
                        itemLabel = { it.name },
                        onSelect = { boxId = it.id }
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
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        if (viewModel.saveAccountTransaction(kind, activeAccount.id, txnType, amt, dateStr, boxId, note)) {
                            showTxnModal = false
                        }
                    }
                ) { Text("حفظ المعاملة") }
            },
            dismissButton = {
                TextButton(onClick = { showTxnModal = false }) { Text("إلغاء") }
            }
        )
    }

    // Stats Dialog
    if (showStatsDialog) {
        val totalBal = accounts.sumOf { it.balance }
        AlertDialog(
            onDismissRequest = { showStatsDialog = false },
            title = { Text("إحصائيات $pluralLabel", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("عدد المجلدات: ${folders.size}")
                    Text("عدد الحسابات: ${accounts.size}")
                    Text("إجمالي الأرصدة: ${formatMoney(totalBal, db.settings.currency)}", fontWeight = FontWeight.Bold, color = NavBlue)
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatsDialog = false }) { Text("إغلاق") }
            }
        )
    }

    // Quick Search Dialog
    if (showQuickSearchDialog) {
        var q by remember { mutableStateOf("") }
        val matches = remember(q, accounts) {
            val s = q.trim().lowercase()
            if (s.isEmpty()) accounts.take(15)
            else accounts.filter { it.name.lowercase().contains(s) || it.phone.contains(s) }
        }
        AlertDialog(
            onDismissRequest = { showQuickSearchDialog = false },
            title = { Text("البحث السريع في $pluralLabel", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = q,
                        onValueChange = { q = it },
                        label = { Text("الاسم أو رقم الهاتف") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                        if (matches.isEmpty()) {
                            Text("لم يتم العثور على الحساب", color = MutedText, fontSize = 12.sp)
                        } else {
                            matches.forEach { acc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showQuickSearchDialog = false
                                            viewModel.openAccountFolder(kind, acc.folderId)
                                            viewModel.openAccountLedger(kind, acc.id)
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(acc.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(formatMoney(acc.balance, db.settings.currency), fontSize = 12.sp, color = NavBlue)
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickSearchDialog = false }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun AccountFoldersHomeView(
    kind: String,
    pluralLabel: String,
    db: StoreDatabase,
    folders: List<AccountFolder>,
    accounts: List<AccountViewItem>,
    onBack: () -> Unit,
    onOpenFolder: (AccountFolder) -> Unit,
    onAddFolder: () -> Unit,
    onShowStats: () -> Unit,
    onQuickSearch: () -> Unit
) {
    val totalBalance = accounts.sumOf { it.balance }
    val cur = db.settings.currency

    Column(modifier = Modifier.fillMaxSize()) {
        RoyalPageHeader(
            title = "حسابات $pluralLabel",
            subtitle = "إدارة المجلدات والحسابات",
            gradientColors = listOf(AccountBlueStart, AccountBlueEnd),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Toolbar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAddFolder,
                    modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("add_folder_${kind}_btn"),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) { Text("＋ إضافة مجلد", fontSize = 11.sp, maxLines = 1) }
                OutlinedButton(
                    onClick = onShowStats,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) { Text("الإحصائيات", fontSize = 11.sp, maxLines = 1) }
                OutlinedButton(
                    onClick = onQuickSearch,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) { Text("بحث سريع", fontSize = 11.sp, maxLines = 1) }
            }

            // 3 Stats Cards
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricStatCard("عدد المجلدات", "${folders.size}", modifier = Modifier.weight(1f))
                MetricStatCard("عدد الحسابات", "${accounts.size}", modifier = Modifier.weight(1f))
                MetricStatCard("إجمالي الأرصدة", formatMoney(totalBalance, cur), modifier = Modifier.weight(1.3f))
            }

            // Folders Grid
            if (folders.isEmpty()) {
                StorePanel {
                    Text("لا توجد مجلدات لحسابات $pluralLabel. اضغط على إضافة مجلد جديد للبدء.", color = MutedText)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(folders, key = { it.id }) { folder ->
                        val count = accounts.count { it.folderId == folder.id }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(124.dp)
                                .clickable { onOpenFolder(folder) }
                                .testTag("folder_${folder.id}"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, AccountGoldBorder),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = folder.name, tint = GoldAccent, modifier = Modifier.size(38.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(folder.name, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("$count حساب", fontSize = 11.sp, color = MutedText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderAccountsListView(
    kind: String,
    singularLabel: String,
    db: StoreDatabase,
    folder: AccountFolder,
    allAccounts: List<AccountViewItem>,
    onBack: () -> Unit,
    onOpenAccount: (AccountViewItem) -> Unit,
    onAddAccount: () -> Unit
) {
    val isSupplier = kind == "supplier"
    val folderList = remember(allAccounts, folder.id) { allAccounts.filter { it.folderId == folder.id } }

    var selectedCurName by remember(db.settings.currency) { mutableStateOf(db.settings.currency) }
    var sortMode by remember { mutableStateOf("name") }
    var search by remember { mutableStateOf("") }
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }

    val selectedCurrency = db.currencies.find { it.name == selectedCurName }
        ?: CurrencyItem(db.settings.currency, 1.0)
    val rate = if (selectedCurrency.rate > 0) selectedCurrency.rate else 1.0

    val positive = folderList.sumOf { maxOf(0.0, it.balance) }
    val negative = folderList.sumOf { maxOf(0.0, -it.balance) }
    val owedUs = if (isSupplier) negative else positive
    val owedThem = if (isSupplier) positive else negative
    val net = owedUs - owedThem
    val remainingLabel = when {
        net > 0 -> "الباقي لكم"
        net < 0 -> "الباقي عليكم"
        else -> "الرصيد متعادل"
    }

    val filtered = remember(folderList, search, dateFrom, dateTo, sortMode) {
        val q = search.trim().lowercase()
        folderList.filter { a ->
            val matchText = q.isEmpty() || a.name.lowercase().contains(q) || a.phone.contains(q)
            val matchDate = (dateFrom.isEmpty() && dateTo.isEmpty()) ||
                a.transactions.isEmpty() ||
                a.transactions.any { t ->
                    (dateFrom.isEmpty() || t.date >= dateFrom) && (dateTo.isEmpty() || t.date <= dateTo)
                }
            matchText && matchDate
        }.let { list ->
            when (sortMode) {
                "balanceDesc" -> list.sortedByDescending { it.balance }
                "balanceAsc" -> list.sortedBy { it.balance }
                else -> list.sortedBy { it.name }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddAccount,
                containerColor = AccountGoldAccent,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_account_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة $singularLabel")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            RoyalPageHeader(
                title = folder.name,
                subtitle = "حسابات المجلد",
                gradientColors = listOf(AccountBlueStart, AccountBlueEnd),
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StoreDropdown(
                    label = "العملة",
                    items = db.currencies,
                    selectedItem = selectedCurrency,
                    itemLabel = { it.name },
                    onSelect = { selectedCurName = it.name }
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricStatCard(
                        label = "المبالغ لكم",
                        value = formatMoney(owedUs / rate, selectedCurrency.name),
                        valueColor = ProfitGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "المبالغ عليكم",
                        value = formatMoney(owedThem / rate, selectedCurrency.name),
                        valueColor = LossRed,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = remainingLabel,
                        value = formatMoney(abs(net) / rate, selectedCurrency.name),
                        valueColor = if (net >= 0) ProfitGreen else LossRed,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    StoreDropdown(
                        label = "ترتيب حسب",
                        items = listOf("name" to "الاسم", "balanceDesc" to "الرصيد الأعلى", "balanceAsc" to "الرصيد الأقل"),
                        selectedItem = when (sortMode) {
                            "balanceDesc" -> "balanceDesc" to "الرصيد الأعلى"
                            "balanceAsc" -> "balanceAsc" to "الرصيد الأقل"
                            else -> "name" to "الاسم"
                        },
                        itemLabel = { it.second },
                        onSelect = { sortMode = it.first },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("بحث بالاسم/الهاتف", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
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

                if (filtered.isEmpty()) {
                    StorePanel {
                        Text("لا توجد حسابات مطابقة في هذا المجلد. اضغط ＋ لإضافة $singularLabel جديد.", color = MutedText, fontSize = 12.sp)
                    }
                } else {
                    filtered.forEach { acc ->
                        val initial = acc.name.trim().firstOrNull()?.toString() ?: "؟"
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAccount(acc) }
                                .testTag("account_row_${acc.id}"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AccountGoldBorder),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(AccountBlueStart),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(initial, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    }
                                    Column {
                                        Text(acc.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(acc.phone.ifBlank { "بدون هاتف" }, fontSize = 11.sp, color = MutedText)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        formatMoney(acc.balance / rate, selectedCurrency.name),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = NavBlue
                                    )
                                    Text("الرصيد", fontSize = 10.sp, color = MutedText)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(72.dp))
            }
        }
    }
}

@Composable
private fun AccountLedgerView(
    kind: String,
    db: StoreDatabase,
    account: AccountViewItem,
    onBack: () -> Unit,
    onEditAccount: () -> Unit,
    onOpenTxn: (String) -> Unit
) {
    val context = LocalContext.current
    val cur = db.settings.currency
    val txList = remember(account.transactions) {
        account.transactions.sortedBy { it.date }
    }
    val totalDebit = txList.sumOf { it.debit }
    val totalCredit = txList.sumOf { it.credit }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onOpenTxn("debit") },
                containerColor = AccountGoldAccent,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_account_txn_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة معاملة")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            RoyalPageHeader(
                title = account.name,
                subtitle = account.phone.ifBlank { "معاملات الحساب" },
                gradientColors = listOf(AccountBlueStart, AccountBlueEnd),
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Operations bar
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onEditAccount,
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) { Text("✎ تعديل", fontSize = 11.sp, maxLines = 1) }
                    Button(
                        onClick = { onOpenTxn("debit") },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) { Text("＋ مديونية", fontSize = 11.sp, maxLines = 1) }
                    Button(
                        onClick = { onOpenTxn("credit") },
                        colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) { Text("💵 تسديد", fontSize = 11.sp, maxLines = 1) }
                    OutlinedButton(
                        onClick = {
                            val lines = buildList {
                                add("${db.settings.store} — كشف حساب ${account.name}")
                                add("الرصيد الحالي: ${formatMoney(account.balance, cur)}")
                                add("--------------------------------------")
                                txList.forEach { t ->
                                    add("${t.date} | ${t.type} | مدين: ${formatMoney(t.debit, cur)} | دائن: ${formatMoney(t.credit, cur)} | رصيد: ${formatMoney(t.balance, cur)}")
                                }
                            }
                            printNativeReport(context, "حساب_${account.name}", lines)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) { Text("🖨 طباعة", fontSize = 11.sp, maxLines = 1) }
                }

                // 3 Ledger Summary Cards
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricStatCard("إجمالي عليه", formatMoney(totalDebit, cur), valueColor = LossRed, modifier = Modifier.weight(1f))
                    MetricStatCard("إجمالي له", formatMoney(totalCredit, cur), valueColor = ProfitGreen, modifier = Modifier.weight(1f))
                    MetricStatCard("الرصيد الحالي", formatMoney(account.balance, cur), valueColor = NavBlue, modifier = Modifier.weight(1f))
                }

                // Ledger Transactions
                StorePanel {
                    Text("كشف المعاملات", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    if (txList.isEmpty()) {
                        Text("لا توجد معاملات في هذا الحساب", color = MutedText, fontSize = 12.sp)
                    } else {
                        var running = 0.0
                        val rows = txList.map { t ->
                            running = if (t.balance != 0.0 || t.debit != 0.0 || t.credit != 0.0) t.balance else (running + t.debit - t.credit)
                            t to running
                        }.reversed()

                        rows.forEach { (t, bal) ->
                            val isCredit = t.credit > t.debit
                            val amt = abs(t.debit - t.credit)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.3f)) {
                                    Text(t.type.ifBlank { if (isCredit) "تسديد" else "مديونية" }, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(t.note.ifBlank { t.ref.ifBlank { "—" } }, fontSize = 11.sp, color = MutedText)
                                    Text(t.date.ifBlank { "—" }, fontSize = 10.sp, color = MutedText)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        formatMoney(amt, cur),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isCredit) ProfitGreen else LossRed,
                                        fontSize = 13.sp
                                    )
                                    Text("الرصيد: ${formatMoney(bal, cur)}", fontSize = 11.sp, color = NavBlueDark)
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
