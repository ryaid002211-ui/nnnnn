package com.example.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SaleModel
import com.example.data.StoreDatabase
import com.example.data.formatMoney
import com.example.data.formatNum
import com.example.data.whName
import com.example.ui.theme.*
import java.io.FileOutputStream

@Composable
fun <T> StoreDropdown(
    label: String,
    items: List<T>,
    selectedItem: T?,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "اختر..."
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                .clickable(enabled = enabled && items.isNotEmpty()) { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedItem?.let(itemLabel) ?: placeholder,
                    fontSize = 13.sp,
                    color = if (selectedItem != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 320.dp)
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(itemLabel(item), fontSize = 13.sp) },
                        onClick = {
                            expanded = false
                            onSelect(item)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun StorePanel(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun MetricStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false
) {
    val activeBorder = if (selected) BorderStroke(2.dp, AccountBlueStart) else BorderStroke(1.dp, borderColor)
    Card(
        modifier = modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = activeBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    type: String = "ok" // "ok", "warn", "bad"
) {
    val (bg, fg) = when (type) {
        "bad" -> SoftRedBg to LossRed
        "warn" -> SoftWarnBg to SoftWarnText
        else -> SoftGreenBg to ProfitGreen
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(text = text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

@Composable
fun RoyalPageHeader(
    title: String,
    subtitle: String = "",
    gradientColors: List<Color> = listOf(AccountBlueStart, AccountBlueEnd),
    onBack: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(gradientColors))
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, AccountGoldBorder, RoundedCornerShape(12.dp))
                        .testTag("header_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (trailingAction != null) {
                trailingAction()
            } else {
                Spacer(modifier = Modifier.size(42.dp))
            }
        }
    }
}

@Composable
fun HintBanner(text: String, isDanger: Boolean = false) {
    val bg = if (isDanger) SoftRedBg else HintYellowBg
    val border = if (isDanger) Color(0xFFE8AAAA) else HintYellowBorder
    val fg = if (isDanger) Color(0xFF9D2424) else HintYellowText
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text(text = text, color = fg, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

// Pure Compose deterministic Code128-style barcode visual renderer
@Composable
fun BarcodeCanvas(code: String, modifier: Modifier = Modifier) {
    val bars = remember(code) { generateBarcodePattern(code) }
    Canvas(
        modifier = modifier
            .background(Color.White)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        if (bars.isEmpty()) return@Canvas
        val barWidth = size.width / bars.size
        bars.forEachIndexed { idx, isBar ->
            if (isBar) {
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(idx * barWidth, 0f),
                    size = Size(barWidth + 0.5f, size.height)
                )
            }
        }
    }
}

private fun generateBarcodePattern(code: String): List<Boolean> {
    val out = mutableListOf<Boolean>()
    // Start pattern
    out.addAll(listOf(true, true, false, true, false, false, true, true, false, false))
    for (ch in code) {
        val v = ch.code
        for (bit in 6 downTo 0) {
            out.add(((v shr bit) and 1) == 1)
        }
        out.add(false)
        out.add(true)
    }
    // Stop pattern
    out.addAll(listOf(true, true, false, false, false, true, true, false, true, true))
    return out
}

// Native Android PDF Print utility (100% pure Android PrintManager + PdfDocument)
fun printNativeReport(context: Context, jobTitle: String, lines: List<String>) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("$jobTitle.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            var page = pdf.startPage(pageInfo)
            var canvas: Canvas = page.canvas
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 13f
                color = android.graphics.Color.BLACK
            }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 18f
                isFakeBoldText = true
                color = android.graphics.Color.rgb(7, 84, 155)
            }
            var y = 48f
            val titleLayout = StaticLayout.Builder.obtain(jobTitle, 0, jobTitle.length, titlePaint, 515)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build()
            canvas.save()
            canvas.translate(40f, y)
            titleLayout.draw(canvas)
            canvas.restore()
            y += titleLayout.height + 16f

            var pageNum = 1
            for (line in lines) {
                if (y > 790f) {
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
                    canvas = page.canvas
                    y = 44f
                }
                val sl = StaticLayout.Builder.obtain(line, 0, line.length, paint, 515).build()
                canvas.save()
                canvas.translate(40f, y)
                sl.draw(canvas)
                canvas.restore()
                y += sl.height + 6f
            }
            pdf.finishPage(page)
            try {
                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdf.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            } finally {
                pdf.close()
            }
        }
    }
    printManager.print(jobTitle, adapter, null)
}

@Composable
fun SaleReceiptDialog(
    sale: SaleModel,
    db: StoreDatabase,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cur = db.settings.currency
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(db.settings.store, fontWeight = FontWeight.ExtraBold, color = NavBlue)
                Text("فاتورة بيع: ${sale.id}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("التاريخ: ${sale.date}", fontSize = 12.sp)
                Text("العميل: ${sale.customer}", fontSize = 12.sp)
                Text("المخزن: ${db.whName(sale.warehouse)}", fontSize = 12.sp)
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الصنف", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1.4f))
                    Text("ك", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(0.5f))
                    Text("السعر", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(0.8f))
                    Text("الإجمالي", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(0.9f))
                }
                sale.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.name, fontSize = 12.sp, modifier = Modifier.weight(1.4f))
                        Text(formatNum(item.qty), fontSize = 12.sp, modifier = Modifier.weight(0.5f))
                        Text(formatNum(item.price), fontSize = 12.sp, modifier = Modifier.weight(0.8f))
                        Text(formatNum(item.total), fontSize = 12.sp, modifier = Modifier.weight(0.9f))
                    }
                }
                HorizontalDivider()
                Text("الصافي: ${formatMoney(sale.total, cur)}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = NavBlue)
                Text("المدفوع: ${formatMoney(sale.paid, cur)}", fontSize = 12.sp, color = ProfitGreen)
                if (sale.paidCurrency != cur && sale.paidEntered > 0) {
                    Text(
                        "المستلم: ${formatNum(sale.paidEntered)} ${sale.paidCurrency} × ${sale.exchangeRate}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("المتبقي: ${formatMoney(sale.due, cur)}", fontSize = 12.sp, color = if (sale.due > 0) LossRed else MaterialTheme.colorScheme.onSurface)
                if (sale.change > 0) {
                    Text("النقد المرتجع: ${formatMoney(sale.change, cur)}", fontSize = 12.sp, color = GoldAccent)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val lines = buildList {
                    add(db.settings.store)
                    add("رقم الفاتورة: ${sale.id}")
                    add("التاريخ: ${sale.date}")
                    add("العميل: ${sale.customer} | المخزن: ${db.whName(sale.warehouse)}")
                    add("--------------------------------------")
                    sale.items.forEach {
                        add("${it.name} | ك: ${formatNum(it.qty)} × ${formatNum(it.price)} = ${formatMoney(it.total, cur)}")
                    }
                    add("--------------------------------------")
                    add("الإجمالي قبل الخصم: ${formatMoney(sale.subtotal, cur)}")
                    add("الخصم: ${formatMoney(sale.discount, cur)}")
                    add("الصافي: ${formatMoney(sale.total, cur)}")
                    add("المدفوع: ${formatMoney(sale.paid, cur)}")
                    add("المتبقي: ${formatMoney(sale.due, cur)}")
                }
                printNativeReport(context, "فاتورة_${sale.id}", lines)
            }) {
                Icon(Icons.Default.Print, contentDescription = "طباعة", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("طباعة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
fun ThematicDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(vertical = 4.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    )
}

@Composable
fun ThematicTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface
)

