package uz.neopulsar.qarzbook.domain.debt

import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.CurrencySummary
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtStatus
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure business rules for debt balances and statuses. Deliberately free of Android dependencies so
 * every rule can be unit tested on the JVM.
 */
object DebtCalculator {

    /** Number of days before a due date at which a debt is flagged as "due soon". */
    const val DUE_SOON_DAYS: Long = 3L

    /** Total amount repaid so far. */
    fun repaidMinor(debt: Debt): Long = debt.repayments.fold(0L) { sum, payment -> Math.addExact(sum, payment.amountMinor) }

    /**
     * Remaining amount. Never negative – a repayment that would exceed the principal is rejected
     * long before it reaches this calculation.
     */
    fun outstandingMinor(debt: Debt): Long =
        (debt.principalMinor - repaidMinor(debt)).coerceAtLeast(0L)

    /**
     * Derives the status from the current balance and the current local date.
     *
     * A fully repaid debt is always [DebtStatus.SETTLED], even if its due date has passed.
     */
    fun status(debt: Debt, today: LocalDate): DebtStatus {
        if (outstandingMinor(debt) <= 0L) return DebtStatus.SETTLED
        val dueOn = debt.dueOn ?: return DebtStatus.ACTIVE
        return if (dueOn.isBefore(today)) DebtStatus.OVERDUE else DebtStatus.ACTIVE
    }

    /** True when the debt is still outstanding and its due date is within [thresholdDays]. */
    fun isDueSoon(debt: Debt, today: LocalDate, thresholdDays: Long = DUE_SOON_DAYS): Boolean {
        if (outstandingMinor(debt) <= 0L) return false
        val dueOn = debt.dueOn ?: return false
        if (dueOn.isBefore(today)) return false
        return ChronoUnit.DAYS.between(today, dueOn) <= thresholdDays
    }

    /** Days left until the due date; negative when overdue, null when there is no due date. */
    fun daysUntilDue(debt: Debt, today: LocalDate): Long? =
        debt.dueOn?.let { ChronoUnit.DAYS.between(today, it) }

    /**
     * Groups [debts] per currency and computes receivable / payable / repaid amounts.
     * Debts of different currencies never influence each other.
     */
    fun summarise(debts: List<Debt>, today: LocalDate): List<CurrencySummary> {
        val summaries = LinkedHashMap<Currency, CurrencySummary>()
        for (currency in Currency.supported) {
            summaries[currency] = CurrencySummary(currency)
        }
        for (debt in debts) {
            val outstanding = outstandingMinor(debt)
            val repaid = repaidMinor(debt)
            val status = status(debt, today)
            val current = summaries.getValue(debt.currency)
            summaries[debt.currency] = current.copy(
                receivableMinor = Math.addExact(current.receivableMinor, if (debt.direction == DebtDirection.LENT) outstanding else 0L),
                payableMinor = Math.addExact(current.payableMinor, if (debt.direction == DebtDirection.BORROWED) outstanding else 0L),
                repaidMinor = Math.addExact(current.repaidMinor, repaid),
                activeCount = current.activeCount + if (status == DebtStatus.ACTIVE) 1 else 0,
                overdueCount = current.overdueCount + if (status == DebtStatus.OVERDUE) 1 else 0,
                settledCount = current.settledCount + if (status == DebtStatus.SETTLED) 1 else 0,
            )
        }
        return summaries.values.filter { it.debtCount > 0 }
    }
}
