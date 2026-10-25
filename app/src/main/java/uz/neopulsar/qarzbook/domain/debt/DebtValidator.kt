package uz.neopulsar.qarzbook.domain.debt

import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Debt

/** Reason why a debt or repayment operation was rejected. */
enum class DebtValidationError {
    PERSON_NAME_BLANK,
    AMOUNT_NOT_POSITIVE,
    AMOUNT_TOO_LARGE,
    REPAYMENT_EXCEEDS_OUTSTANDING,
    PRINCIPAL_BELOW_REPAID_TOTAL,
    CURRENCY_CHANGE_NOT_ALLOWED,
    DUE_DATE_BEFORE_CREATION,
    PAYMENT_DATE_INVALID,
}

/**
 * Validation rules protecting the financial invariants of the ledger. All rules are pure and can be
 * unit tested without Android.
 */
object DebtValidator {

    /** The largest amount the app accepts, keeping a comfortable margin below [Long.MAX_VALUE]. */
    const val MAX_MINOR_AMOUNT: Long = 1_000_000_000_000_000L

    fun validatePersonName(name: String?): DebtValidationError? =
        if (name.isNullOrBlank()) DebtValidationError.PERSON_NAME_BLANK else null

    fun validateAmount(amountMinor: Long): DebtValidationError? = when {
        amountMinor <= 0L -> DebtValidationError.AMOUNT_NOT_POSITIVE
        amountMinor > MAX_MINOR_AMOUNT -> DebtValidationError.AMOUNT_TOO_LARGE
        else -> null
    }

    /** A due date may never be earlier than the day the debt was created. */
    fun validateDueDate(createdOn: java.time.LocalDate, dueOn: java.time.LocalDate?): DebtValidationError? =
        if (dueOn != null && dueOn.isBefore(createdOn)) {
            DebtValidationError.DUE_DATE_BEFORE_CREATION
        } else {
            null
        }

    fun validatePaymentDate(createdOn: java.time.LocalDate, paidOn: java.time.LocalDate, today: java.time.LocalDate): DebtValidationError? =
        if (paidOn < createdOn || paidOn > today) DebtValidationError.PAYMENT_DATE_INVALID else null

    /**
     * A repayment may never exceed the outstanding balance of the debt.
     */
    fun validateRepayment(amountMinor: Long, outstandingMinor: Long): DebtValidationError? {
        validateAmount(amountMinor)?.let { return it }
        return if (amountMinor > outstandingMinor) {
            DebtValidationError.REPAYMENT_EXCEEDS_OUTSTANDING
        } else {
            null
        }
    }

    /**
     * The principal of an existing debt may never be lowered below the amount that has already been
     * repaid, and the currency may never change once repayments exist.
     */
    fun validatePrincipalEdit(
        existing: Debt,
        newPrincipalMinor: Long,
        newCurrency: Currency,
    ): DebtValidationError? {
        validateAmount(newPrincipalMinor)?.let { return it }
        val repaid = DebtCalculator.repaidMinor(existing)
        if (newPrincipalMinor < repaid) {
            return DebtValidationError.PRINCIPAL_BELOW_REPAID_TOTAL
        }
        if (newCurrency != existing.currency && repaid > 0L) {
            return DebtValidationError.CURRENCY_CHANGE_NOT_ALLOWED
        }
        return null
    }
}
