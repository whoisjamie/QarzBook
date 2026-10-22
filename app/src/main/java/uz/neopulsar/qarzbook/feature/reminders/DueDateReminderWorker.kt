package uz.neopulsar.qarzbook.feature.reminders

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import uz.neopulsar.qarzbook.data.reminders.ReminderNotifier
import uz.neopulsar.qarzbook.domain.debt.DebtCalculator
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import java.time.Clock
import java.time.LocalDate

/**
 * Checks once a day whether debts are due and notifies the user about them.
 *
 * The worker is completely offline: it only reads the local database and posts a local
 * notification.
 */
@HiltWorker
class DueDateReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val debtRepository: DebtRepository,
    private val notifier: ReminderNotifier,
    private val clock: Clock,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val today = LocalDate.now(clock)
        val debts = debtRepository.observeDebts().first()

        val dueCount = debts.count { debt ->
            val dueOn = debt.dueOn ?: return@count false
            if (DebtCalculator.outstandingMinor(debt) <= 0L) return@count false
            !dueOn.isAfter(today)
        }

        if (dueCount > 0) {
            notifier.notifyDueDebts(dueCount)
        }
        return Result.success()
    }

    companion object {
        const val TAG = "DueDateReminderWorker"
    }
}
