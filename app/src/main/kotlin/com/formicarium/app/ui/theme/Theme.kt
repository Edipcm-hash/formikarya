package com.formicarium.app.ui.theme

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Ortak palet: koyu toprak başlıklar, sıcak kâğıt yüzeyler, kehribar ve kiremit vurgular.
val SoilDeep = Color(0xFF1C231A)
val SoilMid = Color(0xFF2E3729)
val Moss = Color(0xFF44543A)
val MossLight = Color(0xFFB9C9A1)
val Paper = Color(0xFFF3EDE0)
val PaperLight = Color(0xFFFAF6EC)
val PaperDim = Color(0xFFE7DECB)
val Ink = Color(0xFF1F211B)
val InkSoft = Color(0xFF5A584D)
val Amber = Color(0xFFE3AC56)
val AmberDeep = Color(0xFFA66A23)
val Terracotta = Color(0xFFB56243)
val TerracottaSoft = Color(0xFFE7B49B)
val Sage = Color(0xFF8CA07D)
val ClayLine = Color(0xFFCDBEA4)

private val LightColors = lightColorScheme(
    primary = Moss,
    onPrimary = PaperLight,
    primaryContainer = Color(0xFFD9E4C8),
    onPrimaryContainer = SoilDeep,
    secondary = Terracotta,
    onSecondary = PaperLight,
    secondaryContainer = Color(0xFFF1D4C1),
    onSecondaryContainer = Color(0xFF3D1D0D),
    tertiary = AmberDeep,
    onTertiary = PaperLight,
    tertiaryContainer = Color(0xFFF5DFB7),
    onTertiaryContainer = Color(0xFF3A2605),
    background = Paper,
    onBackground = Ink,
    surface = PaperLight,
    onSurface = Ink,
    surfaceVariant = PaperDim,
    onSurfaceVariant = InkSoft,
    outline = ClayLine,
    outlineVariant = Color(0xFFDDD1BC),
    error = Color(0xFF9D3D31),
    onError = Color.White,
    errorContainer = Color(0xFFF6DAD4),
    onErrorContainer = Color(0xFF4A120B),
)

private val DarkColors = darkColorScheme(
    primary = MossLight,
    onPrimary = Color(0xFF1B2A14),
    primaryContainer = Color(0xFF34452C),
    onPrimaryContainer = Color(0xFFDCE9CC),
    secondary = TerracottaSoft,
    onSecondary = Color(0xFF47200F),
    secondaryContainer = Color(0xFF5A3324),
    onSecondaryContainer = Color(0xFFF6D5C2),
    tertiary = Amber,
    onTertiary = Color(0xFF3E2B08),
    tertiaryContainer = Color(0xFF57421D),
    onTertiaryContainer = Color(0xFFF7E1B9),
    background = Color(0xFF171913),
    onBackground = Color(0xFFECE6D8),
    surface = Color(0xFF21241C),
    onSurface = Color(0xFFECE6D8),
    surfaceVariant = Color(0xFF303328),
    onSurfaceVariant = Color(0xFFCDC6B4),
    outline = Color(0xFF6B6658),
    outlineVariant = Color(0xFF3C3D32),
    error = Color(0xFFF0A59A),
    onError = Color(0xFF4D130B),
    errorContainer = Color(0xFF5D2119),
    onErrorContainer = Color(0xFFFFDAD4),
)

private val FormikaryaTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 42.sp, lineHeight = 46.sp, letterSpacing = (-0.5).sp),
    displaySmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 36.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 33.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 29.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.5.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 1.1.sp),
)

private val FormikaryaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun FormikaryaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = FormikaryaTypography,
        shapes = FormikaryaShapes,
        content = { FormikaryaTokenProvider(content) },
    )
}

/** Tür kartlarında kullanılan toprak tonlu renkler. */
fun speciesAccent(index: Int): Color = listOf(
    Color(0xFFB56243), // Messor — kiremit
    Color(0xFF7C5A43), // Camponotus — kahve
    Color(0xFFB3543F), // Formica — kızıl
    Color(0xFF495A4A), // Lasius — koyu yaprak
    Color(0xFFC18A3D), // Pheidole — kehribar
    Color(0xFF67765A), // Tetramorium — adaçayı
).getOrElse(index % 6) { Moss }
