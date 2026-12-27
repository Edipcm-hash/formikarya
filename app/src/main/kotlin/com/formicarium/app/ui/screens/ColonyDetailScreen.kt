package com.formicarium.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.formicarium.app.R
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.components.DotLegend
import com.formicarium.app.ui.components.MiniBar
import com.formicarium.app.ui.components.NestViewer
import com.formicarium.app.ui.components.PopulationChart
import com.formicarium.app.ui.components.RelationsCard
import com.formicarium.app.ui.components.SectionHeader
import com.formicarium.app.ui.components.SoftCard
import com.formicarium.app.ui.components.StatusPill
import com.formicarium.app.ui.components.VitalBar
import com.formicarium.app.ui.components.chamberColor
import com.formicarium.app.ui.eventPresentation
import com.formicarium.app.ui.chamberLabel
import com.formicarium.app.ui.formatNumber
import com.formicarium.app.ui.formatPercent
import com.formicarium.app.ui.infectionLabel
import com.formicarium.app.ui.roleLabel
import com.formicarium.app.ui.speciesName
import com.formicarium.app.ui.statusLabel
import com.formicarium.app.ui.taskLabel
import com.formicarium.app.ui.text
import com.formicarium.app.ui.theme.Amber
import com.formicarium.app.ui.theme.Sage
import com.formicarium.app.ui.theme.Terracotta
import com.formicarium.app.ui.theme.speciesAccent
import com.formicarium.domain.model.Ant
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.ColonyStatus
import com.formicarium.domain.model.InfectionType
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.domain.rules.ColonyBiology
import com.formicarium.domain.model.SimulationTiming

@Composable
fun ColonyDetailScreen(
    colony: Colony,
    world: WorldState,
    onBack: () -> Unit,
    onLive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    val accent = speciesAccent(SpeciesId.entries.indexOf(colony.profile.id))
    val statusColor = when (colony.status) {
        ColonyStatus.ACTIVE -> MaterialTheme.colorScheme.primary
        ColonyStatus.ORPHANED -> MaterialTheme.colorScheme.tertiary
        ColonyStatus.COLLAPSED -> MaterialTheme.colorScheme.error
    }
    val demand = ColonyBiology.energyDemandPerDay(colony).coerceAtLeast(0.001)
    val foodDays = colony.foodTotalWde() / demand
    val recentEvents = remember(world.tick, world.events.size, colony.id) {
        world.events.filter { it.colonyId == colony.id || it.otherColonyId == colony.id }.takeLast(4).reversed()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().testTag("screen_detail"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(42.dp).testTag("detail_back")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = text(R.string.back), tint = MaterialTheme.colorScheme.onBackground)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = text(R.string.detail_back_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = text(R.string.settings_seed) + " " + world.seed.toString().takeLast(4),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
        item {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.padding(top = 7.dp).size(13.dp).clip(CircleShape).background(accent),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = colony.profile.binomial,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontStyle = FontStyle.Italic,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = speciesName(colony.profile, language),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = statusLabel(language, colony.alive, colony.counts.queens),
                            color = statusColor,
                        )
                        if (colony.counts.queens > 0) {
                            Text(
                                text = text(R.string.colony_queens, colony.counts.queens),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (!colony.alive) {
            item { NoticeBanner(text(R.string.detail_collapsed_banner), MaterialTheme.colorScheme.error) }
        } else if (colony.counts.queens == 0) {
            item { NoticeBanner(text(R.string.detail_orphan_banner), MaterialTheme.colorScheme.tertiary) }
        }
        if (colony.infection.type != InfectionType.NONE) {
            item {
                NoticeBanner(
                    text(R.string.detail_infection_banner, infectionLabel(colony.infection.type, language), (colony.infection.load * 100).toInt()),
                    MaterialTheme.colorScheme.secondary,
                )
            }
        }
        item {
            NestViewer(colony)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                DotLegend(chamberLabel(ChamberType.QUEEN_CHAMBER, language), chamberColor(ChamberType.QUEEN_CHAMBER))
                DotLegend(chamberLabel(ChamberType.EGG_CHAMBER, language), chamberColor(ChamberType.EGG_CHAMBER))
                DotLegend(chamberLabel(ChamberType.FOOD_STORE, language), chamberColor(ChamberType.FOOD_STORE))
            }
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                DotLegend(chamberLabel(ChamberType.LARVA_CHAMBER, language), chamberColor(ChamberType.LARVA_CHAMBER))
                DotLegend(chamberLabel(ChamberType.PUPA_CHAMBER, language), chamberColor(ChamberType.PUPA_CHAMBER))
                DotLegend(chamberLabel(ChamberType.MIDDEN, language), chamberColor(ChamberType.MIDDEN))
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                onClick = onLive,
                modifier = Modifier.fillMaxWidth().testTag("live_open_button"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(9.dp))
                    Text(text(R.string.live_open), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text("→", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        item {
            SoftCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MiniStat(text(R.string.colony_population), formatNumber(colony.counts.adults, language), Modifier.weight(1f), accent)
                    MiniStat(text(R.string.colony_brood), formatNumber(colony.broodCount, language), Modifier.weight(1f), accent)
                    MiniStat(text(R.string.colony_food_days), text(R.string.colony_days, formatNumber(foodDays, language, 1)), Modifier.weight(1.1f), accent)
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))) {}
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    VitalBar(text(R.string.vital_health), colony.health, MaterialTheme.colorScheme.primary, formatPercent(colony.health, language), Modifier.weight(1f))
                    VitalBar(text(R.string.vital_morale), colony.morale, Amber, formatPercent(colony.morale, language), Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    VitalBar(text(R.string.vital_stress), colony.stress, Terracotta, formatPercent(colony.stress, language), Modifier.weight(1f))
                    VitalBar(text(R.string.vital_hunger), colony.hungerDays, MaterialTheme.colorScheme.error, formatPercent(colony.hungerDays, language), Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    VitalBar(text(R.string.vital_protein), colony.proteinStress, MaterialTheme.colorScheme.tertiary, formatPercent(colony.proteinStress, language), Modifier.weight(1f))
                    VitalBar(text(R.string.vital_territory), colony.territoryShare, accent, formatPercent(colony.territoryShare, language), Modifier.weight(1f))
                }
            }
        }
        item {
            RelationsCard(colony = colony, world = world, language = language)
        }
        item {
            SoftCard {
                SectionHeader(title = text(R.string.detail_roles))
                Spacer(Modifier.height(16.dp))
                RoleRow(
                    listOf(
                        Triple(text(R.string.metric_queens), colony.counts.queens, accent),
                        Triple(text(R.string.metric_workers), colony.counts.workers, MaterialTheme.colorScheme.primary),
                        Triple(text(R.string.metric_soldiers), colony.counts.soldiers, Terracotta),
                    ),
                )
                Spacer(Modifier.height(14.dp))
                RoleRow(
                    listOf(
                        Triple(text(R.string.metric_scouts), colony.counts.scouts, Color(0xFF7B6B9D)),
                        Triple(text(R.string.metric_nurses), colony.counts.nurses, Color(0xFF5C8E9B)),
                        Triple(text(R.string.metric_pupae), colony.broodCount(com.formicarium.domain.model.BroodStage.PUPA), Sage),
                    ),
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))) {}
                Spacer(Modifier.height(15.dp))
                Text(
                    text = text(R.string.detail_brood).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(Modifier.height(10.dp))
                RoleRow(
                    listOf(
                        Triple(text(R.string.metric_eggs), colony.broodCount(com.formicarium.domain.model.BroodStage.EGG), Color(0xFFC5A65C)),
                        Triple(text(R.string.metric_larvae), colony.broodCount(com.formicarium.domain.model.BroodStage.LARVA), Color(0xFFA38C3F)),
                        Triple(text(R.string.metric_pupae), colony.broodCount(com.formicarium.domain.model.BroodStage.PUPA), Sage),
                    ),
                )
            }
        }
        item {
            SoftCard {
                SectionHeader(
                    title = text(R.string.detail_population_title),
                    subtitle = text(R.string.detail_population_caption, minOf(90, colony.history.size)),
                )
                Spacer(Modifier.height(12.dp))
                if (colony.history.size < 2) {
                    Text(text(R.string.detail_no_history), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    PopulationChart(colony.history.takeLast(90))
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        DotLegend(text(R.string.colony_population), Amber)
                        DotLegend(text(R.string.colony_brood), MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item {
            SoftCard {
                SectionHeader(title = text(R.string.detail_observed_title), subtitle = text(R.string.detail_observed_caption))
                Spacer(Modifier.height(14.dp))
                val observed = colony.ants.filter { it.role == AntRole.QUEEN }.take(2) +
                    colony.ants.filter { it.role != AntRole.QUEEN }.take(6)
                if (observed.isEmpty()) {
                    Text(text(R.string.detail_no_observed), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    observed.forEachIndexed { index, ant ->
                        ObservedAntRow(ant, accent)
                        if (index != observed.lastIndex) Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
        item {
            SoftCard {
                SectionHeader(title = text(R.string.detail_recent_events))
                Spacer(Modifier.height(12.dp))
                if (recentEvents.isEmpty()) {
                    Text(text(R.string.detail_no_events), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    recentEvents.forEachIndexed { index, event ->
                        val (title, desc) = eventPresentation(context.resources, language, event, world)
                        val cal = CalendarRules.at(event.tick)
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                                Spacer(Modifier.width(8.dp))
                                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    "${cal.dayOfMonth} ${com.formicarium.app.ui.monthName(cal.month, language)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (index != recentEvents.lastIndex) {
                            Spacer(Modifier.height(10.dp))
                            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)))
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeBanner(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(18.dp), color = color.copy(alpha = 0.13f), contentColor = color) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp))
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier, accent: Color) {
    Column(modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = accent, maxLines = 1)
    }
}

@Composable
private fun RoleRow(items: List<Triple<String, Int, Color>>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (label, value, color) ->
            Column(Modifier.weight(1f)) {
                Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(6.dp))
                    Text(formatNumber(value, LocalAppLanguage.current), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun ObservedAntRow(ant: Ant, accent: Color) {
    val language = LocalAppLanguage.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.padding(top = 5.dp).size(11.dp).clip(CircleShape)
                .background(if (ant.role == AntRole.QUEEN) Amber else accent.copy(alpha = 0.75f)),
        )
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(roleLabel(ant.role, language), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = text(if (ant.representative) R.string.detail_sample_badge else R.string.detail_queen_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = taskLabel(ant.task, language) + " · " + text(R.string.detail_age_days, ant.ageDays.toInt()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            MiniBar(ant.energy.toFloat(), Amber)
            Spacer(Modifier.height(4.dp))
            Text(
                text = text(R.string.detail_energy, (ant.energy * 100).toInt()) + " · " + text(R.string.detail_health, (ant.health * 100).toInt()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
        }
    }
}
