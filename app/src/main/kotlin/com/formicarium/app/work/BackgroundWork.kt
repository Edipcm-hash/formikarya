package com.formicarium.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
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
 * "Minik notlar" (v1.4): yalnızca ilginç, insan için yazılmış notlar; üç dakikalık zincirleme
 * çalışma. WorkManager zamanlaması kesin değildir (pil/Doze geciktirebilir); izin yoksa geçer.
 */
class TriviaWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? FormikaryaApplication
        if (app == null) {
            BackgroundWork.scheduleNextTrivia(applicationContext)
            return Result.success()
        }
        val container = app.container
        return try {
            val prefs = container.preferences.data.first()
            if (prefs.notificationsEnabled && container.notifications.canPostNotifications()) {
                val now = System.currentTimeMillis()
                if (now - prefs.lastTriviaAtEpochMs >= MIN_INTERVAL_MS) {
                    val facts = container.triviaRepository.interesting()
                    if (facts.isNotEmpty()) {
                        val next = (prefs.lastTriviaIndex + 1).coerceAtLeast(0) % facts.size
                        val shown = container.notifications.showTrivia(facts[next], prefs.languageTag)
                        if (shown) container.preferences.recordTrivia(next, now)
                    }
                }
            }
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        } finally {
            BackgroundWork.scheduleNextTrivia(applicationContext)
        }
    }

    companion object {
        const val MIN_INTERVAL_MS = 3L * 60 * 1000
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
        wm.cancelUniqueWork(TRIVIA_WORK)
        scheduleNextTrivia(context)
    }

    /** v1.4: 3 dakikalık zincirleme tek seferlik iş; iş her bitişte bir sonrakini planlar. */
    fun scheduleNextTrivia(context: Context, delayMinutes: Long = 3L) {
        val constraints = Constraints.Builder().setRequiresBatteryNotLow(true).build()
        val request = OneTimeWorkRequestBuilder<TriviaWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(TRIVIA_WORK, ExistingWorkPolicy.REPLACE, request)
    }
}
