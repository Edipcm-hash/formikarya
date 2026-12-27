package com.formicarium.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.formicarium.domain.model.ColonySample
import com.formicarium.app.ui.theme.Amber
import kotlin.math.max

/**
 * Günlük örneklerden nüfus eğrisi. Ana çizgi toplam nüfusu, altın çizgi yetişkinleri gösterir.
 * Sunum amaçlıdır; veri [ColonySample] halkasından gelir.
 */
@Composable
fun PopulationChart(samples: List<ColonySample>, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val grid = MaterialTheme.colorScheme.outlineVariant
    val adultLine = MaterialTheme.colorScheme.primary
    Canvas(modifier.fillMaxWidth().height(150.dp)) {
        if (samples.size < 2) return@Canvas
        val maxValue = max(1, samples.maxOf { it.population })
        val left = 0f
        val right = size.width
        val top = 8.dp.toPx()
        val bottom = size.height - 10.dp.toPx()
        val h = bottom - top
        for (i in 0..3) {
            val y = top + h * i / 3f
            drawLine(color = grid.copy(alpha = 0.55f), start = Offset(left, y), end = Offset(right, y), strokeWidth = 1f)
        }
        fun xAt(index: Int) = left + (right - left) * index / (samples.size - 1).toFloat()
        fun yAt(value: Int) = bottom - h * (value / maxValue.toFloat())
        val populationPath = Path()
        val adultPath = Path()
        samples.forEachIndexed { i, s ->
            val x = xAt(i)
            if (i == 0) {
                populationPath.moveTo(x, yAt(s.population)); adultPath.moveTo(x, yAt(s.adults))
            } else {
                populationPath.lineTo(x, yAt(s.population)); adultPath.lineTo(x, yAt(s.adults))
            }
        }
        val fillPath = Path().apply {
            addPath(populationPath)
            lineTo(right, bottom); lineTo(left, bottom); close()
        }
        drawPath(fillPath, Brush.verticalGradient(listOf(Amber.copy(alpha = 0.28f), Amber.copy(alpha = 0.0f)), startY = top, endY = bottom))
        drawPath(populationPath, Amber, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
        drawPath(adultPath, adultLine, style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round))
        // son günün noktası
        val last = samples.last()
        drawCircle(color = ink.copy(alpha = 0.08f), radius = 6.dp.toPx(), center = Offset(xAt(samples.lastIndex), yAt(last.population)))
        drawCircle(color = Amber, radius = 3.2.dp.toPx(), center = Offset(xAt(samples.lastIndex), yAt(last.population)))
    }
}
