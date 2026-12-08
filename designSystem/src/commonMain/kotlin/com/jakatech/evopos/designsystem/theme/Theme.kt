package com.jakatech.evopos.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cores de status do PDV: precisam ser lidas de longe, sob luz forte, por quem tem pressa. */
@Immutable
data class PosStatusColors(
    val success: Color = Color(0xFF00C853),
    val onSuccess: Color = Color.Black,
    val danger: Color = Color(0xFFFF5252),
    val onDanger: Color = Color.Black,
    val warning: Color = Color(0xFFFFD600),
    val onWarning: Color = Color.Black,
    val info: Color = Color(0xFF40C4FF),
    val onInfo: Color = Color.Black,
    val neutral: Color = Color(0xFF9E9E9E),
    val onNeutral: Color = Color.Black,
)

val LocalPosStatusColors = staticCompositionLocalOf { PosStatusColors() }

private val PosColors = darkColorScheme(
    primary = Color(0xFFFFD600),
    onPrimary = Color.Black,
    secondary = Color(0xFF40C4FF),
    onSecondary = Color.Black,
    background = Color(0xFF0A0A0A),
    onBackground = Color.White,
    surface = Color(0xFF1A1A1A),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFE0E0E0),
    error = Color(0xFFFF5252),
    onError = Color.Black,
    outline = Color(0xFF757575),
)

private val PosTypography = Typography(
    displayLarge = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 18.sp),
    bodyMedium = TextStyle(fontSize = 16.sp),
    labelLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
)

private val PosShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

/** Altura mínima de alvos de toque no caixa (maior que os 48dp do Material). */
val PosTouchTarget = 56.dp

@Composable
fun EvoPosTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PosColors, typography = PosTypography, shapes = PosShapes, content = content)
}
