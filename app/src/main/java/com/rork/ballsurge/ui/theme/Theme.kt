package com.rork.ballsurge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rork.ballsurge.R

object Surge {
    val Charcoal = Color(0xFF0C0E14)
    val Panel = Color(0xE6121520)
    val PanelHi = Color(0xFF1B2030)
    val Stroke = Color(0x33FFFFFF)
    val Orange = Color(0xFFFF7A1A)
    val OrangeDeep = Color(0xFFE2480A)
    val Gold = Color(0xFFFFC83D)
    val Cyan = Color(0xFF22D3EE)
    val Pink = Color(0xFFFF2E88)
    val Felt = Color(0xFF0B6B4A)
    val Wood = Color(0xFF6B3A1E)
    val Text = Color(0xFFF5F6FA)
    val TextDim = Color(0xFF9A9FB8)
    val Win = Color(0xFF3BD37A)
    val Loss = Color(0xFFFF4D5E)
    val Navy = Color(0xFF0E1C40)
    val NavyDeep = Color(0xFF060C20)
    val NavyLine = Color(0xFF3A5A9A)
    val GoldTrim = Color(0xFFE2B04A)
    val GoldDeep = Color(0xFF8A5E12)
    val Royal = Color(0xFF1E5BD8)
    val RoyalDeep = Color(0xFF0A2470)
    val Crimson = Color(0xFFC0262E)
    val CrimsonDeep = Color(0xFF4E0B0D)
    val Amber = Color(0xFFEA951E)
    val AmberDeep = Color(0xFF6E3F04)
    val Emerald = Color(0xFF23A84A)
    val EmeraldDeep = Color(0xFF07401A)
    val Lime = Color(0xFF4FF74A)
}

val SairaCondensed = FontFamily(
    Font(R.font.saira_medium, FontWeight.Medium),
    Font(R.font.saira_semibold, FontWeight.SemiBold),
    Font(R.font.saira_bold, FontWeight.Bold),
    Font(R.font.saira_extrabold, FontWeight.ExtraBold),
    Font(R.font.saira_black, FontWeight.Black),
)

private val SurgeTypography = Typography(
    displayLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Black, fontSize = 56.sp),
    headlineLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Black, fontSize = 34.sp),
    headlineMedium = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp),
    titleLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.Bold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = SairaCondensed, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Surge.Orange,
            onPrimary = Color.White,
            secondary = Surge.Cyan,
            tertiary = Surge.Gold,
            background = Surge.Charcoal,
            onBackground = Surge.Text,
            surface = Surge.PanelHi,
            onSurface = Surge.Text,
        ),
        typography = SurgeTypography,
        content = content,
    )
}
