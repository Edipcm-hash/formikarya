package com.formicarium.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.formicarium.domain.model.ObservationRate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.formikaryaDataStore by preferencesDataStore(name = "formikarya_prefs")

data class AppPreferences(
    val languageTag: String = "system",
    val rate: ObservationRate = ObservationRate.TIME_LAPSE,
    val notificationsEnabled: Boolean = true,
    val safeObservation: Boolean = false,
    val lastTriviaAtEpochMs: Long = 0L,
    val lastTriviaIndex: Int = -1,
) {
    val languageIsSystem: Boolean get() = languageTag == "system"
}

/**
 * Kullanıcının yalnızca gözlem tercihlerini saklar. Simülasyon değişkenleri burada tutulmaz;
 * kullanıcı koloniye müdahale edemez.
 */
class PreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.formikaryaDataStore

    private object Keys {
        val language = stringPreferencesKey("language")
        val rate = stringPreferencesKey("observation_rate")
        val notifications = booleanPreferencesKey("notifications_enabled")
        val safeObservation = booleanPreferencesKey("safe_observation")
        val lastTriviaAt = longPreferencesKey("last_trivia_at")
        val lastTriviaIndex = intPreferencesKey("last_trivia_index")
    }

    val data: Flow<AppPreferences> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw error
        }
        .map { prefs ->
            val rate = runCatching { ObservationRate.valueOf(prefs[Keys.rate] ?: ObservationRate.TIME_LAPSE.name) }
                .getOrDefault(ObservationRate.TIME_LAPSE)
            AppPreferences(
                languageTag = prefs[Keys.language] ?: "system",
                rate = rate,
                notificationsEnabled = prefs[Keys.notifications] ?: true,
                safeObservation = prefs[Keys.safeObservation] ?: false,
                lastTriviaAtEpochMs = prefs[Keys.lastTriviaAt] ?: 0L,
                lastTriviaIndex = prefs[Keys.lastTriviaIndex] ?: -1,
            )
        }

    suspend fun setLanguage(tag: String) {
        require(tag == "system" || tag == "tr" || tag == "en")
        dataStore.edit { it[Keys.language] = tag }
    }

    suspend fun setRate(rate: ObservationRate) {
        dataStore.edit { it[Keys.rate] = rate.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.notifications] = enabled }
    }

    suspend fun setSafeObservation(enabled: Boolean) {
        dataStore.edit { it[Keys.safeObservation] = enabled }
    }

    suspend fun recordTrivia(index: Int, atEpochMs: Long) {
        dataStore.edit {
            it[Keys.lastTriviaIndex] = index
            it[Keys.lastTriviaAt] = atEpochMs
        }
    }
}
