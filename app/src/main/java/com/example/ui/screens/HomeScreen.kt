package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.StoreDropdown
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute
import com.example.viewmodel.StoreViewModel

data class DashboardTile(
    val route: AppRoute,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun HomeScreen(viewModel: StoreViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db

    var quickPayKind by remember { mutableStateOf<String?>(null) } // "customer" | "supplier" | "expense"
    var selectedCustomerId by remember { mutableStateOf(db.customers.firstOrNull()?.id) }
    var selectedSupplierId by remember { mutableStateOf(db.suppliers.firstOrNull()?.id) }
    var selectedExpenseAccountId by remember {
        mutableStateOf(db.expenseAccounts.firstOrNull { it.fixed == null }?.id)
    }

    val tiles = remember {
        listOf(
            DashboardTile(AppRoute.POS, "الكاشير", "إنشاء فواتير البيع", Icons.Default.ShoppingCart, NavBlue),
            DashboardTile(AppRoute.PURCHASES, "المشتريات", "إدخال فواتير الشراء", Icons.Default.MoveToInbox, Color(0xFFB45309)),
            DashboardTile(AppRoute.WAREHOUSES, "المخازن", "إدارة المستودعات", Icons.Default.Store, Color(0xFF475569)),
            DashboardTile(AppRoute.SUPPLIERS, "حسابات الموردين", "الأرصدة والسداد", Icons.Default.Factory, Color(0xFF9D2025)),
            DashboardTile(AppRoute.CUSTOMERS, "حسابات العملاء", "الديون والتحصيل", Icons.Default.People, Color(0xFF1D4ED8)),
            DashboardTile(AppRoute.CASHBOXES, "الصناديق", "القبض والصرف والأرصدة", Icons.Default.AccountBalanceWallet, GoldAccent),
            DashboardTile(AppRoute.EXPENSES, "المصروفات التشغيلية", "تسجيل ومتابعة مصروفات المتجر", Icons.Default.ReceiptLong, ProfitGreen)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Top 3 Quick Pay Buttons matching HTML .quick-pay-bar
            item(span = { GridItemSpan(columns) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickPayButton(
                        text = "تسديد مصروف",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_pay_expense_btn"),
                        onClick = {
                            val firstExp = db.expenseAccounts.firstOrNull { it.fixed == null }
                            if (firstExp == null) {
                                viewModel.showToast("أنشئ حساباً للمصروفات أولاً من صفحة المصروفات")
                            } else {
                                selectedExpenseAccountId = firstExp.id
                                quickPayKind = "expense"
                            }
                        }
                    )
                    QuickPayButton(
                        text = "تسديد لعميل",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_pay_customer_btn"),
                        onClick = {
                            if (db.customers.isEmpty()) {
                                viewModel.showToast("لا توجد حسابات عملاء بعد")
                            } else {
                                selectedCustomerId = db.customers.firstOrNull()?.id
                                quickPayKind = "customer"
                            }
                        }
                    )
                    QuickPayButton(
                        text = "تسديد مورد",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_pay_supplier_btn"),
                        onClick = {
                            if (db.suppliers.isEmpty()) {
                                viewModel.showToast("لا توجد حسابات موردين بعد")
                            } else {
                                selectedSupplierId = db.suppliers.firstOrNull()?.id
                                quickPayKind = "supplier"
                            }
                        }
                    )
                }
            }



            // Launcher Grid Cards
            items(tiles, key = { it.route.name }) { tile ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .testTag("tile_${tile.route.name.lowercase()}")
                        .clickable { viewModel.navigateTo(tile.route) },
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(SoftBlueTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.title,
                                tint = tile.tint,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = tile.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tile.subtitle,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Quick Pay Account / Expense Picker Dialog
    if (quickPayKind != null) {
        val kind = quickPayKind!!
        AlertDialog(
            onDismissRequest = { quickPayKind = null },
            title = {
                Text(
                    text = when (kind) {
                        "customer" -> "تسديد لعميل — اختر الحساب"
                        "supplier" -> "تسديد لمورد — اختر الحساب"
                        else -> "تسديد مصروف — اختر الحساب"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                when (kind) {
                    "customer" -> {
                        val sel = db.customers.find { it.id == selectedCustomerId } ?: db.customers.firstOrNull()
                        StoreDropdown(
                            label = "الحساب",
                            items = db.customers,
                            selectedItem = sel,
                            itemLabel = { it.name },
                            onSelect = { selectedCustomerId = it.id }
                        )
                    }
                    "supplier" -> {
                        val sel = db.suppliers.find { it.id == selectedSupplierId } ?: db.suppliers.firstOrNull()
                        StoreDropdown(
                            label = "الحساب",
                            items = db.suppliers,
                            selectedItem = sel,
                            itemLabel = { it.name },
                            onSelect = { selectedSupplierId = it.id }
                        )
                    }
                    else -> {
                        val expAccounts = db.expenseAccounts.filter { it.fixed == null }
                        val sel = expAccounts.find { it.id == selectedExpenseAccountId } ?: expAccounts.firstOrNull()
                        StoreDropdown(
                            label = "حساب المصروف",
                            items = expAccounts,
                            selectedItem = sel,
                            itemLabel = { it.name },
                            onSelect = { selectedExpenseAccountId = it.id }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when (kind) {
                        "customer" -> selectedCustomerId?.let { id ->
                            quickPayKind = null
                            viewModel.quickOpenAccountForPayment("customer", id)
                        }
                        "supplier" -> selectedSupplierId?.let { id ->
                            quickPayKind = null
                            viewModel.quickOpenAccountForPayment("supplier", id)
                        }
                        else -> selectedExpenseAccountId?.let { id ->
                            quickPayKind = null
                            viewModel.navigateTo(AppRoute.EXPENSES)
                            viewModel.setActiveExpenseAccount(id)
                        }
                    }
                }) {
                    Text("متابعة")
                }
            },
            dismissButton = {
                TextButton(onClick = { quickPayKind = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun QuickPayButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = NavBlueDark, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
