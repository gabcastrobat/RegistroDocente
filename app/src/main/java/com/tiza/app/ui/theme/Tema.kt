package com.tiza.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tiza.app.R
import com.tiza.app.data.Escala

// ---- Paleta ----
val SunsetOrange = Color(0xFFF36B2E)
val Mango = Color(0xFFF59A1E)
val OceanWater = Color(0xFFC4E7E5)
val BrilliantBlue = Color(0xFF253C96)
val OilerNavy = Color(0xFF19244E)

// Derivados (tintes de la misma paleta, para fondos y bordes suaves)
val OceanSoft = Color(0xFFEEF8F7)
val NavySoft = Color(0xFF26346B)
val OrangeSoft = Color(0xFFFDE6DB)
val MangoSoft = Color(0xFFFDEFD9)

val Fredoka = FontFamily(
    Font(R.font.fredoka_500, FontWeight.Medium),
    Font(R.font.fredoka_600, FontWeight.SemiBold),
    Font(R.font.fredoka_700, FontWeight.Bold),
)

private val Claro = lightColorScheme(
    primary = BrilliantBlue, onPrimary = Color.White,
    primaryContainer = OceanWater, onPrimaryContainer = OilerNavy,
    secondary = Mango, onSecondary = OilerNavy,
    secondaryContainer = MangoSoft, onSecondaryContainer = OilerNavy,
    tertiary = SunsetOrange, onTertiary = Color.White,
    tertiaryContainer = OrangeSoft, onTertiaryContainer = Color(0xFF7A2A08),
    background = OceanSoft, onBackground = OilerNavy,
    surface = Color.White, onSurface = OilerNavy,
    surfaceVariant = Color(0xFFE2F1F0), onSurfaceVariant = Color(0xFF4A5680),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFF4FAF9),
    surfaceContainerLow = Color.White, surfaceContainerHighest = Color(0xFFE2F1F0),
    outline = Color(0xFFB4C6D0), outlineVariant = Color(0xFFD7E7E6),
    error = SunsetOrange, onError = Color.White,
)

private val Oscuro = darkColorScheme(
    primary = OceanWater, onPrimary = OilerNavy,
    primaryContainer = BrilliantBlue, onPrimaryContainer = Color.White,
    secondary = Mango, onSecondary = OilerNavy,
    secondaryContainer = Color(0xFF5A3A0A), onSecondaryContainer = MangoSoft,
    tertiary = SunsetOrange, onTertiary = Color.White,
    tertiaryContainer = Color(0xFF6B2A0E), onTertiaryContainer = OrangeSoft,
    background = Color(0xFF111A3A), onBackground = Color(0xFFE8F4F3),
    surface = OilerNavy, onSurface = Color(0xFFE8F4F3),
    surfaceVariant = NavySoft, onSurfaceVariant = Color(0xFFB9C9DE),
    surfaceContainer = OilerNavy, surfaceContainerHigh = NavySoft,
    surfaceContainerLow = OilerNavy, surfaceContainerHighest = Color(0xFF2F3E7A),
    outline = Color(0xFF4F5E94), outlineVariant = Color(0xFF2F3E7A),
    error = SunsetOrange, onError = Color.White,
)

private val base = Typography()
private val Tipos = Typography(
    displayLarge = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 64.sp, lineHeight = 64.sp),
    displayMedium = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 48.sp),
    displaySmall = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = base.bodyLarge, bodyMedium = base.bodyMedium, bodySmall = base.bodySmall,
    labelMedium = base.labelMedium, labelSmall = base.labelSmall,
)

private val Formas = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun TizaTheme(oscuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (oscuro) Oscuro else Claro, typography = Tipos, shapes = Formas, content = content)
}

/** Color semántico de una nota: naranja reprueba, mango raspando, azul bien. */
fun colorNota(valor: Double?): Color = when {
    valor == null -> Color(0xFF9AA6C4)
    valor < Escala.APRUEBA -> SunsetOrange
    valor < 4.0 -> Mango
    else -> BrilliantBlue
}

/** Texto legible sobre [colorNota]: navy sobre mango (contraste), blanco sobre el resto. */
fun colorSobreNota(valor: Double?): Color =
    if (valor != null && valor >= Escala.APRUEBA && valor < 4.0) OilerNavy else Color.White

fun Double.fmt(): String = String.format(java.util.Locale.US, "%.1f", this)
