package uz.neopulsar.qarzbook.data.export

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import uz.neopulsar.qarzbook.data.db.QarzBookDatabase
import uz.neopulsar.qarzbook.data.db.entity.ActivityEventEntity
import uz.neopulsar.qarzbook.data.db.entity.DebtEntity
import uz.neopulsar.qarzbook.data.db.entity.PersonEntity
import uz.neopulsar.qarzbook.data.db.entity.RepaymentEntity
import uz.neopulsar.qarzbook.domain.model.ActivityType
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.time.Clock
import javax.inject.Inject

/** How a backup is written into the ledger. */
enum class ImportMode {
    /** The records of the backup are added to the existing ledger. */
    APPEND,

    /** Everything on the device is deleted first and replaced by the backup. */
    REPLACE,
}

/**
 * Reads and writes the ledger as a CSV table and as a JSON backup.
 *
 * The service works with the documents the user picks through the system file picker, therefore no
 * storage permission is needed. Exported files are plain text and are not encrypted.
 */
class LedgerExportService @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: QarzBookDatabase,
    private val debtRepository: DebtRepository,
    private val personRepository: PersonRepository,
    private val clock: Clock,
) {

    private val personDao = database.personDao()
    private val debtDao = database.debtDao()
    private val repaymentDao = database.repaymentDao()
    private val activityEventDao = database.activityEventDao()

    /** Writes the whole ledger as a CSV table into the document behind [uri]. */
    suspend fun exportCsv(uri: Uri) = withContext(Dispatchers.IO) {
        val debts = debtRepository.observeDebts().first()
        val people = personRepository.observePeople().first()
        val csv = LedgerCsv.encode(people, debts)

        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(csv.toByteArray(StandardCharsets.UTF_8))
        } ?: throw ExportFailedException("The file could not be opened for writing")
    }

    /** Writes a full backup of the ledger into the document behind [uri]. */
    suspend fun exportBackup(uri: Uri) = withContext(Dispatchers.IO) {
        val backup = buildBackup()
        val json = LedgerBackupCodec.encode(backup)

        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(json.toByteArray(StandardCharsets.UTF_8))
        } ?: throw ExportFailedException("The file could not be opened for writing")
    }

    /**
     * Reads a backup and writes it into the ledger.
     *
     * The whole import runs in one database transaction: if anything goes wrong, the ledger keeps
     * the state it had before the import.
     */
    suspend fun importBackup(uri: Uri, mode: ImportMode = ImportMode.APPEND): ImportSummary =
        withContext(Dispatchers.IO) {
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).readText()
            } ?: throw ImportFailedException("The file could not be opened for reading")

            val backup = LedgerBackupCodec.decode(text)

            val problems = LedgerBackupValidator.validate(backup)
            if (problems.isNotEmpty()) {
                throw ImportFailedException(problems.joinToString(" · "))
            }

            database.withTransaction { writeBackup(backup, mode) }
        }

    private suspend fun writeBackup(backup: LedgerBackup, mode: ImportMode): ImportSummary {
        val now = clock.millis()

        if (mode == ImportMode.REPLACE) {
            // The debts remove their payments through the foreign key.
            debtDao.deleteAll()
            repaymentDao.deleteAll()
            personDao.deleteAll()
            activityEventDao.deleteAll()
        }

        val personIds = ArrayList<Long>(backup.people.size)
        for (person in backup.people) {
            val name = person.name.trim()
            val id = personDao.insert(
                PersonEntity(
                    name = name,
                    phone = person.phone?.trim()?.takeIf(String::isNotEmpty),
                    note = person.note?.trim()?.takeIf(String::isNotEmpty),
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            personIds += id
            activityEventDao.insert(
                ActivityEventEntity(
                    type = ActivityType.PERSON_CREATED.name,
                    personId = id,
                    personName = name,
                    occurredAt = now,
                ),
            )
        }

        val debtIds = ArrayList<Long>(backup.debts.size)
        for (debt in backup.debts) {
            val personId = personIds[debt.personIndex]
            val personName = backup.people[debt.personIndex].name.trim()
            val id = debtDao.insert(
                DebtEntity(
                    personId = personId,
                    direction = debt.direction.name,
                    currencyCode = debt.currency.code,
                    principalMinor = debt.principalMinor,
                    createdOnEpochDay = debt.createdOn.toEpochDay(),
                    dueOnEpochDay = debt.dueOn?.toEpochDay(),
                    note = debt.note?.trim()?.takeIf(String::isNotEmpty),
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            debtIds += id
            activityEventDao.insert(
                ActivityEventEntity(
                    type = ActivityType.DEBT_CREATED.name,
                    debtId = id,
                    personId = personId,
                    personName = personName,
                    direction = debt.direction.name,
                    currencyCode = debt.currency.code,
                    amountMinor = debt.principalMinor,
                    note = debt.note?.trim()?.takeIf(String::isNotEmpty),
                    occurredAt = now,
                ),
            )
        }

        for (repayment in backup.repayments) {
            val debt = backup.debts[repayment.debtIndex]
            val debtId = debtIds[repayment.debtIndex]
            val personId = personIds[debt.personIndex]
            val personName = backup.people[debt.personIndex].name.trim()
            repaymentDao.insert(
                RepaymentEntity(
                    debtId = debtId,
                    amountMinor = repayment.amountMinor,
                    paidOnEpochDay = repayment.paidOn.toEpochDay(),
                    note = repayment.note?.trim()?.takeIf(String::isNotEmpty),
                    createdAt = now,
                ),
            )
            activityEventDao.insert(
                ActivityEventEntity(
                    type = ActivityType.REPAYMENT_ADDED.name,
                    debtId = debtId,
                    personId = personId,
                    personName = personName,
                    direction = debt.direction.name,
                    currencyCode = debt.currency.code,
                    amountMinor = repayment.amountMinor,
                    note = repayment.note?.trim()?.takeIf(String::isNotEmpty),
                    occurredAt = now,
                ),
            )
        }

        return ImportSummary(
            people = personIds.size,
            debts = debtIds.size,
            repayments = backup.repayments.size,
        )
    }

    private suspend fun buildBackup(): LedgerBackup {
        val debts = debtRepository.observeDebts().first()
        val people = personRepository.observePeople().first()

        val personIndexById = HashMap<Long, Int>()
        people.forEachIndexed { index, person -> personIndexById[person.id] = index }

        val backupPeople = people.map { person ->
            BackupPerson(name = person.name, phone = person.phone, note = person.note)
        }

        val backupDebts = debts.map { debt ->
            BackupDebt(
                personIndex = personIndexById[debt.personId] ?: 0,
                direction = debt.direction,
                currency = debt.currency,
                principalMinor = debt.principalMinor,
                createdOn = debt.createdOn,
                dueOn = debt.dueOn,
                note = debt.note,
            )
        }

        val debtIndexById = HashMap<Long, Int>()
        debts.forEachIndexed { index, debt -> debtIndexById[debt.id] = index }

        val backupRepayments = debts.flatMap { debt ->
            val debtIndex = debtIndexById[debt.id] ?: 0
            debt.repayments.map { repayment ->
                BackupRepayment(
                    debtIndex = debtIndex,
                    amountMinor = repayment.amountMinor,
                    paidOn = repayment.paidOn,
                    note = repayment.note,
                )
            }
        }

        return LedgerBackup(
            people = backupPeople,
            debts = backupDebts,
            repayments = backupRepayments,
        )
    }
}

/** Raised when the export could not be written. */
class ExportFailedException(message: String) : Exception(message)

/** Raised when a backup could not be imported. */
class ImportFailedException(message: String) : Exception(message)
