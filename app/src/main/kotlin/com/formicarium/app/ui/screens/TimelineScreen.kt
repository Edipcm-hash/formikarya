package com.formicarium.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.formicarium.app.R
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.components.SectionHeader
import com.formicarium.app.ui.components.StatusPill
import com.formicarium.app.ui.eventPresentation
import com.formicarium.app.ui.importanceLabel
import com.formicarium.app.ui.monthName
import com.formicarium.app.ui.text
import com.formicarium.domain.model.EventImportance
import com.formicarium.domain.model.EventCategory
import com.formicarium.domain.model.category
import com.formicarium.domain.model.SimEvent
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.domain.species.SpeciesCatalog
import com.formicarium.snapshot.WorldFrame

/** v2.0 — zaman çizelgesinin anlamlı filtre kümeleri. Kategori EventType'tan türetilir. */
enum class TimelineFilter(val labelRes: Int, val categories: Set<EventCategory>?) {
    ALL(R.string.timeline_filter_all, null),
    WEATHER(R.string.timeline_filter_weather, setOf(EventCategory.WEATHER)),
    DIAPAUSE(R.string.timeline_filter_diapause, setOf(EventCategory.DIAPAUSE)),
    NUPTIAL(R.string.timeline_filter_nuptial, setOf(EventCategory.NUPTIAL_FLIGHT)),
    WAR(R.string.timeline_filter_war, setOf(EventCategory.WAR)),
    TRUCE(R.string.timeline_filter_truce, setOf(EventCategory.TRUCE)),
    QUEEN(R.string.timeline_filter_queen, setOf(EventCategory.QUEEN, EventCategory.SUCCESSION)),
    FOOD(R.string.timeline_filter_food, setOf(EventCategory.FOOD)),
    NEIGHBOUR(R.string.timeline_filter_neighbours, setOf(EventCategory.BORDER, EventCategory.APHID)),
}

@Composable
fun TimelineScreen(frame: WorldFrame, modifier: Modifier = Modifier, applyTopInset: Boolean = true) {
    val language = LocalAppLanguage.current
    var filter by rememberSaveable { mutableStateOf(TimelineFilter.ALL) }
    val listState = rememberLazyListState()
    LaunchedEffect(filter) { listState.scrollToItem(0) }
    val events = remember(frame.tick, frame.events.size, filter) {
        val wanted = filter.categories
        // Değişmez EventFrame -> saf SimEvent dönüşümü; ekranın mutable WorldState'e erişimi yok.
        frame.events.asReversed()
            .filter { e -> wanted == null || e.type.category in wanted }
            .map { e -> SimEvent(e.id, e.tick, e.type, e.importance, e.colonyId, e.otherColonyId, e.data) }
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().then(if (applyTopInset) Modifier.statusBarsPadding() else Modifier).testTag("screen_timeline"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = text(R.string.timeline_title),
                kicker = text(R.string.hero_eyebrow),
                subtitle = text(R.string.timeline_subtitle),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = text(R.string.timeline_count, frame.events.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                TimelineFilter.entries.forEach { candidate ->
                    FilterChip(
                        selected = filter == candidate,
                        onClick = { filter = candidate },
                        label = { Text(text(candidate.labelRes), style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("timeline_filter_${candidate.name.lowercase()}"),
                    )
                }
            }
        }
        if (events.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                    Text(
                        text = text(if (filter == TimelineFilter.ALL) R.string.timeline_empty else R.string.timeline_filter_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }
        }
        items(events, key = { it.id }) { event ->
            TimelineEventCard(event = event, frame = frame)
        }
    }
}

@Composable
private fun TimelineEventCard(event: SimEvent, frame: WorldFrame) {
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    val speciesById = remember(frame.colonies) {
        frame.colonies.associate { it.id to SpeciesCatalog.require(it.species) }
    }
    val (title, desc) = remember(event.id, language, frame.tick) {
        eventPresentation(context.resources, language, event) { id ->
            id?.let { speciesById[it] }?.let {
                if (language == com.formicarium.app.i18n.AppLanguage.TR) it.commonNameTr else it.commonNameEn
            }
        }
    }
    val accent = when (event.importance) {
        EventImportance.INFO -> MaterialTheme.colorScheme.primary
        EventImportance.NOTABLE -> MaterialTheme.colorScheme.secondary
        EventImportance.CRITICAL -> MaterialTheme.colorScheme.error
    }
    val cal = remember(event.tick) { CalendarRules.at(event.tick) }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(
            modifier = Modifier.width(24.dp).padding(top = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(accent))
            Box(Modifier.width(1.dp).height(58.dp).background(accent.copy(alpha = 0.18f)))
        }
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(
                        text = importanceLabel(event.importance, language),
                        color = accent, dot = false,
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    text = "${cal.year} · ${cal.dayOfMonth} ${monthName(cal.month, language)} · ${"%02d:%02d".format(cal.hour, cal.minute)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }
    }
}
