package uz.neopulsar.qarzbook.data.export

import uz.neopulsar.qarzbook.domain.debt.DebtValidator

/**
 * Checks a backup before it is written into the database.
 *
 * The validator is pure: it never touches the database, so a broken backup can be rejected before
 * anything is changed.
 */
object LedgerBackupValidator {

    /** Returns the list of problems of the backup. An empty list means the backup is valid. */
    fun validate(backup: LedgerBackup): List<String> {
        val problems = mutableListOf<String>()

        backup.people.forEachIndexed { index, person ->
            if (person.name.isBlank()) {
                problems += "Person ${index + 1} has no name"
            }
        }

        backup.debts.forEachIndexed { index, debt ->
            if (debt.personIndex !in backup.people.indices) {
                problems += "Debt ${index + 1} belongs to an unknown person"
            }
            val amountError = DebtValidator.validateAmount(debt.principalMinor)
            if (amountError != null) {
                problems += "Debt ${index + 1}: ${amountError.name}"
            }
            if (debt.dueOn != null && debt.dueOn.isBefore(debt.createdOn)) {
                problems += "Debt ${index + 1}: the due date is before the creation date"
            }
        }

        val repaidPerDebt = HashMap<Int, Long>()
        backup.repayments.forEachIndexed { index, repayment ->
            if (repayment.debtIndex !in backup.debts.indices) {
                problems += "Payment ${index + 1} belongs to an unknown debt"
                return@forEachIndexed
            }
            if (repayment.amountMinor <= 0L) {
                problems += "Payment ${index + 1}: the amount must be positive"
            }
            val alreadyRepaid = repaidPerDebt[repayment.debtIndex] ?: 0L
            val total = try {
                Math.addExact(alreadyRepaid, repayment.amountMinor)
            } catch (_: ArithmeticException) {
                problems += "Payment ${index + 1}: the amount is too large"
                return@forEachIndexed
            }
            repaidPerDebt[repayment.debtIndex] = total
            if (total > backup.debts[repayment.debtIndex].principalMinor) {
                problems += "Payment ${index + 1}: the payments exceed the amount of debt " +
                    "${repayment.debtIndex + 1}"
            }
        }

        return problems
    }
}
