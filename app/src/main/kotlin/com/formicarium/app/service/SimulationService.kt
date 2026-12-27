package com.formicarium.app.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.formicarium.app.FormikaryaApplication
import com.formicarium.app.notifications.NotificationHelper

/**
 * Gözlem oturumunu arka planda ayakta tutan foreground service. Motor döngüsü uygulama
 * sürecindeki kontrolcüye aittir; servis süreci öncelikli tutar ve kalıcı bildirimi gösterir.
 * Süreç öldürülürse açılıştaki offline catch-up zamanı yeniden hesaplar.
 */
class SimulationService : Service() {
    private lateinit var app: FormikaryaApplication

    override fun onCreate() {
        super.onCreate()
        app = application as FormikaryaApplication
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val container = app.container
        val languageTag = container.preferencesFlow.value.languageTag
        container.notifications.ensureChannels(languageTag)
        return try {
            startForeground(NotificationHelper.OBSERVER_ID, container.notifications.observerNotification(languageTag))
            START_STICKY
        } catch (_: RuntimeException) {
            stopSelf()
            START_NOT_STICKY
        }
    }

    override fun onDestroy() {
        app.container.controller.requestCheckpoint()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
