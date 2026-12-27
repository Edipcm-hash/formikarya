package com.formicarium.app.ui.screens

import android.graphics.Bitmap
import android.media.MediaPlayer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Movie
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
import androidx.compose.ui.graphics.asImageBitmap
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.formicarium.app.R
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.eventPresentation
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
import com.formicarium.app.ui.live.AmbientSoundscape
import com.formicarium.app.ui.live.CinematicDirector
import com.formicarium.app.ui.live.CinematicShot
import com.formicarium.app.ui.live.LiveAntRoute
import com.formicarium.app.ui.live.LiveAntSeedSource
import com.formicarium.app.ui.live.LiveRoutePlanner
import com.formicarium.app.ui.live.LiveWorldGeometry
import com.formicarium.app.ui.live.SampledAntWorld
import com.formicarium.app.ui.live.NestPlacement
import com.formicarium.app.ui.live.NestLensOverlay
import com.formicarium.app.ui.live.livePalette
import com.formicarium.app.ui.live.renderAntSprite
import com.formicarium.app.ui.live.renderNestLayer
import com.formicarium.app.ui.live.renderWorldTerrain
import com.formicarium.domain.model.Ant
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.FoodOffering
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.delay
import com.formicarium.domain.model.GridPoint
import com.formicarium.domain.model.NestGrid
import com.formicarium.domain.model.Rivalry
import com.formicarium.domain.model.RivalryPhase
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.SimulationTiming
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.simulation.SimulationEngine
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
    onOfferFood: ((FoodKind, Int, Int, Double) -> Unit)? = null,
    safeObservation: Boolean = false,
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
    // v2.0 — takip kamerası: seçili bireyin dünya konumuna zaman tabanlı yumuşak yaklaşma.
    val cameraLockAntId = remember { mutableStateOf<Long?>(null) }
    var showRelations by rememberSaveable { mutableStateOf(false) }
    var focusedRelationKey by rememberSaveable { mutableStateOf<String?>(null) }
    var ambientOn by rememberSaveable { mutableStateOf(true) }
    var photoMode by rememberSaveable { mutableStateOf(false) }
    var lensColonyId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showPheromones by rememberSaveable { mutableStateOf(false) }
    // v2.0 — sinematik yönetmen durumu; hedef MutableState'te tutulur, render döngüsü güvenle okur.
    val cinematicMode = remember { mutableStateOf(false) }
    val cinematicTarget = remember { mutableStateOf<CinematicTarget?>(null) }
    val cinematicLastEventId = remember { mutableStateOf(0L) }
    val cinematicShotId = remember { mutableStateOf(-1L) }
    var cinematicSubtitleVisible by remember { mutableStateOf(false) }
    var sceneBump by remember { mutableIntStateOf(0) }
    var feedTrayOpen by rememberSaveable { mutableStateOf(false) }
    var feedKindName by rememberSaveable { mutableStateOf(FoodKind.SEEDS.name) }
    var feedNotice by remember { mutableStateOf<String?>(null) }
    val feedKind = remember(feedKindName) { runCatching { FoodKind.valueOf(feedKindName) }.getOrDefault(FoodKind.SEEDS) }
    LaunchedEffect(feedNotice) {
        if (feedNotice != null) {
            repeat(4) { delay(650); sceneBump++ }
            delay(600)
            feedNotice = null
        }
    }
    // v2.0 — katmanlı gece/gündüz sesi; ekran yaşam döngüsüne bağlı, çıkınca tamamen bırakılır.
    val soundscape = remember(context) { AmbientSoundscape(context) }
    DisposableEffect(soundscape) { onDispose { soundscape.release() } }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> soundscape.pause()
                Lifecycle.Event.ON_START -> soundscape.resume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val camera = remember { LiveCameraState() }

    BackHandler(enabled = !showRelations && lensColonyId == null, onBack = onExit)
    if (showRelations) {
        BackHandler { showRelations = false }
    }
    if (lensColonyId != null) {
        BackHandler { lensColonyId = null }
    }
    ImmersiveBars(activity, view, darkTheme)

    // Render saati yalnızca çizime akar; simülasyon tick'lerinden bağımsız 60 FPS animasyon.
    var animationTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000.0).toFloat()
                last = now
                val safeDt = dt.coerceIn(0f, 0.05f)
                animationTime += safeDt
                cinematicTarget.value?.let { target ->
                    // Yönetmen çekimi: kare hızından bağımsız üstel yumuşatma.
                    val alpha = 1f - kotlin.math.exp(-safeDt * 1.8f)
                    camera.centerX += (target.x - camera.centerX) * alpha
                    camera.centerY += (target.y - camera.centerY) * alpha
                    camera.zoom += (target.zoom - camera.zoom) * alpha
                    camera.clamp()
                }
            }
        }
    }

    // Ağır taramalar (nest.countAll, tüm bireyler) her frame'de değil, yaklaşık 4 saniyede bir
    // (3600× hızda) yapılır. Böylece 60 FPS animasyon render yükünden etkilenmez.
    val snapshotKey = world.tick / 80
    val scene = remember(snapshotKey, sceneBump) { buildScene(world) }
    val selectedSceneColony = scene.colonies.firstOrNull { it.id == selectedColonyId } ?: scene.colonies.firstOrNull()
    val placements = remember(scene) { scene.colonies.associate { it.id to LiveWorldGeometry.placement(it.siteIndex, it.nest) } }

    // v2.0 — yönetmen: son sim gününün en önemli yeni olaylarına yumuşak kamera çekimleri.
    LaunchedEffect(cinematicMode.value, world.tick / 80) {
        if (!cinematicMode.value) {
            cinematicTarget.value = null
            return@LaunchedEffect
        }
        val shot: CinematicShot = CinematicDirector.next(world.events, cinematicLastEventId.value, world.tick)
            ?: return@LaunchedEffect
        cinematicLastEventId.value = shot.eventId
        cinematicShotId.value = shot.eventId
        val index = scene.colonies.firstOrNull { it.id == shot.colonyId }?.siteIndex ?: return@LaunchedEffect
        cinematicTarget.value = CinematicTarget(
            LiveWorldGeometry.siteX[index],
            LiveWorldGeometry.siteY[index] + 70f,
            shot.zoom,
        )
    }
    LaunchedEffect(cinematicShotId.value) {
        if (cinematicShotId.value >= 0L) {
            cinematicSubtitleVisible = true
            delay(4000)
            cinematicSubtitleVisible = false
        }
    }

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
    // v2.0 — takip kamerası: seçili bireyi zaman tabanlı yumuşaklıkla izler.
    LaunchedEffect(cameraLockAntId.value, scene, routesByColony, placements) {
        if (cameraLockAntId.value == null) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (cameraLockAntId.value != null) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                last = now
                val target = locateAntSample(scene, routesByColony, placements, cameraLockAntId.value, animationTime)
                if (target != null) {
                    val alpha = 1f - kotlin.math.exp(-dt * 9f)
                    camera.centerX += (target.worldX - camera.centerX) * alpha
                    camera.centerY += (target.worldY - camera.centerY) * alpha
                    val wantedZoom = camera.zoom.coerceIn(2.35f, 3.2f)
                    camera.zoom += (wantedZoom - camera.zoom) * alpha
                    camera.clamp()
                }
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
    // v1.4: dört yürüyüş fazı (üç ayaklı adım) arka planda üretilir; çizimde kare döngüsü seçilir.
    val sprites by produceState<Map<Long, Map<AntRole, List<ImageBitmap>>>>(initialValue = emptyMap(), spriteKey) {
        value = withContext(Dispatchers.Default) {
            // 24 kolonide aynı türün görselleri paylaşılır; 4 kopyalı sprite seti üretilmez.
            val atlasBySpecies = (0 until SpeciesId.entries.size).associateWith { speciesIndex ->
                AntRole.entries.associateWith { role ->
                    List(4) { frame -> renderAntSprite(speciesIndex, role, frame, 4) }
                }
            }
            scene.colonies.associate { colony ->
                colony.id to atlasBySpecies[colony.index.coerceIn(0, SpeciesId.entries.size - 1)]
                    .let { it ?: emptyMap() }
            }
        }
    }
    // v2.0 — gerçek 60×40 pheromone grid'inden düşük çözünürlüklü ısı haritası; yalnız açıkken üretilir.
    val pheromoneBitmap by produceState<ImageBitmap?>(initialValue = null, scene, showPheromones) {
        value = if (!showPheromones) null else withContext(Dispatchers.Default) {
            renderPheromoneHeatmap(scene.colonies, scene.fieldWidth, scene.fieldHeight)
        }
    }
    val ambient = remember(world.seed) { buildAmbient(world.seed) }
    val calendar = remember(world.tick) { CalendarRules.at(world.tick) }
    val hour = calendar.hour + calendar.minute / 60f
    val nightFactor = nightAmount(hour)
    val hourText = "%02d:%02d".format(calendar.hour, calendar.minute)
    LaunchedEffect(ambientOn, world.environment.weather, hour, nightFactor, camera.zoom) {
        soundscape.update(
            enabled = ambientOn, weather = world.environment.weather,
            hour = hour, zoom = camera.zoom, nightFactor = nightFactor,
        )
    }

    val selectedAntInfo: InspectedAnt? = remember(selectedAntId, world.tick) {
        val id = selectedAntId ?: return@remember null
        for (colony in world.colonies) {
            val ant = colony.ants.firstOrNull { it.id == id } ?: continue
            val index = SpeciesId.entries.indexOf(colony.profile.id)
            return@remember InspectedAnt(colony, ant, if (index >= 0) index else 0, world.colonies.indexOf(colony).coerceAtLeast(0))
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
    val bottomSafePx = with(density) { (if (selectedAntId != null) 298.dp else if (feedTrayOpen || feedNotice != null) 255.dp else 198.dp).toPx() }

    // Kullanıcı herhangi bir yere dokunduğunda en yakın görsel karıncayı bul: bilgi gerçek bireyden.
    val onTap: (Offset) -> Unit = { tap ->
        if (cinematicMode.value) {
            cinematicMode.value = false
        } else if (photoMode) {
            photoMode = false
        } else if (feedTrayOpen && !safeObservation) {
            // v1.4 — gözlemci besin bırakma kipinde: dokunulan dünya noktası saha hücresine çevrilir.
            val day = CalendarRules.at(world.tick).dayIndex
            val usedToday = if (world.offeringsDayIndex == day) world.offeringsToday else 0
            if (usedToday >= SimulationEngine.MAX_OFFERINGS_PER_DAY) {
                feedNotice = context.getString(R.string.live_feed_limit)
                feedTrayOpen = false
                selectedAntId = null
            } else {
                val s = camera.scale()
                val wx = camera.centerX + (tap.x - camera.viewW / 2f) / s
                val wy = camera.centerY + (tap.y - camera.viewH / 2f) / s
                val ground = world.ground
                val fx = (((wx - 130f) / (LiveWorldGeometry.WORLD_WIDTH - 260f)) * ground.width - 0.5f).roundToInt().coerceIn(0, ground.width - 1)
                val fy = (((wy - 250f) / (LiveWorldGeometry.WORLD_HEIGHT - 500f)) * ground.height - 0.5f).roundToInt().coerceIn(0, ground.height - 1)
                val kind = feedKind
                val amount = if (kind == FoodKind.PREY) 170.0 else 220.0
                val offer = onOfferFood
                if (offer != null) offer(kind, fx, fy, amount)
                else world.ground.offerFood(FoodOffering(kind = kind, x = fx, y = fy, amountWde = amount))
                val label = context.getString(
                    when (kind) {
                        FoodKind.HONEYDEW -> R.string.live_feed_kind_honeydew
                        FoodKind.PREY -> R.string.live_feed_kind_prey
                        else -> R.string.live_feed_kind_seeds
                    },
                )
                feedNotice = context.getString(R.string.live_feed_done, label)
                feedTrayOpen = false
                selectedAntId = null
                sceneBump++
            }
        } else {
            val found = pickAnt(
                scene, routesByColony, placements, camera, animationTime,
                tap, edgePadPx, labelGapPx, labelCornerPx, labelDotPx, labelPadHPx, labelPadVPx,
                labelLayouts, tapSlopPx, topSafePx, bottomSafePx,
            )
            when (found) {
                is TapHit.Ant -> {
                    cameraLockAntId.value = null
                    selectedAntId = found.antId
                    selectedColonyId = found.colonyId
                }
                is TapHit.ColonyLabel -> {
                    cameraLockAntId.value = null
                    selectedAntId = null
                    selectedColonyId = found.colonyId
                    val siteIndex = scene.colonies.firstOrNull { it.id == found.colonyId }?.siteIndex ?: 0
                    camera.focus(LiveWorldGeometry.siteX[siteIndex], LiveWorldGeometry.siteY[siteIndex] + 70f, LiveWorldGeometry.FOCUS_ZOOM)
                }
                TapHit.Empty -> selectedAntId = null
                null -> Unit
            }
        }
    }
    val currentOnTap by rememberUpdatedState(onTap)
    // v1.4 — bir yuvanın üzerine basılı tut: o yuvanın içine canlı yakınlaş.
    val onLongPress: (Offset) -> Unit = { tap ->
        if (cinematicMode.value) {
            cinematicMode.value = false
        } else if (photoMode) {
            photoMode = false
        } else {
        val s = camera.scale()
        val wx = camera.centerX + (tap.x - camera.viewW / 2f) / s
        val wy = camera.centerY + (tap.y - camera.viewH / 2f) / s
        val nearest = scene.colonies.minByOrNull { c ->
            val cx = LiveWorldGeometry.siteX[c.siteIndex]
            val cy = LiveWorldGeometry.siteY[c.siteIndex] + 70f
            (cx - wx) * (cx - wx) + (cy - wy) * (cy - wy)
        }
        if (nearest != null) {
            selectedColonyId = nearest.id
            selectedAntId = null
            feedTrayOpen = false
            focusedRelationKey = null
            camera.focus(LiveWorldGeometry.siteX[nearest.siteIndex], LiveWorldGeometry.siteY[nearest.siteIndex] + 80f, 3.0f)
            lensColonyId = nearest.id
        }
        }
    }
    val currentOnLongPress by rememberUpdatedState(onLongPress)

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
                            cameraLockAntId.value = null
                            cinematicMode.value = false
                            camera.userTransform(centroid, pan, zoomChange)
                        }
                    }
                    .pointerInput(camera) {
                        detectTapGestures(onTap = { currentOnTap(it) }, onLongPress = { currentOnLongPress(it) })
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
                            focusedRelationKey = focusedRelationKey,
                            placements = placements,
                            routesByColony = routesByColony,
                            nestLayers = nestLayers,
                            sprites = sprites,
                            pheromoneBitmap = pheromoneBitmap,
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

                if (!photoMode && !cinematicMode.value) {
                    drawColonyLabels(
                        scene, labelLayouts, selectedSceneColony?.id, placements, camera, widthPx, heightPx,
                        edgePadPx, labelGapPx, labelCornerPx, labelDotPx, labelPadHPx, labelPadVPx,
                        topSafePx, bottomSafePx,
                    )
                }
            }
        }

        // ---- Üst bilgi katmanı: marka, saat, eski saha defteri sloganı ----
        if (!photoMode && !cinematicMode.value) {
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
                    text = text(R.string.live_title).uppercase().substringBefore(' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                    letterSpacing = 1.7.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Text(
                    text = "$hourText  ·  ${formatNumber(world.environment.airTemperatureC, language, 1)}°C",
                    style = MaterialTheme.typography.labelMedium,
                    color = PaperLight.copy(alpha = 0.86f),
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = { ambientOn = !ambientOn },
                    shape = CircleShape,
                    color = Color(0x66000000),
                    modifier = Modifier
                        .testTag("live_sound_toggle")
                        .semantics { contentDescription = context.getString(if (ambientOn) R.string.live_sound_on else R.string.live_sound_off) },
                ) {
                    Text(
                        text = if (ambientOn) "♪" else "—",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ambientOn) Amber else PaperLight.copy(alpha = 0.5f),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = { showPheromones = !showPheromones },
                    modifier = Modifier.size(36.dp).testTag("live_pheromone_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BlurOn,
                        contentDescription = text(R.string.live_pheromones),
                        tint = if (showPheromones) Amber else PaperLight.copy(alpha = 0.55f),
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(
                    onClick = { photoMode = true },
                    modifier = Modifier.size(36.dp).testTag("live_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = text(R.string.live_photo),
                        tint = PaperLight.copy(alpha = 0.82f),
                        modifier = Modifier.size(19.dp),
                    )
                }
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

        }

        // ---- Alt katman: incelenen birey kartı, koloni çipleri, ipucu ----
        if (!photoMode && !cinematicMode.value) {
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
                InspectorCard(
                    info, language, onClose = { selectedAntId = null; cameraLockAntId.value = null },
                    onFollow = {
                        cameraLockAntId.value = selectedAntId
                        selectedColonyId = info.colony.id
                    },
                )
                Spacer(Modifier.height(8.dp))
            }
            selectedSceneColony?.let { current ->
                val palette = livePalette(current.index)
                val hotCount = scene.relations.count { it.involves(current.id) && it.phase != RivalryPhase.PEACE }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { showRelations = true },
                        shape = RoundedCornerShape(50),
                        color = Color(0xCC0B1511),
                        contentColor = PaperLight,
                        border = BorderStroke(1.dp, palette.glow.copy(alpha = 0.52f)),
                        modifier = Modifier.testTag("live_relations_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(6.dp).clip(CircleShape)
                                    .background(if (hotCount > 0) palette.glow else PaperLight.copy(alpha = 0.35f)),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = text(R.string.live_relations) + if (hotCount > 0) " · $hotCount" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = PaperLight,
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            if (safeObservation) {
                                feedNotice = context.getString(R.string.live_safe_observation_locked)
                            } else {
                                feedTrayOpen = !feedTrayOpen; selectedAntId = null
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (feedTrayOpen) Color(0xFFE3AC56) else Color(0xCC0B1511),
                        contentColor = if (feedTrayOpen) Color(0xFF182016) else PaperLight.copy(alpha = if (safeObservation) 0.45f else 1f),
                        border = BorderStroke(1.dp, if (feedTrayOpen) Color(0xFFE3AC56) else PaperLight.copy(alpha = 0.3f)),
                        modifier = Modifier.testTag("live_feed_button"),
                    ) {
                        Text(
                            text = text(R.string.live_feed),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                    Surface(
                        onClick = {
                            cinematicMode.value = true
                            cinematicLastEventId.value = 0L
                            cameraLockAntId.value = null
                            selectedAntId = null
                            feedTrayOpen = false
                        },
                        shape = CircleShape,
                        color = Color(0xCC0B1511),
                        contentColor = PaperLight,
                        border = BorderStroke(1.dp, PaperLight.copy(alpha = 0.3f)),
                        modifier = Modifier.size(36.dp).testTag("live_cinematic_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = text(R.string.live_cinematic),
                            tint = PaperLight,
                            modifier = Modifier.padding(8.dp).size(19.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (feedTrayOpen) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xE60B1511),
                    contentColor = PaperLight,
                    border = BorderStroke(1.dp, PaperLight.copy(alpha = 0.2f)),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = text(R.string.live_feed_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = PaperLight.copy(alpha = 0.82f),
                            modifier = Modifier.testTag("live_feed_hint"),
                        )
                        Text(
                            text = text(
                                R.string.live_feed_quota,
                                if (world.offeringsDayIndex == CalendarRules.at(world.tick).dayIndex) world.offeringsToday else 0,
                                SimulationEngine.MAX_OFFERINGS_PER_DAY,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = PaperLight.copy(alpha = 0.55f),
                            modifier = Modifier.testTag("live_feed_quota"),
                        )
                        Spacer(Modifier.height(5.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(FoodKind.SEEDS, FoodKind.HONEYDEW, FoodKind.PREY).forEach { kind ->
                                val chosen = feedKind == kind
                                val kindRes = when (kind) {
                                    FoodKind.HONEYDEW -> R.string.live_feed_kind_honeydew
                                    FoodKind.PREY -> R.string.live_feed_kind_prey
                                    else -> R.string.live_feed_kind_seeds
                                }
                                Surface(
                                    onClick = { feedKindName = kind.name },
                                    shape = RoundedCornerShape(50),
                                    color = if (chosen) Color(0xFFE9BE70) else Color(0x33222E26),
                                    contentColor = if (chosen) Color(0xFF182016) else PaperLight,
                                    modifier = Modifier.testTag("live_feed_kind_${kind.name}"),
                                ) {
                                    Text(text = text(kindRes), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp))
                                }
                            }
                            Surface(
                                onClick = { feedTrayOpen = false },
                                shape = RoundedCornerShape(50),
                                color = Color(0x331A2A20),
                                contentColor = PaperLight.copy(alpha = 0.8f),
                                modifier = Modifier.testTag("live_feed_cancel"),
                            ) {
                                Text(text = text(R.string.live_feed_cancel), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            feedNotice?.let { note ->
                Surface(shape = RoundedCornerShape(50), color = Color(0xE60B1511), contentColor = PaperLight, border = BorderStroke(1.dp, Color(0xFFE9BE70))) {
                    Text(text = note, style = MaterialTheme.typography.labelMedium, color = Color(0xFFF8E3B9), modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp).testTag("live_feed_notice"))
                }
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
                        val index = selectedSceneColony.siteIndex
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
                                LiveWorldGeometry.siteX[item.siteIndex],
                                LiveWorldGeometry.siteY[item.siteIndex] + 70f,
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
                                text = if (scene.colonies.size > 8) siteNameText(item.siteIndex, context)
                                else SpeciesCatalog.require(SpeciesId.entries[item.index]).binomial.substringBefore(' '),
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

        if (cinematicMode.value) {
            val shotEvent = world.events.firstOrNull { it.id == cinematicShotId.value }
            val presentation = shotEvent?.let { eventPresentation(context.resources, language, it, world) }
            Box(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (cinematicSubtitleVisible && presentation != null) {
                        Text(
                            text = text(R.string.live_cinematic_kicker).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Amber,
                            letterSpacing = 2.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = presentation.first,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic),
                            color = PaperLight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("cinematic_subtitle_title"),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = presentation.second,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PaperLight.copy(alpha = 0.86f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("cinematic_subtitle_desc"),
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                    Surface(shape = RoundedCornerShape(50), color = Color(0x99000000), contentColor = PaperLight.copy(alpha = 0.7f)) {
                        Text(
                            text = text(R.string.live_cinematic_hint),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).testTag("cinematic_hint"),
                        )
                    }
                }
            }
        }

        if (showRelations && selectedSceneColony != null) {
            RelationsPanel(
                scene = scene,
                selectedColonyId = selectedSceneColony.id,
                onSelectColony = { id ->
                    selectedColonyId = id
                    selectedAntId = null
                },
                onRelationClick = { relation ->
                    focusedRelationKey = relation.key
                    selectedAntId = null
                    showRelations = false
                    val midX = (LiveWorldGeometry.siteX[relation.aSiteIndex] + LiveWorldGeometry.siteX[relation.bSiteIndex]) * 0.5f
                    val midY = (LiveWorldGeometry.siteY[relation.aSiteIndex] + LiveWorldGeometry.siteY[relation.bSiteIndex]) * 0.5f + 30f
                    camera.focus(midX, midY, 1.65f)
                },
                onClose = { showRelations = false },
            )
        }

        val lensId = lensColonyId
        val lensScene = scene.colonies.firstOrNull { it.id == lensId }
        val lensWorld = lensId?.let { world.colony(it) }
        if (lensScene != null && lensWorld != null) {
            val lensPlacement = placements[lensScene.id]
            if (lensPlacement != null) {
                NestLensOverlay(
                    colony = lensWorld,
                    placement = lensPlacement,
                    nestLayer = nestLayers[lensScene.id],
                    routes = routesByColony[lensScene.id].orEmpty(),
                    sprites = sprites[lensScene.id].orEmpty(),
                    animationTime = animationTime,
                    siteName = siteNameText(lensScene.siteIndex, context),
                    commonName = if (language == com.formicarium.app.i18n.AppLanguage.TR) lensWorld.profile.commonNameTr else lensWorld.profile.commonNameEn,
                    onClose = { lensColonyId = null },
                )
            }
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
    /** Tür/palet indeksi (0..5); birden çok koloni aynı paleti paylaşır. */
    val index: Int,
    /** Saha yerleşim indeksi (0..23); kamera, etiket ve yuvalar buradan konumlanır. */
    val siteIndex: Int,
    val nest: NestGrid,
    val seeds: List<LiveAntSeedSource>,
    val nestCount: Int,
    val adults: Int,
    val brood: Int,
    val trail: FloatArray,
    val alarm: FloatArray,
)

private data class SceneFood(val worldX: Float, val worldY: Float, val kind: FoodKind, val fullness: Float, val offered: Boolean = false)

/** İki koloni arasındaki ilişkinin sahnedeki özeti; tüm alanlar gerçek Rivalry kayıtlarından okunur. */
private data class SceneRelation(
    val key: String,
    val aId: Long,
    val bId: Long,
    val aIndex: Int,
    val bIndex: Int,
    val aSiteIndex: Int,
    val bSiteIndex: Int,
    val phase: RivalryPhase,
    val hostility: Float,
    val battles: Int,
    val skirmishes: Int,
    val truceDays: Int,
    val lastContactDays: Int,
    val plunderWde: Float,
) {
    fun involves(colonyId: Long): Boolean = aId == colonyId || bId == colonyId
    fun otherId(colonyId: Long): Long = if (colonyId == aId) bId else aId
    fun otherIndex(colonyId: Long): Int = if (colonyId == aId) bIndex else aIndex
    fun otherSiteIndex(colonyId: Long): Int = if (colonyId == aId) bSiteIndex else aSiteIndex

    fun sortRank(): Int = when (phase) {
        RivalryPhase.WAR -> 0
        RivalryPhase.SKIRMISH -> 1
        RivalryPhase.TRUCE -> 2
        RivalryPhase.TENSION -> 3
        RivalryPhase.PEACE -> 4
    }
}

private data class SceneSnapshot(
    val colonies: List<SceneColony>,
    val foods: List<SceneFood>,
    val relations: List<SceneRelation>,
    val routeKey: Int,
    val fieldWidth: Int = 60,
    val fieldHeight: Int = 40,
)

private fun renderPheromoneHeatmap(colonies: List<SceneColony>, width: Int = 60, height: Int = 40): ImageBitmap {
    val pixels = IntArray(width * height)
    for (i in pixels.indices) {
        var strongestTrail = 0f; var strongestAlarm = 0f; var trailPalette = 0; var alarmPalette = 0
        for (colony in colonies) {
            val t = colony.trail.getOrElse(i) { 0f }
            if (t > strongestTrail) { strongestTrail = t; trailPalette = colony.index }
            val a = colony.alarm.getOrElse(i) { 0f }
            if (a > strongestAlarm) { strongestAlarm = a; alarmPalette = colony.index }
        }
        val trail = (strongestTrail / 6f).coerceIn(0f, 1f)
        val alarm = (strongestAlarm / 3f).coerceIn(0f, 1f)
        if (trail < 0.02f && alarm < 0.02f) continue
        var r = 0f; var g = 0f; var b = 0f; var alpha = 0f
        if (trail >= 0.02f) {
            val glow = livePalette(trailPalette).glow
            r += glow.red * trail * 0.8f; g += glow.green * trail * 0.8f; b += glow.blue * trail * 0.8f
            alpha = maxOf(alpha, trail * 0.82f)
        }
        if (alarm >= 0.02f) {
            // Alarm/savaş izi: kızıldan kehrebe; diğer izlerle üst üste gelince parlak kalır.
            r += 0.95f * alarm; g += 0.33f * alarm; b += 0.22f * alarm
            alpha = maxOf(alpha, alarm * 0.9f)
        }
        val ar = (r / (r + g + b).coerceAtLeast(0.001f) * 255f * 0.95f).toInt()
        val ag = (g / (r + g + b).coerceAtLeast(0.001f) * 255f * 0.95f).toInt()
        val ab = (b / (r + g + b).coerceAtLeast(0.001f) * 255f * 0.95f).toInt()
        pixels[i] = android.graphics.Color.argb((alpha * 255f).toInt().coerceIn(0, 255), ar.coerceIn(0, 255), ag.coerceIn(0, 255), ab.coerceIn(0, 255))
    }
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return bitmap.asImageBitmap()
}

/** Takip kamerası için bir bireyin güncel görsel örneğini bulur (çizimle aynı örnekleyici). */
private fun locateAntSample(
    scene: SceneSnapshot,
    routesByColony: Map<Long, List<LiveAntRoute>>,
    placements: Map<Long, NestPlacement>,
    antId: Long?,
    time: Float,
): SampledAntWorld? {
    if (antId == null) return null
    for (colony in scene.colonies) {
        val routes = routesByColony[colony.id] ?: continue
        val route = routes.firstOrNull { it.id == antId } ?: continue
        val placement = placements[colony.id] ?: continue
        val ordinal = if (route.onSurface) routes.takeWhile { it !== route }.count { it.onSurface } else 0
        return LiveAntAnimator.sample(route, time, placement, ordinal)
    }
    return null
}

private fun buildScene(world: WorldState): SceneSnapshot {
    val colonies = world.colonies.mapIndexed { i, colony ->
        val index = SpeciesId.entries.indexOf(colony.profile.id).let { if (it >= 0) it else i }
        SceneColony(
            id = colony.id, index = index, siteIndex = i, nest = colony.nest,
            seeds = colony.ants.map { LiveAntSeedSource(it.id, it.role, it.task, it.position, it.fieldPosition) },
            nestCount = colony.nest.countAll(), adults = colony.counts.adults, brood = colony.broodCount,
            trail = colony.pheromones.trail.copyOf(), alarm = colony.pheromones.alarm.copyOf(),
        )
    }
    val ground = world.ground
    val foods = ground.patches.map { patch ->
        SceneFood(
            worldX = 130f + (patch.position.x + 0.5f) / ground.width * (LiveWorldGeometry.WORLD_WIDTH - 260f),
            worldY = 250f + (patch.position.y + 0.5f) / ground.height * (LiveWorldGeometry.WORLD_HEIGHT - 500f),
            kind = patch.kind,
            fullness = (patch.amountWde / patch.capacityWde.coerceAtLeast(0.0001)).toFloat().coerceIn(0.12f, 1f),
            offered = patch.regenerationPerDay <= 0.0,
        )
    }
    val relations = ArrayList<SceneRelation>()
    val now = world.tick
    for (i in colonies.indices) {
        for (j in i + 1 until colonies.size) {
            val ca = colonies[i]
            val cb = colonies[j]
            val liveA = world.colony(ca.id) ?: continue
            val liveB = world.colony(cb.id) ?: continue
            val ra = liveA.rivals[cb.id] ?: Rivalry()
            val rb = liveB.rivals[ca.id] ?: Rivalry()
            val lastContact = maxOf(ra.lastContactTick, rb.lastContactTick)
            val lastContactDays = if (lastContact < 0) -1 else ((now - lastContact).coerceAtLeast(0) / SimulationTiming.TICKS_PER_DAY).toInt()
            relations += SceneRelation(
                key = "${ca.id}:${cb.id}",
                aId = ca.id, bId = cb.id, aIndex = ca.index, bIndex = cb.index,
                aSiteIndex = ca.siteIndex, bSiteIndex = cb.siteIndex,
                phase = ra.phaseAt(now),
                hostility = ra.hostility.toFloat().coerceIn(0f, 1f),
                battles = ra.battles,
                skirmishes = ra.skirmishes,
                truceDays = ra.truceDaysRemaining(now),
                lastContactDays = lastContactDays,
                plunderWde = (ra.foodStolenWde + rb.foodStolenWde).toFloat().coerceAtLeast(0f),
            )
        }
    }
    val routeKey = colonies.joinToString("|") { "${it.id}:${it.nestCount}:${it.seeds.hashCode()}" }.hashCode()
    return SceneSnapshot(colonies, foods, relations, routeKey, ground.width, ground.height)
}

private data class InspectedAnt(val colony: Colony, val ant: Ant, val speciesIndex: Int, val siteIndex: Int = 0)

private data class Ambient(val motes: List<Mote>, val fireflies: List<Firefly>)
private data class CinematicTarget(val x: Float, val y: Float, val zoom: Float)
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
    focusedRelationKey: String?,
    placements: Map<Long, NestPlacement>,
    routesByColony: Map<Long, List<LiveAntRoute>>,
    nestLayers: Map<Long, ImageBitmap>,
    sprites: Map<Long, Map<AntRole, List<ImageBitmap>>>,
    pheromoneBitmap: ImageBitmap? = null,
    ambient: Ambient,
    animationTime: Float,
    nightFactor: Float,
    cameraScale: Float,
) {
    // v2.0 render LOD: 24 kolonili sahnede uzak bakışta ayrıntılı yuva/territory çizimi
    // yalnız seçili yuvada kalır; diğerleri hafif bir yuva glifine iner. Yaklaşınca
    // (cameraScale >= 1.1) tüm yuvalar normal ayrıntısına döner.
    val farLod = scene.colonies.size > 8 && cameraScale < 1.1f
    if (pheromoneBitmap != null) {
        // v2.0: 60×40 gerçek pheromone grid'inden üretilen ısı haritası, saha koordinatına ölçeklenir.
        drawImage(
            image = pheromoneBitmap,
            dstOffset = IntOffset(130, 250),
            dstSize = IntSize(
                (LiveWorldGeometry.WORLD_WIDTH - 260f).roundToInt(),
                (LiveWorldGeometry.WORLD_HEIGHT - 500f).roundToInt(),
            ),
            filterQuality = FilterQuality.Medium,
            alpha = 0.82f,
        )
    }
    // 1) Bölge halesi: tür renginde, organik kıyılı, hafif nabız gibi soluyan alanlar
    for (colony in scene.colonies.sortedBy { if (it.id == selectedColonyId) 1 else 0 }) {
        val palette = livePalette(colony.index)
        val cx = LiveWorldGeometry.siteX[colony.siteIndex]
        val cy = LiveWorldGeometry.siteY[colony.siteIndex] + 34f
        val radius = LiveWorldGeometry.territoryRadius[colony.siteIndex]
        val focused = colony.id == selectedColonyId
        val path = territoryPath(cx, cy, radius, colony.index * 2.31f + 0.5f)
        if (farLod && !focused) {
            drawPath(path = path, color = palette.glow.copy(alpha = 0.055f))
            drawPath(
                path = path,
                color = palette.glow.copy(alpha = 0.24f),
                style = Stroke(width = 1.2f, cap = StrokeCap.Round),
            )
            continue
        }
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

    // 1b) Komşuluk bağları: uzak LOD'de yalnız en gergin altı bağ/aktif savaş çizilir.
    val relationLines = if (farLod) {
        scene.relations.asSequence()
            .filter {
                it.phase == RivalryPhase.WAR || it.phase == RivalryPhase.TRUCE ||
                    (selectedColonyId != null && it.involves(selectedColonyId) &&
                        (it.phase == RivalryPhase.TENSION || it.phase == RivalryPhase.SKIRMISH))
            }
            .sortedByDescending { it.hostility }
            .take(6)
            .toList()
    } else scene.relations
    drawRelationLines(relationLines, selectedColonyId, focusedRelationKey, animationTime)

    // 2) Yeraltı yuvaları: gerçek hücre haritalarından üretilmiş organik katmanlar
    for (colony in scene.colonies) {
        val placement = placements[colony.id] ?: continue
        val layer = nestLayers[colony.id] ?: continue
        if (farLod && colony.id != selectedColonyId) {
            val palette = livePalette(colony.index)
            val cx = LiveWorldGeometry.siteX[colony.siteIndex]
            val cy = LiveWorldGeometry.siteY[colony.siteIndex] + 70f
            // Uzak LOD: ağır yuva bitmap'i yerine iki hafif halka ve giriş noktası.
            drawCircle(color = palette.glow.copy(alpha = 0.07f), radius = 74f, center = Offset(cx, cy))
            drawCircle(
                color = palette.glow.copy(alpha = 0.42f), radius = 42f, center = Offset(cx, cy),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round),
            )
            drawCircle(color = palette.glow.copy(alpha = 0.72f), radius = 7f, center = Offset(cx, cy - 2f))
            continue
        }
        // Her yuvanın arkasında tür renginde çok hafif bir ısı halesi
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(livePalette(colony.index).glow.copy(alpha = 0.06f), Color.Transparent),
        center = Offset(LiveWorldGeometry.siteX[colony.siteIndex], LiveWorldGeometry.siteY[colony.siteIndex] + 70f),
                radius = 150f,
            ),
            radius = 150f,
        center = Offset(LiveWorldGeometry.siteX[colony.siteIndex], LiveWorldGeometry.siteY[colony.siteIndex] + 70f),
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
            val cx = LiveWorldGeometry.siteX[colony.siteIndex]
            val cy = LiveWorldGeometry.siteY[colony.siteIndex] + 80f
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
        val cx = LiveWorldGeometry.siteX[colony.siteIndex]
        val cy = LiveWorldGeometry.siteY[colony.siteIndex]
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
        // Render LOD: 24 kolonili sahnede tam birey animasyonu yalnız seçili yuvada çizilir.
        if (scene.colonies.size > 8 && colony.id != selectedColonyId) continue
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
            val frames = set[route.role] ?: continue
            val sprite = frames[(sample.walkPhase * 2.2f).toInt().mod(frames.size)]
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

/**
 * Harita üzerindeki komşuluk bağları: seçili koloninin gergin/sürtüşmeli komşuları, tüm aktif
 * savaşlar ve ateşkesler. Çizgiler organik bir yay çizer; sürtüşme ve savaşta orta noktada
 * nabız gibi çapraz işaret ve dönen kıvılcımlar görünür. Renkler evrenin durumunu anlatır.
 */
private fun DrawScope.drawRelationLines(
    relations: List<SceneRelation>,
    selectedColonyId: Long?,
    focusedRelationKey: String?,
    time: Float,
) {
    for (rel in relations) {
        if (rel.phase == RivalryPhase.PEACE) continue
        val involvesSelected = selectedColonyId != null && rel.involves(selectedColonyId)
        val visible = rel.key == focusedRelationKey ||
            rel.phase == RivalryPhase.WAR ||
            rel.phase == RivalryPhase.TRUCE ||
            (involvesSelected && (rel.phase == RivalryPhase.TENSION || rel.phase == RivalryPhase.SKIRMISH))
        if (!visible) continue
        val color = when (rel.phase) {
            RivalryPhase.TENSION -> Color(0xFFE6DCC0)
            RivalryPhase.SKIRMISH -> Color(0xFFFFB45E)
            RivalryPhase.WAR -> Color(0xFFFF7564)
            RivalryPhase.TRUCE -> Color(0xFF9FE8C4)
            RivalryPhase.PEACE -> Color.Transparent
        }
        val x1 = LiveWorldGeometry.siteX[rel.aSiteIndex]
        val y1 = LiveWorldGeometry.siteY[rel.aSiteIndex] - 6f
        val x2 = LiveWorldGeometry.siteX[rel.bSiteIndex]
        val y2 = LiveWorldGeometry.siteY[rel.bSiteIndex] - 6f
        val dx = x2 - x1
        val dy = y2 - y1
        val length = hypot(dx, dy)
        if (length < 1f) continue
        val nx = -dy / length
        val ny = dx / length
        val sign = if (rel.aSiteIndex < rel.bSiteIndex) 1f else -1f
        val focused = rel.key == focusedRelationKey
        val bow = when (rel.phase) {
            RivalryPhase.WAR -> 46f
            RivalryPhase.SKIRMISH -> 34f
            RivalryPhase.TRUCE -> 26f
            RivalryPhase.TENSION -> 20f
            RivalryPhase.PEACE -> 0f
        } * sign * (if (focused) 1.55f else 1f)
        val controlX = (x1 + x2) * 0.5f + nx * bow
        val controlY = (y1 + y2) * 0.5f + ny * bow
        val path = Path().apply {
            moveTo(x1, y1)
            quadraticTo(controlX, controlY, x2, y2)
        }
        val alpha = when (rel.phase) {
            RivalryPhase.WAR -> 0.90f
            RivalryPhase.SKIRMISH -> 0.76f
            RivalryPhase.TRUCE -> 0.55f
            RivalryPhase.TENSION -> 0.40f
            RivalryPhase.PEACE -> 0f
        }
        val width = when {
            focused -> 2.9f
            rel.phase == RivalryPhase.WAR -> 1.8f
            rel.phase == RivalryPhase.SKIRMISH -> 1.35f
            rel.phase == RivalryPhase.TRUCE -> 1.2f
            else -> 1.0f
        }
        val dash = when (rel.phase) {
            RivalryPhase.WAR -> null
            RivalryPhase.SKIRMISH -> PathEffect.dashPathEffect(floatArrayOf(8f, 6f), phase = -time * 18f)
            RivalryPhase.TRUCE -> PathEffect.dashPathEffect(floatArrayOf(1.6f, 7f), phase = time * 3f)
            else -> PathEffect.dashPathEffect(floatArrayOf(1.2f, 9f), phase = -time * 2.5f)
        }
        if (focused) {
            drawPath(
                path = path,
                color = color.copy(alpha = 0.17f),
                style = Stroke(width = 9f, cap = StrokeCap.Round),
            )
        }
        drawPath(
            path = path,
            color = color.copy(alpha = alpha),
            style = Stroke(width = width, pathEffect = dash, cap = StrokeCap.Round),
        )

        // Yayın orta noktası (ikinci derece Bézier, t = 0.5)
        val midX = (x1 + x2) * 0.25f + controlX * 0.5f
        val midY = (y1 + y2) * 0.25f + controlY * 0.5f
        val pulse = 0.5f + 0.5f * sin(time * 3.2f + rel.aSiteIndex * 1.3f + rel.bSiteIndex)
        when (rel.phase) {
            RivalryPhase.WAR, RivalryPhase.SKIRMISH -> {
                val markerRadius = if (rel.phase == RivalryPhase.WAR) 10f + 3f * pulse else 6.5f + 1.5f * pulse
                drawCircle(color.copy(alpha = 0.16f), radius = markerRadius * 2.2f, center = Offset(midX, midY))
                drawCircle(color.copy(alpha = 0.78f), radius = markerRadius, center = Offset(midX, midY), style = Stroke(width = 1.4f))
                val arm = markerRadius * 0.55f
                drawLine(color.copy(alpha = 0.92f), Offset(midX - arm, midY - arm), Offset(midX + arm, midY + arm), strokeWidth = 1.9f, cap = StrokeCap.Round)
                drawLine(color.copy(alpha = 0.92f), Offset(midX - arm, midY + arm), Offset(midX + arm, midY - arm), strokeWidth = 1.9f, cap = StrokeCap.Round)
                if (rel.phase == RivalryPhase.WAR) {
                    for (k in 0 until 6) {
                        val angle = time * (1.5f + k * 0.16f) + k * 1.05f
                        val orbit = markerRadius * (1.5f + 0.5f * sin(time * 2f + k))
                        drawCircle(color.copy(alpha = 0.58f), radius = 1.9f, center = Offset(midX + cos(angle) * orbit, midY + sin(angle) * orbit))
                    }
                }
            }
            RivalryPhase.TRUCE -> {
                drawCircle(color.copy(alpha = 0.18f), radius = 16f, center = Offset(midX, midY))
                drawCircle(color.copy(alpha = 0.74f), radius = 7f, center = Offset(midX, midY), style = Stroke(width = 1.3f))
                drawLine(color.copy(alpha = 0.86f), Offset(midX - 5f, midY), Offset(midX + 5f, midY), strokeWidth = 1.8f, cap = StrokeCap.Round)
            }
            RivalryPhase.TENSION -> {
                drawCircle(color.copy(alpha = 0.55f), radius = 4.5f, center = Offset(midX, midY))
                drawCircle(color.copy(alpha = 0.20f), radius = 11f + 2f * pulse, center = Offset(midX, midY), style = Stroke(width = 1f))
            }
            RivalryPhase.PEACE -> Unit
        }
        if (focused) {
            drawCircle(Color(0xFFFFF3D6).copy(alpha = 0.68f), radius = 27f, center = Offset(midX, midY), style = Stroke(width = 1.4f))
        }
    }
}

private fun DrawScope.drawFood(food: SceneFood, time: Float) {
    val x = food.worldX
    val y = food.worldY
    val full = food.fullness
    val radius = (4.6f + 3.4f * full) * (0.9f + 0.08f * sin(time * 0.7f + food.worldX))
    if (food.offered) {
        // Gözlemcinin bıraktığı besin: sıcak bir işaret halkası ve nabız gibi parlayan toz.
        val pulse = 0.5f + 0.5f * sin(time * 2.4f + food.worldX * 0.1f)
        drawCircle(Color(0xFFFFE8AD).copy(alpha = 0.08f + 0.05f * pulse), radius = radius * 4.8f, center = Offset(x, y))
        drawCircle(Color(0xFFFFEDC2).copy(alpha = 0.42f + 0.28f * pulse), radius = radius * 3.1f, center = Offset(x, y), style = Stroke(width = 1.0f))
        drawLine(Color(0xFFFFF5D9).copy(alpha = 0.72f), Offset(x - radius * 4.0f, y), Offset(x - radius * 3.0f, y), strokeWidth = 0.9f)
        drawLine(Color(0xFFFFF5D9).copy(alpha = 0.72f), Offset(x + radius * 3.0f, y), Offset(x + radius * 4.0f, y), strokeWidth = 0.9f)
    }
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
        val site = siteNameText(colony.siteIndex, context)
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

private fun siteNameText(siteIndex: Int, context: Context): String {
    val base = context.getString(siteNameRes(siteIndex % 6))
    val copy = siteIndex / 6
    if (copy <= 0) return base
    val suffix = listOf("II", "III", "IV", "V", "VI", "VII", "VIII").getOrElse(copy - 1) { (copy + 1).toString() }
    return "$base $suffix"
}

private fun siteNameRes(index: Int): Int = when (index % 6) {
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
    val denseWorld = scene.colonies.size > 8
    for (colony in scene.colonies) {
        // 24 kolonili sahnede etiket çorbası olmaması için yalnız seçili yuva etiketi çizilir.
        if (denseWorld && colony.id != selectedColonyId) continue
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
private fun InspectorCard(
    info: InspectedAnt,
    language: com.formicarium.app.i18n.AppLanguage,
    onClose: () -> Unit,
    onFollow: (() -> Unit)? = null,
) {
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
                    text = "${info.colony.profile.binomial} · ${siteNameText(info.siteIndex, LocalContext.current)}",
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
            if (onFollow != null) {
                Surface(
                    onClick = onFollow,
                    shape = RoundedCornerShape(50),
                    color = palette.glow.copy(alpha = 0.18f),
                    contentColor = palette.glow,
                    modifier = Modifier.testTag("live_follow_button"),
                ) {
                    Text(
                        text = text(R.string.live_follow),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    )
                }
                Spacer(Modifier.width(2.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(45.dp).testTag("live_inspector_close")) {
                Icon(Icons.Rounded.Close, contentDescription = text(R.string.live_close_ant), tint = PaperLight.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun RelationsPanel(
    scene: SceneSnapshot,
    selectedColonyId: Long,
    onSelectColony: (Long) -> Unit,
    onRelationClick: (SceneRelation) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val selected = scene.colonies.firstOrNull { it.id == selectedColonyId } ?: return
    val relations = remember(scene.relations, selected.id) {
        scene.relations.filter { it.involves(selected.id) }
            .sortedWith(compareBy<SceneRelation> { it.sortRank() }.thenByDescending { it.hostility })
    }
    Box(Modifier.fillMaxSize().testTag("live_relations_scrim")) {
        Box(
            Modifier.fillMaxSize().background(Color(0xB8000000))
                .pointerInput(Unit) { detectTapGestures { onClose() } },
        )
        Surface(
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
            color = Color(0xFF0B1611),
            contentColor = PaperLight,
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 6.dp)
                .testTag("live_relations_panel")
                .pointerInput(Unit) { detectTapGestures(onTap = {}) },
        ) {
            Column(
                Modifier.fillMaxSize().navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = context.getString(R.string.live_relations),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 24.sp,
                            ),
                            color = PaperLight,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = context.getString(R.string.live_relations_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = PaperLight.copy(alpha = 0.64f),
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(44.dp).testTag("live_relations_close")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = context.getString(R.string.live_relations_close),
                            tint = PaperLight.copy(alpha = 0.8f),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    scene.colonies.forEach { item ->
                        val isSelected = item.id == selected.id
                        val palette = livePalette(item.index)
                        Surface(
                            onClick = { onSelectColony(item.id) },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) palette.glow else Color(0x33000000),
                            contentColor = if (isSelected) Ink else PaperLight.copy(alpha = 0.82f),
                            border = if (isSelected) null else BorderStroke(1.dp, Color(0x30FFFFFF)),
                            modifier = Modifier.testTag("live_relations_chip_${item.siteIndex}"),
                        ) {
                            Text(
                                text = SpeciesCatalog.require(SpeciesId.entries[item.index]).binomial.substringBefore(' '),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = context.getString(R.string.live_relation_tap_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = PaperLight.copy(alpha = 0.50f),
                )
                Spacer(Modifier.height(5.dp))
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    relations.forEach { relation ->
                        RelationRow(
                            relation = relation,
                            selectedColonyId = selected.id,
                            context = context,
                            onClick = { onRelationClick(relation) },
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

private fun relationPhaseColor(phase: RivalryPhase): Color = when (phase) {
    RivalryPhase.PEACE -> Color(0xFF9DB7A6)
    RivalryPhase.TENSION -> Color(0xFFE6DCC0)
    RivalryPhase.SKIRMISH -> Color(0xFFFFB45E)
    RivalryPhase.WAR -> Color(0xFFFF7564)
    RivalryPhase.TRUCE -> Color(0xFF9FE8C4)
}

private fun relationPhaseLabelRes(phase: RivalryPhase): Int = when (phase) {
    RivalryPhase.PEACE -> R.string.live_relation_peace
    RivalryPhase.TENSION -> R.string.live_relation_tension
    RivalryPhase.SKIRMISH -> R.string.live_relation_skirmish
    RivalryPhase.WAR -> R.string.live_relation_war
    RivalryPhase.TRUCE -> R.string.live_relation_truce
}

@Composable
private fun RelationRow(
    relation: SceneRelation,
    selectedColonyId: Long,
    context: Context,
    onClick: () -> Unit,
) {
    val otherIndex = relation.otherIndex(selectedColonyId)
    val otherSiteIndex = relation.otherSiteIndex(selectedColonyId)
    val otherPalette = livePalette(otherIndex)
    val color = relationPhaseColor(relation.phase)
    val site = siteNameText(otherSiteIndex, context)
    val binomial = SpeciesCatalog.require(SpeciesId.entries[otherIndex]).binomial
    val phaseLabel = context.getString(relationPhaseLabelRes(relation.phase))
    val infoParts = ArrayList<String>()
    if (relation.battles > 0) infoParts.add(context.getString(R.string.live_relation_battles, relation.battles))
    if (relation.skirmishes > 0) infoParts.add(context.getString(R.string.live_relation_skirmishes, relation.skirmishes))
    if (relation.truceDays > 0) infoParts.add(context.getString(R.string.live_relation_truce_days, relation.truceDays))
    if (relation.plunderWde >= 0.5f) infoParts.add(context.getString(R.string.live_relation_plunder, relation.plunderWde.roundToInt()))
    infoParts.add(
        if (relation.lastContactDays >= 0) context.getString(R.string.live_relation_last_contact, relation.lastContactDays)
        else context.getString(R.string.live_relation_no_contact),
    )
    val otherId = relation.otherId(selectedColonyId)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = Color(0xFF13241B),
        contentColor = PaperLight,
        border = BorderStroke(1.dp, color.copy(alpha = if (relation.phase == RivalryPhase.PEACE) 0.20f else 0.42f)),
        modifier = Modifier.fillMaxWidth().testTag("live_relation_row_$otherId"),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(otherPalette.glow))
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = site,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                        ),
                        color = PaperLight,
                        maxLines = 1,
                    )
                    Text(
                        text = binomial,
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = otherPalette.glow.copy(alpha = 0.92f),
                        maxLines = 1,
                    )
                }
                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    modifier = Modifier.testTag("live_relation_phase_$otherId"),
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color(0x26FFFFFF)),
            ) {
                Box(
                    Modifier.fillMaxWidth(relation.hostility.coerceIn(0.03f, 1f)).height(5.dp).background(color),
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = infoParts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                color = PaperLight.copy(alpha = 0.68f),
            )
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
