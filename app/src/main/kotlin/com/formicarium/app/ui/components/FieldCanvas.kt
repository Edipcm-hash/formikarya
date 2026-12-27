package com.formicarium.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.formicarium.app.ui.theme.SoilDeep
import com.formicarium.app.ui.theme.SoilMid
import com.formicarium.app.ui.theme.speciesAccent
import com.formicarium.domain.model.FoodKind
import com.formicarium.snapshot.WorldFrame
import kotlin.math.sqrt

val SeedGold = Color(0xFFD4A254)
val HoneydewAmber = Color(0xFFECC061)
val PreyCoral = Color(0xFFC96A59)

fun patchColor(kind: FoodKind): Color = when (kind) {
    FoodKind.SEEDS -> SeedGold
    FoodKind.HONEYDEW -> HoneydewAmber
    FoodKind.PREY -> PreyCoral
    FoodKind.FUNGUS -> Color(0xFF9BB47B)
}

/**
 * v2.0: Ortak dış alanın gözlem haritası artık değişmez WorldFrame'den çizilir. Besin yamaları,
 * koloni girişleri ve bölge payları frame'den gelir; mutable WorldState veya feromon dizilerine
 * erişim yoktur. (Eski mini haritadaki ağır feromon nokta bulutu kaldırıldı.)
 */
@Composable
fun FieldCanvas(frame: WorldFrame, modifier: Modifier = Modifier) {
    val width = frame.fieldWidth.coerceAtLeast(1)
    val height = frame.fieldHeight.coerceAtLeast(1)
    if (frame.colonies.isEmpty() && frame.foods.isEmpty()) {
        Box(modifier.fillMaxWidth().aspectRatio(width.toFloat() / height.toFloat()).clip(RoundedCornerShape(20.dp)).background(SoilDeep))
        return
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(width.toFloat() / height.toFloat())
            .clip(RoundedCornerShape(20.dp))
            .background(SoilDeep),
    ) {
        Canvas(Modifier.fillMaxSize().padding(1.dp)) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF34402C), SoilMid, SoilDeep),
                    center = Offset(size.width * 0.45f, size.height * 0.34f),
                    radius = size.maxDimension * 0.72f,
                ),
            )
            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 11f), 0f)
            for (i in 1..5) {
                val y = size.height * (0.14f + i * 0.15f)
                drawLine(
                    color = Color(0xFFE6D5AE).copy(alpha = 0.055f), start = Offset(0f, y),
                    end = Offset(size.width, y + (i - 2) * 3f), strokeWidth = 1.1f, pathEffect = dash,
                )
            }
            val cellW = size.width / width
            val cellH = size.height / height
            val manyColonies = frame.colonies.size > 8
            frame.colonies.forEachIndexed { index, colony ->
                val center = Offset((colony.entranceX + 0.5f) * cellW, (colony.entranceY + 0.5f) * cellH)
                val radius = (cellW * (if (manyColonies) 2.4f + colony.territoryShare.toFloat() * 8f else 4f + colony.territoryShare.toFloat() * 18f))
                    .coerceAtLeast(cellW * 2f)
                drawCircle(color = speciesAccent(index).copy(alpha = if (manyColonies) 0.06f else 0.12f), radius = radius, center = center)
                drawCircle(color = speciesAccent(index).copy(alpha = 0.9f), radius = (cellW * 1.1f).coerceAtLeast(2.4f), center = center)
                drawCircle(color = Color(0xFFF8F1E2).copy(alpha = 0.78f), radius = (cellW * 0.42f).coerceAtLeast(1.3f), center = center)
            }
            for (patch in frame.foods) {
                val center = Offset((patch.x + 0.5f) * cellW, (patch.y + 0.5f) * cellH)
                val fill = if (patch.capacityWde > 0.0) (patch.amountWde / patch.capacityWde).coerceIn(0.12, 1.0) else 0.12
                val fillF = fill.toFloat()
                val radius = (cellW * (3.6f + 4.2f * sqrt(fill))).toFloat().coerceAtLeast(cellW * 2.2f)
                drawCircle(color = patchColor(patch.kind).copy(alpha = 0.16f), radius = radius * 1.45f, center = center)
                drawCircle(
                    color = patchColor(patch.kind).copy(alpha = 0.22f + 0.38f * fillF),
                    radius = radius, center = center,
                    style = Stroke(width = (cellW * 0.8f).coerceAtLeast(1.2f)),
                )
                drawCircle(color = patchColor(patch.kind).copy(alpha = 0.35f + 0.55f * fillF), radius = radius * 0.46f * sqrt(fillF), center = center)
            }
        }
    }
}
