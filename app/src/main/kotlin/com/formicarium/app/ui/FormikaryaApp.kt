package com.formicarium.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.formicarium.app.FormikaryaApplication
import com.formicarium.app.R
import com.formicarium.app.ui.components.BrandMark
import com.formicarium.app.ui.screens.ColonyDetailScreen
import com.formicarium.app.ui.screens.HomeScreen
import com.formicarium.app.ui.screens.LiveObserverScreen
import com.formicarium.app.ui.screens.SettingsScreen
import com.formicarium.app.ui.screens.SpeciesScreen
import com.formicarium.app.ui.screens.TimelineScreen
import com.formicarium.app.ui.screens.AtlasScreen
import com.formicarium.app.ui.screens.JournalScreen
import com.formicarium.snapshot.WorldFrame
import com.formicarium.app.simulation.OfflineSummary
import com.formicarium.domain.model.WorldState
import com.formicarium.app.ui.theme.PaperLight
import com.formicarium.app.ui.theme.SoilDeep
import com.formicarium.app.ui.theme.SoilMid
import java.util.Locale

enum class MainTab(val icon: ImageVector, val labelRes: Int) {
    FIELD(Icons.Rounded.Home, R.string.nav_field),
    ATLAS(Icons.Rounded.BugReport, R.string.nav_atlas),
    JOURNAL(Icons.Rounded.History, R.string.nav_journal),
    SETTINGS(Icons.Rounded.Tune, R.string.nav_settings),
}

@Composable
fun FormikaryaApp(viewModel: FormikaryaViewModel, onRequestNotificationPermission: () -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val frame by viewModel.frames.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val notificationGranted by viewModel.notificationGranted.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as FormikaryaApplication).container }
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.FIELD) }
    var selectedColonyId by rememberSaveable { mutableStateOf<Long?>(null) }
    var liveColonyId by rememberSaveable { mutableStateOf<Long?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.setAppVisible(false)
                Lifecycle.Event.ON_START -> viewModel.setAppVisible(true)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(Modifier.fillMaxSize()) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
            ui.simulation == null && ui.error != null -> ErrorScreen(ui.error ?: "", onRetry = viewModel::retry)
            ui.simulation == null -> LoadingScreen()
            else -> {
                val world = ui.simulation!!.world
                val colony = selectedColonyId?.let { id -> world.colonies.firstOrNull { it.id == id } }
                if (colony != null) {
                    ColonyDetailScreen(
                        colony = colony,
                        world = world,
                        onBack = { selectedColonyId = null },
                        onLive = { liveColonyId = colony.id },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    BackHandler(enabled = selectedTab != MainTab.FIELD) { selectedTab = MainTab.FIELD }
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                                MainTab.entries.forEach { tab ->
                                    val selected = tab == selectedTab
                                    NavigationBarItem(
                                        modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = null) },
                                        label = { Text(text(tab.labelRes), style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        ),
                                    )
                                }
                            }
                        },
                    ) { padding ->
                        Box(Modifier.fillMaxSize().padding(padding)) {
                            when (selectedTab) {
                                MainTab.FIELD -> HomeScreen(
                                    ui = ui, prefs = prefs, frame = frame ?: WorldFrame.EMPTY,
                                    onRate = viewModel::setRate,
                                    onColony = { selectedColonyId = it },
                                    onLive = {
                                        liveColonyId = world.colonies.firstOrNull { it.alive }?.id
                                            ?: world.colonies.firstOrNull()?.id
                                    },
                                )
                                MainTab.ATLAS -> AtlasScreen(
                                    frame = frame ?: WorldFrame.EMPTY, triviaRepository = container.triviaRepository,
                                    onColony = { selectedColonyId = it }, modifier = Modifier.fillMaxSize(),
                                )
                                MainTab.JOURNAL -> JournalScreen(frame ?: WorldFrame.EMPTY, container.triviaRepository, Modifier.fillMaxSize())
                                MainTab.SETTINGS -> SettingsScreen(
                                    prefs = prefs, frame = frame ?: WorldFrame.EMPTY,
                                    onLanguage = viewModel::setLanguage,
                                    onRate = viewModel::setRate,
                                    onNotifications = viewModel::setNotificationsEnabled,
                                    onSafeObservation = viewModel::setSafeObservation,
                                    notificationGranted = notificationGranted,
                                    onRequestPermission = onRequestNotificationPermission,
                                    onSendSampleNote = viewModel::sendSampleTrivia,
                                )
                            }
                            if (ui.catchUpRemainingTicks > 0) {
                                CatchUpOverlay(ui.catchUpRemainingTicks, ui.catchUpTotalTicks, Modifier.align(Alignment.Center))
                            }
                        }
                    }
                }
            }
        }
        }
        // targetSdk 35+ edge-to-edge zorunlu: sistem çubuğu simgeleri için koyu toprak şeridi.
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars).background(SoilDeep),
        )
        val liveWorld = ui.simulation?.world
        val liveColony = liveColonyId?.let { id -> liveWorld?.colonies?.firstOrNull { it.id == id } }
        if (liveWorld != null && liveColony != null) {
            LiveObserverScreen(
                world = liveWorld,
                initialColonyId = liveColony.id,
                onExit = { liveColonyId = null },
                onOfferFood = viewModel::offerFood,
                safeObservation = prefs.safeObservation,
                modifier = Modifier.fillMaxSize(),
            )
        }
        ui.offlineSummary?.let { summary ->
            OfflineSummaryDialog(
                summary = summary,
                world = liveWorld,
                onDismiss = viewModel::dismissOfflineSummary,
                onOpenJournal = {
                    viewModel.dismissOfflineSummary()
                    selectedTab = MainTab.JOURNAL
                },
            )
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(SoilDeep),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            BrandMark(size = 86.dp)
            Spacer(Modifier.height(22.dp))
            Text(
                text = text(R.string.loading_title),
                style = MaterialTheme.typography.headlineLarge,
                color = PaperLight,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = text(R.string.loading_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = PaperLight.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(26.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(0.55f),
                color = androidx.compose.ui.graphics.Color(0xFFE3AC56),
                trackColor = PaperLight.copy(alpha = 0.12f),
            )
        }
    }
}

@Composable
private fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(SoilDeep),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            BrandMark(size = 72.dp)
            Spacer(Modifier.height(20.dp))
            Text(text(R.string.error_title), style = MaterialTheme.typography.headlineMedium, color = PaperLight)
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = PaperLight.copy(alpha = 0.7f))
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onRetry) { Text(text(R.string.error_retry), color = androidx.compose.ui.graphics.Color(0xFFE3AC56)) }
        }
    }
}

@Composable
private fun CatchUpOverlay(remaining: Long, total: Long, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.padding(24.dp),
        shape = RoundedCornerShape(26.dp),
        color = SoilMid,
        contentColor = PaperLight,
        shadowElevation = 12.dp,
    ) {
        Column(Modifier.padding(22.dp)) {
            BrandMark(size = 42.dp)
            Spacer(Modifier.height(14.dp))
            Text(text(R.string.catching_up_title), style = MaterialTheme.typography.headlineSmall, color = PaperLight)
            Spacer(Modifier.height(6.dp))
            Text(text(R.string.catching_up_body), style = MaterialTheme.typography.bodyMedium, color = PaperLight.copy(alpha = 0.75f))
            Spacer(Modifier.height(16.dp))
            val progress = if (total > 0) ((total - remaining).toFloat() / total).coerceIn(0f, 1f) else 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = androidx.compose.ui.graphics.Color(0xFFE3AC56),
                trackColor = PaperLight.copy(alpha = 0.12f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = text(R.string.catch_up_progress, total - remaining, total),
                style = MaterialTheme.typography.labelSmall,
                color = PaperLight.copy(alpha = 0.68f),
            )
        }
    }
}

@Composable
private fun OfflineSummaryDialog(
    summary: OfflineSummary,
    world: WorldState?,
    onDismiss: () -> Unit,
    onOpenJournal: () -> Unit,
) {
    val language = LocalAppLanguage.current
    // Modal olmayan üst kart: okuma sırasında dünyayı engellemez, yalnız Daha sonra/Kapat ile kapanır.
    Box(
        modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 44.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).testTag("offline_summary_dialog"),
        ) {
            Column(Modifier.padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text(R.string.offline_summary_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("offline_summary_close")) {
                        Text(text(R.string.offline_summary_close))
                    }
                }
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = text(R.string.offline_summary_subtitle, summary.simDays, summary.totalTicks),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                    // 24 kolonide kart taşmasın: nüfusu değişen ilk 8 koloni özetlenir.
                    summary.colonies.filter { it.adultDelta != 0 || it.broodDelta != 0 }.take(8).forEach { change ->
                        val name = world?.colony(change.colonyId)?.profile?.let {
                            if (language == com.formicarium.app.i18n.AppLanguage.TR) it.commonNameTr else it.commonNameEn
                        } ?: "#${change.colonyId}"
                        val adult = if (change.adultDelta >= 0) "+${change.adultDelta}" else change.adultDelta.toString()
                        val brood = if (change.broodDelta >= 0) "+${change.broodDelta}" else change.broodDelta.toString()
                        Text(text = text(R.string.offline_summary_colony, name, adult, brood), style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(text = text(R.string.offline_summary_war, summary.warStarts), style = MaterialTheme.typography.bodySmall)
                    Text(text = text(R.string.offline_summary_truce, summary.truces), style = MaterialTheme.typography.bodySmall)
                    Text(text = text(R.string.offline_summary_nuptial, summary.nuptialFlights), style = MaterialTheme.typography.bodySmall)
                    Text(text = text(R.string.offline_summary_queen, summary.queenDeaths), style = MaterialTheme.typography.bodySmall)
                    Text(text = text(R.string.offline_summary_diapause, summary.diapauseEntries, summary.diapauseExits), style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = onOpenJournal, modifier = Modifier.testTag("offline_summary_open_journal")) {
                    Text(text(R.string.offline_summary_open_journal))
                }
            }
        }
    }
}
