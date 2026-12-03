package com.he.egress.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object C {
    val Bg0 = Color(0xFF06050B)
    val Bg1 = Color(0xFF0B0818)
    val Surface = Color(0xFF16122A)
    val SurfaceHi = Color(0xFF1E1938)
    val Border = Color(0x22FFFFFF)

    val Primary = Color(0xFF8B5CFF)
    val PrimaryDim = Color(0xFF6D45D6)
    val Cyan = Color(0xFF22D3EE)
    val Pink = Color(0xFFF472B6)
    val Success = Color(0xFF34D399)
    val Error = Color(0xFFF87171)
    val Warn = Color(0xFFFBBF24)

    val TextHi = Color(0xFFF4F2FF)
    val TextMid = Color(0xFFA39EC4)
    val TextLo = Color(0xFF6B6788)
}

private val Colors = darkColorScheme(
    primary = C.Primary,
    onPrimary = Color.White,
    secondary = C.Cyan,
    onSecondary = Color.Black,
    tertiary = C.Pink,
    background = C.Bg0,
    onBackground = C.TextHi,
    surface = C.Surface,
    onSurface = C.TextHi,
    error = C.Error
)

private val Type = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Black, fontSize = 56.sp, letterSpacing = (-2).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, letterSpacing = (-1).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.5.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.5.sp)
)

@Composable
fun EgressTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Type, content = content)
}
