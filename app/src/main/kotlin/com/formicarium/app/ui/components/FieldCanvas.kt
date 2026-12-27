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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.formicarium.app.ui.theme.SoilDeep
import com.formicarium.app.ui.theme.SoilMid
import com.formicarium.app.ui.theme.speciesAccent
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.WorldState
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
 * Ortak dış alanın gözlem haritası: besin yamaları, koloni yollarının feromon izi ve
 * yuva girişleri. Bu bir kontrol paneli değildir; hiçbir öğeye dokunularak müdahale edilemez.
 */
@Composable
fun FieldCanvas(world: WorldState, modifier: Modifier = Modifier) {
    val ground = world.ground
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ground.width.toFloat() / ground.height.toFloat())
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
            // toprak katmanlarını çağrıştıran ince, kesikli doku çizgileri
            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 11f), 0f)
            for (i in 1..5) {
                val y = size.height * (0.14f + i * 0.15f)
                drawLine(
                    color = Color(0xFFE6D5AE).copy(alpha = 0.055f), start = Offset(0f, y),
                    end = Offset(size.width, y + (i - 2) * 3f), strokeWidth = 1.1f, pathEffect = dash,
                )
            }
            val cellW = size.width / ground.width
            val cellH = size.height / ground.height
            // Feromon izleri: her koloni kendi renginde küçük noktalar bırakır.
            val manyColonies = world.colonies.size > 8
            world.colonies.forEachIndexed { index, colony ->
                val trail = colony.pheromones.trail
                val points = ArrayList<Offset>()
                for (i in trail.indices) {
                    if (trail[i] > 2.0f) {
                        val x = i % ground.width
                        val y = i / ground.width
                        points.add(Offset((x + 0.5f) * cellW, (y + 0.5f) * cellH))
                    }
                }
                if (points.isNotEmpty()) {
                    drawPoints(
                        points = points, pointMode = PointMode.Points,
                        color = speciesAccent(index).copy(alpha = 0.62f),
                        strokeWidth = (cellW * 2.1f).coerceAtLeast(1.7f), cap = StrokeCap.Round,
                    )
                }
            }
            // Etki halkaları: düşük yoğunluklu bölge sahipliğini yumuşak bir dokuyla göster.
            world.colonies.forEachIndexed { index, colony ->
                val list = colony.entrance
                val center = Offset((list.x + 0.5f) * cellW, (list.y + 0.5f) * cellH)
                val radius = (cellW * (if (manyColonies) 2.4f + colony.territoryShare.toFloat() * 8f else 4f + colony.territoryShare.toFloat() * 18f)).coerceAtLeast(cellW * 2f)
                drawCircle(color = speciesAccent(index).copy(alpha = if (manyColonies) 0.06f else 0.12f), radius = radius, center = center)
                drawCircle(color = speciesAccent(index).copy(alpha = 0.9f), radius = (cellW * 1.1f).coerceAtLeast(2.4f), center = center)
                drawCircle(color = Color(0xFFF8F1E2).copy(alpha = 0.78f), radius = (cellW * 0.42f).coerceAtLeast(1.3f), center = center)
            }
            // Besin yamaları: stok durumu yarıçapa, türü renge yansır.
            for (patch in ground.patches) {
                val center = Offset((patch.position.x + 0.5f) * cellW, (patch.position.y + 0.5f) * cellH)
                val fill = (patch.amountWde / patch.capacityWde).coerceIn(0.12, 1.0)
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
