package uz.neopulsar.qarzbook.data.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import java.time.LocalDate

/** A broken backup has to be rejected before it can change the ledger. */
class LedgerBackupValidatorTest {

    private val createdOn = LocalDate.of(2026, 1, 10)

    private fun backup(
        people: List<BackupPerson> = listOf(BackupPerson(name = "Ali")),
        debts: List<BackupDebt> = listOf(
            BackupDebt(
                personIndex = 0,
                direction = DebtDirection.LENT,
                currency = Currency.UZS,
                principalMinor = 100_000L,
                createdOn = createdOn,
                dueOn = null,
            ),
        ),
        repayments: List<BackupRepayment> = emptyList(),
    ) = LedgerBackup(people = people, debts = debts, repayments = repayments)

    @Test
    fun `a payment before the debt existed is rejected`() {
        val invalid = backup(repayments = listOf(BackupRepayment(0, 1000, createdOn.minusDays(1))))
        assertTrue(LedgerBackupValidator.validate(invalid).any { it.contains("date precedes") })
    }

    @Test
    fun `a valid backup has no problems`() {
        assertTrue(LedgerBackupValidator.validate(backup()).isEmpty())
    }

    @Test
    fun `a person without a name is rejected`() {
        val problems = LedgerBackupValidator.validate(
            backup(people = listOf(BackupPerson(name = "  "))),
        )

        assertEquals(1, problems.size)
        assertTrue(problems.first().contains("no name"))
    }

    @Test
    fun `a debt of an unknown person is rejected`() {
        val problems = LedgerBackupValidator.validate(
            backup(
                debts = listOf(
                    BackupDebt(
                        personIndex = 5,
                        direction = DebtDirection.LENT,
                        currency = Currency.UZS,
                        principalMinor = 100_000L,
                        createdOn = createdOn,
                    ),
                ),
            ),
        )

        assertEquals(1, problems.size)
        assertTrue(problems.first().contains("unknown person"))
    }

    @Test
    fun `a non positive principal is rejected`() {
        val problems = LedgerBackupValidator.validate(
            backup(
                debts = listOf(
                    BackupDebt(
                        personIndex = 0,
                        direction = DebtDirection.LENT,
                        currency = Currency.UZS,
                        principalMinor = 0L,
                        createdOn = createdOn,
                    ),
                ),
            ),
        )

        assertEquals(1, problems.size)
        assertTrue(problems.first().contains("AMOUNT_NOT_POSITIVE"))
    }

    @Test
    fun `a due date before the creation date is rejected`() {
        val problems = LedgerBackupValidator.validate(
            backup(
                debts = listOf(
                    BackupDebt(
                        personIndex = 0,
                        direction = DebtDirection.LENT,
                        currency = Currency.UZS,
                        principalMinor = 100_000L,
                        createdOn = createdOn,
                        dueOn = createdOn.minusDays(1),
                    ),
                ),
            ),
        )

        assertEquals(1, problems.size)
        assertTrue(problems.first().contains("due date"))
    }

    @Test
    fun `a payment of an unknown debt is rejected`() {
        val problems = LedgerBackupValidator.validate(
            backup(
                repayments = listOf(
                    BackupRepayment(debtIndex = 3, amountMinor = 1_000L, paidOn = createdOn),
                ),
            ),
        )

        assertEquals(1, problems.size)
        assertTrue(problems.first().contains("unknown debt"))
    }

    @Test
    fun `payments above the principal are rejected`() {
        val problems = LedgerBackupValidator.validate(
            backup(
                repayments = listOf(
                    BackupRepayment(debtIndex = 0, amountMinor = 60_000L, paidOn = createdOn),
                    BackupRepayment(debtIndex = 0, amountMinor = 60_000L, paidOn = createdOn),
                ),
            ),
        )

        assertEquals(1, problems.size)
        assertTrue(problems.first().contains("exceed"))
    }

    @Test
    fun `a payment of exactly the principal is allowed`() {
        val problems = LedgerBackupValidator.validate(
            backup(
                repayments = listOf(
                    BackupRepayment(debtIndex = 0, amountMinor = 100_000L, paidOn = createdOn),
                ),
            ),
        )

        assertTrue(problems.isEmpty())
    }

    @Test
    fun `a negative payment is rejected`() {
        val problems = LedgerBackupValidator.validate(
            backup(
                repayments = listOf(
                    BackupRepayment(debtIndex = 0, amountMinor = -1_000L, paidOn = createdOn),
                ),
            ),
        )

        assertTrue(problems.any { it.contains("positive") })
    }
}
