package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.HintBanner
import com.example.ui.components.RoyalPageHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StoreDropdown
import com.example.ui.components.StorePanel
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute
import com.example.viewmodel.StoreViewModel

data class SettingEntry(val key: String, val title: String, val icon: ImageVector)

@Composable
fun SettingsScreen(viewModel: StoreViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val db = uiState.db
    val activeSub by viewModel.activeSettingsSubPage.collectAsState()
    val context = LocalContext.current

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
                viewModel.showToast("تم تصدير النسخة الاحتياطية بنجاح")
            }.onFailure {
                viewModel.showToast("تعذر حفظ ملف النسخة الاحتياطية")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                if (!json.isNullOrBlank()) {
                    viewModel.importBackupJson(json)
                } else {
                    viewModel.showToast("الملف فارغ")
                }
            }.onFailure {
                viewModel.showToast("تعذر قراءة ملف النسخة الاحتياطية")
            }
        }
    }

    val entries = remember {
        listOf(
            SettingEntry("activation", "تفعيل التطبيق", Icons.Default.VpnKey),
            SettingEntry("profile", "الملف الشخصي", Icons.Default.Person),
            SettingEntry("cashboxes", "الصناديق", Icons.Default.AccountBalanceWallet),
            SettingEntry("baseCurrency", "عملة التطبيق", Icons.Default.CurrencyExchange),
            SettingEntry("currencies", "العملات", Icons.Default.Paid),
            SettingEntry("appearance", "اللغة ومظهر التطبيق", Icons.Default.Language),
            SettingEntry("trash", "سلة المحذوفات", Icons.Default.DeleteSweep),
            SettingEntry("messages", "الرسائل والواتس", Icons.Default.Chat),
            SettingEntry("measureUnits", "وحدات القياس", Icons.Default.Straighten),
            SettingEntry("printing", "إعدادات الطباعة", Icons.Default.Print),
            SettingEntry("lock", "قفل التطبيق", Icons.Default.Lock),
            SettingEntry("ai", "التنبيهات الذكية", Icons.Default.NotificationsActive),
            SettingEntry("askAi", "تحليل بيانات المتجر الفوري", Icons.Default.Lightbulb),
            SettingEntry("drive", "تصدير ومشاركة النسخة السحابية", Icons.Default.CloudUpload),
            SettingEntry("backup", "النسخ الاحتياطي والاستعادة", Icons.Default.Backup),
            SettingEntry("support", "واتساب الدعم", Icons.Default.SupportAgent),
            SettingEntry("share", "مشاركة التطبيق", Icons.Default.Share)
        )
    }

    val crimsonGradient = listOf(SettingsCrimsonStart, SettingsCrimsonEnd)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (activeSub == null) {
            RoyalPageHeader(
                title = "الإعدادات",
                subtitle = "تخصيص التطبيق",
                gradientColors = crimsonGradient,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                entries.forEach { entry ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable {
                                when (entry.key) {
                                    "share" -> {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, db.settings.store)
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "${db.settings.store} — تطبيق Yaface Retail Pro لإدارة المتاجر والمخازن والمحاسبة"
                                            )
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة التطبيق"))
                                        }.onFailure {
                                            viewModel.showToast("لا يوجد تطبيق متاح للمشاركة على هذا الجهاز")
                                        }
                                    }
                                    else -> viewModel.openSettingsSubPage(entry.key)
                                }
                            }
                            .testTag("settings_item_${entry.key}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(entry.icon, contentDescription = entry.title, tint = SettingsCrimsonStart)
                                Text(entry.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = MutedText
                            )
                        }
                    }
                }
            }
        } else {
            val activeTitle = entries.find { it.key == activeSub }?.title ?: "الإعدادات"
            RoyalPageHeader(
                title = activeTitle,
                subtitle = "الإعدادات",
                gradientColors = crimsonGradient,
                onBack = { viewModel.openSettingsSubPage(null) }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeSub) {
                    "activation" -> ActivationSettingsContent(db)
                    "profile" -> ProfileSettingsContent(db, viewModel)
                    "cashboxes" -> CashboxesSettingsContent(db, viewModel)
                    "baseCurrency" -> BaseCurrencySettingsContent(db, viewModel)
                    "currencies" -> CurrenciesSettingsContent(db, viewModel)
                    "appearance" -> AppearanceSettingsContent(db, viewModel)
                    "trash" -> TrashSettingsContent(db)
                    "messages" -> MessagesSettingsContent(db, viewModel)
                    "measureUnits" -> MeasureUnitsSettingsContent(db, viewModel)
                    "printing" -> PrintingSettingsContent(db, viewModel)
                    "lock" -> AppLockSettingsContent(db, viewModel)
                    "ai" -> AiAlertsSettingsContent(db, viewModel)
                    "askAi" -> StoreAnalyticsInsightContent(db, viewModel.todayKey())
                    "drive" -> CloudShareBackupContent(
                        onShareBackup = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية - ${db.settings.store}")
                                putExtra(Intent.EXTRA_TEXT, viewModel.exportBackupJson())
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "حفظ أو مشاركة النسخة الاحتياطية"))
                            }.onFailure {
                                viewModel.showToast("لا يوجد تطبيق متاح للمشاركة على هذا الجهاز")
                            }
                        },
                        onExportFile = {
                            runCatching {
                                exportBackupLauncher.launch("yaface_backup_${viewModel.todayKey()}.json")
                            }.onFailure {
                                viewModel.showToast("تعذر فتح مدير الملفات على هذا الجهاز")
                            }
                        }
                    )
                    "backup" -> BackupRestoreContent(
                        onExport = { exportBackupLauncher.launch("yaface_backup_${viewModel.todayKey()}.json") },
                        onImport = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        onDeleteAll = { viewModel.deleteAllData() }
                    )
                    "support" -> SupportSettingsContent(db, viewModel) { phone ->
                        val url = "https://wa.me/$phone"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.onFailure {
                            viewModel.showToast("تعذر فتح واتساب على هذا الجهاز")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivationSettingsContent(db: StoreDatabase) {
    StorePanel {
        Text("حالة الترخيص والتفعيل", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        StatusPill("النسخة مفعّلة بالكامل", "ok")
        Spacer(Modifier.height(10.dp))
        Text("اسم المتجر: ${db.settings.store}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text("الإصدار: Yaface Retail Pro (Native Kotlin)", fontSize = 12.sp, color = MutedText)
        Text("تخزين البيانات: محلي آمن على الجهاز بدون حد أقصى للعمليات", fontSize = 12.sp, color = MutedText)
    }
}

@Composable
private fun ProfileSettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var store by remember(db.settings.store) { mutableStateOf(db.settings.store) }
    var owner by remember(db.settings.owner) { mutableStateOf(db.settings.owner) }
    var phone by remember(db.settings.phone) { mutableStateOf(db.settings.phone) }
    var address by remember(db.settings.address) { mutableStateOf(db.settings.address) }
    var email by remember(db.settings.email) { mutableStateOf(db.settings.email) }

    StorePanel {
        OutlinedTextField(value = store, onValueChange = { store = it }, label = { Text("اسم المتجر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("اسم المالك / المسؤول") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { viewModel.updateProfileSettings(store, owner, phone, address, email) },
            colors = ButtonDefaults.buttonColors(containerColor = SettingsCrimsonStart),
            modifier = Modifier.fillMaxWidth()
        ) { Text("حفظ الملف الشخصي") }
    }
}

@Composable
private fun CashboxesSettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var name by remember { mutableStateOf("") }
    var opening by remember { mutableStateOf("0") }
    StorePanel {
        Text("إضافة صندوق جديد", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصندوق") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = opening,
            onValueChange = { opening = it },
            label = { Text("الرصيد الافتتاحي") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (viewModel.addCashbox(name, opening.toDoubleOrNull() ?: 0.0)) {
                        name = ""
                        opening = "0"
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("＋ إضافة") }
            OutlinedButton(
                onClick = { viewModel.navigateTo(AppRoute.CASHBOXES) },
                modifier = Modifier.weight(1f)
            ) { Text("فتح الصناديق") }
        }
    }
    StorePanel {
        Text("الصناديق الحالية (${db.cashboxes.size})", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        db.cashboxes.forEach { b ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(b.name, fontWeight = FontWeight.SemiBold)
                Text(formatMoney(db.cashboxBalance(b.id), db.settings.currency), fontWeight = FontWeight.Bold, color = NavBlue)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun BaseCurrencySettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var selected by remember(db.settings.currency) { mutableStateOf(db.settings.currency) }
    StorePanel {
        Text("اختر عملة التطبيق الأساسية", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Text("سيتم تحويل أسعار صرف العملات الأخرى تلقائياً نسبةً إلى العملة المختارة.", fontSize = 11.sp, color = MutedText)
        Spacer(Modifier.height(10.dp))
        StoreDropdown(
            label = "العملة الأساسية",
            items = db.currencies,
            selectedItem = db.currencies.find { it.name == selected } ?: db.currencies.firstOrNull(),
            itemLabel = { "${it.name} (الصرف: ${formatNum(it.rate, 4)})" },
            onSelect = { selected = it.name }
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { viewModel.setBaseCurrency(selected) },
            colors = ButtonDefaults.buttonColors(containerColor = SettingsCrimsonStart),
            modifier = Modifier.fillMaxWidth()
        ) { Text("تطبيق العملة الأساسية") }
    }
}

@Composable
private fun CurrenciesSettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var newName by remember { mutableStateOf("") }
    var newRate by remember { mutableStateOf("") }
    var editingCurrency by remember { mutableStateOf<CurrencyItem?>(null) }

    StorePanel {
        Text("إضافة عملة جديدة", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("اسم العملة") }, singleLine = true, modifier = Modifier.weight(1.2f))
            OutlinedTextField(
                value = newRate,
                onValueChange = { newRate = it },
                label = { Text("سعر الصرف") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                if (viewModel.addCurrency(newName, newRate.toDoubleOrNull() ?: 0.0)) {
                    newName = ""
                    newRate = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("＋ إضافة العملة") }
    }

    StorePanel {
        Text("العملات المسجلة", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        db.currencies.forEach { c ->
            val isBase = c.name == db.settings.currency
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(c.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("سعر الصرف: ${formatNum(c.rate, 6)}", fontSize = 11.sp, color = MutedText)
                }
                if (isBase) {
                    StatusPill("أساسية", "ok")
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = { editingCurrency = c }) { Text("تعديل", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = { viewModel.deleteCurrency(c.name) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LossRed)
                        ) { Text("حذف", fontSize = 11.sp) }
                    }
                }
            }
            HorizontalDivider()
        }
    }

    if (editingCurrency != null) {
        var rInput by remember(editingCurrency) { mutableStateOf(editingCurrency!!.rate.toString()) }
        AlertDialog(
            onDismissRequest = { editingCurrency = null },
            title = { Text("تعديل سعر صرف ${editingCurrency!!.name}") },
            text = {
                OutlinedTextField(
                    value = rInput,
                    onValueChange = { rInput = it },
                    label = { Text("سعر الصرف مقابل ${db.settings.currency}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (viewModel.editCurrencyRate(editingCurrency!!.name, rInput.toDoubleOrNull() ?: 0.0)) {
                        editingCurrency = null
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingCurrency = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun AppearanceSettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var lang by remember(db.settings.language) { mutableStateOf(db.settings.language) }
    var themeHex by remember(db.settings.themeColor) { mutableStateOf(db.settings.themeColor) }
    var darkMode by remember(db.settings.darkMode) { mutableStateOf(db.settings.darkMode) }
    var compactUi by remember(db.settings.compactUi) { mutableStateOf(db.settings.compactUi) }

    val colorPresets = listOf("#07549B", "#16845B", "#B45309", "#9D2025", "#6D28D9")

    StorePanel {
        StoreDropdown(
            label = "لغة الواجهة",
            items = listOf("ar" to "العربية (RTL)", "en" to "English (LTR)"),
            selectedItem = if (lang == "en") "en" to "English (LTR)" else "ar" to "العربية (RTL)",
            itemLabel = { it.second },
            onSelect = { lang = it.first }
        )
        Spacer(Modifier.height(10.dp))
        Text("لون التطبيق الرئيسي", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            colorPresets.forEach { hex ->
                val c = parseHexColor(hex, NavBlue)
                val selected = themeHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(if (selected) 3.dp else 1.dp, if (selected) GoldAccent else Color.White, CircleShape)
                        .clickable { themeHex = hex }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("الوضع الليلي (Dark Mode)", fontSize = 14.sp)
            Switch(checked = darkMode, onCheckedChange = { darkMode = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("واجهة مدمجة (Compact)", fontSize = 14.sp)
            Switch(checked = compactUi, onCheckedChange = { compactUi = it })
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { viewModel.updateAppearanceSettings(lang, themeHex, darkMode, compactUi) },
            colors = ButtonDefaults.buttonColors(containerColor = SettingsCrimsonStart),
            modifier = Modifier.fillMaxWidth()
        ) { Text("حفظ وتطبيق المظهر") }
    }
}

@Composable
private fun TrashSettingsContent(db: StoreDatabase) {
    val cancelled = db.sales.filter { it.status == "ملغاة" }
    StorePanel {
        Text("الفواتير الملغاة (${cancelled.size})", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        if (cancelled.isEmpty()) {
            Text("سلة الفواتير الملغاة فارغة", color = MutedText, fontSize = 12.sp)
        } else {
            cancelled.reversed().forEach { s ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(s.id, fontWeight = FontWeight.Bold)
                        Text("${s.date} | ${s.customer}", fontSize = 11.sp, color = MutedText)
                    }
                    Text(formatMoney(s.total, db.settings.currency), color = LossRed, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun MessagesSettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var waPhone by remember(db.settings.waPhone) { mutableStateOf(db.settings.waPhone) }
    var sendInv by remember(db.settings.sendInvoiceWhatsApp) { mutableStateOf(db.settings.sendInvoiceWhatsApp) }
    var sendPay by remember(db.settings.sendPaymentWhatsApp) { mutableStateOf(db.settings.sendPaymentWhatsApp) }
    StorePanel {
        OutlinedTextField(
            value = waPhone,
            onValueChange = { waPhone = it },
            label = { Text("رقم واتساب المتجر") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("إرسال الفاتورة عبر واتساب", fontSize = 14.sp)
            Switch(checked = sendInv, onCheckedChange = { sendInv = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("إرسال إشعارات التسديد للعملاء", fontSize = 14.sp)
            Switch(checked = sendPay, onCheckedChange = { sendPay = it })
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { viewModel.updateMessageSettings(waPhone, sendInv, sendPay) },
            colors = ButtonDefaults.buttonColors(containerColor = SettingsCrimsonStart),
            modifier = Modifier.fillMaxWidth()
        ) { Text("حفظ إعدادات الرسائل") }
    }
}

@Composable
private fun MeasureUnitsSettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var newUnit by remember { mutableStateOf("") }
    StorePanel {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newUnit,
                onValueChange = { newUnit = it },
                label = { Text("وحدة قياس جديدة") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                if (viewModel.addMeasureUnit(newUnit)) newUnit = ""
            }) { Text("إضافة") }
        }
        Spacer(Modifier.height(10.dp))
        db.measureUnits.forEach { u ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(u, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                IconButton(onClick = { viewModel.removeMeasureUnit(u) }) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = LossRed)
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun PrintingSettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var paper by remember(db.settings.printPaper) { mutableStateOf(db.settings.printPaper) }
    var orient by remember(db.settings.printOrientation) { mutableStateOf(db.settings.printOrientation) }
    var header by remember(db.settings.printStoreHeader) { mutableStateOf(db.settings.printStoreHeader) }
    var printDate by remember(db.settings.printDate) { mutableStateOf(db.settings.printDate) }

    StorePanel {
        StoreDropdown(
            label = "مقاس الورق",
            items = listOf("A4", "Thermal 80mm", "Thermal 58mm"),
            selectedItem = paper,
            itemLabel = { it },
            onSelect = { paper = it }
        )
        Spacer(Modifier.height(8.dp))
        StoreDropdown(
            label = "اتجاه الطباعة",
            items = listOf("portrait" to "عمودي", "landscape" to "أفقي"),
            selectedItem = if (orient == "landscape") "landscape" to "أفقي" else "portrait" to "عمودي",
            itemLabel = { it.second },
            onSelect = { orient = it.first }
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("طباعة ترويسة المتجر", fontSize = 14.sp)
            Switch(checked = header, onCheckedChange = { header = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("طباعة التاريخ والوقت", fontSize = 14.sp)
            Switch(checked = printDate, onCheckedChange = { printDate = it })
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { viewModel.updatePrintSettings(paper, orient, header, printDate) },
            colors = ButtonDefaults.buttonColors(containerColor = SettingsCrimsonStart),
            modifier = Modifier.fillMaxWidth()
        ) { Text("حفظ إعدادات الطباعة") }
    }
}

@Composable
private fun AppLockSettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var enabled by remember(db.settings.appLockEnabled) { mutableStateOf(db.settings.appLockEnabled) }
    var pin by remember(db.settings.appPin) { mutableStateOf(db.settings.appPin) }

    StorePanel {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("تفعيل قفل التطبيق برمز PIN", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { if (it.length <= 8) pin = it.filter { ch -> ch.isDigit() } },
            label = { Text("رمز القفل (4 أرقام على الأقل)") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                if (enabled && pin.length < 4) {
                    viewModel.showToast("أدخل رمز قفل من 4 أرقام على الأقل")
                } else {
                    viewModel.updateAppLockSettings(enabled, pin)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = SettingsCrimsonStart),
            modifier = Modifier.fillMaxWidth()
        ) { Text("حفظ إعدادات القفل") }
    }
}

@Composable
private fun AiAlertsSettingsContent(db: StoreDatabase, viewModel: StoreViewModel) {
    var aiEnabled by remember(db.settings.aiEnabled) { mutableStateOf(db.settings.aiEnabled) }
    var lowStock by remember(db.settings.lowStockAlerts) { mutableStateOf(db.settings.lowStockAlerts) }
    var expiry by remember(db.settings.expiryAlerts) { mutableStateOf(db.settings.expiryAlerts) }
    var profit by remember(db.settings.profitAlerts) { mutableStateOf(db.settings.profitAlerts) }

    StorePanel {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("تنبيهات المتجر التلقائية", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Switch(checked = aiEnabled, onCheckedChange = { aiEnabled = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("تنبيه عند انخفاض المخزون", fontSize = 13.sp)
            Switch(checked = lowStock, onCheckedChange = { lowStock = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("تنبيه قبل انتهاء الصلاحية", fontSize = 13.sp)
            Switch(checked = expiry, onCheckedChange = { expiry = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("ملخص الربحية اليومي", fontSize = 13.sp)
            Switch(checked = profit, onCheckedChange = { profit = it })
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { viewModel.updateAiSettings(aiEnabled, lowStock, expiry, profit) },
            colors = ButtonDefaults.buttonColors(containerColor = SettingsCrimsonStart),
            modifier = Modifier.fillMaxWidth()
        ) { Text("حفظ التنبيهات") }
    }
}

@Composable
private fun StoreAnalyticsInsightContent(db: StoreDatabase, todayKey: String) {
    val cur = db.settings.currency
    val liveSales = db.sales.filter { it.status != "ملغاة" }
    val todaySales = liveSales.filter { it.key == todayKey }
    val lowItems = db.items.filter { val q = db.totalQtyOf(it); q > 0 && q <= it.min }
    val outItems = db.items.filter { db.totalQtyOf(it) <= 0 }
    val topDebtors = db.customers.filter { it.balance > 0 }.sortedByDescending { it.balance }.take(5)
    val totalCash = db.cashboxes.sumOf { db.cashboxBalance(it.id) }
    val totalOpex = db.operatingExpenses.sumOf { it.amount }

    StorePanel {
        Text("ملخص الحالة الفعلي من بيانات المتجر", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Text("• مبيعات اليوم: ${formatMoney(todaySales.sumOf { it.total }, cur)} (${todaySales.size} فاتورة)", fontSize = 13.sp)
        Text("• إجمالي السيولة في الصناديق: ${formatMoney(totalCash, cur)}", fontSize = 13.sp)
        Text("• إجمالي المصروفات التشغيلية: ${formatMoney(totalOpex, cur)}", fontSize = 13.sp)
        Text("• أصناف منخفضة: ${lowItems.size} | أصناف نفدت: ${outItems.size}", fontSize = 13.sp, color = if (outItems.isNotEmpty()) LossRed else ProfitGreen)
        if (topDebtors.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("أعلى أرصدة عملاء مدينة:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            topDebtors.forEach { c ->
                Text("  - ${c.name}: ${formatMoney(c.balance, cur)}", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CloudShareBackupContent(onShareBackup: () -> Unit, onExportFile: () -> Unit) {
    StorePanel {
        Text("مشاركة وحفظ النسخة الاحتياطية سحابياً", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Text("يمكنك تصدير نسخة JSON وحفظها مباشرة في Google Drive أو مشاركتها عبر التطبيقات المثبتة على جهازك.", fontSize = 12.sp, color = MutedText)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onExportFile, modifier = Modifier.fillMaxWidth()) {
            Text("حفظ ملف النسخة في التخزين / Drive")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onShareBackup, modifier = Modifier.fillMaxWidth()) {
            Text("مشاركة بيانات النسخة عبر التطبيقات")
        }
    }
}

@Composable
private fun BackupRestoreContent(
    onExport: () -> Unit,
    onImport: () -> Unit,
    onDeleteAll: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }

    StorePanel {
        Text("النسخ الاحتياطي والاستعادة", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Text("احتفظ بنسخة احتياطية من جميع الأصناف والفواتير والحسابات بصيغة JSON.", fontSize = 12.sp, color = MutedText)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onExport, modifier = Modifier.fillMaxWidth()) {
            Text("تصدير نسخة احتياطية (JSON)")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
            Text("استعادة من ملف نسخة احتياطية")
        }
    }

    StorePanel(borderColor = LossRed.copy(alpha = 0.4f)) {
        Text("منطقة الخطر", fontWeight = FontWeight.ExtraBold, color = LossRed, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        HintBanner("سيتم حذف جميع الأصناف والمخزون والفواتير والحسابات وإعادة المتجر للحالة الفارغة.", isDanger = true)
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { confirmReset = true },
            colors = ButtonDefaults.buttonColors(containerColor = LossRed),
            modifier = Modifier.fillMaxWidth()
        ) { Text("حذف جميع بيانات المتجر") }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("تأكيد حذف جميع البيانات", fontWeight = FontWeight.Bold, color = LossRed) },
            text = { Text("هل أنت متأكد تماماً؟ لا يمكن التراجع عن هذا الإجراء بدون نسخة احتياطية.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = LossRed),
                    onClick = {
                        confirmReset = false
                        onDeleteAll()
                    }
                ) { Text("نعم، احذف الكل") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SupportSettingsContent(
    db: StoreDatabase,
    viewModel: StoreViewModel,
    onOpenWhatsApp: (String) -> Unit
) {
    var phone by remember(db.settings.supportPhone) { mutableStateOf(db.settings.supportPhone) }
    StorePanel {
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("رقم واتساب الدعم الفني") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { viewModel.updateSupportPhone(phone) },
                modifier = Modifier.weight(1f)
            ) { Text("حفظ الرقم") }
            Button(
                onClick = {
                    val digits = phone.filter { it.isDigit() }
                    if (digits.isNotEmpty()) onOpenWhatsApp(digits)
                    else viewModel.showToast("أدخل رقم الهاتف أولاً")
                },
                colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                modifier = Modifier.weight(1f)
            ) { Text("مراسلة واتساب") }
        }
    }
}
