package uz.neopulsar.qarzbook.domain.repository

import uz.neopulsar.qarzbook.domain.debt.DebtValidationError

/**
 * Errors the presentation layer has to translate into user facing messages.
 *
 * Keeping them as a closed set makes sure the UI never has to interpret raw exceptions or
 * database errors.
 */
sealed interface LedgerError {
    /** The requested record does not exist (any more). */
    data object NotFound : LedgerError

    /** A business rule rejected the operation. */
    data class Validation(val error: DebtValidationError) : LedgerError

    /** The person still owns debts and they were not explicitly deleted. */
    data class PersonHasDebts(val debtCount: Int) : LedgerError

    /** Any unexpected local storage failure. */
    data class Storage(val cause: Throwable?) : LedgerError
}
