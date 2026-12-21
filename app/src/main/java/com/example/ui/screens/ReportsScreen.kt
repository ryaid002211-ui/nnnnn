package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.StorePanel
import com.example.ui.components.printNativeReport
import com.example.ui.theme.*
import com.example.viewmodel.StoreViewModel

@Composable
fun ReportsScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val cur = db.settings.currency

    val live = remember(db.sales, uiState.version) { db.sales.filter { it.status != "ملغاة" } }
    val rets = db.salesReturns
    val pRets = db.purchaseReturns
    val invs = remember(db.purchases, uiState.version) { db.purchaseInvoices() }

    val pv: (Long) -> Double = { id -> db.items.find { it.id == id }?.price ?: 0.0 }

    // 1. البضاعة
    val buyCost = db.purchases.sumOf { it.qty * it.cost } - pRets.sumOf { it.total }
    val buyPrice = db.purchases.sumOf { it.qty * pv(it.itemId) } - pRets.sumOf { r -> r.items.sumOf { it.qty * pv(it.itemId) } }
    val soldCost = live.sumOf { it.cost } - rets.sumOf { it.cost }
    val soldPrice = live.sumOf { it.total } - rets.sumOf { it.total }
    val expCost = db.expiryLosses.sumOf { it.amount }
    val expPrice = db.expiryLosses.sumOf { it.qty * pv(it.itemId) }
    var remCost = 0.0
    var remPrice = 0.0
    db.items.forEach { i ->
        val q = db.totalQtyOf(i)
        remCost += q * i.cost
        remPrice += q * i.price
    }

    // 2. الصناديق
    val custPay = db.customers.sumOf { c -> c.transactions.filter { it.type == "تسديد" }.sumOf { it.credit } }
    val fxRows = db.cash.filter { it.type.startsWith("فارق صرف") }
    val fxGain = fxRows.filter { it.amount > 0 }.sumOf { it.amount }
    val fxLoss = -fxRows.filter { it.amount < 0 }.sumOf { it.amount }
    val supPay = invs.sumOf { it.lines.firstOrNull()?.paidAmount ?: 0.0 } - pRets.sumOf { it.cashPart } + db.supplierPayments.sumOf { it.amount }
    val opex = db.operatingExpenses.sumOf { it.amount }
    val boxesTotal = db.cashboxes.sumOf { db.cashboxBalance(it.id) }
    val cashSalesIn = live.sumOf { it.paid } - rets.sumOf { it.cashPart }

    // 3 & 4. المشتريات والمبيعات
    val purTotal = invs.sumOf { it.lines.firstOrNull()?.invoiceTotal ?: 0.0 } - pRets.sumOf { it.total }
    val purPaid = invs.sumOf { it.lines.firstOrNull()?.paidAmount ?: 0.0 } - pRets.sumOf { it.cashPart }
    val purDue = invs.sumOf { db.purchaseDueLeft(it.ref) }
    val cashSold = live.filter { it.due == 0.0 }.sumOf { it.total }
    val partPaid = live.filter { it.due > 0.0 }.sumOf { it.paid }
    val salesDue = live.sumOf { it.due }

    // 5. الأرباح
    val gross = soldPrice - soldCost
    val fxNet = fxGain - fxLoss
    val net = gross + fxNet - opex - expCost

    // Expense groups
    val expGroups = remember(db.operatingExpenses, uiState.version) {
        db.operatingExpenses.groupBy { it.category.ifBlank { "مصروفات أخرى" } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Heading + Print
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            OutlinedButton(
                onClick = {
                    val lines = buildList {
                        add("${db.settings.store} — التقرير المالي الشامل")
                        add("== البضاعة ==")
                        add("إجمالي البضاعة: شراء ${formatMoney(buyCost, cur)} | بيع ${formatMoney(buyPrice, cur)}")
                        add("المباعة: تكلفة ${formatMoney(soldCost, cur)} | بيع ${formatMoney(soldPrice, cur)}")
                        add("المنتهية: تكلفة ${formatMoney(expCost, cur)} | بيع ${formatMoney(expPrice, cur)}")
                        add("الباقي بالمخزن: تكلفة ${formatMoney(remCost, cur)} | بيع ${formatMoney(remPrice, cur)}")
                        add("== الصناديق ==")
                        add("مبيعات نقداً: ${formatMoney(cashSalesIn, cur)}")
                        add("تسديد العملاء: ${formatMoney(custPay, cur)}")
                        add("فوارق لكم: ${formatMoney(fxGain, cur)} | عليكم: ${formatMoney(fxLoss, cur)}")
                        add("تسديد الموردين: ${formatMoney(supPay, cur)}")
                        add("المصروفات التشغيلية: ${formatMoney(opex, cur)}")
                        add("الرصيد الباقي بالصناديق: ${formatMoney(boxesTotal, cur)}")
                        add("== الأرباح ==")
                        add("مجمل ربح البضاعة: ${formatMoney(gross, cur)}")
                        add("صافي صرف العملات: ${formatMoney(fxNet, cur)}")
                        add("الباقي ربح (صافي الربح): ${formatMoney(net, cur)}")
                    }
                    printNativeReport(context, "تقرير_الأرباح", lines)
                },
                modifier = Modifier.testTag("print_reports_btn")
            ) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("طباعة", fontSize = 12.sp)
            }
        }

        // 1. البضاعة
        StorePanel {
            Text("البضاعة", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                Text("البند", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MutedText, modifier = Modifier.weight(1.3f))
                Text("بسعر الشراء", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MutedText, modifier = Modifier.weight(0.9f))
                Text("بسعر البيع", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MutedText, modifier = Modifier.weight(0.9f))
            }
            HorizontalDivider()
            GoodsReportRow("إجمالي البضاعة", formatMoney(buyCost, cur), formatMoney(buyPrice, cur))
            GoodsReportRow("إجمالي البضاعة المباعة", formatMoney(soldCost, cur), formatMoney(soldPrice, cur))
            GoodsReportRow("إجمالي البضاعة المنتهية", formatMoney(expCost, cur), formatMoney(expPrice, cur))
            GoodsReportRow("الباقي من البضاعة في المخزن", formatMoney(remCost, cur), formatMoney(remPrice, cur))
        }

        // 2. المبالغ للصناديق
        StorePanel {
            Text("المبالغ للصناديق", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            SimpleReportRow("البضاعة المباعة نقداً (المحصّل من الفواتير)", formatMoney(cashSalesIn, cur))
            SimpleReportRow("إجمالي تسديد العملاء", formatMoney(custPay, cur))
            SimpleReportRow("فوارق العملات لكم", formatMoney(fxGain, cur), ProfitGreen)
            SimpleReportRow("فوارق العملات عليكم", formatMoney(fxLoss, cur), LossRed)
            SimpleReportRow("إجمالي تسديد مشتريات الموردين", formatMoney(supPay, cur))
            SimpleReportRow("إجمالي سحب المصروفات التشغيلية عليكم", formatMoney(opex, cur), LossRed)
            SimpleReportRow("الرصيد الباقي في الصناديق", formatMoney(boxesTotal, cur), NavBlue, bold = true)
        }

        // 3. المشتريات
        StorePanel {
            Text("المشتريات", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            SimpleReportRow("البضاعة المشتراة (صافي المرتجعات)", formatMoney(purTotal, cur))
            SimpleReportRow("البضاعة المسددة", formatMoney(purPaid, cur), ProfitGreen)
            SimpleReportRow("الباقي (دين للموردين)", formatMoney(purDue, cur), LossRed)
        }

        // 4. المبيعات نقد
        StorePanel {
            Text("المبيعات نقد", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            SimpleReportRow("البضاعة المباعة نقد (فواتير مسددة بالكامل)", formatMoney(cashSold, cur), ProfitGreen)
            SimpleReportRow("مبالغ التسديد (فواتير مسددة جزئياً)", formatMoney(partPaid, cur))
            SimpleReportRow("المبالغ الباقية على العملاء", formatMoney(salesDue, cur), LossRed)
        }

        // 5. الأرباح
        StorePanel {
            Text("الأرباح", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            SimpleReportRow("البضاعة المباعة (صافي المبيعات)", formatMoney(soldPrice, cur))
            SimpleReportRow("تكلفة شراء البضاعة المباعة", formatMoney(soldCost, cur))
            SimpleReportRow("الربح للبضاعة المباعة", formatMoney(gross, cur), NavBlue)
            SimpleReportRow("مبالغ صرف العملات (صافي)", formatMoney(fxNet, cur), if (fxNet >= 0) ProfitGreen else LossRed)
            SimpleReportRow("المصروفات التشغيلية", formatMoney(opex, cur), LossRed)
            SimpleReportRow("بضايع منتهية الصلاحية (بسعر الشراء)", formatMoney(expCost, cur), LossRed)
            SimpleReportRow(
                "الباقي ربح",
                formatMoney(net, cur),
                if (net >= 0) ProfitGreen else LossRed,
                bold = true
            )
        }

        // 6. ربحية الفواتير
        StorePanel {
            Text("ربحية الفواتير", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            if (live.isEmpty()) {
                Text("لا توجد بيانات", color = MutedText, fontSize = 12.sp)
            } else {
                live.reversed().take(50).forEach { s ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(s.id, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(s.date, fontSize = 10.sp, color = MutedText)
                            Text("تكلفة: ${formatMoney(s.cost, cur)} | مدفوع: ${formatMoney(s.paid, cur)}", fontSize = 10.sp, color = MutedText)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("بيع: ${formatMoney(s.total, cur)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("ربح: ${formatMoney(s.profit, cur)}", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = if (s.profit >= 0) ProfitGreen else LossRed)
                            if (s.due > 0) Text("متبقي: ${formatMoney(s.due, cur)}", fontSize = 10.sp, color = LossRed)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }

        // 7. ملخص المصروفات التشغيلية
        StorePanel {
            Text("ملخص المصروفات التشغيلية", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(6.dp))
            if (expGroups.isEmpty()) {
                Text("لا توجد مصروفات مسجلة", color = MutedText, fontSize = 12.sp)
            } else {
                expGroups.forEach { (cat, list) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("$cat (${list.size})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(formatMoney(list.sumOf { it.amount }, cur), fontWeight = FontWeight.Bold, color = LossRed, fontSize = 13.sp)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun GoodsReportRow(label: String, costStr: String, priceStr: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.3f))
        Text(costStr, fontSize = 11.sp, color = MutedText, modifier = Modifier.weight(0.9f))
        Text(priceStr, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NavBlue, modifier = Modifier.weight(0.9f))
    }
    HorizontalDivider()
}

@Composable
private fun SimpleReportRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, modifier = Modifier.weight(1.4f))
        Text(value, fontSize = if (bold) 14.sp else 12.sp, fontWeight = FontWeight.ExtraBold, color = valueColor)
    }
    HorizontalDivider()
}
