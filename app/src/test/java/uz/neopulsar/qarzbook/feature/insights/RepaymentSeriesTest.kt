package uz.neopulsar.qarzbook.feature.insights

import org.junit.Assert.*
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.*
import java.time.LocalDate

class RepaymentSeriesTest {
    private val today = LocalDate.of(2026, 10, 3)
    private fun debt(currency: Currency = Currency.UZS, direction: DebtDirection = DebtDirection.LENT) = Debt(
        id = 1, personId = 1, direction = direction, currency = currency, principalMinor = 10_000,
        createdOn = today.minusMonths(2), repayments = listOf(
            Repayment(id = 1, debtId = 1, amountMinor = 100, paidOn = today.minusDays(7)),
            Repayment(id = 2, debtId = 1, amountMinor = 200, paidOn = today.minusDays(6)),
            Repayment(id = 3, debtId = 1, amountMinor = 300, paidOn = today),
            Repayment(id = 4, debtId = 1, amountMinor = 400, paidOn = today.plusDays(1)),
        ))
    @Test fun sevenDaysCrossesMonthBoundaryAndExcludesFutureAndOldPayments() {
        val points = repaymentSeries(listOf(debt()), Currency.UZS, today, TimeHorizon.DAYS_7)
        assertEquals(2, points.size)
        assertEquals(listOf(200L, 300L), points.map { it.amountMinor })
    }
    @Test fun currenciesAndDirectionsStaySeparate() {
        val points = repaymentSeries(listOf(debt(), debt(Currency.USD), debt(direction = DebtDirection.BORROWED)), Currency.UZS, today, TimeHorizon.DAYS_7)
        assertEquals(500L, points.sumOf { it.amountMinor })
        assertEquals(500L, points.sumOf { it.paidMinor })
    }
    @Test fun emptyLedgerHasZeroBars() {
        val points = repaymentSeries(emptyList(), Currency.USD, today, TimeHorizon.MONTHS_6)
        assertEquals(6, points.size)
        assertTrue(points.all { it.amountMinor == 0L && it.paidMinor == 0L })
    }
}
