package com.formicarium.app.ui.live

import android.app.ActivityManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.formicarium.app.ui.theme.Amber
import com.formicarium.app.ui.theme.PaperLight
import com.formicarium.app.ui.text
import com.formicarium.app.R
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.Colony
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * v2.0 Nest Lens — yuva kesitinin gerçek perspektif dönüşümüyle (rotationX/rotationY,
 * cameraDistance, graphicsLayer) 3B diorama gibi incelenebildiği canlı tam ekran ön izleme.
 * Render, mevcut NestCanvas/bitmap katmanını kullanır; simülasyon durumunu değiştirmez.
 * Sürükle: yörünge; pinch: yakınlaştır; sıfırla: orijinal kesit açısı.
 */
@Composable
fun NestLensOverlay(
    colony: Colony,
    placement: NestPlacement,
    nestLayer: ImageBitmap?,
    routes: List<LiveAntRoute>,
    sprites: Map<AntRole, List<ImageBitmap>>,
    animationTime: Float,
    siteName: String,
    commonName: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var yaw by remember { mutableFloatStateOf(-18f) }
    var pitch by remember { mutableFloatStateOf(28f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    val context = LocalContext.current
    // v2.0 düşük cihaz güvenli modu: 2 GB ve altı/az RAM'li cihazlarda perspektif dönüşümü kapat,
    // aynı canlı yuva kesitini düz 2B yakın plan olarak sun. Uygulamanın geri kalanı değişmez.
    val lowRam = remember(context) {
        runCatching { context.getSystemService(ActivityManager::class.java).isLowRamDevice }.getOrDefault(false)
    }
    val nestWorldW = colony.nest.width * LiveWorldGeometry.CELL_WORLD
    val nestWorldH = colony.nest.height * LiveWorldGeometry.CELL_WORLD
    Box(modifier.fillMaxSize().background(Color(0xFF08120D)).testTag("live_nest_lens")) {
        Column(
            modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 34.dp, bottom = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = text(R.string.nest_lens_kicker),
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber,
                        letterSpacing = 1.8.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = siteName,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic,
                        ),
                        color = PaperLight,
                    )
                    Text(
                        text = "${colony.profile.binomial} · $commonName",
                        style = MaterialTheme.typography.labelMedium,
                        color = PaperLight.copy(alpha = 0.72f),
                    )
                }
                Surface(onClick = { yaw = 0f; pitch = 14f; zoom = 1f }, shape = RoundedCornerShape(50), color = Color(0x3310A070), contentColor = PaperLight) {
                    Text(text(R.string.nest_lens_reset), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp).testTag("nest_lens_reset"))
                }
                Surface(onClick = onClose, shape = CircleShape, color = Color(0x33FFFFFF), contentColor = PaperLight) {
                    Icon(Icons.Rounded.Close, contentDescription = text(R.string.nest_lens_close), modifier = Modifier.padding(9.dp).size(21.dp).testTag("nest_lens_close"))
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .aspectRatio(nestWorldW / nestWorldH)
                        .graphicsLayer {
                            if (!lowRam) {
                                rotationX = pitch
                                rotationY = yaw
                                cameraDistance = 14f * density
                            }
                            scaleX = zoom
                            scaleY = zoom
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoomChange, _ ->
                                yaw = (yaw + pan.x * 0.24f).coerceIn(-65f, 65f)
                                pitch = (pitch + pan.y * 0.16f).coerceIn(-12f, 62f)
                                zoom = (zoom * zoomChange).coerceIn(0.8f, 2.2f)
                            }
                        }
                        .testTag("nest_lens_canvas"),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val scale = min(size.width / nestWorldW, size.height / nestWorldH)
                        val ox = (size.width - nestWorldW * scale) * 0.5f
                        val oy = (size.height - nestWorldH * scale) * 0.5f
                        withTransform({
                            translate(ox, oy)
                            scale(scale, scale, Offset.Zero)
                        }) {
                            drawRect(Color(0xFF1A1B14), size = androidx.compose.ui.geometry.Size(nestWorldW, nestWorldH))
                            nestLayer?.let {
                                drawImage(
                                    image = it,
                                    dstOffset = IntOffset.Zero,
                                    dstSize = IntSize(nestWorldW.roundToInt(), nestWorldH.roundToInt()),
                                    filterQuality = FilterQuality.Medium,
                                )
                            }
                            var surfaceOrdinal = 0
                            for (route in routes) {
                                val ordinal = if (route.onSurface) surfaceOrdinal++ else 0
                                val sample = LiveAntAnimator.sample(route, animationTime, placement, ordinal) ?: continue
                                val lx = sample.worldX - placement.originX
                                val ly = sample.worldY - placement.originY
                                if (lx < -80f || ly < -80f || lx > nestWorldW + 80f || ly > nestWorldH + 80f) continue
                                val frames = sprites[route.role] ?: continue
                                val sprite = frames[(sample.walkPhase * 2.2f).toInt().mod(frames.size)]
                                val ratio = sample.bodyScale / LiveWorldGeometry.SPRITE_WORLD
                                withTransform({
                                    translate(lx, ly)
                                    rotate((sample.headingRad * 180f / PI).toFloat(), Offset.Zero)
                                    scale(ratio, ratio, Offset.Zero)
                                }) {
                                    val base = LiveWorldGeometry.SPRITE_WORLD
                                    drawImage(
                                        image = sprite,
                                        dstOffset = IntOffset((-base / 2f).roundToInt(), (-base / 2f).roundToInt()),
                                        dstSize = IntSize(base.roundToInt(), base.roundToInt()),
                                        filterQuality = FilterQuality.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = text(if (lowRam) R.string.nest_lens_hint_2d else R.string.nest_lens_hint),
                style = MaterialTheme.typography.labelSmall,
                color = PaperLight.copy(alpha = 0.56f),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}
