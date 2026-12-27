package com.formicarium.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.formicarium.app.R
import com.formicarium.app.content.TriviaFact
import com.formicarium.app.content.TriviaRepository
import com.formicarium.app.i18n.AppLanguage
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.text
import com.formicarium.domain.model.WorldState

enum class JournalTab(val labelRes: Int, val tag: String) {
    FLOW(R.string.journal_tab_flow, "journal_tab_flow"),
    NOTES(R.string.journal_tab_notes, "journal_tab_notes"),
}

/**
 * v2.0 Defter: zaman akışı ve kaynaklı saha notları tek çatı altında. “Sen yokken” özeti
 * ve bölüm bağlantıları da bu alana bağlanacak şekilde test etiketleriyle ayrılmıştır.
 */
@Composable
fun JournalScreen(
    world: WorldState,
    triviaRepository: TriviaRepository,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableStateOf(JournalTab.FLOW) }
    Column(modifier = modifier.fillMaxSize().statusBarsPadding().testTag("screen_journal")) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
            Text(
                text = text(R.string.journal_kicker).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(text = text(R.string.journal_title), style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                text = text(R.string.journal_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                JournalTab.entries.forEach { candidate ->
                    FilterChip(
                        selected = tab == candidate,
                        onClick = { tab = candidate },
                        label = { Text(text(candidate.labelRes), style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag(candidate.tag),
                    )
                }
            }
        }
        when (tab) {
            JournalTab.FLOW -> TimelineScreen(world, Modifier.weight(1f), applyTopInset = false)
            JournalTab.NOTES -> NotesJournal(triviaRepository, Modifier.weight(1f))
        }
    }
}

@Composable
private fun NotesJournal(triviaRepository: TriviaRepository, modifier: Modifier = Modifier) {
    val language = LocalAppLanguage.current
    val facts by produceState<List<TriviaFact>>(initialValue = emptyList(), triviaRepository) {
        value = triviaRepository.interesting()
    }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(facts.size) {
        if (facts.size > 1) {
            while (true) {
                kotlinx.coroutines.delay(180_000)
                offset = (offset + 1) % facts.size
            }
        }
    }
    if (facts.isEmpty()) {
        Text(
            text = text(R.string.species_trivia_loading),
            style = MaterialTheme.typography.bodyMedium,
            modifier = modifier.padding(20.dp).testTag("journal_notes"),
        )
        return
    }
    val featured = facts[offset % facts.size]
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 30.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.testTag("journal_featured_note"),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = text(R.string.species_trivia_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "“${if (language == AppLanguage.TR) featured.textTr else featured.textEn}”",
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = text(R.string.species_trivia_source, featured.source),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.68f),
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    onClick = { offset = (offset + 1) % facts.size },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text(
                        text = text(R.string.species_trivia_next),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        facts.forEachIndexed { i, fact ->
            if (i == offset % facts.size) return@forEachIndexed
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(bottom = 9.dp),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = if (language == AppLanguage.TR) fact.textTr else fact.textEn,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = fact.source,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}
