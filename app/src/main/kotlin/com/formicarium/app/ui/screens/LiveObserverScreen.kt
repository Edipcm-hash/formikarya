package com.formicarium.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.formicarium.app.R
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.formatNumber
import com.formicarium.app.ui.roleLabel
import com.formicarium.app.ui.speciesName
import com.formicarium.app.ui.taskLabel
import com.formicarium.app.ui.text
import com.formicarium.app.ui.theme.Amber
import com.formicarium.app.ui.theme.Ink
import com.formicarium.app.ui.theme.PaperLight
import com.formicarium.app.ui.theme.SoilDeep
import com.formicarium.app.ui.live.LiveAntAnimator
import com.formicarium.app.ui.live.LiveAntRoute
import com.formicarium.app.ui.live.LiveAntSeedSource
import com.formicarium.app.ui.live.LiveRoutePlanner
import com.formicarium.app.ui.live.LiveWorldGeometry
import com.formicarium.app.ui.live.NestPlacement
import com.formicarium.app.ui.live.livePalette
import com.formicarium.app.ui.live.renderAntSprite
import com.formicarium.app.ui.live.renderNestLayer
import com.formicarium.app.ui.live.renderWorldTerrain
import com.formicarium.domain.model.Ant
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.NestGrid
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.domain.species.SpeciesCatalog
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Devasa saha görünümü — ilk web prototipinin (“Toprağın altında hayat var”) Android'deki
 * karşılığı. Altı koloni tek bir koyu, yosunlu toprak haritasında yan yana yaşar; her birinin
 * kendi rengi, kendi bölgesi, kendi yuva mimarisi ve yüzlerce hareketli bireyi vardır.
 *
 * Kamera bağımsız bir dünyayı gezdirir: iki parmakla yakınlaş/uzaklaş, sürükle, düğmelerle
 * odaklan. Karıncaya dokununca gerçek birey bilgisi (rol, görev, yaş, enerji, sağlık) çıkar.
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
    val density = LocalDensity.current
    val activity = remember(view) { findActivity(view.context) }
    val darkTheme = MaterialTheme.colorScheme.background.luminanceForRestore() > 0.5f
    val textMeasurer = rememberTextMeasurer()
    var selectedColonyId by rememberSaveable(initialColonyId) { mutableStateOf(initialColonyId) }
    var selectedAntId by rememberSaveable { mutableStateOf<Long?>(null) }
    val camera = remember { LiveCameraState() }

    BackHandler(onBack = onExit)
    ImmersiveBars(activity, view, darkTheme)

    // Render saati yalnızca çizime akar; simülasyon tick'lerinden bağımsız 60 FPS animasyon.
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

    // Ağır taramalar (nest.countAll, tüm bireyler) her frame'de değil, yaklaşık 4 saniyede bir
    // (3600× hızda) yapılır. Böylece 60 FPS animasyon render yükünden etkilenmez.
    val snapshotKey = world.tick / 80
    val scene = remember(snapshotKey) { buildScene(world) }
    val selectedSceneColony = scene.colonies.firstOrNull { it.id == selectedColonyId } ?: scene.colonies.firstOrNull()
    val placements = remember(scene) { scene.colonies.associate { it.id to LiveWorldGeometry.placement(it.index, it.nest) } }

    val routesByColony by produceState(
        initialValue = emptyMap<Long, List<LiveAntRoute>>(),
        scene.routeKey,
    ) {
        value = withContext(Dispatchers.Default) {
            scene.colonies.associate { colony ->
                colony.id to LiveRoutePlanner.routes(colony.nest, LiveRoutePlanner.seedsOf(colony.seeds))
            }
        }
    }
    val nestKey = scene.colonies.joinToString("|") { "${it.id}:${it.nestCount}" }
    val nestLayers by produceState(
        initialValue = emptyMap<Long, ImageBitmap>(),
        nestKey,
    ) {
        value = withContext(Dispatchers.Default) {
            scene.colonies.associate { colony -> colony.id to renderNestLayer(colony.nest, colony.index) }
        }
    }
    val terrain by produceState<ImageBitmap?>(initialValue = null, world.seed) {
        value = withContext(Dispatchers.Default) { renderWorldTerrain(world.seed) }
    }
    val spriteKey = scene.colonies.joinToString(",") { "${it.id}:${it.index}" }
    val sprites = remember(spriteKey) {
        scene.colonies.associate { colony ->
            colony.id to AntRole.entries.associateWith { role -> renderAntSprite(colony.index, role) }
        }
    }
    val ambient = remember(world.seed) { buildAmbient(world.seed) }
    val calendar = remember(world.tick) { CalendarRules.at(world.tick) }
    val hour = calendar.hour + calendar.minute / 60f
    val nightFactor = nightAmount(hour)
    val hourText = "%02d:%02d".format(calendar.hour, calendar.minute)

    val selectedAntInfo: InspectedAnt? = remember(selectedAntId, world.tick) {
        val id = selectedAntId ?: return@remember null
        for (colony in world.colonies) {
            val ant = colony.ants.firstOrNull { it.id == id } ?: continue
            val index = SpeciesId.entries.indexOf(colony.profile.id)
            return@remember InspectedAnt(colony, ant, if (index >= 0) index else 0)
        }
        null
    }
    LaunchedEffect(selectedAntId, selectedAntInfo) {
        if (selectedAntId != null && selectedAntInfo == null) selectedAntId = null
    }

    // Etiketler ekran uzayında, sabit boyutta ve her yakınlaştırmada okunaklıdır.
    val titleStyle = remember {
        TextStyle(
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
            lineHeight = 16.sp, color = PaperLight, letterSpacing = 0.15.sp,
        )
    }
    val metaStyle = remember {
        TextStyle(
            fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 10.sp,
            lineHeight = 12.sp, color = PaperLight.copy(alpha = 0.70f),
        )
    }
    val labelLayouts = remember(
        scene, titleStyle, metaStyle, textMeasurer, language, context,
        density.density, density.fontScale,
    ) {
        buildLabelLayouts(scene, context, language, density.density, density.fontScale, textMeasurer, titleStyle, metaStyle)
    }
    val edgePadPx = with(density) { 10.dp.toPx() }
    val labelGapPx = with(density) { 20.dp.toPx() }
    val labelCornerPx = with(density) { 11.dp.toPx() }
    val labelDotPx = with(density) { 6.dp.toPx() }
    val labelPadHPx = with(density) { 10.dp.toPx() }
    val labelPadVPx = with(density) { 7.dp.toPx() }
    val tapSlopPx = with(density) { 18.dp.toPx() }
    val topSafePx = with(density) { 135.dp.toPx() }
    val bottomSafePx = with(density) { (if (selectedAntId != null) 250.dp else 150.dp).toPx() }

    // Kullanıcı herhangi bir yere dokunduğunda en yakın görsel karıncayı bul: bilgi gerçek bireyden.
    val onTap: (Offset) -> Unit = { tap ->
        val found = pickAnt(
            scene, routesByColony, placements, camera, animationTime,
            tap, edgePadPx, labelGapPx, labelCornerPx, labelDotPx, labelPadHPx, labelPadVPx,
            labelLayouts, tapSlopPx, topSafePx, bottomSafePx,
        )
        when (found) {
            is TapHit.Ant -> {
                selectedAntId = found.antId
                selectedColonyId = found.colonyId
            }
            is TapHit.ColonyLabel -> {
                selectedAntId = null
                selectedColonyId = found.colonyId
                val colonyIndex = scene.colonies.firstOrNull { it.id == found.colonyId }?.index ?: 0
                camera.focus(LiveWorldGeometry.siteX[colonyIndex], LiveWorldGeometry.siteY[colonyIndex] + 70f, LiveWorldGeometry.FOCUS_ZOOM)
            }
            TapHit.Empty -> selectedAntId = null
            null -> Unit
        }
    }
    val currentOnTap by rememberUpdatedState(onTap)

    Box(modifier.fillMaxSize().background(SoilDeep).testTag("screen_live")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()
            camera.viewW = widthPx
            camera.viewH = heightPx
            val canvasDescription = text(R.string.live_content_desc)

            Canvas(
                Modifier
                    .fillMaxSize()
                    .testTag("live_canvas")
                    .semantics { contentDescription = canvasDescription }
                    .pointerInput(camera) {
                        detectTransformGestures(panZoomLock = true) { centroid, pan, zoomChange, _ ->
                            camera.userTransform(centroid, pan, zoomChange)
                        }
                    }
                    .pointerInput(camera) {
                        detectTapGestures(onTap = { currentOnTap(it) })
                    },
            ) {
                // Dünya dışındaki koyu saha zemini
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF10251D), Color(0xFF0A1713), Color(0xFF050D0B)),
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = max(size.width, size.height) * 0.82f,
                    ),
                )
                var gx = -size.height
                while (gx < size.width + size.height) {
                    drawLine(
                        color = Color(0xFFCDE2C3).copy(alpha = 0.032f),
                        start = Offset(gx, 0f), end = Offset(gx + size.height, size.height),
                        strokeWidth = 1f,
                    )
                    gx += 38f * density.density
                }

                val scale = camera.scale()
                val worldLeft = camera.worldToScreenX(0f)
                val worldTop = camera.worldToScreenY(0f)
                val worldRect = Rect(worldLeft, worldTop, camera.worldToScreenX(LiveWorldGeometry.WORLD_WIDTH), camera.worldToScreenY(LiveWorldGeometry.WORLD_HEIGHT))
                val worldPath = Path().apply {
                    addRoundRect(RoundRect(worldRect, CornerRadius(22f * scale)))
                }
                clipPath(worldPath) {
                    drawRect(
                        color = Color(0xFF071410),
                        topLeft = Offset(worldRect.left, worldRect.top), size = Size(worldRect.width, worldRect.height),
                    )
                    inWorld(camera) {
                        terrain?.let { bmp ->
                            drawImage(
                                image = bmp, dstOffset = IntOffset.Zero,
                                dstSize = IntSize(LiveWorldGeometry.WORLD_WIDTH.roundToInt(), LiveWorldGeometry.WORLD_HEIGHT.roundToInt()),
                                filterQuality = FilterQuality.Medium,
                            )
                        }
                        drawWorld(
                            scene = scene,
                            selectedColonyId = selectedSceneColony?.id,
                            selectedAntId = selectedAntId,
                            placements = placements,
                            routesByColony = routesByColony,
                            nestLayers = nestLayers,
                            sprites = sprites,
                            ambient = ambient,
                            animationTime = animationTime,
                            nightFactor = nightFactor,
                            cameraScale = scale,
                        )
                    }
                }

                // Dünya dışı çerçeve ve içe doğru yumuşak vinyet
                drawPath(
                    path = worldPath,
                    color = Color(0xFFDCE8CA).copy(alpha = 0.13f),
                    style = Stroke(width = 1.2f),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x73020705)),
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = max(size.width, size.height) * 0.72f,
                    ),
                )

                drawColonyLabels(
                    scene, labelLayouts, selectedSceneColony?.id, placements, camera, widthPx, heightPx,
                    edgePadPx, labelGapPx, labelCornerPx, labelDotPx, labelPadHPx, labelPadVPx,
                    topSafePx, bottomSafePx,
                )
            }
        }

        // ---- Üst bilgi katmanı: marka, saat, eski saha defteri sloganı ----
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xE6000000), Color(0x9908100B), Color.Transparent),
                    ),
                )
                .displayCutoutPadding()
                .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExit, modifier = Modifier.size(46.dp).testTag("live_exit")) {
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
                    letterSpacing = 1.7.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$hourText  ·  ${formatNumber(world.environment.airTemperatureC, language, 1)}°C",
                    style = MaterialTheme.typography.labelMedium,
                    color = PaperLight.copy(alpha = 0.86f),
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = text(R.string.live_tagline),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 23.sp,
                ),
                color = PaperLight,
                maxLines = 1,
            )
            if (selectedSceneColony != null) {
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val palette = livePalette(selectedSceneColony.index)
                    Box(Modifier.size(8.dp).clip(CircleShape).background(palette.glow))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = SpeciesCatalog.require(SpeciesId.entries[selectedSceneColony.index]).binomial,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 19.sp,
                        ),
                        color = PaperLight,
                        modifier = Modifier.testTag("live_species_name"),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "${formatNumber(selectedSceneColony.adults, language)} ${context.getString(R.string.live_label_adults)} · " +
                            "${formatNumber(selectedSceneColony.brood, language)} ${context.getString(R.string.live_label_brood)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        color = PaperLight.copy(alpha = 0.72f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // ---- Alt katman: incelenen birey kartı, koloni çipleri, ipucu ----
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xB3000000), Color(0xF0000000)),
                    ),
                )
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 38.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            selectedAntInfo?.let { info ->
                InspectorCard(info, language, onClose = { selectedAntId = null })
                Spacer(Modifier.height(8.dp))
            }
            // Yakınlaştırma çubuğu: ilk + dokunuşu seçili koloniye odaklanır, sonrası yuvaya dalar.
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ZoomButton(
                    icon = Icons.Rounded.Remove, description = text(R.string.live_zoom_out),
                    tag = "live_zoom_out", enabled = camera.zoom > 1.001f,
                ) { camera.zoomBy(1f / 1.4f) }
                Surface(shape = CircleShape, color = Color(0x9908100B), contentColor = PaperLight) {
                    Text(
                        text = String.format(Locale.US, "%.1f×", camera.zoom),
                        style = MaterialTheme.typography.labelSmall,
                        color = PaperLight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(58.dp).padding(vertical = 7.dp).testTag("live_zoom_level"),
                    )
                }
                ZoomButton(
                    icon = Icons.Rounded.Add, description = text(R.string.live_zoom_in),
                    tag = "live_zoom_in", enabled = camera.zoom < LiveWorldGeometry.MAX_ZOOM - 0.001f,
                ) {
                    if (camera.zoom <= 1.001f && selectedSceneColony != null) {
                        val index = selectedSceneColony.index
                        camera.focus(
                            LiveWorldGeometry.siteX[index],
                            LiveWorldGeometry.siteY[index] + 70f,
                            1.55f,
                        )
                    } else {
                        camera.zoomBy(1.4f)
                    }
                }
                ZoomButton(
                    icon = Icons.Rounded.Fullscreen, description = text(R.string.live_fit),
                    tag = "live_fit", enabled = camera.zoom > 1.001f,
                ) { camera.fit() }
            }
            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                scene.colonies.forEachIndexed { chipIndex, item ->
                    val selected = item.id == selectedSceneColony?.id
                    val palette = livePalette(item.index)
                    Surface(
                        onClick = {
                            selectedColonyId = item.id
                            selectedAntId = null
                            camera.focus(
                                LiveWorldGeometry.siteX[item.index],
                                LiveWorldGeometry.siteY[item.index] + 70f,
                                LiveWorldGeometry.FOCUS_ZOOM,
                            )
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) palette.glow else Color(0x73000000),
                        contentColor = if (selected) Ink else PaperLight.copy(alpha = 0.9f),
                        border = if (selected) null else BorderStroke(1.dp, Color(0x40FFFFFF)),
                        modifier = Modifier.testTag("live_chip_$chipIndex"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(if (selected) Ink else palette.glow))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = SpeciesCatalog.require(SpeciesId.entries[item.index]).binomial.substringBefore(' '),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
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

// ---------------------------------------------------------------------------------------------
// Kamera
// ---------------------------------------------------------------------------------------------

@androidx.compose.runtime.Stable
private class LiveCameraState {
    var centerX by mutableFloatStateOf(LiveWorldGeometry.WORLD_WIDTH / 2f)
    var centerY by mutableFloatStateOf(LiveWorldGeometry.WORLD_HEIGHT / 2f)
    var zoom by mutableFloatStateOf(1f)
    var viewW = 1f
    var viewH = 1f

    fun baseScale(): Float = min(viewW / LiveWorldGeometry.WORLD_WIDTH, viewH / LiveWorldGeometry.WORLD_HEIGHT)
    fun scale(): Float = baseScale() * zoom
    fun worldToScreenX(worldX: Float): Float = viewW / 2f + (worldX - centerX) * scale()
    fun worldToScreenY(worldY: Float): Float = viewH / 2f + (worldY - centerY) * scale()

    fun clamp() {
        val s = scale()
        if (s <= 0f) return
        val halfW = viewW / (2f * s)
        val halfH = viewH / (2f * s)
        centerX = if (halfW * 2f >= LiveWorldGeometry.WORLD_WIDTH) LiveWorldGeometry.WORLD_WIDTH / 2f
        else centerX.coerceIn(halfW, LiveWorldGeometry.WORLD_WIDTH - halfW)
        centerY = if (halfH * 2f >= LiveWorldGeometry.WORLD_HEIGHT) LiveWorldGeometry.WORLD_HEIGHT / 2f
        else centerY.coerceIn(halfH, LiveWorldGeometry.WORLD_HEIGHT - halfH)
    }

    /** İki parmaklı pan/zoom: parmakların altındaki dünya noktası yerinde kalır. */
    fun userTransform(centroid: Offset, pan: Offset, zoomChange: Float) {
        val oldScale = scale()
        if (oldScale <= 0f) return
        val focusWorldX = centerX + (centroid.x - viewW / 2f) / oldScale
        val focusWorldY = centerY + (centroid.y - viewH / 2f) / oldScale
        zoom = (zoom * zoomChange).coerceIn(1f, LiveWorldGeometry.MAX_ZOOM)
        val newScale = scale()
        centerX = focusWorldX - (centroid.x - viewW / 2f + pan.x) / newScale
        centerY = focusWorldY - (centroid.y - viewH / 2f + pan.y) / newScale
        clamp()
    }

    fun zoomBy(factor: Float) {
        zoom = (zoom * factor).coerceIn(1f, LiveWorldGeometry.MAX_ZOOM)
        clamp()
    }

    fun focus(worldX: Float, worldY: Float, targetZoom: Float) {
        zoom = targetZoom.coerceIn(1f, LiveWorldGeometry.MAX_ZOOM)
        centerX = worldX
        centerY = worldY
        clamp()
    }

    fun fit() {
        zoom = 1f
        centerX = LiveWorldGeometry.WORLD_WIDTH / 2f
        centerY = LiveWorldGeometry.WORLD_HEIGHT / 2f
        clamp()
    }
}

// ---------------------------------------------------------------------------------------------
// Sahne fotoğrafı (yaklaşık 4 sn'de bir)
// ---------------------------------------------------------------------------------------------

private data class SceneColony(
    val id: Long,
    val index: Int,
    val nest: NestGrid,
    val seeds: List<LiveAntSeedSource>,
    val nestCount: Int,
    val adults: Int,
    val brood: Int,
)

private data class SceneFood(val worldX: Float, val worldY: Float, val kind: FoodKind, val fullness: Float)

private data class SceneSnapshot(
    val colonies: List<SceneColony>,
    val foods: List<SceneFood>,
    val routeKey: Int,
)

private fun buildScene(world: WorldState): SceneSnapshot {
    val colonies = world.colonies.mapIndexed { i, colony ->
        val index = SpeciesId.entries.indexOf(colony.profile.id).let { if (it >= 0) it else i }
        SceneColony(
            id = colony.id, index = index, nest = colony.nest,
            seeds = colony.ants.map { LiveAntSeedSource(it.id, it.role, it.task, it.position, it.fieldPosition) },
            nestCount = colony.nest.countAll(), adults = colony.counts.adults, brood = colony.broodCount,
        )
    }
    val ground = world.ground
    val foods = ground.patches.map { patch ->
        SceneFood(
            worldX = 130f + (patch.position.x + 0.5f) / ground.width * (LiveWorldGeometry.WORLD_WIDTH - 260f),
            worldY = 250f + (patch.position.y + 0.5f) / ground.height * (LiveWorldGeometry.WORLD_HEIGHT - 500f),
            kind = patch.kind,
            fullness = (patch.amountWde / patch.capacityWde.coerceAtLeast(0.0001)).toFloat().coerceIn(0.12f, 1f),
        )
    }
    val routeKey = colonies.joinToString("|") { "${it.id}:${it.nestCount}:${it.seeds.hashCode()}" }.hashCode()
    return SceneSnapshot(colonies, foods, routeKey)
}

private data class InspectedAnt(val colony: Colony, val ant: Ant, val speciesIndex: Int)

private data class Ambient(val motes: List<Mote>, val fireflies: List<Firefly>)
private data class Mote(val x: Float, val y: Float, val phase: Float, val speed: Float, val size: Float)
private data class Firefly(val x: Float, val y: Float, val phase: Float, val speed: Float, val radius: Float)

private fun buildAmbient(seed: Long): Ambient {
    val rng = java.util.Random(seed xor 0x2B7E1516L)
    val motes = List(32) {
        Mote(
            x = 40f + rng.nextFloat() * (LiveWorldGeometry.WORLD_WIDTH - 80f),
            y = 60f + rng.nextFloat() * (LiveWorldGeometry.WORLD_HEIGHT - 120f),
            phase = rng.nextFloat() * 6.283185f, speed = 0.12f + rng.nextFloat() * 0.22f,
            size = 0.8f + rng.nextFloat() * 1.5f,
        )
    }
    val fireflies = List(42) {
        Firefly(
            x = 40f + rng.nextFloat() * (LiveWorldGeometry.WORLD_WIDTH - 80f),
            y = 60f + rng.nextFloat() * (LiveWorldGeometry.WORLD_HEIGHT - 120f),
            phase = rng.nextFloat() * 6.283185f, speed = 0.35f + rng.nextFloat() * 0.55f,
            radius = 1.7f + rng.nextFloat() * 2.0f,
        )
    }
    return Ambient(motes, fireflies)
}

private fun nightAmount(hour: Float): Float = when {
    hour < 5f -> 1f
    hour < 7f -> 1f - (hour - 5f) / 2f
    hour < 19f -> 0f
    hour < 21f -> (hour - 19f) / 2f
    else -> 1f
}

// ---------------------------------------------------------------------------------------------
// Dünya çizimi (yerel dünya koordinatları)
// ---------------------------------------------------------------------------------------------

private inline fun DrawScope.inWorld(camera: LiveCameraState, block: DrawScope.() -> Unit) {
    val s = camera.scale()
    val tx = camera.viewW * 0.5f - camera.centerX * s
    val ty = camera.viewH * 0.5f - camera.centerY * s
    withTransform({
        translate(tx, ty)
        scale(s, s, pivot = Offset.Zero)
    }) { block() }
}

private fun DrawScope.drawWorld(
    scene: SceneSnapshot,
    selectedColonyId: Long?,
    selectedAntId: Long?,
    placements: Map<Long, NestPlacement>,
    routesByColony: Map<Long, List<LiveAntRoute>>,
    nestLayers: Map<Long, ImageBitmap>,
    sprites: Map<Long, Map<AntRole, ImageBitmap>>,
    ambient: Ambient,
    animationTime: Float,
    nightFactor: Float,
    cameraScale: Float,
) {
    // 1) Bölge halesi: tür renginde, organik kıyılı, hafif nabız gibi soluyan alanlar
    for (colony in scene.colonies.sortedBy { if (it.id == selectedColonyId) 1 else 0 }) {
        val palette = livePalette(colony.index)
        val cx = LiveWorldGeometry.siteX[colony.index]
        val cy = LiveWorldGeometry.siteY[colony.index] + 34f
        val radius = LiveWorldGeometry.territoryRadius[colony.index]
        val focused = colony.id == selectedColonyId
        val path = territoryPath(cx, cy, radius, colony.index * 2.31f + 0.5f)
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.glow.copy(alpha = if (focused) 0.21f else 0.115f),
                    palette.glow.copy(alpha = if (focused) 0.08f else 0.045f),
                    palette.glow.copy(alpha = 0.008f),
                ),
                center = Offset(cx, cy), radius = radius,
            ),
        )
        drawPath(
            path = path,
            color = palette.glow.copy(alpha = if (focused) 0.74f else 0.36f),
            style = Stroke(
                width = if (focused) 2.3f else 1.3f,
                pathEffect = if (focused) null else PathEffect.dashPathEffect(floatArrayOf(1.4f, 9f), phase = -animationTime * 2.4f),
                cap = StrokeCap.Round,
            ),
        )
    }

    // 2) Yeraltı yuvaları: gerçek hücre haritalarından üretilmiş organik katmanlar
    for (colony in scene.colonies) {
        val placement = placements[colony.id] ?: continue
        val layer = nestLayers[colony.id] ?: continue
        // Her yuvanın arkasında tür renginde çok hafif bir ısı halesi
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(livePalette(colony.index).glow.copy(alpha = 0.06f), Color.Transparent),
                center = Offset(LiveWorldGeometry.siteX[colony.index], LiveWorldGeometry.siteY[colony.index] + 70f),
                radius = 150f,
            ),
            radius = 150f,
            center = Offset(LiveWorldGeometry.siteX[colony.index], LiveWorldGeometry.siteY[colony.index] + 70f),
        )
        drawImage(
            image = layer,
            dstOffset = IntOffset(placement.originX.roundToInt(), placement.originY.roundToInt()),
            dstSize = IntSize((placement.nestWidth * LiveWorldGeometry.CELL_WORLD).roundToInt(), (placement.nestHeight * LiveWorldGeometry.CELL_WORLD).roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
    }

    // 3) Gerçek yem yamaları: tohum, bal özü, av, mantar
    for (food in scene.foods) drawFood(food, animationTime)

    // 4) Yüzen toz zerreleri; geceleyin ayrıca ateş böcekleri ve ay ışığı
    for (mote in ambient.motes) {
        val x = mote.x + sin(animationTime * mote.speed + mote.phase) * 10f
        val y = mote.y + cos(animationTime * mote.speed * 0.7f + mote.phase) * 8f
        drawCircle(
            color = Color(0xFFF0DFC0).copy(alpha = 0.05f + 0.05f * (0.5f + 0.5f * sin(animationTime * mote.speed * 1.3f + mote.phase))),
            radius = mote.size, center = Offset(x, y),
        )
    }
    if (nightFactor > 0.02f) {
        drawRect(color = Color(0xFF030A17).copy(alpha = 0.36f * nightFactor), topLeft = Offset.Zero, size = Size(LiveWorldGeometry.WORLD_WIDTH, LiveWorldGeometry.WORLD_HEIGHT))
        for (colony in scene.colonies) {
            val palette = livePalette(colony.index)
            val cx = LiveWorldGeometry.siteX[colony.index]
            val cy = LiveWorldGeometry.siteY[colony.index] + 80f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.glow.copy(alpha = 0.10f * nightFactor), Color.Transparent),
                    center = Offset(cx, cy), radius = 190f,
                ),
                radius = 190f, center = Offset(cx, cy),
            )
        }
        for (fly in ambient.fireflies) {
            val x = fly.x + sin(animationTime * fly.speed * 0.5f + fly.phase) * 18f
            val y = fly.y + cos(animationTime * fly.speed * 0.37f + fly.phase * 1.3f) * 14f
            val flicker = (0.5f + 0.5f * sin(animationTime * fly.speed * 2.4f + fly.phase))
            val alpha = nightFactor * (0.22f + 0.70f * flicker)
            drawCircle(color = Color(0xFFD9F58B).copy(alpha = alpha * 0.22f), radius = fly.radius * 3.8f, center = Offset(x, y))
            drawCircle(color = Color(0xFFF0FFAF).copy(alpha = alpha), radius = fly.radius, center = Offset(x, y))
        }
    }

    // 5) Giriş ağzı halkaları; her yuvanın nefes alan kapısı
    for (colony in scene.colonies) {
        val palette = livePalette(colony.index)
        val cx = LiveWorldGeometry.siteX[colony.index]
        val cy = LiveWorldGeometry.siteY[colony.index]
        val pulse = (animationTime * 0.42f + colony.index * 0.17f) % 1f
        drawCircle(
            color = palette.glow.copy(alpha = (1f - pulse) * 0.30f),
            radius = 10f + pulse * 20f, center = Offset(cx, cy),
            style = Stroke(width = 1.4f),
        )
        drawCircle(color = Color(0xFF020806), radius = 10.5f, center = Offset(cx, cy))
        drawCircle(color = palette.glow.copy(alpha = 0.88f), radius = 10.5f, center = Offset(cx, cy), style = Stroke(width = 2.1f))
        drawCircle(color = palette.glow.copy(alpha = 0.25f), radius = 4.6f, center = Offset(cx, cy))
    }

    // 6) Karıncalar: yüzeyde gezen toplayıcılar, yuvanın içindeki kraliçe ve örnek bireyler
    for (colony in scene.colonies) {
        val placement = placements[colony.id] ?: continue
        val routes = routesByColony[colony.id] ?: continue
        val set = sprites[colony.id] ?: continue
        val palette = livePalette(colony.index)
        var surfaceOrdinal = 0
        for (route in routes) {
            val ordinal = if (route.onSurface) surfaceOrdinal++ else 0
            val sample = LiveAntAnimator.sample(route, animationTime, placement, ordinal) ?: continue
            // Ekran dışındaki bireyleri çizme: dünya koordinatından ekran koordinatına kaba kırpma
            if (sample.worldX < -120f || sample.worldX > LiveWorldGeometry.WORLD_WIDTH + 120f) continue
            if (sample.worldY < -120f || sample.worldY > LiveWorldGeometry.WORLD_HEIGHT + 120f) continue
            val sprite = set[route.role] ?: continue
            val selected = route.id == selectedAntId
            if (selected) {
                val pulse = 0.5f + 0.5f * sin(animationTime * 4f)
                drawCircle(color = palette.glow.copy(alpha = 0.16f), radius = sample.bodyScale * 0.68f + pulse * 3f, center = Offset(sample.worldX, sample.worldY))
                drawCircle(color = palette.bright.copy(alpha = 0.78f), radius = sample.bodyScale * 0.48f + pulse * 2f, center = Offset(sample.worldX, sample.worldY), style = Stroke(width = 1.8f))
            }
            drawAnt(sprite = sprite, sample = sample)
        }
    }
}

private fun DrawScope.drawAnt(sprite: ImageBitmap, sample: com.formicarium.app.ui.live.SampledAntWorld) {
    val base = LiveWorldGeometry.SPRITE_WORLD
    val ratio = sample.bodyScale / base
    withTransform({
        translate(sample.worldX, sample.worldY)
        rotate((sample.headingRad * 180f / PI).toFloat(), Offset.Zero)
        scale(ratio, ratio, Offset.Zero)
    }) {
        drawImage(
            image = sprite,
            dstOffset = IntOffset((-base / 2f).roundToInt(), (-base / 2f).roundToInt()),
            dstSize = IntSize(base.roundToInt(), base.roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
    }
}

private fun territoryPath(cx: Float, cy: Float, radius: Float, phase: Float): Path {
    val path = Path()
    val points = 96
    for (i in 0..points) {
        val a = i.toFloat() / points * (PI * 2).toFloat()
        val r = radius * (1f + 0.075f * (sin(a * 3f + phase) * 0.58f + sin(a * 5f - phase * 1.7f) * 0.42f))
        val x = cx + cos(a) * r
        val y = cy + sin(a) * r * 0.93f
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawFood(food: SceneFood, time: Float) {
    val x = food.worldX
    val y = food.worldY
    val full = food.fullness
    val radius = (4.6f + 3.4f * full) * (0.9f + 0.08f * sin(time * 0.7f + food.worldX))
    when (food.kind) {
        FoodKind.SEEDS -> {
            val c = Color(0xFFF3CB67)
            drawCircle(c.copy(alpha = 0.10f * full), radius * 2.8f, Offset(x, y))
            for ((dx, dy, rot) in listOf(Triple(-0.7f, -0.25f, -28f), Triple(0.55f, 0.35f, 24f), Triple(-0.05f, 0.85f, 68f))) {
                withTransform({
                    translate(x + dx * radius, y + dy * radius)
                    rotate(rot, Offset.Zero)
                }) {
                    drawOval(color = c.copy(alpha = 0.66f + 0.3f * full), topLeft = Offset(-radius * 0.62f, -radius * 0.25f), size = Size(radius * 1.24f, radius * 0.50f))
                }
            }
        }
        FoodKind.HONEYDEW -> {
            val c = Color(0xFFF3BC59)
            drawCircle(c.copy(alpha = 0.10f * full), radius * 2.8f, Offset(x, y))
            drawCircle(c.copy(alpha = 0.30f), radius * 1.3f, Offset(x, y))
            drawCircle(c.copy(alpha = 0.75f + 0.20f * full), radius * 0.8f, Offset(x, y))
            drawCircle(Color(0xFFFFF0C0).copy(alpha = 0.45f), radius * 0.25f, Offset(x - radius * 0.28f, y - radius * 0.32f))
        }
        FoodKind.PREY -> {
            val c = Color(0xFFE97868)
            drawCircle(c.copy(alpha = 0.10f * full), radius * 2.5f, Offset(x, y))
            drawOval(c.copy(alpha = 0.72f + 0.18f * full), topLeft = Offset(x - radius * 0.9f, y - radius * 0.5f), size = Size(radius * 1.5f, radius * 1.0f))
            drawCircle(c.copy(alpha = 0.85f), radius * 0.48f, Offset(x + radius * 0.82f, y - radius * 0.12f))
            val leg = Color(0xFFE6A18F).copy(alpha = 0.66f)
            for (i in 0 until 3) {
                val lx = x - radius * 0.4f + i * radius * 0.42f
                drawLine(leg, Offset(lx, y + radius * 0.3f), Offset(lx - radius * 0.4f, y + radius * 0.95f), strokeWidth = 1.1f, cap = StrokeCap.Round)
                drawLine(leg, Offset(lx, y - radius * 0.28f), Offset(lx + radius * 0.28f, y - radius * 0.75f), strokeWidth = 1.1f, cap = StrokeCap.Round)
            }
        }
        FoodKind.FUNGUS -> {
            val c = Color(0xFF78CDA3)
            drawCircle(c.copy(alpha = 0.08f * full), radius * 2.4f, Offset(x, y))
            drawOval(c.copy(alpha = 0.55f), topLeft = Offset(x - radius * 0.9f, y - radius * 0.9f), size = Size(radius * 1.8f, radius * 1.0f))
            drawRect(Color(0xFFC9E8C3).copy(alpha = 0.72f), topLeft = Offset(x - radius * 0.16f, y - radius * 0.2f), size = Size(radius * 0.32f, radius * 0.95f))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Koloni etiketleri (ekran uzayı, sabit boyut)
// ---------------------------------------------------------------------------------------------

private data class ColonyLabelLayout(
    val colonyId: Long,
    val title: TextLayoutResult,
    val subtitle: TextLayoutResult,
    val width: Float,
    val height: Float,
)

private fun buildLabelLayouts(
    scene: SceneSnapshot,
    context: Context,
    language: com.formicarium.app.i18n.AppLanguage,
    density: Float,
    fontScale: Float,
    textMeasurer: TextMeasurer,
    titleStyle: TextStyle,
    metaStyle: TextStyle,
): List<ColonyLabelLayout> {
    val padH = 10f * density
    val padV = 7f * density
    val dot = 6f * density
    val gap = 7f * density
    val adultsWord = context.getString(R.string.live_label_adults).lowercase(Locale.getDefault())
    val broodWord = context.getString(R.string.live_label_brood).lowercase(Locale.getDefault())
    return scene.colonies.map { colony ->
        val site = context.getString(siteNameRes(colony.index))
        val title = textMeasurer.measure(AnnotatedString(site), style = titleStyle, maxLines = 1)
        val sub = "${formatNumber(colony.adults, language)} $adultsWord · ${formatNumber(colony.brood, language)} $broodWord"
        val subtitle = textMeasurer.measure(AnnotatedString(sub), style = metaStyle, maxLines = 1)
        val textWidth = max(title.size.width, subtitle.size.width).toFloat()
        val textHeight = title.size.height + 2f * density + subtitle.size.height
        ColonyLabelLayout(
            colonyId = colony.id, title = title, subtitle = subtitle,
            width = padH * 2f + dot + gap + textWidth,
            height = padV * 2f + textHeight,
        )
    }
}

private fun siteNameRes(index: Int): Int = when (index) {
    0 -> R.string.live_site_messor
    1 -> R.string.live_site_camponotus
    2 -> R.string.live_site_formica
    3 -> R.string.live_site_lasius
    4 -> R.string.live_site_pheidole
    else -> R.string.live_site_tetramorium
}

private fun DrawScope.drawColonyLabels(
    scene: SceneSnapshot,
    layouts: List<ColonyLabelLayout>,
    selectedColonyId: Long?,
    placements: Map<Long, NestPlacement>,
    camera: LiveCameraState,
    width: Float,
    height: Float,
    edgePad: Float,
    gapPx: Float,
    corner: Float,
    dotPx: Float,
    padH: Float,
    padV: Float,
    topSafe: Float,
    bottomSafe: Float,
) {
    for (colony in scene.colonies) {
        val placement = placements[colony.id] ?: continue
        val layout = layouts.firstOrNull { it.colonyId == colony.id } ?: continue
        val anchorX = camera.worldToScreenX(placement.siteX)
        val anchorY = camera.worldToScreenY(placement.siteY)
        if (anchorX < -layout.width || anchorX > width + layout.width || anchorY < -80f || anchorY > height + 100f) continue
        val selected = colony.id == selectedColonyId
        val palette = livePalette(colony.index)
        val x = (anchorX - layout.width / 2f).coerceIn(edgePad, (width - layout.width - edgePad).coerceAtLeast(edgePad))
        val y = (anchorY - layout.height - gapPx).coerceAtLeast(edgePad + 4f)
        if (y < topSafe || y + layout.height > height - bottomSafe) continue
        val alpha = if (selected) 1f else 0.90f
        // Bağlantı çizgisi: etiketten giriş ağzına
        val lineX = (anchorX).coerceIn(x + 14f, x + layout.width - 14f)
        drawLine(
            color = palette.glow.copy(alpha = if (selected) 0.52f else 0.24f),
            start = Offset(lineX, y + layout.height - 1f),
            end = Offset(anchorX, anchorY - 12f),
            strokeWidth = if (selected) 1.5f else 1f,
        )
        drawRoundRect(
            color = (if (selected) Color(0xF016221C) else Color(0xE60B1511)).copy(alpha = (if (selected) 1f else 0.93f) * alpha),
            topLeft = Offset(x, y), size = Size(layout.width, layout.height), cornerRadius = CornerRadius(corner),
        )
        drawRoundRect(
            color = palette.glow.copy(alpha = if (selected) 0.74f else 0.26f),
            topLeft = Offset(x, y), size = Size(layout.width, layout.height), cornerRadius = CornerRadius(corner),
            style = Stroke(width = if (selected) 1.4f else 1f),
        )
        val dotX = x + padH + dotPx / 2f
        val dotY = y + padV + layout.title.size.height / 2f
        drawCircle(palette.glow.copy(alpha = if (selected) 1f else 0.82f), radius = dotPx / 2f, center = Offset(dotX, dotY))
        drawCircle(palette.bright.copy(alpha = 0.40f), radius = dotPx * 0.22f, center = Offset(dotX - dotPx * 0.14f, dotY - dotPx * 0.16f))
        val textX = x + padH + dotPx + 7f
        drawText(layout.title, topLeft = Offset(textX, y + padV))
        drawText(layout.subtitle, topLeft = Offset(textX, y + padV + layout.title.size.height + 2f))
    }
}

// ---------------------------------------------------------------------------------------------
// İnceleme kartı ve kontroller
// ---------------------------------------------------------------------------------------------

@Composable
private fun InspectorCard(info: InspectedAnt, language: com.formicarium.app.i18n.AppLanguage, onClose: () -> Unit) {
    val palette = livePalette(info.speciesIndex)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xEE0D1914),
        contentColor = PaperLight,
        border = BorderStroke(1.dp, palette.glow.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth().testTag("live_inspector"),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 9.dp, bottom = 9.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(palette.glow))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "${roleLabel(info.ant.role, language)} · ${taskLabel(info.ant.task, language)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = PaperLight,
                        modifier = Modifier.testTag("live_inspector_role"),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${info.colony.profile.binomial} · ${text(siteNameRes(info.speciesIndex))}",
                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                    color = palette.glow.copy(alpha = 0.95f),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${text(R.string.detail_age_days, info.ant.ageDays.toInt())} · ${text(R.string.detail_energy, (info.ant.energy * 100).roundToInt())} · ${text(R.string.detail_health, (info.ant.health * 100).roundToInt())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PaperLight.copy(alpha = 0.76f),
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(45.dp).testTag("live_inspector_close")) {
                Icon(Icons.Rounded.Close, contentDescription = text(R.string.live_close_ant), tint = PaperLight.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun ZoomButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, tag: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Color(0xA608100B),
        contentColor = if (enabled) PaperLight else PaperLight.copy(alpha = 0.30f),
        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
    ) {
        IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(43.dp).testTag(tag)) {
            Icon(imageVector = icon, contentDescription = description, modifier = Modifier.size(21.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Dokunma seçimi
// ---------------------------------------------------------------------------------------------

private sealed interface TapHit {
    data class Ant(val colonyId: Long, val antId: Long) : TapHit
    data class ColonyLabel(val colonyId: Long) : TapHit
    data object Empty : TapHit
}

private fun pickAnt(
    scene: SceneSnapshot,
    routesByColony: Map<Long, List<LiveAntRoute>>,
    placements: Map<Long, NestPlacement>,
    camera: LiveCameraState,
    animationTime: Float,
    tap: Offset,
    edgePad: Float,
    gapPx: Float,
    corner: Float,
    dotPx: Float,
    padH: Float,
    padV: Float,
    labels: List<ColonyLabelLayout>,
    tapSlop: Float,
    topSafe: Float,
    bottomSafe: Float,
): TapHit {
    // 1) Etiketlere dokunmak o koloniye odaklanır
    for (colony in scene.colonies) {
        val layout = labels.firstOrNull { it.colonyId == colony.id } ?: continue
        val placement = placements[colony.id] ?: continue
        val anchorX = camera.worldToScreenX(placement.siteX)
        val anchorY = camera.worldToScreenY(placement.siteY)
        val x = (anchorX - layout.width / 2f).coerceIn(edgePad, (camera.viewW - layout.width - edgePad).coerceAtLeast(edgePad))
        val y = (anchorY - layout.height - gapPx).coerceAtLeast(edgePad + 4f)
        if (y < topSafe || y + layout.height > camera.viewH - bottomSafe) continue
        if (tap.x in x..(x + layout.width) && tap.y in y..(y + layout.height)) return TapHit.ColonyLabel(colony.id)
    }
    // 2) En yakın karınca: gerçek birey kimliğiyle
    val scale = camera.scale()
    var bestColony: Long? = null
    var bestAnt: Long? = null
    var bestDistance = Float.MAX_VALUE
    for (colony in scene.colonies) {
        val placement = placements[colony.id] ?: continue
        val routes = routesByColony[colony.id] ?: continue
        var surfaceOrdinal = 0
        for (route in routes) {
            val ordinal = if (route.onSurface) surfaceOrdinal++ else 0
            val sample = LiveAntAnimator.sample(route, animationTime, placement, ordinal) ?: continue
            val sx = camera.worldToScreenX(sample.worldX)
            val sy = camera.worldToScreenY(sample.worldY)
            val hit = max(tapSlop, sample.bodyScale * scale * 0.44f)
            val distance = hypot(tap.x - sx, tap.y - sy)
            if (distance <= hit && distance < bestDistance) {
                bestDistance = distance
                bestColony = colony.id
                bestAnt = route.id
            }
        }
    }
    if (bestAnt != null && bestColony != null) return TapHit.Ant(bestColony, bestAnt)
    return TapHit.Empty
}

// ---------------------------------------------------------------------------------------------
// Sistem çubukları ve yardımcılar
// ---------------------------------------------------------------------------------------------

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
private fun ImmersiveBars(activity: Activity?, view: View, darkTheme: Boolean) {
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        if (controller != null) {
            // Yapışkan olmayan tam ekran: sistem çubukları kenardan kaydırınca görünür.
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
