package uz.neopulsar.qarzbook.data.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import uz.neopulsar.qarzbook.MainActivity
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.data.prefs.LocaleCache
import uz.neopulsar.qarzbook.ui.LocaleContextWrapper
import javax.inject.Inject

/**
 * Posts the local reminder about debts that are due.
 *
 * Everything happens on the device: no notification is ever sent over the internet. The texts are
 * resolved with the language the user selected, the reminder itself runs in a background worker.
 */
class ReminderNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val localeCache: LocaleCache,
) {

    /** Creates the notification channel. Safe to call on every app start. */
    fun ensureChannel() {
        // Notification channels exist from Android 8 onwards, on older versions the reminder is
        // posted without a channel.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val localized = LocaleContextWrapper.wrap(context)
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.notification_channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = localized.getString(R.string.notification_channel_description)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Notifies the user that [dueCount] debts are due today or overdue.
     * Does nothing when notifications are disabled by the system.
     */
    fun notifyDueDebts(dueCount: Int) {
        if (dueCount <= 0) return
        ensureChannel()

        val localized = LocaleContextWrapper.wrap(context)
        val title = localized.getString(R.string.notification_title_due)
        val body = localized.resources.getQuantityString(
            R.plurals.notification_body_due,
            dueCount,
            dueCount,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(contentIntent())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            }
        } catch (_: SecurityException) {
            // The notification permission was revoked between the check and the call.
        }
    }

    private fun contentIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val CHANNEL_ID = "qarzbook_due_dates"
        const val NOTIFICATION_ID = 1001
        const val REQUEST_CODE = 2001
    }
}
