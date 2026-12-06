package com.example.service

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
import com.example.MainActivity
import com.example.R
import com.example.model.UserPreferences
import java.util.Calendar

object NotificationHelper {
    const val CHANNEL_FOREGROUND_SERVICE = "jarvis_assistant_service"
    const val CHANNEL_SMART_SUGGESTIONS = "jarvis_smart_suggestions"
    const val CHANNEL_LOCK_SCREEN = "jarvis_lockscreen_companion"

    const val NOTIFICATION_ID_FOREGROUND = 3001
    const val NOTIFICATION_ID_SMART_SUGGESTION = 3002
    const val NOTIFICATION_ID_LOCK_COMPANION = 3003

    const val EXTRA_NAVIGATE_MODULE = "extra_navigate_module"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val serviceChannel = NotificationChannel(
            CHANNEL_FOREGROUND_SERVICE,
            "JARVIS Background Assistant",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent status notification while JARVIS Background Mode is active."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
        }

        val suggestionsChannel = NotificationChannel(
            CHANNEL_SMART_SUGGESTIONS,
            "JARVIS Smart Suggestions",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "User-approved reminders, study tips, and daily recommendations."
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }

        val lockChannel = NotificationChannel(
            CHANNEL_LOCK_SCREEN,
            "JARVIS Lock Screen Companion",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Non-sensitive companion shortcuts visible on the lock screen."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(serviceChannel)
        manager.createNotificationChannel(suggestionsChannel)
        manager.createNotificationChannel(lockChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isInQuietHours(prefs: UserPreferences, currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean {
        if (!prefs.quietHoursEnabled) return false
        val start = prefs.quietStartHour.toInt().coerceIn(0, 23)
        val end = prefs.quietEndHour.toInt().coerceIn(0, 23)
        return if (start == end) {
            false
        } else if (start < end) {
            currentHour in start until end
        } else {
            currentHour >= start || currentHour < end
        }
    }

    fun isDoNotDisturbActive(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val filter = manager.currentInterruptionFilter
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    fun canPostSmartNotification(
        context: Context,
        prefs: UserPreferences,
        currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Pair<Boolean, String> {
        if (!prefs.suggestionsEnabled) {
            return false to "Smart suggestions are disabled in settings."
        }
        if (!hasNotificationPermission(context)) {
            return false to "Notification permission is not granted."
        }
        if (isInQuietHours(prefs, currentHour)) {
            return false to "Suppressed during Quiet Hours (${prefs.quietStartHour}:00–${prefs.quietEndHour}:00)."
        }
        if (prefs.dndRespectEnabled && isDoNotDisturbActive(context)) {
            return false to "Suppressed because Android Do Not Disturb is active."
        }
        return true to "Allowed"
    }

    fun buildForegroundNotification(context: Context): Notification {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_MODULE, "module_assistant")
        }
        val openPending = PendingIntent.getActivity(
            context,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, JarvisForegroundService::class.java).apply {
            action = JarvisForegroundService.ACTION_STOP_SERVICE
        }
        val stopPending = PendingIntent.getService(
            context,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_FOREGROUND_SERVICE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.service_notification_title))
            .setContentText(context.getString(R.string.service_notification_text))
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .addAction(0, context.getString(R.string.action_open_jarvis), openPending)
            .addAction(0, context.getString(R.string.action_stop_assistant), stopPending)
            .build()
    }

    fun postSmartSuggestionNotification(
        context: Context,
        title: String,
        privateBody: String,
        prefs: UserPreferences
    ): Pair<Boolean, String> {
        val (allowed, reason) = canPostSmartNotification(context, prefs)
        if (!allowed) return false to reason

        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_MODULE, "module_smart_suggestions")
        }
        val pending = PendingIntent.getActivity(
            context,
            201,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicFallback = NotificationCompat.Builder(context, CHANNEL_SMART_SUGGESTIONS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("JARVIS Notification")
            .setContentText("Unlock device to view your personal suggestion.")
            .build()

        val builder = NotificationCompat.Builder(context, CHANNEL_SMART_SUGGESTIONS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(privateBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(privateBody))
            .setContentIntent(pending)
            .setAutoCancel(true)

        if (prefs.lockScreenHidePrivate) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            builder.setPublicVersion(publicFallback)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        }

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_SMART_SUGGESTION, builder.build())
            true to "Smart notification posted with lock-screen privacy protection."
        } catch (se: SecurityException) {
            false to (se.localizedMessage ?: "Notification permission missing.")
        }
    }

    fun postLockScreenCompanionNotification(
        context: Context,
        prefs: UserPreferences
    ): Pair<Boolean, String> {
        if (!prefs.lockScreenCompanionEnabled) {
            return false to "Lock Screen Companion is disabled."
        }
        if (!hasNotificationPermission(context)) {
            return false to "Notification permission is not granted."
        }
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_MODULE, "module_lock_screen")
        }
        val openPending = PendingIntent.getActivity(
            context,
            301,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_LOCK_SCREEN)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("JARVIS Lock Screen Companion")
            .setContentText("Safe mode active • Private chats hidden • Tap to open")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .addAction(0, "Open Safe Companion", openPending)
            .setAutoCancel(false)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_LOCK_COMPANION, notification)
            true to "Lock screen companion notification updated (private content hidden)."
        } catch (se: SecurityException) {
            false to (se.localizedMessage ?: "Notification permission missing.")
        }
    }
}
