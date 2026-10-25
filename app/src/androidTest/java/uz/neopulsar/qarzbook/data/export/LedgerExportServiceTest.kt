package uz.neopulsar.qarzbook.data.export

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import uz.neopulsar.qarzbook.data.db.QarzBookDatabase
import uz.neopulsar.qarzbook.data.repository.DebtRepositoryImpl
import uz.neopulsar.qarzbook.data.repository.PersonRepositoryImpl
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.Person
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * The backup is written and read through the storage access framework, therefore the tests use the
 * same content resolver the system file picker would use.
 */
@RunWith(AndroidJUnit4::class)
class LedgerExportServiceTest {

    private lateinit var context: Context
    private lateinit var database: QarzBookDatabase
    private lateinit var service: LedgerExportService
    private lateinit var debtRepository: DebtRepositoryImpl
    private lateinit var personRepository: PersonRepositoryImpl

    private val clock: Clock = Clock.fixed(
        Instant.parse("2026-03-10T09:00:00Z"),
        ZoneOffset.UTC,
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, QarzBookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        debtRepository = DebtRepositoryImpl(database, clock)
        personRepository = PersonRepositoryImpl(database, clock)
        service = LedgerExportService(
            context = context,
            database = database,
            debtRepository = debtRepository,
            personRepository = personRepository,
            clock = clock,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun writesACsvExport() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = LocalDate.of(2026, 3, 1),
            dueOn = null,
            note = null,
        )

        val uri = createDocument("qarzbook-test.csv", "text/csv")
        service.exportCsv(uri)

        val text = context.contentResolver.openInputStream(uri)!!.bufferedReader().readText()
        assertTrue(text.contains("\"debt\",\"Ali\""))
        assertTrue(text.contains("\"100000\""))
        deleteDocument(uri)
    }

    @Test
    fun writesABackupThatCanBeReadAgain() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        val debtId = debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = LocalDate.of(2026, 3, 1),
            dueOn = LocalDate.of(2026, 4, 1),
            note = "Nasiya",
        )
        debtRepository.addRepayment(debtId, 30_000L, LocalDate.of(2026, 3, 5), null)

        val uri = createDocument("qarzbook-test.json", "application/json")
        service.exportBackup(uri)

        val text = context.contentResolver.openInputStream(uri)!!.bufferedReader().readText()
        val backup = LedgerBackupCodec.decode(text)

        assertEquals(1, backup.people.size)
        assertEquals("Ali", backup.people.first().name)
        assertEquals(1, backup.debts.size)
        assertEquals(100_000L, backup.debts.first().principalMinor)
        assertEquals(1, backup.repayments.size)
        assertEquals(30_000L, backup.repayments.first().amountMinor)
        deleteDocument(uri)
    }

    @Test
    fun importsABackupIntoAnEmptyLedger() = runTest {
        val uri = createDocument(
            "qarzbook-import.json",
            "application/json",
            """
            {
              "format": "qarzbook-backup",
              "version": 1,
              "people": [
                { "name": "Sardor", "phone": "+998901112233", "note": null }
              ],
              "debts": [
                {
                  "personIndex": 0,
                  "direction": "BORROWED",
                  "currency": "UZS",
                  "principalMinor": 500000,
                  "createdOn": "2026-02-01",
                  "dueOn": "2026-03-01",
                  "note": null
                }
              ],
              "repayments": [
                { "debtIndex": 0, "amountMinor": 200000, "paidOn": "2026-02-10", "note": null }
              ]
            }
            """.trimIndent(),
        )

        val summary = service.importBackup(uri, ImportMode.APPEND)

        assertEquals(1, summary.people)
        assertEquals(1, summary.debts)
        assertEquals(1, summary.repayments)

        val debts = debtRepository.observeDebts().first()
        assertEquals(1, debts.size)
        assertEquals(DebtDirection.BORROWED, debts.first().direction)
        assertEquals(500_000L, debts.first().principalMinor)
        assertEquals(200_000L, debts.first().repayments.sumOf { it.amountMinor })
        deleteDocument(uri)
    }

    @Test
    fun aFailedImportLeavesTheLedgerUnchanged() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = LocalDate.of(2026, 3, 1),
            dueOn = null,
            note = null,
        )

        val uri = createDocument(
            "qarzbook-broken.json",
            "application/json",
            """
            {
              "format": "qarzbook-backup",
              "version": 1,
              "people": [ { "name": "Sardor" } ],
              "debts": [
                {
                  "personIndex": 0,
                  "direction": "LENT",
                  "currency": "UZS",
                  "principalMinor": 100000,
                  "createdOn": "2026-02-01"
                }
              ],
              "repayments": [
                { "debtIndex": 0, "amountMinor": 999999, "paidOn": "2026-02-10" }
              ]
            }
            """.trimIndent(),
        )

        val error = runCatching { service.importBackup(uri, ImportMode.APPEND) }.exceptionOrNull()

        assertTrue(error is ImportFailedException)
        assertEquals(1, personRepository.observePeople().first().size)
        assertEquals(1, debtRepository.observeDebts().first().size)
        deleteDocument(uri)
    }

    @Test
    fun replaceRemovesTheExistingRecords() = runTest {
        val personId = personRepository.upsertPerson(Person(name = "Ali"))
        debtRepository.createDebt(
            personId = personId,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = LocalDate.of(2026, 3, 1),
            dueOn = null,
            note = null,
        )

        val uri = createDocument(
            "qarzbook-replace.json",
            "application/json",
            """
            {
              "format": "qarzbook-backup",
              "version": 1,
              "people": [ { "name": "Sardor" } ],
              "debts": [
                {
                  "personIndex": 0,
                  "direction": "LENT",
                  "currency": "USD",
                  "principalMinor": 12000,
                  "createdOn": "2026-02-01"
                }
              ],
              "repayments": []
            }
            """.trimIndent(),
        )

        service.importBackup(uri, ImportMode.REPLACE)

        val people = personRepository.observePeople().first()
        assertEquals(1, people.size)
        assertEquals("Sardor", people.first().name)

        val debts = debtRepository.observeDebts().first()
        assertEquals(1, debts.size)
        assertEquals(Currency.USD, debts.first().currency)
        deleteDocument(uri)
    }


    @Test fun replacementPreservesIdsDatesAndHistory() = runTest {
        val person = personRepository.upsertPerson(Person(name = "Backup fixture"))
        val debt = debtRepository.createDebt(person, DebtDirection.LENT, Currency.UZS, 100_000, LocalDate.of(2026, 3, 1), null, null)
        debtRepository.addRepayment(debt, 30_000, LocalDate.of(2026, 3, 5), null)
        val originalPeople = personRepository.observePeople().first()
        val originalDebts = debtRepository.observeDebts().first()
        val originalHistory = database.activityEventDao().getAll()
        val uri = createDocument("qarzbook-roundtrip.json", "application/json")
        try {
            service.exportBackup(uri)
            service.importBackup(uri, ImportMode.REPLACE)
            assertEquals(originalPeople, personRepository.observePeople().first())
            assertEquals(originalDebts, debtRepository.observeDebts().first())
            assertEquals(originalHistory, database.activityEventDao().getAll())
            service.importBackup(uri, ImportMode.APPEND)
            assertEquals(2, personRepository.observePeople().first().size)
            assertEquals(2, debtRepository.observeDebts().first().size)
            assertEquals(originalHistory.size * 2, database.activityEventDao().getAll().size)
        } finally { deleteDocument(uri) }
    }
    @Test fun incompleteBackupCannotWipeTheLedger() = runTest {
        personRepository.upsertPerson(Person(name = "Keep me"))
        val uri = createDocument("qarzbook-incomplete.json", "application/json", """{"format":"qarzbook-backup","version":1}""")
        try {
            assertTrue(runCatching { service.importBackup(uri, ImportMode.REPLACE) }.isFailure)
            assertEquals("Keep me", personRepository.observePeople().first().single().name)
        } finally { deleteDocument(uri) }
    }

    private fun createDocument(name: String, mimeType: String, content: String? = null): android.net.Uri {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = requireNotNull(context.contentResolver.insert(collection, values))
        context.contentResolver.openOutputStream(uri)!!.use { stream ->
            stream.write((content ?: "").toByteArray())
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }
        return uri
    }

    private fun deleteDocument(uri: android.net.Uri) {
        context.contentResolver.delete(uri, null, null)
    }
}
