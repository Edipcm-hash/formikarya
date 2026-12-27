package com.formicarium.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.statusBarsPadding
import com.formicarium.app.R
import com.formicarium.app.content.TriviaRepository
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.formatNumber
import com.formicarium.app.ui.text
import com.formicarium.app.ui.theme.speciesAccent
import com.formicarium.app.ui.theme.LocalFormikaryaSizing
import com.formicarium.app.ui.theme.LocalFormikaryaSpacing
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.species.SpeciesCatalog
import com.formicarium.snapshot.ColonyFrame
import com.formicarium.snapshot.WorldFrame

enum class AtlasTab(val labelRes: Int, val tag: String) {
    COLONIES(R.string.atlas_tab_colonies, "atlas_tab_colonies"),
    SPECIES(R.string.atlas_tab_species, "atlas_tab_species"),
}

private val siteResources = intArrayOf(
    R.string.live_site_messor, R.string.live_site_camponotus, R.string.live_site_formica,
    R.string.live_site_lasius, R.string.live_site_pheidole, R.string.live_site_tetramorium,
)

private fun atlasSiteName(context: android.content.Context, worldIndex: Int): String {
    val base = context.getString(siteResources[worldIndex % siteResources.size])
    val copy = worldIndex / siteResources.size
    if (copy <= 0) return base
    val suffix = listOf("II", "III", "IV", "V", "VI", "VII", "VIII").getOrElse(copy - 1) { (copy + 1).toString() }
    return "$base $suffix"
}

/**
 * v2.0 Atlas: Koloniler ve Türler tek yerde. Saha keşif ekranıdır; tür dosyaları buradan açılır.
 */
@Composable
fun AtlasScreen(
    frame: WorldFrame,
    triviaRepository: TriviaRepository,
    onColony: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    var tab by rememberSaveable { mutableStateOf(AtlasTab.COLONIES) }
    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().testTag("screen_atlas"),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
            Text(
                text = text(R.string.atlas_kicker).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(text = text(R.string.atlas_title), style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                text = text(R.string.atlas_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AtlasTab.entries.forEach { candidate ->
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
            AtlasTab.COLONIES -> ColoniesAtlas(frame, language, onColony, Modifier.weight(1f))
            AtlasTab.SPECIES -> SpeciesScreen(triviaRepository, Modifier.weight(1f), applyTopInset = false)
        }
    }
}

@Composable
private fun ColoniesAtlas(
    frame: WorldFrame,
    language: com.formicarium.app.i18n.AppLanguage,
    onColony: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // v2.0: Atlas artık değişmez WorldFrame'i okur; motorun mutable WorldState'ine erişemez.
    val sorted = frame.colonies.sortedWith(compareBy<ColonyFrame> { !it.alive }.thenByDescending { it.adults })
    val spacing = LocalFormikaryaSpacing.current
    val sizing = LocalFormikaryaSizing.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= sizing.twoColumnBreakpoint) {
            // Tablet / landscape: iki kolonlu okunaklı Atlas ızgarası.
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth().testTag("atlas_colonies_list"),
                contentPadding = PaddingValues(start = spacing.screen, end = spacing.screen, top = spacing.large, bottom = spacing.section),
                horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                verticalArrangement = Arrangement.spacedBy(spacing.medium),
            ) {
                items(count = sorted.size, key = { index -> sorted[index].id }) { index ->
                    AtlasColonyCard(sorted[index], frame, language, context, onColony)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().testTag("atlas_colonies_list"),
                contentPadding = PaddingValues(start = spacing.screen, end = spacing.screen, top = spacing.large, bottom = spacing.section),
                verticalArrangement = Arrangement.spacedBy(spacing.medium),
            ) {
                itemsIndexed(sorted, key = { _, colony -> colony.id }) { _, colony ->
                    AtlasColonyCard(colony, frame, language, context, onColony)
                }
            }
        }
    }
}

@Composable
private fun AtlasColonyCard(
    colony: ColonyFrame,
    frame: WorldFrame,
    language: com.formicarium.app.i18n.AppLanguage,
    context: android.content.Context,
    onColony: (Long) -> Unit,
) {
            val sizing = LocalFormikaryaSizing.current
            val profile = SpeciesCatalog.require(colony.species)
            val index = SpeciesId.entries.indexOf(colony.species).coerceAtLeast(0)
            val worldIndex = frame.colonies.indexOfFirst { it.id == colony.id }.coerceAtLeast(0)
            val accent = speciesAccent(index)
            val common = if (language == com.formicarium.app.i18n.AppLanguage.TR) profile.commonNameTr else profile.commonNameEn
            Surface(
                onClick = { onColony(colony.id) },
                shape = RoundedCornerShape(sizing.cardCorner),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().testTag("atlas_colony_${colony.id}"),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = atlasSiteName(context, worldIndex),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (colony.alive) text(R.string.atlas_alive) else text(R.string.atlas_ended),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (colony.alive) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${profile.binomial} · $common",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = accent,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        AtlasFact(text(R.string.live_label_adults).uppercase(), formatNumber(colony.adults, language))
                        AtlasFact(text(R.string.live_label_brood).uppercase(), formatNumber(colony.brood, language))
                        AtlasFact(text(R.string.atlas_food).uppercase(), "${formatNumber(colony.foodTotalWde, language)} WDE")
                    }
                }
            }
}

@Composable
private fun AtlasFact(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f))
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
