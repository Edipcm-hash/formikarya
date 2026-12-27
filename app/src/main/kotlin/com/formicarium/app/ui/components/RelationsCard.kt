package com.formicarium.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.formicarium.app.R
import com.formicarium.app.i18n.AppLanguage
import com.formicarium.app.ui.text
import com.formicarium.app.ui.theme.speciesAccent
import com.formicarium.domain.model.Colony
import com.formicarium.domain.model.Rivalry
import com.formicarium.domain.model.RivalryPhase
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.model.SimulationTiming
import com.formicarium.domain.model.WorldState
import kotlin.math.roundToInt

/**
 * v1.3: Koloni detayında kısa bir komşuluk özeti. Canlı dünyadaki ayrıntılı “Komşuluk Defteri”
 * ile aynı gerçek Rivalry verisini okur; burada yalnızca sakin bir özet verilir.
 */
@Composable
fun RelationsCard(colony: Colony, world: WorldState, language: AppLanguage, modifier: Modifier = Modifier) {
    val now = world.tick
    val rivals = remember(now, colony.id) {
        world.colonies.filter { it.id != colony.id }.map { other ->
            val rift = colony.rivals[other.id] ?: Rivalry()
            val otherIndex = SpeciesId.entries.indexOf(other.profile.id).coerceAtLeast(0)
            Pair(other, Triple(otherIndex, rift.phaseAt(now), rift))
        }.sortedWith(
            compareBy<Pair<Colony, Triple<Int, RivalryPhase, Rivalry>>> { phaseRank(it.second.second) }
                .thenByDescending { it.second.third.hostility },
        )
    }
    SoftCard(modifier.fillMaxWidth().testTag("detail_relations_card")) {
        SectionHeader(
            title = text(R.string.live_relations),
            subtitle = text(R.string.live_relations_subtitle),
        )
        Spacer(Modifier.height(14.dp))
        rivals.forEachIndexed { index, (other, info) ->
            val (otherIndex, phase, rift) = info
            val phaseColor = detailPhaseColor(phase)
            val accent = speciesAccent(otherIndex)
            Column(Modifier.fillMaxWidth().testTag("detail_relation_${other.id}")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = other.profile.binomial,
                            style = MaterialTheme.typography.titleSmall.copy(fontStyle = FontStyle.Italic, fontSize = 16.sp),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                        Text(
                            text = text(detailPhaseLabelRes(phase)),
                            style = MaterialTheme.typography.labelSmall,
                            color = phaseColor,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${(rift.hostility * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = phaseColor,
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                MiniBar(
                    progress = rift.hostility.toFloat().coerceIn(0f, 1f),
                    color = phaseColor,
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                )
                Spacer(Modifier.height(4.dp))
                val facts = ArrayList<String>()
                if (rift.battles > 0) facts.add(text(R.string.live_relation_battles, rift.battles))
                if (rift.skirmishes > 0) facts.add(text(R.string.live_relation_skirmishes, rift.skirmishes))
                if (rift.truceDaysRemaining(now) > 0) facts.add(text(R.string.live_relation_truce_days, rift.truceDaysRemaining(now)))
                facts.add(
                    if (rift.lastContactTick >= 0)
                        text(R.string.live_relation_last_contact, ((now - rift.lastContactTick).coerceAtLeast(0) / SimulationTiming.TICKS_PER_DAY).toInt())
                    else text(R.string.live_relation_no_contact),
                )
                Text(
                    text = facts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                )
            }
            if (index != rivals.lastIndex) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)))
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun phaseRank(phase: RivalryPhase): Int = when (phase) {
    RivalryPhase.WAR -> 0
    RivalryPhase.SKIRMISH -> 1
    RivalryPhase.TRUCE -> 2
    RivalryPhase.TENSION -> 3
    RivalryPhase.PEACE -> 4
}

private fun detailPhaseColor(phase: RivalryPhase): Color = when (phase) {
    RivalryPhase.PEACE -> Color(0xFF67765A)
    RivalryPhase.TENSION -> Color(0xFFA8752F)
    RivalryPhase.SKIRMISH -> Color(0xFFB56243)
    RivalryPhase.WAR -> Color(0xFFA93E32)
    RivalryPhase.TRUCE -> Color(0xFF4C8A70)
}

private fun detailPhaseLabelRes(phase: RivalryPhase): Int = when (phase) {
    RivalryPhase.PEACE -> R.string.live_relation_peace
    RivalryPhase.TENSION -> R.string.live_relation_tension
    RivalryPhase.SKIRMISH -> R.string.live_relation_skirmish
    RivalryPhase.WAR -> R.string.live_relation_war
    RivalryPhase.TRUCE -> R.string.live_relation_truce
}
