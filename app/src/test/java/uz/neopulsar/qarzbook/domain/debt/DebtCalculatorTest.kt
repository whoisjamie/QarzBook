package uz.neopulsar.qarzbook.domain.debt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.DebtStatus
import uz.neopulsar.qarzbook.domain.model.Repayment
import java.time.LocalDate

/**
 * The financial core of the app: balances, derived statuses and per currency summaries.
 */
class DebtCalculatorTest {

    private val today = LocalDate.of(2026, 3, 10)

    private fun debt(
        principal: Long = 100_000L,
        currency: Currency = Currency.UZS,
        direction: DebtDirection = DebtDirection.LENT,
        dueOn: LocalDate? = null,
        repayments: List<Repayment> = emptyList(),
    ) = Debt(
        id = 1L,
        personId = 1L,
        direction = direction,
        currency = currency,
        principalMinor = principal,
        createdOn = today.minusDays(10),
        dueOn = dueOn,
        repayments = repayments,
    )

    private fun repayment(amount: Long, paidOn: LocalDate = today) =
        Repayment(id = 1L, debtId = 1L, amountMinor = amount, paidOn = paidOn)

    @Test
    fun `outstanding is the principal minus the repayments`() {
        val subject = debt(principal = 100_000L, repayments = listOf(repayment(30_000L)))
        assertEquals(30_000L, DebtCalculator.repaidMinor(subject))
        assertEquals(70_000L, DebtCalculator.outstandingMinor(subject))
    }

    @Test
    fun `outstanding never becomes negative`() {
        val subject = debt(principal = 100_000L, repayments = listOf(repayment(150_000L)))
        assertEquals(0L, DebtCalculator.outstandingMinor(subject))
    }

    @Test
    fun `a fully repaid debt is settled even when it is overdue`() {
        val subject = debt(
            principal = 100_000L,
            dueOn = today.minusDays(5),
            repayments = listOf(repayment(100_000L)),
        )
        assertEquals(DebtStatus.SETTLED, DebtCalculator.status(subject, today))
    }

    @Test
    fun `a debt with a passed due date is overdue`() {
        val subject = debt(dueOn = today.minusDays(1))
        assertEquals(DebtStatus.OVERDUE, DebtCalculator.status(subject, today))
    }

    @Test
    fun `a debt due today is still active`() {
        val subject = debt(dueOn = today)
        assertEquals(DebtStatus.ACTIVE, DebtCalculator.status(subject, today))
    }

    @Test
    fun `a debt without a due date is active`() {
        val subject = debt(dueOn = null)
        assertEquals(DebtStatus.ACTIVE, DebtCalculator.status(subject, today))
    }

    @Test
    fun `due soon is limited to the configured threshold`() {
        val soon = debt(dueOn = today.plusDays(2))
        val later = debt(dueOn = today.plusDays(10))
        assertTrue(DebtCalculator.isDueSoon(soon, today, thresholdDays = 3))
        assertFalse(DebtCalculator.isDueSoon(later, today, thresholdDays = 3))
    }

    @Test
    fun `overdue and settled debts are never due soon`() {
        val overdue = debt(dueOn = today.minusDays(1))
        val settled = debt(dueOn = today.plusDays(1), repayments = listOf(repayment(100_000L)))
        assertFalse(DebtCalculator.isDueSoon(overdue, today))
        assertFalse(DebtCalculator.isDueSoon(settled, today))
    }

    @Test
    fun `days until due is negative for overdue debts`() {
        assertEquals(-2L, DebtCalculator.daysUntilDue(debt(dueOn = today.minusDays(2)), today))
        assertEquals(5L, DebtCalculator.daysUntilDue(debt(dueOn = today.plusDays(5)), today))
        assertNull(DebtCalculator.daysUntilDue(debt(dueOn = null), today))
    }

    @Test
    fun `summaries keep the currencies apart`() {
        val debts = listOf(
            debt(principal = 1_000_000L, currency = Currency.UZS, direction = DebtDirection.LENT),
            debt(principal = 500_000L, currency = Currency.UZS, direction = DebtDirection.BORROWED),
            debt(principal = 12_000L, currency = Currency.USD, direction = DebtDirection.LENT),
        )

        val summaries = DebtCalculator.summarise(debts, today)

        val uzs = summaries.single { it.currency == Currency.UZS }
        assertEquals(1_000_000L, uzs.receivableMinor)
        assertEquals(500_000L, uzs.payableMinor)
        assertEquals(500_000L, uzs.netMinor)
        assertEquals(2, uzs.debtCount)

        val usd = summaries.single { it.currency == Currency.USD }
        assertEquals(12_000L, usd.receivableMinor)
        assertEquals(0L, usd.payableMinor)
    }

    @Test
    fun `summary matches the sample figures of the specification`() {
        // Sample data from the product specification, used as a test fixture only.
        val debts = listOf(
            debt(principal = 1_600_000L, currency = Currency.UZS, direction = DebtDirection.LENT),
            debt(principal = 500_000L, currency = Currency.UZS, direction = DebtDirection.LENT),
            debt(principal = 950_000L, currency = Currency.UZS, direction = DebtDirection.BORROWED),
            debt(principal = 12_000L, currency = Currency.USD, direction = DebtDirection.LENT),
        )

        val summaries = DebtCalculator.summarise(debts, today)

        val uzs = summaries.single { it.currency == Currency.UZS }
        assertEquals(2_100_000L, uzs.receivableMinor)
        assertEquals(950_000L, uzs.payableMinor)
        assertEquals(1_150_000L, uzs.netMinor)

        val usd = summaries.single { it.currency == Currency.USD }
        assertEquals(12_000L, usd.receivableMinor)
    }

    @Test
    fun `summary counts every status separately`() {
        val debts = listOf(
            debt(dueOn = today.plusDays(5)),
            debt(dueOn = today.minusDays(1)),
            debt(repayments = listOf(repayment(100_000L))),
        )

        val uzs = DebtCalculator.summarise(debts, today).single()

        assertEquals(1, uzs.activeCount)
        assertEquals(1, uzs.overdueCount)
        assertEquals(1, uzs.settledCount)
        assertEquals(3, uzs.debtCount)
    }
}
