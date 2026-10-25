package uz.neopulsar.qarzbook.data.export

import uz.neopulsar.qarzbook.domain.debt.DebtValidator
import uz.neopulsar.qarzbook.domain.debt.LedgerCapacity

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
            if (repayment.paidOn < backup.debts[repayment.debtIndex].createdOn) {
                problems += "Payment ${index + 1}: date precedes the debt"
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

        if (!LedgerCapacity.fits(backup.debts.map { it.currency to it.principalMinor })) problems += "Currency total overflow"
        listOf(backup.people.map { it.id }, backup.debts.map { it.id }, backup.repayments.map { it.id }, backup.activity.map { it.id }).forEach { ids ->
            if (ids.any { it < 0L || it == Long.MAX_VALUE }) problems += "Invalid record ID"
            val explicit = ids.filter { it > 0L }
            if (explicit.distinct().size != explicit.size) problems += "Duplicate record IDs"
        }
        backup.activity.forEach {
            if (it.direction != null && uz.neopulsar.qarzbook.domain.model.DebtDirection.entries.none { direction -> direction.name == it.direction }) problems += "Unknown event direction"
            if (it.currencyCode != null && uz.neopulsar.qarzbook.domain.model.Currency.fromCode(it.currencyCode) == null) problems += "Unknown event currency"
            if (it.amountMinor != null && it.amountMinor < 0L) problems += "Invalid event amount"
        }
        return problems
    }
}
