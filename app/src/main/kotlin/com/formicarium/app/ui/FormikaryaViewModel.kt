package com.formicarium.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.formicarium.app.FormikaryaApplication
import com.formicarium.app.data.AppPreferences
import com.formicarium.app.simulation.AppUiState
import com.formicarium.domain.model.ObservationRate
import com.formicarium.domain.model.FoodKind
import com.formicarium.snapshot.WorldFrame
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FormikaryaViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as FormikaryaApplication).container

    val uiState: StateFlow<AppUiState> = container.controller.uiState
    /** v2.0: Atlas gibi yeni yüzeyler bu değişmez kareyi okur; motorun dünyasına erişemez. */
    val frames: StateFlow<WorldFrame?> = container.controller.frames
    val preferences: StateFlow<AppPreferences> = container.preferencesFlow
    val notificationGranted: StateFlow<Boolean> = container.notificationPermissionGranted

    fun setRate(rate: ObservationRate) = container.controller.setRate(rate)
    fun setLanguage(tag: String) {
        container.appScope.launch { container.preferences.setLanguage(tag) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        container.appScope.launch { container.preferences.setNotificationsEnabled(enabled) }
    }

    fun setSafeObservation(enabled: Boolean) {
        container.appScope.launch { container.preferences.setSafeObservation(enabled) }
    }

    fun setAppVisible(visible: Boolean) = container.controller.setAppVisible(visible)

    fun retry() = container.controller.retry()
    fun dismissOfflineSummary() = container.controller.dismissOfflineSummary()
    fun offerFood(kind: FoodKind, x: Int, y: Int, amountWde: Double) =
        container.controller.offerFood(kind, x, y, amountWde)

    /** Ayarlardan "örnek not" — çevrimdışı bilgi kümesinden sıradaki gerçek kaydı bildirim olarak gösterir. */
    fun sendSampleTrivia() {
        container.appScope.launch {
            val prefs = container.preferences.data.first()
            if (!prefs.notificationsEnabled || !container.notifications.canPostNotifications()) return@launch
            val facts = container.triviaRepository.interesting()
            if (facts.isEmpty()) return@launch
            val next = (prefs.lastTriviaIndex + 1).coerceAtLeast(0) % facts.size
            if (container.notifications.showTrivia(facts[next], prefs.languageTag)) {
                container.preferences.recordTrivia(next, System.currentTimeMillis())
            }
        }
    }
}
