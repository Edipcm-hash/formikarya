package com.formicarium.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.graphics.createBitmap
import com.formicarium.app.R
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.components.chamberColor
import com.formicarium.app.ui.formatNumber
import com.formicarium.app.ui.live.LiveAntRoute
import com.formicarium.app.ui.live.LiveAntSeedSource
import com.formicarium.app.ui.live.LiveRoutePlanner
import com.formicarium.app.ui.speciesName
import com.formicarium.app.ui.text
import com.formicarium.app.ui.theme.Amber
import com.formicarium.app.ui.theme.Ink
import com.formicarium.app.ui.theme.PaperLight
import com.formicarium.app.ui.theme.SoilDeep
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.EnvironmentState
import com.formicarium.domain.model.NestGrid
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.domain.rules.SimCalendar
import com.formicarium.domain.species.SpeciesCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Tam ekran canlı gözlem alanı.
 *
 * Göstergeler (gün/saat, hava, nüfus) gerçek simülasyon durumundan gelir. Yuva kesiti gerçek
 * NestGrid hücrelerinden bir kez bitmap'e çizilir; üzerinde dolaşan karıncalar ise yalnızca
 * bu ekranın render katmanına ait görsel yürüyüş rotalarıdır. Motorun sayısal durumunu
 * değiştirmezler; uygulama hâlâ gözlemcidir, hiçbir dokunuş koloniye müdahale etmez.
 */
@Composable
fun LiveObserverScreen(
    world: WorldState,
    initialColonyId: Long,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(view) { findActivity(view.context) }
    val darkTheme = MaterialTheme.colorScheme.background.luminanceForRestore() > 0.5f
    var selectedColonyId by rememberSaveable(initialColonyId) { mutableStateOf(initialColonyId) }
    val colony = world.colonies.firstOrNull { it.id == selectedColonyId }
        ?: world.colonies.firstOrNull { it.alive }
        ?: world.colonies.first()
    val calendar = remember(world.tick) { CalendarRules.at(world.tick) }

    BackHandler(onBack = onExit)
    ImmersiveBars(activity, view, darkTheme)

    // Render animasyonu: pencere kare saatine bağlı; simülasyon tick'lerinden bağımsız 60 FPS.
    var animationTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000.0).toFloat()
                last = now
                animationTime += dt.coerceIn(0f, 0.05f)
            }
        }
    }

    val antKey = colony.ants.size * 1_000_003L +
        colony.ants.sumOf { it.id * 31L + it.role.ordinal + it.task.ordinal * 7L + it.position.x * 13L + it.position.y * 17L }
    val seeds = remember(colony.id, antKey, colony.nest.countAll()) {
        colony.ants.map { LiveAntSeedSource(it.id, it.role, it.task, it.position, it.fieldPosition) }
    }
    val routesRaw by produceState(initialValue = emptyList<LiveAntRoute>(), colony.id, colony.nest.countAll(), antKey) {
        value = withContext(Dispatchers.Default) { LiveRoutePlanner.routes(colony.nest, LiveRoutePlanner.seedsOf(seeds)) }
    }
    val visibleIds = remember(antKey, colony.id) { colony.ants.map { it.id }.toHashSet() }
    val routes = remember(routesRaw, visibleIds) { routesRaw.filter { it.id in visibleIds } }
    val nestBitmap = remember(colony.id, colony.nest.countAll()) { renderNestBitmap(colony.nest) }

    Box(modifier.fillMaxSize().background(SoilDeep).testTag("screen_live")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()
            val skyHeight = heightPx * 0.26f
            val nest = colony.nest
            val cell = (heightPx - skyHeight) / (nest.height - 8).toFloat()
            val nestTop = skyHeight - 8f * cell
            val contentWidth = nest.width * cell
            val panLo = minOf(0f, widthPx - contentWidth)
            val panHi = maxOf(0f, widthPx - contentWidth)
            val centerCamera = (widthPx - contentWidth) * 0.5f
            val cameraState = remember(colony.id) { mutableFloatStateOf(Float.NaN) }
            val camera = if (cameraState.floatValue.isNaN()) centerCamera else cameraState.floatValue.coerceIn(panLo, panHi)
            val entranceX = camera + (nest.width * 0.5f) * cell
            val nestRoutes = remember(routes) { routes.filter { !it.onSurface } }
            val surfaceRoutes = remember(routes) { routes.filter { it.onSurface } }
            val contentDescription = text(R.string.live_content_desc)

            Canvas(
                Modifier
                    .fillMaxSize()
                    .testTag("live_canvas")
                    .semantics { this.contentDescription = contentDescription }
                    .pointerInput(colony.id, cell, widthPx) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val current = if (cameraState.floatValue.isNaN()) centerCamera else cameraState.floatValue
                            cameraState.floatValue = (current + dragAmount).coerceIn(panLo, panHi)
                        }
                    },
            ) {
                // 1) Yüzey: gökyüzü, güneş/ay, tepeler, otlar
                drawLiveSky(
                    width = widthPx, skyHeight = skyHeight, calendar = calendar,
                    env = world.environment, time = animationTime,
                )

                // 2) Toprağın altı: sıcak koyu zemin + asılı toz zerreleri
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF2B2118), Color(0xFF1D1712), Color(0xFF100D0A)),
                        startY = skyHeight, endY = heightPx,
                    ),
                    topLeft = Offset(0f, skyHeight), size = Size(widthPx, heightPx - skyHeight),
                )
                drawSoilMotes(widthPx, heightPx, skyHeight, animationTime)

                // 3) Yuva kesiti: gerçek NestGrid hücrelerinden bir kez çizilmiş bitmap
                clipRect(left = 0f, top = skyHeight, right = widthPx, bottom = heightPx) {
                    drawImage(
                        image = nestBitmap,
                        dstOffset = IntOffset(camera.roundToInt(), nestTop.roundToInt()),
                        dstSize = IntSize(contentWidth.roundToInt(), (nest.height * cell).roundToInt()),
                        filterQuality = FilterQuality.Medium,
                    )
                    // 4) Yuvanın içinde dolaşan gerçek birey örnekleri (kraliçe + örnek işçiler)
                    for (route in nestRoutes) {
                        drawNestRoute(route, animationTime, cell, camera, nestTop)
                    }
                }

                // 5) Yüzeydeki toplayıcılar, girişteki toprak kabartması ve giriş ağzı
                drawSurfaceActivity(
                    width = widthPx, skyHeight = skyHeight, cell = cell,
                    entranceX = entranceX, routes = surfaceRoutes, time = animationTime,
                )

                // 6) Üst ve alt arayüz için okunabilirlik vampiri
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xCC000000), Color(0x55000000), Color.Transparent),
                        startY = 0f, endY = skyHeight * 0.86f,
                    ),
                    topLeft = Offset.Zero, size = Size(widthPx, skyHeight * 0.86f),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xCC000000), Color(0xF0000000)),
                        startY = heightPx * 0.74f, endY = heightPx,
                    ),
                    topLeft = Offset(0f, heightPx * 0.74f), size = Size(widthPx, heightPx * 0.26f),
                )
            }
        }

        // ---- Üst bilgi katmanı ----
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .displayCutoutPadding()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier.size(46.dp).testTag("live_exit"),
                ) {
                    Surface(shape = CircleShape, color = Color(0x66000000)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = text(R.string.live_exit),
                            tint = PaperLight,
                            modifier = Modifier.padding(9.dp).size(21.dp),
                        )
                    }
                }
                Spacer(Modifier.width(9.dp))
                val pulse = ((sin(animationTime * 3.4f) + 1f) * 0.5f)
                Box(Modifier.size(7.dp).clip(CircleShape).background(Amber.copy(alpha = 0.45f + 0.55f * pulse)))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = text(R.string.live_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                    letterSpacing = 1.8.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${"%02d:%02d".format(calendar.hour, calendar.minute)}  ·  ${formatNumber(world.environment.airTemperatureC, language, 1)}°C",
                    style = MaterialTheme.typography.labelMedium,
                    color = PaperLight.copy(alpha = 0.86f),
                )
            }
            Spacer(Modifier.height(12.dp))
            // Ay/güneş diski başlığın sağında kalır; uzun halk adları diskin üzerine binmez.
            Column(Modifier.fillMaxWidth(0.76f)) {
                Text(
                    text = colony.profile.binomial,
                    style = MaterialTheme.typography.headlineMedium.copy(fontStyle = FontStyle.Italic, fontSize = 25.sp, lineHeight = 29.sp),
                    color = PaperLight,
                    modifier = Modifier.testTag("live_species_name"),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = text(R.string.live_meta, speciesName(colony.profile, language), colony.counts.adults, colony.broodCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = PaperLight.copy(alpha = 0.76f),
                )
            }
        }

        // ---- Alt bilgi katmanı: koloni değiştirici + ipucu ----
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 40.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                world.colonies.forEachIndexed { index, item ->
                    val selected = item.id == colony.id
                    Surface(
                        onClick = { selectedColonyId = item.id },
                        shape = RoundedCornerShape(50),
                        color = if (selected) Amber else Color(0x73000000),
                        contentColor = if (selected) Ink else PaperLight.copy(alpha = 0.9f),
                        border = if (selected) null else BorderStroke(1.dp, Color(0x40FFFFFF)),
                        modifier = Modifier.testTag("live_chip_$index"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(7.dp).clip(CircleShape)
                                    .background(if (selected) Ink else com.formicarium.app.ui.theme.speciesAccent(index)),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = item.profile.binomial.substringBefore(' '),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = text(R.string.live_hint),
                style = MaterialTheme.typography.bodySmall,
                color = PaperLight.copy(alpha = 0.62f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun Color.luminanceForRestore(): Float = (0.2126f * red + 0.7152f * green + 0.0722f * blue)

private fun findActivity(context: Context?): Activity? {
    var current = context
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
private fun ImmersiveBars(activity: Activity?, view: android.view.View, darkTheme: Boolean) {
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        if (controller != null) {
            // Yapışkan olmayan tam ekran: sistem çubukları kenardan kaydırınca görünür ve geri çekilmez.
            // Bu, ilk açılışta çıkan "Viewing full screen" onay katmanını tetiklemez.
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Nest bitmap
// ---------------------------------------------------------------------------------------------

private const val NEST_BITMAP_CELL = 10f

private fun renderNestBitmap(nest: NestGrid): ImageBitmap {
    val scale = NEST_BITMAP_CELL
    val bitmap = createBitmap((nest.width * scale).roundToInt(), (nest.height * scale).roundToInt(), Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val radius = scale * 0.50f
    val overlap = scale * 0.27f
    for (y in 0 until nest.height) {
        for (x in 0 until nest.width) {
            val type = nest[x, y]
            if (type == ChamberType.ROCK) continue
            paint.color = chamberColor(type).toArgb()
            // Hücreleri bir miktar taşırarak çiz: komşu hücreler kaynaşır, tüneller boncuk dizisi
            // gibi değil, toprakta açılmış yumuşak galeriler gibi görünür.
            canvas.drawRoundRect(
                RectF(x * scale - overlap, y * scale - overlap, (x + 1) * scale + overlap, (y + 1) * scale + overlap),
                radius, radius, paint,
            )
        }
    }
    return bitmap.asImageBitmap()
}

// ---------------------------------------------------------------------------------------------
// Gökyüzü, toprak, karınca çizimleri
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawLiveSky(width: Float, skyHeight: Float, calendar: SimCalendar, env: EnvironmentState, time: Float) {
    val hour = calendar.hour + calendar.minute / 60f
    val night = hour < 6f || hour >= 20f
    val dawn = hour in 5f..8f || hour in 18f..20f
    val topColor: Color
    val midColor: Color
    val horizonColor: Color
    when {
        night -> { topColor = Color(0xFF07121E); midColor = Color(0xFF122535); horizonColor = Color(0xFF30434B) }
        dawn -> { topColor = Color(0xFF66516C); midColor = Color(0xFFC88377); horizonColor = Color(0xFFF0BB7A) }
        else -> { topColor = Color(0xFF527D8A); midColor = Color(0xFFA5BBA9); horizonColor = Color(0xFFEAD6AC) }
    }
    drawRect(
        brush = Brush.verticalGradient(colors = listOf(topColor, midColor, horizonColor), startY = 0f, endY = skyHeight),
        topLeft = Offset.Zero, size = Size(width, skyHeight),
    )

    // Yıldızlar
    if (night || dawn) {
        val starAlpha = if (night) 0.75f else 0.22f
        for (i in 0 until 64) {
            val sx = (((i * 137 + 31) % 1000) / 1000f) * width
            val sy = (((i * 79 + 17) % 1000) / 1000f) * skyHeight * 0.62f
            val twinkle = 0.5f + 0.5f * sin(time * (0.5f + (i % 5) * 0.13f) + i)
            drawCircle(color = Color.White.copy(alpha = starAlpha * twinkle), radius = (0.8f + (i % 3) * 0.45f) * density, center = Offset(sx, sy))
        }
    }

    // Güneş / ay
    if (night) {
        val nightProgress = ((hour - 20f + 24f) % 24f) / 10f
        val p = nightProgress.coerceIn(0.04f, 0.96f)
        val cx = width * (0.14f + 0.72f * p)
        val cy = skyHeight * (0.7f - 0.38f * sin(p * PI.toFloat()))
        val moonColor = Color(0xFFF2E7C8)
        drawCircle(color = moonColor.copy(alpha = 0.12f), radius = 42f * density, center = Offset(cx, cy))
        drawCircle(color = moonColor, radius = 19f * density, center = Offset(cx, cy))
        drawCircle(color = Color(0xFFD6C9AA).copy(alpha = 0.55f), radius = 4.5f * density, center = Offset(cx - 6f * density, cy - 4f * density))
        drawCircle(color = Color(0xFFD6C9AA).copy(alpha = 0.45f), radius = 3f * density, center = Offset(cx + 7f * density, cy + 5f * density))
    } else {
        val dayProgress = ((hour - 6f) / 14f).coerceIn(0.03f, 0.97f)
        val cx = width * (0.12f + 0.76f * dayProgress)
        val cy = skyHeight * (0.66f - 0.44f * sin(dayProgress * PI.toFloat()))
        val sunColor = if (dawn) Color(0xFFFFB76B) else Color(0xFFFFE2A0)
        drawCircle(color = sunColor.copy(alpha = 0.14f), radius = 46f * density, center = Offset(cx, cy))
        drawCircle(color = sunColor.copy(alpha = 0.32f), radius = 28f * density, center = Offset(cx, cy))
        drawCircle(color = sunColor, radius = 16f * density, center = Offset(cx, cy))
    }

    // Tepeler
    val backHill = if (night) Color(0xFF111F22) else if (dawn) Color(0xFF544453) else Color(0xFF4F6653)
    val frontHill = if (night) Color(0xFF0C1714) else if (dawn) Color(0xFF332B2B) else Color(0xFF2D3F2F)
    val back = Path().apply {
        moveTo(0f, skyHeight)
        lineTo(0f, skyHeight - skyHeight * 0.11f)
        quadraticTo(width * 0.22f, skyHeight - skyHeight * 0.25f, width * 0.47f, skyHeight - skyHeight * 0.08f)
        quadraticTo(width * 0.72f, skyHeight - skyHeight * 0.20f, width, skyHeight - skyHeight * 0.07f)
        lineTo(width, skyHeight)
        close()
    }
    drawPath(back, backHill)
    val front = Path().apply {
        moveTo(0f, skyHeight)
        lineTo(0f, skyHeight - skyHeight * 0.075f)
        quadraticTo(width * 0.28f, skyHeight - skyHeight * 0.15f, width * 0.55f, skyHeight - skyHeight * 0.05f)
        quadraticTo(width * 0.8f, skyHeight - skyHeight * 0.12f, width, skyHeight - skyHeight * 0.055f)
        lineTo(width, skyHeight)
        close()
    }
    drawPath(front, frontHill)

    // Otlar: rüzgârla hafifçe salınan ince yapraklar
    val grassColor = if (night) Color(0xFF263D31) else Color(0xFF3F5B3A)
    val grassLight = if (night) Color(0xFF35513F) else Color(0xFF6E8450)
    for (i in 0 until 52) {
        val fx = ((i * 0.0193f + 0.006f) % 1f) * width
        val heightFactor = 0.035f + ((i * 17) % 13) * 0.0055f
        val sway = sin(time * (0.8f + (i % 4) * 0.11f) + i * 1.7f) * 3.2f * density
        val bladeTop = skyHeight - skyHeight * heightFactor
        drawLine(
            color = if (i % 3 == 0) grassLight else grassColor,
            start = Offset(fx, skyHeight + 1f), end = Offset(fx + sway, bladeTop),
            strokeWidth = (1.2f + (i % 3) * 0.4f) * density, cap = StrokeCap.Round,
        )
        if (i % 4 == 0) {
            drawLine(
                color = grassColor, start = Offset(fx + 2f, skyHeight - 2f),
                end = Offset(fx + sway + 7f * density, bladeTop + 9f * density),
                strokeWidth = 1.1f * density, cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawSoilMotes(width: Float, height: Float, skyHeight: Float, time: Float) {
    val soilHeight = height - skyHeight
    for (i in 0 until 64) {
        val mx = ((i * 173 + 17) % 1000) / 1000f * width + sin(time * 0.17f + i) * width * 0.012f
        val my = skyHeight + ((i * 97 + 13) % 1000) / 1000f * soilHeight + cos(time * 0.13f + i * 0.7f) * soilHeight * 0.012f
        val alpha = 0.035f + 0.055f * (0.5f + 0.5f * sin(time * 0.4f + i * 0.9f))
        drawCircle(color = Color(0xFFE8D3AE).copy(alpha = alpha), radius = (0.8f + (i % 3) * 0.55f) * density, center = Offset(mx, my))
    }
}

private fun DrawScope.drawNestRoute(
    route: LiveAntRoute,
    time: Float,
    cell: Float,
    cameraX: Float,
    nestTop: Float,
) {
    val points = route.points
    if (points.isEmpty()) return
    val bodyLength = cell * when (route.role) {
        AntRole.QUEEN -> 1.85f
        AntRole.SOLDIER -> 1.48f
        AntRole.SCOUT -> 1.35f
        AntRole.NURSE -> 1.28f
        AntRole.WORKER -> 1.30f
    }
    if (points.size == 1) {
        // Hareket edecek komşu hücre yoksa küçük bir yerinde dönme/nefes animasyonu.
        val wiggle = sin(time * 1.6f + route.phase * 6.283f) * 0.14f
        drawAntSprite(
            cx = cameraX + (points[0].x + 0.5f) * cell,
            cy = nestTop + (points[0].y + 0.5f) * cell,
            heading = wiggle + (if (route.role == AntRole.QUEEN) PI.toFloat() else 0f),
            bodyLength = bodyLength, color = roleColor(route.role), queen = route.role == AntRole.QUEEN,
            time = time + route.phase * 8f, carriesLoad = route.carriesLoad,
        )
        return
    }
    var totalLength = 0f
    for (i in 0 until points.size - 1) {
        val a = points[i]; val b = points[i + 1]
        totalLength += kotlin.math.hypot((b.x - a.x).toFloat(), (b.y - a.y).toFloat())
    }
    if (totalLength <= 0f) return
    val cycle = totalLength * 2f
    val travel = ((time * route.speedCellsPerSecond + route.phase * cycle) % cycle + cycle) % cycle
    val forward = travel <= totalLength
    val distance = if (forward) travel else cycle - travel
    var accumulated = 0f
    var gx = points.last().x.toFloat()
    var gy = points.last().y.toFloat()
    var heading = 0f
    for (i in 0 until points.size - 1) {
        val a = points[i]; val b = points[i + 1]
        val dx = (b.x - a.x).toFloat()
        val dy = (b.y - a.y).toFloat()
        val segment = kotlin.math.hypot(dx, dy)
        if (segment <= 0f) continue
        if (distance <= accumulated + segment) {
            val f = (distance - accumulated) / segment
            gx = a.x + dx * f
            gy = a.y + dy * f
            heading = atan2(dy, dx)
            if (!forward) heading += PI.toFloat()
            break
        }
        accumulated += segment
    }
    // Kenarlarda hafifçe kıvrılan doğal yürüyüş
    val side = heading + (PI / 2).toFloat()
    val wobble = sin(time * 4.1f + route.phase * 32f) * cell * 0.10f
    gx += cos(side) * (wobble / cell)
    gy += sin(side) * (wobble / cell)
    val queen = route.role == AntRole.QUEEN
    val cx = cameraX + (gx + 0.5f) * cell
    val cy = nestTop + (gy + 0.5f) * cell
    if (queen) {
        drawCircle(color = Color(0xFFFFD58A).copy(alpha = 0.10f), radius = cell * 4.2f, center = Offset(cx, cy))
        drawCircle(color = Color(0xFFFFD58A).copy(alpha = 0.08f), radius = cell * 2.6f, center = Offset(cx, cy))
    }
    drawAntSprite(
        cx = cx, cy = cy,
        heading = heading + sin(time * 2.3f + route.phase * 20f) * 0.12f,
        bodyLength = bodyLength, color = roleColor(route.role), queen = queen,
        time = time + route.phase * 6.283f, carriesLoad = route.carriesLoad,
    )
}

private fun DrawScope.drawSurfaceActivity(
    width: Float, skyHeight: Float, cell: Float, entranceX: Float,
    routes: List<LiveAntRoute>, time: Float,
) {
    if (entranceX < -cell * 30f || entranceX > width + cell * 30f) return
    // Giriş ağzının etrafındaki toprak kabartması
    val darkEarth = Color(0xFF1F1912)
    drawOval(
        color = darkEarth.copy(alpha = 0.92f),
        topLeft = Offset(entranceX - cell * 6.8f, skyHeight - cell * 1.4f),
        size = Size(cell * 13.6f, cell * 2.5f),
    )
    drawOval(
        color = Color(0xFF3B2C1C),
        topLeft = Offset(entranceX - cell * 2.0f, skyHeight - cell * 0.6f),
        size = Size(cell * 4.0f, cell * 1.1f),
        style = Stroke(width = cell * 0.22f),
    )
    routes.forEachIndexed { index, route ->
        val phase = route.phase * 6.283f + index * 1.37f
        val patrol = cell * (6f + (abs(route.id) % 5L).toFloat() * 2.25f)
        val omega = 0.36f + (abs(route.id) % 4L).toFloat() * 0.055f
        val gx = entranceX + sin(time * omega + phase) * patrol
        val gy = skyHeight - cell * (0.55f + 0.18f * abs(sin(phase * 1.7f))) - sin(time * 1.55f + phase) * cell * 0.22f
        val dir = cos(time * omega + phase)
        val heading = if (dir >= 0f) 0f else PI.toFloat()
        val len = cell * when (route.role) {
            AntRole.SOLDIER -> 0.95f
            AntRole.SCOUT -> 0.86f
            else -> 0.82f
        }
        drawAntSprite(
            cx = gx, cy = gy, heading = heading + sin(time * 6f + phase) * 0.16f,
            bodyLength = len, color = roleColor(route.role), queen = false, time = time + phase, carriesLoad = route.carriesLoad,
        )
    }
}

private fun roleColor(role: AntRole): Color = when (role) {
    AntRole.QUEEN -> Color(0xFFFFD486)
    AntRole.WORKER -> Color(0xFFEBCBA3)
    AntRole.SOLDIER -> Color(0xFFFFB18B)
    AntRole.SCOUT -> Color(0xFFDAB7EF)
    AntRole.NURSE -> Color(0xFFBEDDE8)
}

/**
 * Yerel koordinatlarda +x yönüne bakan küçük karınca: üç gövde bölümü, altı bacak, iki anten.
 * Çizim tamamen vektöreldir; minik ölçekte de okunaklı bir siluet verir.
 */
private fun DrawScope.drawAntSprite(
    cx: Float, cy: Float, heading: Float, bodyLength: Float, color: Color,
    queen: Boolean, time: Float, carriesLoad: Boolean,
) {
    val l = bodyLength
    withTransform({
        translate(cx, cy)
        rotate((heading * 180f / PI).toFloat(), pivot = Offset.Zero)
    }) {
        val phase = time * 10.5f
        val swing = sin(phase) * 0.14f
        val legColor = color.copy(alpha = 0.72f)
        // Bacaklar
        for (side in intArrayOf(-1, 1)) {
            val y = side.toFloat()
            drawLine(legColor, Offset(-l * 0.06f, 0f), Offset(-l * 0.35f, y * l * (0.43f + swing)), strokeWidth = max(1.1f, l * 0.075f), cap = StrokeCap.Round)
            drawLine(legColor, Offset(l * 0.02f, 0f), Offset(l * 0.02f, y * l * (0.52f - swing)), strokeWidth = max(1.1f, l * 0.075f), cap = StrokeCap.Round)
            drawLine(legColor, Offset(l * 0.14f, 0f), Offset(l * 0.38f, y * l * (0.42f + swing)), strokeWidth = max(1.1f, l * 0.075f), cap = StrokeCap.Round)
        }
        // Abdomen (arka), thorax (orta), baş (ön)
        drawOval(color = color.copy(alpha = 0.98f), topLeft = Offset(-l * 0.74f, -l * 0.30f), size = Size(l * 0.58f, l * 0.60f))
        drawOval(color = color.copy(alpha = 0.90f), topLeft = Offset(-l * 0.52f, -l * 0.15f), size = Size(l * 0.24f, l * 0.30f))
        drawOval(color = color, topLeft = Offset(-l * 0.18f, -l * 0.18f), size = Size(l * 0.37f, l * 0.36f))
        drawCircle(color = color, radius = l * 0.17f, center = Offset(l * 0.29f, 0f))
        // Antenler
        drawLine(color.copy(alpha = 0.86f), Offset(l * 0.36f, -l * 0.05f), Offset(l * 0.64f, -l * (0.34f + swing)), strokeWidth = max(1.0f, l * 0.06f), cap = StrokeCap.Round)
        drawLine(color.copy(alpha = 0.86f), Offset(l * 0.36f, l * 0.05f), Offset(l * 0.67f, l * (0.30f - swing)), strokeWidth = max(1.0f, l * 0.06f), cap = StrokeCap.Round)
        // Göz parıltısı
        drawCircle(color = Color(0xFF1D120B).copy(alpha = 0.72f), radius = l * 0.045f, center = Offset(l * 0.34f, -l * 0.07f))
        if (queen) {
            drawCircle(color = Color(0xFFFFF1C9).copy(alpha = 0.72f), radius = l * 0.040f, center = Offset(-l * 0.55f, -l * 0.12f))
            drawCircle(color = Color(0xFFFFF1C9).copy(alpha = 0.48f), radius = l * 0.028f, center = Offset(-l * 0.37f, -l * 0.18f))
        }
        if (carriesLoad) {
            drawCircle(color = Color(0xFFFFD36C), radius = l * 0.13f, center = Offset(l * 0.72f, -l * 0.12f))
            drawCircle(color = Color(0xFFC9913B).copy(alpha = 0.7f), radius = l * 0.045f, center = Offset(l * 0.70f, -l * 0.15f))
        }
    }
}
