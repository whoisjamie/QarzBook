package uz.neopulsar.qarzbook.data.export

import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import java.time.LocalDate

/**
 * The portable representation of the ledger.
 *
 * The backup does not keep the database ids: the records reference each other by their position in
 * the lists. That way a backup can be restored into any database without colliding with the ids of
 * the records that are already on the device.
 */
data class LedgerBackup(
    val people: List<BackupPerson> = emptyList(),
    val debts: List<BackupDebt> = emptyList(),
    val repayments: List<BackupRepayment> = emptyList(),
)

/** A person of the backup. */
data class BackupPerson(
    val name: String,
    val phone: String? = null,
    val note: String? = null,
)

/** A debt of the backup, referencing its owner by the index in [LedgerBackup.people]. */
data class BackupDebt(
    val personIndex: Int,
    val direction: DebtDirection,
    val currency: Currency,
    val principalMinor: Long,
    val createdOn: LocalDate,
    val dueOn: LocalDate? = null,
    val note: String? = null,
)

/** A repayment of the backup, referencing its debt by the index in [LedgerBackup.debts]. */
data class BackupRepayment(
    val debtIndex: Int,
    val amountMinor: Long,
    val paidOn: LocalDate,
    val note: String? = null,
)

/** Result of a successful import. */
data class ImportSummary(
    val people: Int = 0,
    val debts: Int = 0,
    val repayments: Int = 0,
)

/** Raised when a file is not a QarzBook backup or is damaged. */
class BackupFormatException(message: String) : Exception(message)
