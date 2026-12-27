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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.formicarium.domain.model.SimEvent
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.rules.CalendarRules

@Composable
fun TimelineScreen(world: WorldState, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    val events = remember(world.tick, world.events.size) { world.events.reversed() }
    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding().testTag("screen_timeline"),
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
                text = text(R.string.timeline_count, world.events.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (events.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                    Text(
                        text = text(R.string.timeline_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }
        }
        items(events, key = { it.id }) { event ->
            TimelineEventCard(event = event, world = world)
        }
    }
}

@Composable
private fun TimelineEventCard(event: SimEvent, world: WorldState) {
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    val (title, desc) = remember(event.id, language, world.tick) {
        eventPresentation(context.resources, language, event, world)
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
