package com.formicarium.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.formicarium.app.FormikaryaApplication
import com.formicarium.app.i18n.AppLanguage
import com.formicarium.app.i18n.systemLocale
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Periyodik güvenlik ağı: süreç arka planda ölmüş olsa bile açılıştaki durumu checkpoint'ler. */
class CheckpointWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? FormikaryaApplication ?: return Result.success()
        return runCatching {
            app.container.controller.checkpointNow()
            Result.success()
        }.getOrElse { Result.retry() }
    }
}

/**
 * "Minik notlar": yaklaşık dört saatte bir, çevrimdışı gerçek bilgi kümesinden bir kayıt.
 * En az üç saat arayla gönderir; izin yoksa veya kullanıcı kapattıysa sessizce geçer.
 */
class TriviaWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? FormikaryaApplication ?: return Result.success()
        val container = app.container
        return try {
            val prefs = container.preferences.data.first()
            if (!prefs.notificationsEnabled || !container.notifications.canPostNotifications()) return Result.success()
            val now = System.currentTimeMillis()
            if (now - prefs.lastTriviaAtEpochMs < MIN_INTERVAL_MS) return Result.success()
            val facts = container.triviaRepository.all()
            if (facts.isEmpty()) return Result.success()
            val next = (prefs.lastTriviaIndex + 1).coerceAtLeast(0) % facts.size
            val shown = container.notifications.showTrivia(facts[next], prefs.languageTag)
            if (shown) container.preferences.recordTrivia(next, now)
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }

    companion object {
        const val MIN_INTERVAL_MS = 3L * 60 * 60 * 1000
    }
}

object BackgroundWork {
    const val CHECKPOINT_WORK = "formikarya_checkpoint"
    const val TRIVIA_WORK = "formikarya_trivia_notes"

    fun schedule(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniquePeriodicWork(
            CHECKPOINT_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<CheckpointWorker>(15, TimeUnit.MINUTES).build(),
        )
        val constraints = Constraints.Builder().setRequiresBatteryNotLow(true).build()
        val trivia = PeriodicWorkRequestBuilder<TriviaWorker>(4, TimeUnit.HOURS)
            .setInitialDelay(25, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(TRIVIA_WORK, ExistingPeriodicWorkPolicy.UPDATE, trivia)
    }
}
