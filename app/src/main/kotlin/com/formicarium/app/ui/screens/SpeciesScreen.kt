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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.formicarium.app.R
import com.formicarium.app.content.TriviaFact
import com.formicarium.app.content.TriviaRepository
import com.formicarium.app.i18n.AppLanguage
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.components.Hairline
import com.formicarium.app.ui.components.SectionHeader
import com.formicarium.app.ui.components.SoftCard
import com.formicarium.app.ui.confidenceLabel
import com.formicarium.app.ui.dietLabel
import com.formicarium.app.ui.formatNumber
import com.formicarium.app.ui.monthRange
import com.formicarium.app.ui.speciesName
import com.formicarium.app.ui.strategyLabel
import com.formicarium.app.ui.text
import com.formicarium.app.ui.theme.speciesAccent
import com.formicarium.domain.species.SpeciesCatalog
import com.formicarium.domain.model.SpeciesProfile

@Composable
fun SpeciesScreen(
    triviaRepository: TriviaRepository,
    modifier: Modifier = Modifier,
    applyTopInset: Boolean = true,
) {
    val language = LocalAppLanguage.current
    val facts by produceState<List<TriviaFact>?>(initialValue = null, triviaRepository) {
        value = triviaRepository.interesting()
    }
    var noteOffset by rememberSaveable { mutableIntStateOf(0) }
    // v1.4: Minik bilgi kartı ekranda açıkken her 3 dakikada yeni, ilginç bir nota geçer.
    LaunchedEffect(facts?.size) {
        val list = facts ?: return@LaunchedEffect
        if (list.size > 1) {
            while (true) {
                kotlinx.coroutines.delay(180_000)
                noteOffset = (noteOffset + 1) % list.size
            }
        }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize().then(if (applyTopInset) Modifier.statusBarsPadding() else Modifier).testTag("screen_species"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = text(R.string.species_title),
                kicker = text(R.string.hero_eyebrow),
                subtitle = text(R.string.species_subtitle),
            )
        }
        item {
            TriviaCard(
                facts = facts,
                language = language,
                noteOffset = noteOffset,
                onNext = { noteOffset++ },
            )
        }
        itemsIndexed(SpeciesCatalog.all, key = { _, profile -> profile.id.name }) { index, profile ->
            SpeciesSheet(profile, index, language)
        }
        item {
            Text(
                text = text(R.string.species_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun TriviaCard(
    facts: List<TriviaFact>?,
    language: AppLanguage,
    noteOffset: Int,
    onNext: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("trivia_card"),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = 0.dp,
    ) {
        Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 10.dp)) {
            Text(
                text = text(R.string.species_trivia_title).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(10.dp))
            if (facts.isNullOrEmpty()) {
                Text(
                    text = if (facts == null) text(R.string.species_trivia_loading) else text(R.string.species_footer),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            } else {
                val index = ((noteOffset * 17 % facts.size) + facts.size) % facts.size
                val fact = facts[index]
                Text(
                    text = "“${if (language == AppLanguage.TR) fact.textTr else fact.textEn}”",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 18.sp,
                        lineHeight = 25.sp,
                    ),
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = text(R.string.species_trivia_source, fact.source),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onNext) {
                        Text(text(R.string.species_trivia_next), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeciesSheet(profile: SpeciesProfile, index: Int, language: AppLanguage) {
    val accent = speciesAccent(index)
    SoftCard(modifier = Modifier.testTag("species_card")) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "0${index + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = profile.binomial,
                    style = MaterialTheme.typography.titleLarge,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(speciesName(profile, language), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(15.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FactChip(dietLabel(profile.diet, language), accent)
            FactChip(strategyLabel(profile.foragingStrategy, language), MaterialTheme.colorScheme.secondary)
            if (profile.hasSoldiers) FactChip(text(R.string.metric_soldiers), MaterialTheme.colorScheme.tertiary)
        }
        Spacer(Modifier.height(16.dp))
        Hairline()
        Spacer(Modifier.height(14.dp))
        FactRow(
            text(R.string.species_workers_life), text(R.string.species_values_days, "${profile.workerLifespanDays.first}–${profile.workerLifespanDays.last}"),
            text(R.string.species_queen_life), text(R.string.species_values_years, "${profile.queenLifespanYears.first}–${profile.queenLifespanYears.last}"),
        )
        Spacer(Modifier.height(12.dp))
        FactRow(
            text(R.string.species_development), text(R.string.species_values_days, "${profile.eggToWorkerDays.first}–${profile.eggToWorkerDays.last}"),
            text(R.string.species_colony_size), text(R.string.species_values_range, formatNumber(profile.colonySizeMature.first, language), formatNumber(profile.colonySizeMature.last, language)),
        )
        Spacer(Modifier.height(12.dp))
        FactRow(
            text(R.string.species_flight), monthRange(profile.nuptialFlightMonths, language),
            text(R.string.species_nest_depth), text(R.string.species_values_cm, profile.nestDepthCm.first.toString(), profile.nestDepthCm.last.toString()),
        )
        Spacer(Modifier.height(12.dp))
        FactRow(
            text(R.string.species_temperature), text(
                R.string.species_values_temp,
                formatNumber(profile.temperatureRangeC.min, language, 0),
                formatNumber(profile.temperatureRangeC.max, language, 0),
            ),
            text(R.string.species_humidity), text(R.string.species_values_humidity, profile.humidityRangePercent.first.toString(), profile.humidityRangePercent.last.toString()),
        )
        Spacer(Modifier.height(12.dp))
        FactRow(
            text(R.string.species_aggression), text(R.string.species_values_aggression, profile.aggressionLevel),
            text(R.string.species_soldiers), text(if (profile.hasSoldiers) R.string.species_yes else R.string.species_no),
        )
        Spacer(Modifier.height(12.dp))
        FactRow(
            text(R.string.species_diapause), text(if (profile.diapauseRequired) R.string.species_yes else R.string.species_no),
            text(R.string.species_confidence), confidenceLabel(profile.confidence, language),
        )
        Spacer(Modifier.height(14.dp))
        Hairline()
        Spacer(Modifier.height(10.dp))
        Text(
            text = profile.sourceKeys.joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun FactChip(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.12f), contentColor = color) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
    }
}

@Composable
private fun FactRow(leftLabel: String, leftValue: String, rightLabel: String, rightValue: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        FactColumn(leftLabel, leftValue, Modifier.weight(1f))
        FactColumn(rightLabel, rightValue, Modifier.weight(1f))
    }
}

@Composable
private fun FactColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
