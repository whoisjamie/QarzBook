package uz.neopulsar.qarzbook.domain.repository

import uz.neopulsar.qarzbook.domain.debt.DebtValidationError

/** Raised when a person that still owns debts is deleted without explicitly deleting them. */
class PersonHasDebts(val debtCount: Int) :
    IllegalStateException("Person still has $debtCount debt(s)")

/** Raised when a referenced record does not exist. */
class RecordNotFound(message: String) : IllegalStateException(message)

/** Raised when a debt or repayment violates a financial invariant. */
class InvalidDebtOperation(val error: DebtValidationError) : IllegalStateException(error.name)
