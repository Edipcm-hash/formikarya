package com.formicarium.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.formicarium.app.R
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.formatNumber
import com.formicarium.app.ui.text
import com.formicarium.app.ui.theme.PaperLight
import com.formicarium.app.ui.theme.SoilDeep
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.Colony

fun chamberColor(type: ChamberType): Color = when (type) {
    ChamberType.ROCK -> Color(0x00000000)
    ChamberType.TUNNEL -> Color(0xFF6F5940)
    ChamberType.ENTRANCE -> Color(0xFFBCCB98)
    ChamberType.QUEEN_CHAMBER -> Color(0xFFD77255)
    ChamberType.EGG_CHAMBER -> Color(0xFFE8D7A5)
    ChamberType.LARVA_CHAMBER -> Color(0xFFCDBB74)
    ChamberType.PUPA_CHAMBER -> Color(0xFFAFC59A)
    ChamberType.FOOD_STORE -> Color(0xFFC89A52)
    ChamberType.MIDDEN -> Color(0xFF767C67)
    ChamberType.FUNGUS_GARDEN -> Color(0xFF8EA66F)
}

/**
 * Gerçek NestGrid hücrelerinden çizilen yuva kesiti. Sürükleme ve iki parmakla yakınlaştırma
 * yalnızca kamerayı değiştirir; koloniye müdahale eden hiçbir kontrol yoktur.
 */
@Composable
fun NestViewer(colony: Colony, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    var scale by remember(colony.id) { mutableFloatStateOf(1f) }
    var offset by remember(colony.id) { mutableStateOf(Offset.Zero) }
    val nest = colony.nest
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(nest.width.toFloat() / nest.height.toFloat())
            .clip(RoundedCornerShape(26.dp))
            .background(SoilDeep)
            .clipToBounds()
            .testTag("nest_viewer")
            .pointerInput(colony.id) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val oldScale = scale
                    val newScale = (oldScale * zoom).coerceIn(1f, 7f)
                    // Parmakların altındaki noktayı sabit tutan yakınlaştırma.
                    val contentPoint = (centroid - offset) / oldScale
                    val raw = centroid - contentPoint * newScale + pan
                    val maxX = size.width * (newScale - 1f)
                    val maxY = size.height * (newScale - 1f)
                    offset = Offset(raw.x.coerceIn(-maxX, 0f), raw.y.coerceIn(-maxY, 0f))
                    scale = newScale
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1C2017), Color(0xFF261F17), Color(0xFF1B1712)),
                ),
            )
            withTransform({
                translate(offset.x, offset.y)
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                val cw = size.width / nest.width
                val ch = size.height / nest.height
                // Toprak gözenek dokusu (müdahale değil, yalnızca görsel).
                for (i in 0..14) {
                    val gx = ((i * 37) % nest.width) * cw
                    val gy = ((i * 53 + 11) % nest.height) * ch
                    drawCircle(color = Color(0xFFE6D4B0).copy(alpha = 0.035f), radius = cw * 2.2f, center = Offset(gx, gy))
                }
                for (y in 0 until nest.height) {
                    for (x in 0 until nest.width) {
                        val type = nest[x, y]
                        if (type == ChamberType.ROCK) continue
                        drawRect(
                            color = chamberColor(type),
                            topLeft = Offset(x * cw, y * ch),
                            size = Size(cw + 0.55f, ch + 0.55f),
                        )
                    }
                }
                // Yuva hücrelerinde izlenen bireyler. Kraliçe büyük ve altın halkalıdır.
                for (ant in colony.ants) {
                    val px = (ant.position.x + 0.5f) * cw
                    val py = (ant.position.y + 0.5f) * ch
                    val isQueen = ant.role == AntRole.QUEEN
                    val radius = (minOf(cw, ch) * (if (isQueen) 1.55f else 0.95f)).coerceAtLeast(if (isQueen) 3.0f else 1.6f)
                    if (isQueen) {
                        drawCircle(color = Color(0xFFFFE1A4).copy(alpha = 0.25f), radius = radius * 2.6f, center = Offset(px, py))
                        drawCircle(color = Color(0xFFFFD27A), radius = radius, center = Offset(px, py))
                    } else {
                        val color = when (ant.role) {
                            AntRole.SOLDIER -> Color(0xFFFFC49B)
                            AntRole.SCOUT -> Color(0xFFE8C4F1)
                            AntRole.NURSE -> Color(0xFFD8EDF5)
                            else -> Color(0xFFF3D3A1)
                        }
                        drawCircle(color = color, radius = radius, center = Offset(px, py))
                    }
                }
            }
        }
        // Üstte küçük bilgi ve sıfırlama kontrolü
        Row(
            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(50), color = Color(0xCC121710)) {
                Text(
                    text = text(R.string.detail_nest_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = PaperLight.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
            if (scale > 1.02f) {
                Surface(
                    shape = RoundedCornerShape(50), color = Color(0xCC121710),
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text(
                        text = text(R.string.detail_nest_zoom, formatNumber(scale, language, 1)),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFE3AC56),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
        IconButton(
            onClick = { scale = 1f; offset = Offset.Zero },
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(40.dp),
        ) {
            Surface(shape = CircleShape, color = Color(0xCC121710)) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = text(R.string.detail_nest_reset),
                    tint = PaperLight.copy(alpha = 0.9f),
                    modifier = Modifier.padding(8.dp).size(20.dp),
                )
            }
        }
        if (scale <= 1.02f) {
            Surface(
                shape = RoundedCornerShape(50), color = Color(0xBB121710),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
            ) {
                Text(
                    text = text(R.string.detail_nest_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = PaperLight.copy(alpha = 0.82f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
