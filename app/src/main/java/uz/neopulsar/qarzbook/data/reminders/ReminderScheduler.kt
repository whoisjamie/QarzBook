package uz.neopulsar.qarzbook.data.reminders

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import uz.neopulsar.qarzbook.feature.reminders.DueDateReminderWorker
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Schedules the daily reminder.
 *
 * The work is unique, therefore enabling and disabling the reminders several times never leaves
 * duplicated reminders behind.
 */
class ReminderScheduler @Inject constructor(
    private val workManager: WorkManager,
) {

    /** Schedules (or reschedules) the daily reminder at [hour]:[minute] local time. */
    fun schedule(hour: Int, minute: Int) {
        val request = PeriodicWorkRequestBuilder<DueDateReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntil(hour, minute).toMillis(), TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    /** Removes the scheduled reminder. */
    fun cancel() {
        workManager.cancelUniqueWork(WORK_NAME)
    }

    /** Duration until the next occurrence of the given local time. */
    private fun delayUntil(hour: Int, minute: Int): Duration {
        val now = ZonedDateTime.now()
        var next = now
            .withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return Duration.between(now, next)
    }

    private companion object {
        const val WORK_NAME = "qarzbook_due_date_reminder"
    }
}
