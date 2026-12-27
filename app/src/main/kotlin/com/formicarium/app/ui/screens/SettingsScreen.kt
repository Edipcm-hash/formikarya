package com.formicarium.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.formicarium.app.BuildConfig
import com.formicarium.app.R
import com.formicarium.app.data.AppPreferences
import com.formicarium.app.ui.LocalAppLanguage
import com.formicarium.app.ui.components.Hairline
import com.formicarium.app.ui.components.SectionHeader
import com.formicarium.app.ui.components.SoftCard
import com.formicarium.app.ui.formatNumber
import com.formicarium.app.ui.text
import com.formicarium.domain.model.ObservationRate
import com.formicarium.domain.model.WorldState

@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    world: WorldState,
    onLanguage: (String) -> Unit,
    onRate: (ObservationRate) -> Unit,
    onNotifications: (Boolean) -> Unit,
    onSafeObservation: (Boolean) -> Unit = {},
    notificationGranted: Boolean,
    onRequestPermission: () -> Unit,
    onSendSampleNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    val permissionGranted = notificationGranted
    val requestPermission = onRequestPermission
    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding().testTag("screen_settings"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = text(R.string.settings_title),
                kicker = text(R.string.hero_eyebrow),
                subtitle = text(R.string.settings_subtitle),
            )
        }
        item {
            SoftCard {
                Text(text(R.string.settings_language).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(4.dp))
                Text(text(R.string.settings_language_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LanguageChoice("system", text(R.string.language_system), prefs.languageTag, onLanguage, Modifier.weight(1f))
                    LanguageChoice("tr", text(R.string.language_turkish), prefs.languageTag, onLanguage, Modifier.weight(1f))
                    LanguageChoice("en", text(R.string.language_english), prefs.languageTag, onLanguage, Modifier.weight(1f))
                }
            }
        }
        item {
            SoftCard {
                SectionHeader(title = text(R.string.settings_rate), subtitle = text(R.string.settings_rate_desc))
                Spacer(Modifier.height(13.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObservationRate.entries.forEach { entry ->
                        val selected = entry == prefs.rate
                        Surface(
                            onClick = { onRate(entry) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Text(
                                text = rateLabel(entry),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = text(R.string.settings_safe_observation).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = text(R.string.settings_safe_observation_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.padding(horizontal = 6.dp))
                    Switch(
                        checked = prefs.safeObservation,
                        onCheckedChange = onSafeObservation,
                        modifier = Modifier.testTag("safe_observation_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        }
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = text(R.string.settings_notifications).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(text(R.string.settings_notifications_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.padding(horizontal = 6.dp))
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            onNotifications(enabled)
                            if (enabled && !permissionGranted) requestPermission()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
                if (Build.VERSION.SDK_INT >= 33 && !permissionGranted) {
                    Spacer(Modifier.height(10.dp))
                    Text(text(R.string.settings_notifications_permission), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = requestPermission) { Text(text(R.string.settings_notifications_grant)) }
                } else if (prefs.notificationsEnabled) {
                    TextButton(onClick = onSendSampleNote, modifier = Modifier.testTag("sample_note_button")) { Text(text(R.string.settings_notifications_test)) }
                }
            }
        }
        item {
            SoftCard {
                Text(text(R.string.settings_data_title).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                Text(text(R.string.settings_data_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Hairline()
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(text(R.string.settings_seed).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(3.dp))
                        Text(world.seed.toString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(text(R.string.settings_tick).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(3.dp))
                        Text(formatNumber(world.tick, language), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        item {
            SoftCard {
                Text(text(R.string.settings_about_title).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                Text(text(R.string.settings_about_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Text(text(R.string.settings_about_sources), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text(text(R.string.settings_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(text(R.string.settings_about_license), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun LanguageChoice(tag: String, label: String, selectedTag: String, onLanguage: (String) -> Unit, modifier: Modifier = Modifier) {
    val selected = tag == selectedTag
    Surface(
        onClick = { onLanguage(tag) },
        modifier = modifier.testTag("language_$tag"),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1,
        )
    }
}

private fun rateLabel(rate: ObservationRate): String = when (rate) {
    ObservationRate.REAL_TIME -> "1×"
    ObservationRate.ACCELERATED -> "60×"
    ObservationRate.TIME_LAPSE -> "3600×"
}
