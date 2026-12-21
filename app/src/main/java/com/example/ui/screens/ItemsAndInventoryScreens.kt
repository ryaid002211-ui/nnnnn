package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute
import com.example.viewmodel.StoreViewModel
import java.util.Calendar

// ==================== ITEMS & ITEM GROUPS SCREEN ====================

@Composable
fun ItemsScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val activeGroupId by viewModel.activeItemGroupId.collectAsState()

    var showGroupModal by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ItemModel?>(null) }
    var showItemModal by remember { mutableStateOf(false) }
    var itemSearch by remember { mutableStateOf("") }

    val activeGroup = db.itemGroups.find { it.id == activeGroupId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (activeGroup == null) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Button(onClick = { showGroupModal = true }) {
                    Text("＋ إضافة مجموعة", fontSize = 12.sp)
                }
            }

            if (db.itemGroups.isEmpty()) {
                StorePanel {
                    Text("لا توجد مجموعات بعد. اضغط إضافة مجموعة للبدء.", color = MutedText)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(db.itemGroups, key = { it.id }) { grp ->
                        val count = db.items.count { it.category == grp.name }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clickable { viewModel.setActiveItemGroup(grp.id) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SoftBlueTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Folder, contentDescription = grp.name, tint = GoldAccent, modifier = Modifier.size(26.dp))
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(grp.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("وحدة القياس: ${grp.unit}", fontSize = 11.sp, color = MutedText)
                                Text("$count صنف", fontSize = 11.sp, color = NavBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Group detail view
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { viewModel.setActiveItemGroup(null) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع للمجموعات", tint = NavBlue)
                    }
                    Column {
                        Text(activeGroup.name, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text("وحدة القياس الافتراضية: ${activeGroup.unit}", fontSize = 11.sp, color = MutedText)
                    }
                }
                Button(onClick = {
                    editingItem = null
                    showItemModal = true
                }) {
                    Text("＋ إضافة صنف", fontSize = 12.sp)
                }
            }

            OutlinedTextField(
                value = itemSearch,
                onValueChange = { itemSearch = it },
                label = { Text("بحث داخل المجموعة (اسم الصنف أو الباركود)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val q = itemSearch.trim().lowercase()
            val groupItems = db.items.filter {
                it.category == activeGroup.name &&
                    (q.isEmpty() || it.name.lowercase().contains(q) || it.barcode.lowercase().contains(q))
            }

            if (groupItems.isEmpty()) {
                StorePanel {
                    Text("لا توجد أصناف في هذه المجموعة. اضغط إضافة صنف.", color = MutedText)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                    items(groupItems, key = { it.id }) { item ->
                        StorePanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("باركود: ${item.barcode.ifBlank { "—" }} · الوحدة: ${item.unit}", fontSize = 11.sp, color = MutedText)
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("التكلفة: ${formatMoney(item.cost, db.settings.currency)}", fontSize = 11.sp, color = MutedText)
                                        Text("البيع: ${formatMoney(item.price, db.settings.currency)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavBlue)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("الرصيد: ${formatNum(db.totalQtyOf(item))}", fontWeight = FontWeight.ExtraBold, color = ProfitGreen, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedButton(
                                        onClick = {
                                            editingItem = item
                                            showItemModal = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("تعديل", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGroupModal) {
        var groupName by remember { mutableStateOf("") }
        var groupUnit by remember { mutableStateOf(db.measureUnits.firstOrNull() ?: "حبة") }
        AlertDialog(
            onDismissRequest = { showGroupModal = false },
            title = { Text("إضافة مجموعة أصناف", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("اسم المجموعة *") },
                        placeholder = { Text("مثال: مشروبات") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    StoreDropdown(
                        label = "وحدة القياس *",
                        items = db.measureUnits,
                        selectedItem = groupUnit,
                        itemLabel = { it },
                        onSelect = { groupUnit = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (viewModel.addItemGroup(groupName, groupUnit)) {
                        showGroupModal = false
                    }
                }) { Text("حفظ المجموعة") }
            },
            dismissButton = { TextButton(onClick = { showGroupModal = false }) { Text("إلغاء") } }
        )
    }

    if (showItemModal) {
        ItemEditorDialog(
            viewModel = viewModel,
            db = db,
            editItem = editingItem,
            defaultGroupName = activeGroup?.name ?: "عام",
            defaultUnit = activeGroup?.unit ?: "حبة",
            onDismiss = { showItemModal = false }
        )
    }
}

@Composable
private fun ItemEditorDialog(
    viewModel: StoreViewModel,
    db: StoreDatabase,
    editItem: ItemModel?,
    defaultGroupName: String,
    defaultUnit: String,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(editItem?.name ?: "") }
    var barcode by remember { mutableStateOf(editItem?.barcode ?: "") }
    var category by remember { mutableStateOf(editItem?.category ?: defaultGroupName) }
    var unit by remember { mutableStateOf(editItem?.unit ?: defaultUnit) }
    var costStr by remember { mutableStateOf(editItem?.cost?.toString() ?: "0") }
    var marginStr by remember { mutableStateOf(editItem?.margin?.toString() ?: "0") }
    var openingStr by remember { mutableStateOf(if (editItem != null) db.totalQtyOf(editItem).toString() else "0") }
    var minStr by remember { mutableStateOf(editItem?.min?.toString() ?: "5") }

    val calcPrice = calcSalePrice(costStr.toDoubleOrNull() ?: 0.0, marginStr.toDoubleOrNull() ?: 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editItem != null) "تعديل الصنف" else "إضافة صنف جديد", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصنف *") }, singleLine = true)
                OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("الباركود") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("المجموعة") }, singleLine = true)
                StoreDropdown(
                    label = "الوحدة",
                    items = db.measureUnits,
                    selectedItem = unit,
                    itemLabel = { it },
                    onSelect = { unit = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costStr,
                        onValueChange = { costStr = it },
                        label = { Text("التكلفة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = marginStr,
                        onValueChange = { marginStr = it },
                        label = { Text("نسبة الربح %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = formatNum(calcPrice, 2),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("سعر البيع (محسوب تلقائياً)") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = openingStr,
                        onValueChange = { openingStr = it },
                        enabled = editItem == null,
                        label = { Text("الرصيد الافتتاحي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minStr,
                        onValueChange = { minStr = it },
                        label = { Text("حد التنبيه") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (viewModel.saveItem(
                        editId = editItem?.id,
                        name = name,
                        barcode = barcode,
                        category = category,
                        unit = unit,
                        cost = costStr.toDoubleOrNull() ?: 0.0,
                        margin = marginStr.toDoubleOrNull() ?: 0.0,
                        openingQty = openingStr.toDoubleOrNull() ?: 0.0,
                        minStock = minStr.toDoubleOrNull() ?: 5.0
                    )
                ) {
                    onDismiss()
                }
            }) { Text("حفظ الصنف") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

// ==================== BARCODE PRINT SCREEN ====================

@Composable
fun BarcodePrintScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val context = LocalContext.current

    var selectedItemId by remember { mutableStateOf<Long?>(null) }
    var copiesStr by remember { mutableStateOf("1") }
    val selectedItem = db.items.find { it.id == selectedItemId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {


        StorePanel {
            StoreDropdown(
                label = "اسم الصنف",
                items = db.items,
                selectedItem = selectedItem,
                itemLabel = { it.name },
                onSelect = {
                    selectedItemId = it.id
                    viewModel.ensureItemBarcode(it.id)
                },
                placeholder = "اختر الصنف"
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = copiesStr,
                onValueChange = { copiesStr = it },
                label = { Text("عدد الملصقات") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (selectedItem == null) {
                HintBanner("اختر اسم الصنف وسيتم إنشاء باركود تلقائياً إذا لم يكن مسجلاً.")
            } else {
                val code = selectedItem.barcode.ifBlank { "2900000000000" }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(10.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(selectedItem.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = InkText)
                    Spacer(modifier = Modifier.height(6.dp))
                    BarcodeCanvas(code = code, modifier = Modifier.fillMaxWidth(0.75f).height(64.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(code, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkText)
                    Text("السعر: ${formatMoney(selectedItem.price, db.settings.currency)}", fontSize = 12.sp, color = NavBlue, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (selectedItem == null) {
                            viewModel.showToast("اختر اسم الصنف أولاً")
                        } else {
                            val code = viewModel.ensureItemBarcode(selectedItem.id)
                            val copies = (copiesStr.toIntOrNull() ?: 1).coerceIn(1, 500)
                            val lines = List(copies) { idx ->
                                "${idx + 1}. ${selectedItem.name} | باركود: $code | السعر: ${formatMoney(selectedItem.price, db.settings.currency)}"
                            }
                            printNativeReport(context, "باركود_${selectedItem.name}", lines)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("🖨️ طباعة الباركود")
                }
                FilledTonalButton(
                    onClick = { viewModel.navigateTo(AppRoute.ITEMS) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("العودة إلى الأصناف")
                }
            }
        }
    }
}

// ==================== WAREHOUSES SCREEN ====================

@Composable
fun WarehousesScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db

    var showAddDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<WarehouseItem?>(null) }
    var inspectWarehouse by remember { mutableStateOf<WarehouseItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Button(onClick = { showAddDialog = true }) {
                Text("＋ مخزن جديد", fontSize = 12.sp)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            items(db.warehouses, key = { it.id }) { wh ->
                val availableCount = db.items.count { db.qtyInWh(it, wh.id) > 0 }
                StorePanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("🏬 ${wh.name}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Text("الموقع: ${wh.location.ifBlank { "—" }}", fontSize = 12.sp, color = MutedText)
                            Text("الأصناف المتوفرة: $availableCount", fontSize = 12.sp, color = NavBlue, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { inspectWarehouse = wh },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("عرض الأصناف", fontSize = 11.sp)
                            }
                            FilledTonalButton(
                                onClick = { renameTarget = wh },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("تعديل الاسم", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة مخزن جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المخزن *") }, singleLine = true)
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("الموقع أو الوصف") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (viewModel.addWarehouse(name, location)) showAddDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") } }
        )
    }

    if (renameTarget != null) {
        var newName by remember { mutableStateOf(renameTarget!!.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("تعديل اسم المخزن") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("اسم المخزن") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameWarehouse(renameTarget!!.id, newName)
                    renameTarget = null
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("إلغاء") } }
        )
    }

    if (inspectWarehouse != null) {
        val wh = inspectWarehouse!!
        val context = LocalContext.current
        var query by remember { mutableStateOf("") }
        val q = query.trim().lowercase()
        val rows = db.items.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.barcode.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
        val totalUnits = rows.sumOf { db.qtyInWh(it, wh.id) }
        AlertDialog(
            onDismissRequest = { inspectWarehouse = null },
            title = { Text("أصناف مخزن: ${wh.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "عدد الأصناف: ${rows.size} | إجمالي الكميات: ${formatNum(totalUnits)}",
                        fontSize = 11.sp,
                        color = MutedText
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("بحث داخل أصناف المخزن") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(rows, key = { it.id }) { item ->
                            val qty = db.qtyInWh(item, wh.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${item.category} · تكلفة ${formatMoney(item.cost, db.settings.currency)}", fontSize = 10.sp, color = MutedText)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${formatNum(qty)} ${item.unit}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    val (lbl, type) = when {
                                        qty <= 0 -> "نفد المخزون" to "bad"
                                        qty <= item.min -> "منخفض" to "warn"
                                        else -> "متوفر" to "ok"
                                    }
                                    StatusPill(lbl, type)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val lines = rows.map { item ->
                        val qty = db.qtyInWh(item, wh.id)
                        "${item.name} | باركود: ${item.barcode.ifBlank { "—" }} | الرصيد: ${formatNum(qty)} ${item.unit} | قيمة التكلفة: ${formatMoney(qty * item.cost, db.settings.currency)}"
                    }
                    printNativeReport(context, "أصناف_${wh.name}", lines)
                }) { Text("🖨️ طباعة") }
            },
            dismissButton = { TextButton(onClick = { inspectWarehouse = null }) { Text("إغلاق") } }
        )
    }
}

// ==================== TRANSFERS, STOCK, ANNUAL INVENTORY, MOVEMENT, SALES ====================

@Composable
fun TransfersScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db

    var fromWh by remember { mutableStateOf(db.warehouses.firstOrNull()?.id ?: 1L) }
    var toWh by remember { mutableStateOf(db.warehouses.getOrNull(1)?.id ?: db.warehouses.firstOrNull()?.id ?: 1L) }
    var itemId by remember { mutableStateOf(db.items.firstOrNull()?.id ?: 0L) }
    var qtyStr by remember { mutableStateOf("1") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        StorePanel {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoreDropdown(
                    label = "من مخزن",
                    items = db.warehouses,
                    selectedItem = db.warehouses.find { it.id == fromWh },
                    itemLabel = { it.name },
                    onSelect = { fromWh = it.id },
                    modifier = Modifier.weight(1f)
                )
                StoreDropdown(
                    label = "إلى مخزن",
                    items = db.warehouses,
                    selectedItem = db.warehouses.find { it.id == toWh },
                    itemLabel = { it.name },
                    onSelect = { toWh = it.id },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                StoreDropdown(
                    label = "الصنف",
                    items = db.items,
                    selectedItem = db.items.find { it.id == itemId },
                    itemLabel = { it.name },
                    onSelect = { itemId = it.id },
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = qtyStr,
                    onValueChange = { qtyStr = it },
                    label = { Text("الكمية") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { viewModel.makeTransfer(fromWh, toWh, itemId, qtyStr.toDoubleOrNull() ?: 0.0) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("تنفيذ التحويل")
            }
        }

        StorePanel {
            Text("سجل التحويلات", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(6.dp))
            if (db.transfers.isEmpty()) {
                Text("لا توجد تحويلات", color = MutedText)
            } else {
                db.transfers.reversed().forEach { t ->
                    val name = db.items.find { it.id == t.itemId }?.name ?: "—"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("من ${db.whName(t.from)} إلى ${db.whName(t.to)} · ${t.date}", fontSize = 11.sp, color = MutedText)
                        }
                        Text(formatNum(t.qty), fontWeight = FontWeight.ExtraBold, color = NavBlue)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun StockScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db

    var whId by remember { mutableStateOf(db.warehouses.firstOrNull()?.id ?: 1L) }
    var itemId by remember { mutableStateOf(db.items.firstOrNull()?.id ?: 0L) }
    var actualStr by remember { mutableStateOf("0") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        StorePanel {
            StoreDropdown(
                label = "المخزن",
                items = db.warehouses,
                selectedItem = db.warehouses.find { it.id == whId },
                itemLabel = { it.name },
                onSelect = { whId = it.id }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                StoreDropdown(
                    label = "الصنف",
                    items = db.items,
                    selectedItem = db.items.find { it.id == itemId },
                    itemLabel = { it.name },
                    onSelect = { itemId = it.id },
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = actualStr,
                    onValueChange = { actualStr = it },
                    label = { Text("الرصيد الفعلي") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { viewModel.adjustStock(whId, itemId, actualStr.toDoubleOrNull() ?: -1.0) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("حفظ التسوية")
            }
        }

        StorePanel {
            Text("أرصدة المخزن: ${db.whName(whId)}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(8.dp))
            db.items.forEach { item ->
                val q = db.qtyInWh(item, whId)
                val earliestExp = db.purchases
                    .filter { it.itemId == item.id && it.wh == whId && it.expiryDate.isNotEmpty() && it.remainingQty > 0 }
                    .minByOrNull { it.expiryDate }?.expiryDate ?: "—"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("الحد: ${formatNum(item.min)} · الانتهاء: $earliestExp", fontSize = 11.sp, color = MutedText)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${formatNum(q)} ${item.unit}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        StatusPill(if (q <= item.min) "منخفض" else "جيد", if (q <= item.min) "bad" else "ok")
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun AnnualInventoryScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val context = LocalContext.current

    val currentYear = Calendar.getInstance().get(Calendar.YEAR).toString()
    val years = remember(db.purchases, db.sales, uiState.version) {
        val set = sortedSetOf<String>(Comparator.reverseOrder())
        set.add(currentYear)
        db.purchases.forEach { p -> if (p.date.length >= 4) set.add(p.date.take(4)) }
        db.sales.forEach { s ->
            val y = s.key.ifBlank { s.date }.take(4)
            if (y.length == 4 && y.all { it.isDigit() }) set.add(y)
        }
        set.toList()
    }
    var selectedYear by remember { mutableStateOf(years.firstOrNull() ?: currentYear) }
    var query by remember { mutableStateOf("") }

    val q = query.trim().lowercase()
    val filteredItems = db.items.filter {
        q.isEmpty() || it.name.lowercase().contains(q) || it.barcode.lowercase().contains(q) || it.category.lowercase().contains(q)
    }

    var totBuyQty = 0.0
    var totBuyVal = 0.0
    var totSellQty = 0.0
    var totSellVal = 0.0
    var totRemQty = 0.0
    var totRemVal = 0.0

    val rows = filteredItems.map { item ->
        val pLines = db.purchases.filter { it.itemId == item.id && it.date.startsWith(selectedYear) }
        val bQty = pLines.sumOf { it.qty }
        val bVal = pLines.sumOf { it.total }
        var sQty = 0.0
        var sVal = 0.0
        db.sales.filter { it.status != "ملغاة" && (it.key.ifBlank { it.date }).startsWith(selectedYear) }
            .forEach { sale ->
                sale.items.filter { it.itemId == item.id }.forEach { si ->
                    sQty += si.qty
                    sVal += si.total
                }
            }
        val rQty = db.totalQtyOf(item)
        val rVal = rQty * item.cost
        totBuyQty += bQty; totBuyVal += bVal
        totSellQty += sQty; totSellVal += sVal
        totRemQty += rQty; totRemVal += rVal
        Triple(item, Triple(bQty, bVal, sQty), Triple(sVal, rQty, rVal))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            FilledTonalButton(onClick = {
                val lines = rows.map { (item, a, b) ->
                    "${item.name} | شراء: ${formatNum(a.first)} (${formatMoney(a.second, db.settings.currency)}) | بيع: ${formatNum(a.third)} (${formatMoney(b.first, db.settings.currency)}) | باقي: ${formatNum(b.second)} (${formatMoney(b.third, db.settings.currency)})"
                }
                printNativeReport(context, "الجرد_السنوي_$selectedYear", lines)
            }) {
                Text("طباعة")
            }
        }

        StorePanel {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoreDropdown(
                    label = "السنة",
                    items = years,
                    selectedItem = selectedYear,
                    itemLabel = { it },
                    onSelect = { selectedYear = it },
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("بحث بالباركود أو الصنف") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MetricStatCard("إجمالي الشراء", formatMoney(totBuyVal, db.settings.currency), Modifier.weight(1f))
            MetricStatCard("إجمالي البيع", formatMoney(totSellVal, db.settings.currency), Modifier.weight(1f), valueColor = ProfitGreen)
            MetricStatCard("قيمة الباقي", formatMoney(totRemVal, db.settings.currency), Modifier.weight(1f))
        }

        rows.forEach { (item, a, b) ->
            StorePanel {
                Text("${item.name} (${item.category} · ${item.unit})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الشراء: ${formatNum(a.first)}", fontSize = 12.sp)
                    Text(formatMoney(a.second, db.settings.currency), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("البيع: ${formatNum(a.third)}", fontSize = 12.sp)
                    Text(formatMoney(b.first, db.settings.currency), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProfitGreen)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الباقي: ${formatNum(b.second)}", fontSize = 12.sp)
                    Text(formatMoney(b.third, db.settings.currency), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavBlue)
                }
            }
        }
    }
}

@Composable
fun MovementScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db

    var filterItemId by remember { mutableStateOf(0L) } // 0 = all
    var filterWhId by remember { mutableStateOf(0L) }

    val itemChoices = listOf(0L to "كل الأصناف") + db.items.map { it.id to it.name }
    val whChoices = listOf(0L to "كل المخازن") + db.warehouses.map { it.id to it.name }

    val list = db.movements.filter {
        (filterItemId == 0L || it.itemId == filterItemId) &&
            (filterWhId == 0L || it.wh == filterWhId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        StorePanel {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoreDropdown(
                    label = "الصنف",
                    items = itemChoices,
                    selectedItem = itemChoices.find { it.first == filterItemId },
                    itemLabel = { it.second },
                    onSelect = { filterItemId = it.first },
                    modifier = Modifier.weight(1f)
                )
                StoreDropdown(
                    label = "المخزن",
                    items = whChoices,
                    selectedItem = whChoices.find { it.first == filterWhId },
                    itemLabel = { it.second },
                    onSelect = { filterWhId = it.first },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (list.isEmpty()) {
            StorePanel { Text("لا توجد حركات", color = MutedText) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                items(list) { m ->
                    val name = db.items.find { it.id == m.itemId }?.name ?: "—"
                    StorePanel {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.type} · $name", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${db.whName(m.wh)} · ${m.note} · ${m.date}", fontSize = 11.sp, color = MutedText)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (m.inQty > 0) Text("+${formatNum(m.inQty)} وارد", color = ProfitGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (m.outQty > 0) Text("-${formatNum(m.outQty)} منصرف", color = LossRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SalesScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    var returnForInvoiceId by remember { mutableStateOf<String?>(null) }
    var confirmCancelSaleId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        if (db.sales.isEmpty()) {
            StorePanel { Text("لا توجد فواتير بيع مسجلة", color = MutedText) }
        } else {
            db.sales.reversed().forEach { s ->
                StorePanel {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${s.id} — ${s.customer}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${s.date} · ${db.whName(s.warehouse)}", fontSize = 11.sp, color = MutedText)
                            Text(
                                "الإجمالي: ${formatMoney(s.total, db.settings.currency)} | المدفوع: ${formatMoney(s.paid, db.settings.currency)} | المتبقي: ${formatMoney(s.due, db.settings.currency)}",
                                fontSize = 11.sp,
                                color = NavBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        StatusPill(s.status, if (s.status == "ملغاة") "bad" else "ok")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = { viewModel.openSaleReceipt(s) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("طباعة", fontSize = 11.sp) }
                        if (s.status != "ملغاة") {
                            FilledTonalButton(
                                onClick = { returnForInvoiceId = s.id },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("مرتجع", fontSize = 11.sp) }
                            Button(
                                onClick = { confirmCancelSaleId = s.id },
                                colors = ButtonDefaults.buttonColors(containerColor = LossRed),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("إلغاء", fontSize = 11.sp) }
                        }
                    }
                }
            }
        }

        StorePanel {
            Text("فواتير المرتجع", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(6.dp))
            if (db.salesReturns.isEmpty()) {
                Text("لا توجد مرتجعات", color = MutedText, fontSize = 12.sp)
            } else {
                db.salesReturns.reversed().forEach { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("${r.id} (من ${r.invoiceId})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${r.customer} · ${r.date} · ${if (r.method == "cash") "نقداً" else "رصيد العميل"}", fontSize = 11.sp, color = MutedText)
                        }
                        Text(formatMoney(r.total, db.settings.currency), fontWeight = FontWeight.Bold, color = LossRed)
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    if (returnForInvoiceId != null) {
        SalesReturnDialog(
            viewModel = viewModel,
            preselectInvoiceId = returnForInvoiceId,
            onDismiss = { returnForInvoiceId = null }
        )
    }

    if (confirmCancelSaleId != null) {
        AlertDialog(
            onDismissRequest = { confirmCancelSaleId = null },
            title = { Text("تأكيد إلغاء الفاتورة") },
            text = { Text("إلغاء الفاتورة ${confirmCancelSaleId} وإعادة الكميات للمخزون؟") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelSale(confirmCancelSaleId!!)
                        confirmCancelSaleId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LossRed)
                ) { Text("إلغاء الفاتورة") }
            },
            dismissButton = { TextButton(onClick = { confirmCancelSaleId = null }) { Text("تراجع") } }
        )
    }
}
