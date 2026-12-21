package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core HTML palette (--nav, --nav2, --gold, --bg, --card, --text, --muted, --line, --green, --red)
val NavBlue = Color(0xFF07549B)
val NavBlueDark = Color(0xFF123B63)
val GoldAccent = Color(0xFFF39A08)
val PageBg = Color(0xFFEEF3F8)
val CardWhite = Color(0xFFFFFFFF)
val InkText = Color(0xFF172536)
val MutedText = Color(0xFF718096)
val BorderLine = Color(0xFFDFE7EF)
val ProfitGreen = Color(0xFF16845B)
val LossRed = Color(0xFFCF3F49)
val SoftBlueTint = Color(0xFFE8F0F8)
val SoftBlueText = Color(0xFF17466F)
val SoftGreenBg = Color(0xFFE3F4EB)
val SoftWarnBg = Color(0xFFFFF1D5)
val SoftWarnText = Color(0xFF93670B)
val SoftRedBg = Color(0xFFFFE6E7)
val HintYellowBg = Color(0xFFFFF8E7)
val HintYellowBorder = Color(0xFFF4DFAD)
val HintYellowText = Color(0xFF785A1B)

// Accounts & Cashboxes royal blue + warm gold border palette
val AccountBlueStart = Color(0xFF102F83)
val AccountBlueEnd = Color(0xFF1746A2)
val AccountGoldBorder = Color(0xFFD8C88F)
val CashboxBlueStart = Color(0xFF1D3F91)
val CashboxBlueEnd = Color(0xFF10255E)
val CashboxCardTint = Color(0xFFFFFDF7)

// Settings crimson drawer & sub-page palette
val SettingsRedStart = Color(0xFF9D2025)
val SettingsRedEnd = Color(0xFF650E16)
val SettingsBg = Color(0xFFF3F5FA)
val SettingsCardBorder = Color(0xFFE5D9D9)
val SettingsIconBg = Color(0xFFF7E9E8)

// Dark mode palette matching html body.yaface-dark-mode
val DarkBg = Color(0xFF101827)
val DarkCard = Color(0xFF1B2738)
val DarkInput = Color(0xFF172235)
val DarkBorder = Color(0xFF344257)
val DarkText = Color(0xFFE7EDF7)

val AccountGoldAccent = GoldAccent
val SettingsCrimsonStart = SettingsRedStart
val SettingsCrimsonEnd = SettingsRedEnd

fun parseHexColor(hex: String, fallback: Color = NavBlue): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

