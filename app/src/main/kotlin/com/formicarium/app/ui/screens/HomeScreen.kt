package com.formicarium.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.formicarium.app.R
import com.formicarium.app.data.AppPreferences
import com.formicarium.app.simulation.AppUiState
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.components.BrandMark
import com.formicarium.app.ui.components.DotLegend
import com.formicarium.app.ui.components.FieldCanvas
import com.formicarium.app.ui.components.HoneydewAmber
import com.formicarium.app.ui.components.MiniBar
import com.formicarium.app.ui.components.PreyCoral
import com.formicarium.app.ui.components.SectionHeader
import com.formicarium.app.ui.components.SeedGold
import com.formicarium.app.ui.components.SoftCard
import com.formicarium.app.ui.components.StatCell
import com.formicarium.app.ui.components.StatusPill
import com.formicarium.app.ui.formatNumber
import com.formicarium.app.ui.formatPercent
import com.formicarium.app.ui.monthName
import com.formicarium.app.ui.speciesName
import com.formicarium.app.ui.statusLabel
import com.formicarium.app.ui.text
import com.formicarium.app.ui.theme.Amber
import com.formicarium.app.ui.theme.Ink
import com.formicarium.app.ui.theme.Moss
import com.formicarium.app.ui.theme.PaperLight
import com.formicarium.app.ui.theme.SoilDeep
import com.formicarium.app.ui.theme.SoilMid
import com.formicarium.app.ui.theme.speciesAccent
import com.formicarium.app.ui.theme.LocalFormikaryaSizing
import com.formicarium.app.ui.weatherLabel
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.ColonyStatus
import com.formicarium.domain.model.ObservationRate
import com.formicarium.domain.model.WorldState
import com.formicarium.domain.rules.CalendarRules
import com.formicarium.domain.rules.ColonyBiology

@Composable
fun HomeScreen(
    ui: AppUiState,
    prefs: AppPreferences,
    world: WorldState,
    onRate: (ObservationRate) -> Unit,
    onColony: (Long) -> Unit,
    onLive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    val calendar = remember(world.tick) { CalendarRules.at(world.tick) }
    val alive = world.colonies.count { it.alive }
    val sizing = LocalFormikaryaSizing.current
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
        modifier = Modifier.widthIn(max = sizing.readingMaxWidth).fillMaxSize().statusBarsPadding().testTag("screen_home"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { HeroHeader(world, calendar, prefs.rate, onRate) }
        item {
            SoftCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                SectionHeader(
                    title = text(R.string.home_field_title),
                    kicker = text(R.string.hero_eyebrow),
                    subtitle = text(R.string.home_field_subtitle),
                )
                Spacer(Modifier.height(14.dp))
                FieldCanvas(world)
                Spacer(Modifier.height(13.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    DotLegend(text(R.string.legend_seeds), SeedGold)
                    DotLegend(text(R.string.legend_honeydew), HoneydewAmber)
                    DotLegend(text(R.string.legend_prey), PreyCoral)
                }
                Spacer(Modifier.height(14.dp))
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
                        Text(
                            text = text(R.string.live_open),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Text("→", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        item {
            SectionHeader(
                title = text(R.string.home_colonies_title),
                subtitle = text(R.string.home_colonies_subtitle, alive, world.colonies.size),
                modifier = Modifier.padding(horizontal = 22.dp),
            )
        }
        itemsIndexed(world.colonies, key = { _, colony -> colony.id }) { index, colony ->
            ColonyCard(
                colony = colony,
                index = index,
                language = language,
                onClick = { onColony(colony.id) },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        item {
            Text(
                text = text(R.string.home_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 26.dp),
            )
        }
    }
    }
}

@Composable
private fun HeroHeader(
    world: WorldState,
    calendar: com.formicarium.domain.rules.SimCalendar,
    rate: ObservationRate,
    onRate: (ObservationRate) -> Unit,
) {
    val language = LocalAppLanguage.current
    val env = world.environment
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(Brush.linearGradient(listOf(SoilMid, SoilDeep))),
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(color = Amber.copy(alpha = 0.05f), radius = size.width * 0.55f, center = Offset(size.width * 0.95f, size.height * 0.06f))
            drawCircle(color = Color.White.copy(alpha = 0.035f), radius = size.width * 0.36f, center = Offset(size.width * 1.02f, -size.height * 0.04f))
            drawCircle(color = Color.White.copy(alpha = 0.025f), radius = size.width * 0.23f, center = Offset(size.width * 0.06f, size.height * 0.98f))
            for (i in 0..14) {
                drawCircle(
                    color = Amber.copy(alpha = 0.10f),
                    radius = 1.4f + (i % 3),
                    center = Offset(size.width * (0.58f + (i * 0.037f) % 0.42f), size.height * (0.08f + (i * 0.071f) % 0.42f)),
                )
            }
        }
        Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = text(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber,
                        letterSpacing = 2.2.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = text(R.string.tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PaperLight.copy(alpha = 0.82f),
                        fontStyle = FontStyle.Italic,
                    )
                }
                StatusPill(text = text(R.string.hero_eyebrow), color = Amber, dot = true)
            }
            Spacer(Modifier.height(26.dp))
            Text(
                text = stringDate(calendar, language),
                style = MaterialTheme.typography.displaySmall,
                color = PaperLight,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${clock(calendar)}  ·  ${weatherLabel(env.weather, language)}  ·  ${formatNumber(env.airTemperatureC, language, 1)}°C  ·  ${formatNumber(env.humidityPercent, language, 0)}%",
                style = MaterialTheme.typography.bodyMedium,
                color = PaperLight.copy(alpha = 0.73f),
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = text(R.string.rate_label).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Amber.copy(alpha = 0.9f),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.07f)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ObservationRate.entries.forEach { entry ->
                    val selected = entry == rate
                    Surface(
                        onClick = { onRate(entry) },
                        modifier = Modifier.weight(1f).testTag("rate_${entry.name}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) Amber else Color.Transparent,
                        contentColor = if (selected) Ink else PaperLight.copy(alpha = 0.72f),
                    ) {
                        Text(
                            text = rateText(entry),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

private fun com.formicarium.app.i18n.AppLanguage.isTurkish() = this == com.formicarium.app.i18n.AppLanguage.TR

@Composable
private fun stringDate(calendar: com.formicarium.domain.rules.SimCalendar, language: com.formicarium.app.i18n.AppLanguage): String =
    "${calendar.year}. ${if (language.isTurkish()) "yıl" else "year"}  ·  ${calendar.dayOfMonth} ${monthName(calendar.month, language)}"

private fun rateText(rate: ObservationRate): String = when (rate) {
    ObservationRate.REAL_TIME -> "1×"
    ObservationRate.ACCELERATED -> "60×"
    ObservationRate.TIME_LAPSE -> "3600×"
}

private fun clock(calendar: com.formicarium.domain.rules.SimCalendar): String =
    "%02d:%02d".format(calendar.hour, calendar.minute)

@Composable
private fun ColonyCard(
    colony: Colony,
    index: Int,
    language: com.formicarium.app.i18n.AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = speciesAccent(index)
    val statusColor = when (colony.status) {
        ColonyStatus.ACTIVE -> MaterialTheme.colorScheme.primary
        ColonyStatus.ORPHANED -> MaterialTheme.colorScheme.tertiary
        ColonyStatus.COLLAPSED -> MaterialTheme.colorScheme.error
    }
    val adults = colony.counts.adults
    val target = colony.traits.maturePopulationTarget.coerceAtLeast(1)
    val maturity = (adults.toFloat() / target).coerceIn(0f, 1f)
    val demand = ColonyBiology.energyDemandPerDay(colony).coerceAtLeast(0.001)
    val foodDays = colony.foodTotalWde() / demand
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag("colony_card"),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(start = 18.dp, end = 12.dp, top = 17.dp, bottom = 17.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.padding(end = 12.dp)) {
                    Box(Modifier.padding(top = 4.dp).size(11.dp).clip(CircleShape).background(accent))
                    Text(
                        text = "0${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(top = 7.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = colony.profile.binomial,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontStyle = FontStyle.Italic,
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = speciesName(colony.profile, language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(text = statusLabel(language, colony.alive, colony.counts.queens), color = statusColor)
                        if (colony.counts.queens > 1) {
                            Text(
                                text = text(R.string.colony_queens, colony.counts.queens),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (colony.infection.type != com.formicarium.domain.model.InfectionType.NONE) {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = text(R.string.colony_open),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 4.dp, end = 2.dp).size(24.dp),
                )
            }
            Spacer(Modifier.height(17.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatCell(text(R.string.colony_population), formatNumber(adults, language), Modifier.weight(1f))
                StatCell(text(R.string.colony_brood), formatNumber(colony.broodCount, language), Modifier.weight(1f))
                StatCell(text(R.string.colony_food_days), text(R.string.colony_days_short, formatNumber(foodDays, language, 1)), Modifier.weight(1.15f))
                StatCell(text(R.string.colony_territory), formatPercent(colony.territoryShare, language), Modifier.weight(1f), accent = accent)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = text(R.string.colony_maturity),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatPercent(maturity.toDouble(), language),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
            Spacer(Modifier.height(6.dp))
            MiniBar(maturity, accent, Modifier.padding(end = 6.dp))
        }
    }
}
