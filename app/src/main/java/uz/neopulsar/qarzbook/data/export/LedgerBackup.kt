package uz.neopulsar.qarzbook.data.export

import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import java.time.LocalDate

/**
 * The portable representation of the ledger.
 *
 * Version 2 retains IDs, timestamps and audit history. Index-based relationships also let an
 * append import remap IDs safely. Version 1 files remain readable. Device preferences stay local.
 */
data class LedgerBackup(
    val people: List<BackupPerson> = emptyList(),
    val debts: List<BackupDebt> = emptyList(),
    val repayments: List<BackupRepayment> = emptyList(),
    val activity: List<BackupActivity> = emptyList(),
    val includesHistory: Boolean = false,
)

/** A person of the backup. */
data class BackupPerson(
    val name: String,
    val phone: String? = null,
    val note: String? = null,
    val id: Long = 0L,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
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
    val id: Long = 0L,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
)

/** A repayment of the backup, referencing its debt by the index in [LedgerBackup.debts]. */
data class BackupRepayment(
    val debtIndex: Int,
    val amountMinor: Long,
    val paidOn: LocalDate,
    val note: String? = null,
    val id: Long = 0L,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
)

/** Result of a successful import. */
data class ImportSummary(
    val people: Int = 0,
    val debts: Int = 0,
    val repayments: Int = 0,
)

/** Raised when a file is not a QarzBook backup or is damaged. */
class BackupFormatException(message: String) : Exception(message)

/** Audit records are independent of live debts: deleted record history also survives restore. */
data class BackupActivity(
    val id: Long,
    val type: String,
    val debtId: Long?,
    val personId: Long?,
    val personName: String,
    val direction: String?,
    val currencyCode: String?,
    val amountMinor: Long?,
    val note: String?,
    val occurredAt: Long,
)
