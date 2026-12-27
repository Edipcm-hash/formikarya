package com.formicarium.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * v2.0 tasarım token'ları. Renk ve tipografi MaterialTheme'den gelir; boşluk, ölçü ve hareket
 * buradan okunur. Yeni Atlas/Defter/Saha yüzeyleri bu ölçeği paylaşır.
 */
@Immutable
data class FormikaryaSpacing(
    val hair: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 12.dp,
    val large: Dp = 16.dp,
    val screen: Dp = 20.dp,
    val section: Dp = 28.dp,
)

@Immutable
data class FormikaryaSizing(
    val minimumTouch: Dp = 48.dp,
    val readingMaxWidth: Dp = 860.dp,
    val twoColumnBreakpoint: Dp = 640.dp,
    val cardCorner: Dp = 20.dp,
)

val LocalFormikaryaSpacing = staticCompositionLocalOf { FormikaryaSpacing() }
val LocalFormikaryaSizing = staticCompositionLocalOf { FormikaryaSizing() }

@Composable
fun FormikaryaTokenProvider(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalFormikaryaSpacing provides FormikaryaSpacing(),
        LocalFormikaryaSizing provides FormikaryaSizing(),
        content = content,
    )
}
