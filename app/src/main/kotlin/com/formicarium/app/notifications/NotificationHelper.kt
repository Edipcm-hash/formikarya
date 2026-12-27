package com.formicarium.app.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.formicarium.app.MainActivity
import com.formicarium.app.R
import com.formicarium.app.content.TriviaFact
import com.formicarium.app.i18n.AppLanguage
import com.formicarium.app.i18n.localizedContext
import com.formicarium.app.i18n.systemLocale

/**
 * İki kanal: sürekli "gözlem" bildirimi ve ara sıra gelen "minik not" trivia bildirimi.
 * Metinler kullanıcının dil tercihine göre yerelleştirilir.
 */
class NotificationHelper(private val context: Context) {
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannels(languageTag: String) {
        val ctx = localizedContext(context, languageTag)
        val observer = NotificationChannel(
            CHANNEL_OBSERVER, ctx.getString(R.string.notif_channel_observer_name), NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = ctx.getString(R.string.notif_channel_observer_desc)
            setShowBadge(false)
        }
        val notes = NotificationChannel(
            CHANNEL_TRIVIA, ctx.getString(R.string.notif_channel_trivia_name), NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = ctx.getString(R.string.notif_channel_trivia_desc)
            setShowBadge(true)
        }
        manager.createNotificationChannel(observer)
        manager.createNotificationChannel(notes)
    }

    fun observerNotification(languageTag: String): Notification {
        val ctx = localizedContext(context, languageTag)
        ensureChannels(languageTag)
        return NotificationCompat.Builder(ctx, CHANNEL_OBSERVER)
            .setSmallIcon(R.drawable.ic_stat_ant)
            .setContentTitle(ctx.getString(R.string.notif_observer_title))
            .setContentText(ctx.getString(R.string.notif_observer_text))
            .setContentIntent(openAppIntent(ctx))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setColor(ContextCompat.getColor(ctx, R.color.moss))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun showTrivia(fact: TriviaFact, languageTag: String): Boolean {
        if (!canPostNotifications()) return false
        val ctx = localizedContext(context, languageTag)
        ensureChannels(languageTag)
        val language = AppLanguage.resolve(languageTag, systemLocale(context))
        val body = if (language == AppLanguage.TR) fact.textTr else fact.textEn
        val source = ctx.getString(R.string.notif_trivia_source, fact.source)
        val text = body + "\n\n" + source
        val notification = NotificationCompat.Builder(ctx, CHANNEL_TRIVIA)
            .setSmallIcon(R.drawable.ic_stat_ant)
            .setContentTitle(ctx.getString(R.string.notif_trivia_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent(ctx))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setColor(ContextCompat.getColor(ctx, R.color.terracotta))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(NOTE_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        val nm = NotificationManagerCompat.from(context)
        return nm.areNotificationsEnabled()
    }

    private fun openAppIntent(ctx: Context): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            ctx, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_OBSERVER = "observer_live"
        const val CHANNEL_TRIVIA = "ant_notes"
        const val OBSERVER_ID = 1101
        const val NOTE_ID = 1102
    }
}
