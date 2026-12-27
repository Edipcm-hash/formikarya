package com.formicarium.app

import android.app.Application
import android.content.Context
import com.formicarium.app.content.TriviaRepository
import com.formicarium.app.data.AppPreferences
import com.formicarium.app.data.PreferencesStore
import com.formicarium.app.notifications.NotificationHelper
import com.formicarium.app.simulation.SimulationController
import com.formicarium.app.work.BackgroundWork
import com.formicarium.data.FormicariumDatabase
import com.formicarium.data.SimulationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val preferences = PreferencesStore(context)
    val preferencesFlow: StateFlow<AppPreferences> =
        preferences.data.stateIn(appScope, SharingStarted.Eagerly, AppPreferences())
    private val database = FormicariumDatabase.open(context)
    val repository = SimulationRepository(context, database)
    val triviaRepository = TriviaRepository(context)
    val notifications = NotificationHelper(context)
    val controller = SimulationController(repository, preferences, appScope)
    /** MainActivity tarafından güncellenir; ayarlar ekranı izin durumunu buradan okur. */
    val notificationPermissionGranted = MutableStateFlow(false)

    init {
        controller.initialize()
        appScope.launch {
            preferencesFlow.collect { notifications.ensureChannels(it.languageTag) }
        }
        // WorkManager yalnızca yardımcı güvenlik ağı ve minik notlar içindir; doğruluk kaynağı değildir.
        runCatching { BackgroundWork.schedule(context) }
    }
}

class FormikaryaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
