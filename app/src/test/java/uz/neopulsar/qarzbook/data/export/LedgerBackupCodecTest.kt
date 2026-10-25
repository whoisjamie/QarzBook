package uz.neopulsar.qarzbook.data.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import java.time.LocalDate

/** The JSON backup format has to survive a round trip without losing anything. */
class LedgerBackupCodecTest {

    private val backup = LedgerBackup(
        people = listOf(
            BackupPerson(name = "Ali", phone = "+998901234567", note = "Do'sh"),
            BackupPerson(name = "Sardor", phone = null, note = null),
        ),
        debts = listOf(
            BackupDebt(
                personIndex = 0,
                direction = DebtDirection.LENT,
                currency = Currency.UZS,
                principalMinor = 500_000L,
                createdOn = LocalDate.of(2026, 1, 10),
                dueOn = LocalDate.of(2026, 2, 10),
                note = "Nasiya",
            ),
            BackupDebt(
                personIndex = 1,
                direction = DebtDirection.BORROWED,
                currency = Currency.USD,
                principalMinor = 12_000L,
                createdOn = LocalDate.of(2026, 3, 1),
                dueOn = null,
                note = null,
            ),
        ),
        repayments = listOf(
            BackupRepayment(
                debtIndex = 0,
                amountMinor = 200_000L,
                paidOn = LocalDate.of(2026, 1, 20),
                note = "Qisman toʻlov",
            ),
        ),
    )

    @Test
    fun `a backup survives a round trip`() {
        val decoded = LedgerBackupCodec.decode(LedgerBackupCodec.encode(backup))

        assertEquals(backup.people, decoded.people)
        assertEquals(backup.debts, decoded.debts)
        assertEquals(backup.repayments, decoded.repayments)
    }

    @Test
    fun `the document carries the format and the version`() {
        val json = LedgerBackupCodec.encode(backup, exportedAt = 1_700_000_000_000L)

        assertTrue(json.contains("\"format\": \"${LedgerBackupCodec.FORMAT}\""))
        assertTrue(json.contains("\"version\": ${LedgerBackupCodec.VERSION}"))
    }

    @Test
    fun `a foreign document is rejected`() {
        val error = runCatching {
            LedgerBackupCodec.decode("""{"format":"something-else","version":1}""")
        }.exceptionOrNull()

        assertTrue(error is BackupFormatException)
    }

    @Test
    fun `a damaged document is rejected`() {
        val error = runCatching {
            LedgerBackupCodec.decode("not json at all")
        }.exceptionOrNull()

        assertTrue(error is BackupFormatException)
    }

    @Test
    fun `an unknown currency is rejected`() {
        val error = runCatching {
            LedgerBackupCodec.decode(
                """
                {
                  "format": "qarzbook-backup",
                  "version": 1,
                  "people": [],
                  "debts": [
                    {
                      "personIndex": 0,
                      "direction": "LENT",
                      "currency": "GBP",
                      "principalMinor": 100,
                      "createdOn": "2026-01-01"
                    }
                  ],
                  "repayments": []
                }
                """.trimIndent(),
            )
        }.exceptionOrNull()

        assertTrue(error is BackupFormatException)
    }

    @Test
    fun `an empty backup is valid`() {
        val decoded = LedgerBackupCodec.decode(LedgerBackupCodec.encode(LedgerBackup()))

        assertTrue(decoded.people.isEmpty())
        assertTrue(decoded.debts.isEmpty())
        assertTrue(decoded.repayments.isEmpty())
        assertNull(decoded.people.firstOrNull())
    }

    @Test fun `missing arrays cannot be treated as an empty replacement`() {
        val malformed = """{"format":"qarzbook-backup","version":1}"""
        assertTrue(runCatching { LedgerBackupCodec.decode(malformed) }.exceptionOrNull() is BackupFormatException)
    }
    @Test fun `fractional minor units are rejected instead of truncated`() {
        val malformed = LedgerBackupCodec.encode(backup).replace("500000", "500000.5")
        assertTrue(runCatching { LedgerBackupCodec.decode(malformed) }.exceptionOrNull() is BackupFormatException)
    }
    @Test fun `invalid due date is rejected instead of erased`() {
        val malformed = LedgerBackupCodec.encode(backup).replace("2026-02-10", "not-a-date")
        assertTrue(runCatching { LedgerBackupCodec.decode(malformed) }.exceptionOrNull() is BackupFormatException)
    }
    @Test fun `history and original record identity survive a round trip`() {
        val original = backup.copy(people = backup.people.mapIndexed { i, p -> p.copy(id = i + 10L, createdAt = 1000, updatedAt = 2000) },
            includesHistory = true, activity = listOf(BackupActivity(1, "DEBT_DELETED", 45, 10, "Preview", "LENT", "UZS", 500, null, 1234)))
        assertEquals(original, LedgerBackupCodec.decode(LedgerBackupCodec.encode(original)))
    }
    @Test fun `version one remains readable`() {
        val json = org.json.JSONObject(LedgerBackupCodec.encode(backup)).put("version", 1)
        json.remove("activity")
        val decoded = LedgerBackupCodec.decode(json.toString())
        assertEquals(backup.people, decoded.people)
        assertTrue(!decoded.includesHistory)
    }
}
