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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.StoreDropdown
import com.example.ui.components.StorePanel
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute
import com.example.viewmodel.StoreViewModel

@Composable
fun PosScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val cart by viewModel.cart.collectAsState()

    var selectedWarehouseId by remember(db.warehouses) {
        mutableStateOf(db.warehouses.firstOrNull()?.id ?: 1L)
    }
    var selectedCustomerId by remember(db.customers) {
        mutableStateOf(db.customers.firstOrNull()?.id ?: 1L)
    }
    var selectedCashboxId by remember(db.cashboxes) {
        mutableStateOf(db.cashboxes.firstOrNull()?.id ?: 1L)
    }
    var payType by remember { mutableStateOf("cash") } // "cash", "partial", "credit"
    var discountInput by remember { mutableStateOf("0") }
    var paidCurrency by remember(db.settings.currency) { mutableStateOf(db.settings.currency) }
    var paidInput by remember { mutableStateOf("0") }
    var searchQuery by remember { mutableStateOf("") }
    var showReturnDialog by remember { mutableStateOf(false) }

    val baseCurrency = db.settings.currency
    val subtotal = cart.sumOf { it.qty * it.price }
    val discount = maxOf(0.0, discountInput.toDoubleOrNull() ?: 0.0)
    val grandTotal = maxOf(0.0, subtotal - discount)

    LaunchedEffect(grandTotal, payType, paidCurrency) {
        if (payType == "cash" && paidCurrency == baseCurrency) {
            paidInput = formatNum(grandTotal, 2).replace(",", "")
        } else if (payType == "credit") {
            paidInput = "0"
        }
    }

    val paidEntered = paidInput.toDoubleOrNull() ?: 0.0
    val rate = db.currencyRate(paidCurrency)
    val basePaid = paidEntered * rate
    val due = maxOf(0.0, grandTotal - basePaid)
    val change = maxOf(0.0, basePaid - grandTotal)

    val filteredItems = remember(db.items, uiState.version, searchQuery, selectedWarehouseId) {
        val q = searchQuery.trim().lowercase()
        db.items.filter { item ->
            val matchesText = q.isEmpty() || item.name.lowercase().contains(q) || item.barcode.lowercase().contains(q)
            val hasStock = db.settings.negative || db.qtyInWh(item, selectedWarehouseId) > 0
            matchesText && hasStock
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {


        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(
                onClick = { viewModel.navigateTo(AppRoute.CASHBOXES) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Text("💰 الصناديق", fontSize = 11.sp, maxLines = 1)
            }
            FilledTonalButton(
                onClick = { showReturnDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pos_return_btn"),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Text("↩ مرتجع", fontSize = 11.sp, maxLines = 1)
            }
            FilledTonalButton(
                onClick = {
                    viewModel.clearCart()
                    discountInput = "0"
                    paidInput = "0"
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Text("تفريغ السلة", fontSize = 11.sp, maxLines = 1)
            }
        }

        // Products Panel
        StorePanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("بحث بالاسم أو الباركود", fontSize = 12.sp) },
                    placeholder = { Text("امسح الباركود أو اكتب الاسم...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (viewModel.addBarcodeOrSearchToCart(searchQuery, selectedWarehouseId)) {
                                searchQuery = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pos_search_input")
                )
                Button(
                    onClick = {
                        if (viewModel.addBarcodeOrSearchToCart(searchQuery, selectedWarehouseId)) {
                            searchQuery = ""
                        }
                    },
                    modifier = Modifier.height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "إضافة بالباركود")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            StoreDropdown(
                label = "المخزن",
                items = db.warehouses,
                selectedItem = db.warehouses.find { it.id == selectedWarehouseId } ?: db.warehouses.firstOrNull(),
                itemLabel = { it.name },
                onSelect = { selectedWarehouseId = it.id }
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("لا توجد أصناف مطابقة ومتاحة في هذا المخزن", color = MutedText, fontSize = 12.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 130.dp, max = 260.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val avail = db.qtyInWh(item, selectedWarehouseId)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pos_product_${item.id}")
                                .clickable { viewModel.addToCart(item.id, selectedWarehouseId) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${item.barcode.ifBlank { "بدون باركود" }} · متوفر ${formatNum(avail)} ${item.unit}",
                                    fontSize = 10.sp,
                                    color = MutedText,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(formatMoney(item.price, baseCurrency), color = NavBlue, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // Cart & Checkout Panel
        StorePanel {
            Text("سلة الفاتورة", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))

            if (cart.isEmpty()) {
                Text("السلة فارغة", color = MutedText, modifier = Modifier.padding(vertical = 14.dp))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cart.forEach { ci ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ci.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "${formatMoney(ci.price, baseCurrency)} × ${formatNum(ci.qty)} = ${formatMoney(ci.price * ci.qty, baseCurrency)}",
                                    fontSize = 11.sp,
                                    color = MutedText
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.updateCartQty(ci.itemId, -1.0, selectedWarehouseId) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Text("−", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                }
                                Text(formatNum(ci.qty), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                                IconButton(
                                    onClick = { viewModel.updateCartQty(ci.itemId, 1.0, selectedWarehouseId) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Text("+", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                }
                                IconButton(
                                    onClick = { viewModel.removeFromCart(ci.itemId) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "حذف", tint = LossRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الإجمالي قبل الخصم", fontSize = 13.sp)
                        Text(formatMoney(subtotal, baseCurrency), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = discountInput,
                            onValueChange = { discountInput = it },
                            label = { Text("الخصم") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        val payTypes = listOf("cash" to "نقداً", "partial" to "جزئي", "credit" to "آجل")
                        StoreDropdown(
                            label = "نوع الدفع",
                            items = payTypes,
                            selectedItem = payTypes.find { it.first == payType },
                            itemLabel = { it.second },
                            onSelect = {
                                payType = it.first
                                if (payType == "cash" && paidCurrency == baseCurrency) {
                                    paidInput = formatNum(grandTotal, 2).replace(",", "")
                                } else if (payType == "credit") {
                                    paidInput = "0"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StoreDropdown(
                            label = "العميل",
                            items = db.customers,
                            selectedItem = db.customers.find { it.id == selectedCustomerId } ?: db.customers.firstOrNull(),
                            itemLabel = { it.name },
                            onSelect = { selectedCustomerId = it.id },
                            modifier = Modifier.weight(1f)
                        )
                        StoreDropdown(
                            label = "الصندوق المستلم",
                            items = db.cashboxes,
                            selectedItem = db.cashboxes.find { it.id == selectedCashboxId } ?: db.cashboxes.firstOrNull(),
                            itemLabel = { it.name },
                            onSelect = { selectedCashboxId = it.id },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StoreDropdown(
                            label = "عملة المبلغ المدفوع",
                            items = db.currencies,
                            selectedItem = db.currencies.find { it.name == paidCurrency } ?: db.currencies.firstOrNull(),
                            itemLabel = { it.name },
                            onSelect = {
                                paidCurrency = it.name
                                if (it.name != baseCurrency) paidInput = "0"
                                else if (payType == "cash") paidInput = formatNum(grandTotal, 2).replace(",", "")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = paidInput,
                            onValueChange = { paidInput = it },
                            label = { Text("المبلغ المدفوع") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            enabled = payType != "credit",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ما يعادله بعملة التطبيق:", fontSize = 11.sp, color = MutedText)
                        Text(formatMoney(basePaid, baseCurrency), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المتبقي على العميل:", fontSize = 11.sp, color = MutedText)
                        Text(formatMoney(due, baseCurrency), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (due > 0) LossRed else ProfitGreen)
                    }
                    if (change > 0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("النقد المرتجع:", fontSize = 11.sp, color = MutedText)
                            Text(formatMoney(change, baseCurrency), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
                        }
                    }

                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الصافي", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Text(formatMoney(grandTotal, baseCurrency), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = NavBlue)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    val saved = viewModel.completeSale(
                        warehouseId = selectedWarehouseId,
                        customerId = selectedCustomerId,
                        cashboxId = selectedCashboxId,
                        payType = payType,
                        discount = discount,
                        paidCurrency = paidCurrency,
                        paidEnteredInput = paidEntered
                    )
                    if (saved != null) {
                        discountInput = "0"
                        paidInput = "0"
                        payType = "cash"
                        paidCurrency = baseCurrency
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pos_complete_sale_btn"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen, contentColor = Color.White)
            ) {
                Text("حفظ وإتمام البيع", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }

    if (showReturnDialog) {
        SalesReturnDialog(
            viewModel = viewModel,
            preselectInvoiceId = null,
            onDismiss = { showReturnDialog = false }
        )
    }
}

@Composable
fun SalesReturnDialog(
    viewModel: StoreViewModel,
    preselectInvoiceId: String?,
    onDismiss: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val validInvoices = remember(db.sales, uiState.version) {
        db.sales.filter { it.status != "ملغاة" }.reversed().take(300)
    }
    if (validInvoices.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("فاتورة مرتجعة") },
            text = { Text("لا توجد فواتير بيع للإرجاع") },
            confirmButton = { Button(onClick = onDismiss) { Text("حسناً") } }
        )
        return
    }

    var selectedInvoiceId by remember { mutableStateOf(preselectInvoiceId ?: validInvoices.first().id) }
    val selectedSale = validInvoices.find { it.id == selectedInvoiceId } ?: validInvoices.first()
    var method by remember { mutableStateOf("cash") }
    var boxId by remember { mutableStateOf(db.cashboxes.firstOrNull()?.id ?: 1L) }
    var dateStr by remember { mutableStateOf(viewModel.todayKey()) }
    val qtyInputs = remember(selectedSale.id) { mutableStateMapOf<Long, String>() }

    val returnTotal = selectedSale.items.sumOf { item ->
        val avail = maxOf(0.0, item.qty - db.returnedQtyOf(selectedSale.id, item.itemId))
        val q = minOf(maxOf(0.0, qtyInputs[item.itemId]?.toDoubleOrNull() ?: 0.0), avail)
        q * item.price
    }
    val applied = minOf(returnTotal, maxOf(0.0, selectedSale.due))
    val cashPart = if (method == "cash") returnTotal - applied else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("فاتورة مرتجعة", fontWeight = FontWeight.Bold) },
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
                    label = { Text("التاريخ (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                StoreDropdown(
                    label = "رقم الفاتورة الأصلية",
                    items = validInvoices,
                    selectedItem = selectedSale,
                    itemLabel = { "${it.id} — ${it.customer} — ${formatMoney(it.total, db.settings.currency)}" },
                    onSelect = { selectedInvoiceId = it.id }
                )
                val methods = listOf("cash" to "نقداً من الصندوق (بعد خصم الدين)", "credit" to "إضافة إلى رصيد العميل")
                StoreDropdown(
                    label = "طريقة الرد",
                    items = methods,
                    selectedItem = methods.find { it.first == method },
                    itemLabel = { it.second },
                    onSelect = { method = it.first }
                )
                StoreDropdown(
                    label = "الصندوق الذي يُصرف منه",
                    items = db.cashboxes,
                    selectedItem = db.cashboxes.find { it.id == boxId } ?: db.cashboxes.firstOrNull(),
                    itemLabel = { it.name },
                    onSelect = { boxId = it.id }
                )
                HorizontalDivider()
                selectedSale.items.forEach { item ->
                    val prev = db.returnedQtyOf(selectedSale.id, item.itemId)
                    val avail = maxOf(0.0, item.qty - prev)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("مباع: ${formatNum(item.qty)} | متاح: ${formatNum(avail)}", fontSize = 10.sp, color = MutedText)
                        }
                        OutlinedTextField(
                            value = qtyInputs[item.itemId] ?: "0",
                            onValueChange = { qtyInputs[item.itemId] = it },
                            enabled = avail > 0,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.width(85.dp)
                        )
                    }
                }
                HorizontalDivider()
                Text("إجمالي المرتجع: ${formatMoney(returnTotal, db.settings.currency)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("يُخصم من دين الفاتورة: ${formatMoney(applied, db.settings.currency)}", fontSize = 12.sp)
                Text(
                    if (method == "cash") "يُصرف نقداً للعميل: ${formatMoney(cashPart, db.settings.currency)}"
                    else "يُضاف إلى رصيد العميل: ${formatMoney(returnTotal, db.settings.currency)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (cashPart > 0) LossRed else ProfitGreen
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val map = selectedSale.items.associate { it.itemId to (qtyInputs[it.itemId]?.toDoubleOrNull() ?: 0.0) }
                    if (viewModel.saveSalesReturn(selectedSale.id, map, method, boxId, dateStr)) {
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen)
            ) {
                Text("حفظ السند")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
