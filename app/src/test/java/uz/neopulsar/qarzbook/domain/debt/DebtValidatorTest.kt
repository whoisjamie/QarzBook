package uz.neopulsar.qarzbook.domain.debt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.Repayment
import java.time.LocalDate

/** The guards that protect the financial invariants of the ledger. */
class DebtValidatorTest {

    private val createdOn = LocalDate.of(2026, 3, 1)

    @Test
    fun `a person needs a name`() {
        assertEquals(
            DebtValidationError.PERSON_NAME_BLANK,
            DebtValidator.validatePersonName("  "),
        )
        assertNull(DebtValidator.validatePersonName("Ali"))
    }

    @Test
    fun `amounts must be positive and within the limit`() {
        assertEquals(
            DebtValidationError.AMOUNT_NOT_POSITIVE,
            DebtValidator.validateAmount(0L),
        )
        assertEquals(
            DebtValidationError.AMOUNT_NOT_POSITIVE,
            DebtValidator.validateAmount(-1L),
        )
        assertEquals(
            DebtValidationError.AMOUNT_TOO_LARGE,
            DebtValidator.validateAmount(DebtValidator.MAX_MINOR_AMOUNT + 1L),
        )
        assertNull(DebtValidator.validateAmount(1L))
    }

    @Test
    fun `a due date may not be before the creation date`() {
        assertEquals(
            DebtValidationError.DUE_DATE_BEFORE_CREATION,
            DebtValidator.validateDueDate(createdOn, createdOn.minusDays(1)),
        )
        assertNull(DebtValidator.validateDueDate(createdOn, createdOn))
        assertNull(DebtValidator.validateDueDate(createdOn, null))
    }

    @Test
    fun `payment date is between debt creation and today inclusive`() {
        val today = createdOn.plusDays(7)
        assertNull(DebtValidator.validatePaymentDate(createdOn, createdOn, today))
        assertNull(DebtValidator.validatePaymentDate(createdOn, today, today))
        assertEquals(DebtValidationError.PAYMENT_DATE_INVALID, DebtValidator.validatePaymentDate(createdOn, createdOn.minusDays(1), today))
        assertEquals(DebtValidationError.PAYMENT_DATE_INVALID, DebtValidator.validatePaymentDate(createdOn, today.plusDays(1), today))
    }

    @Test
    fun `a repayment may not exceed the outstanding balance`() {
        assertEquals(
            DebtValidationError.REPAYMENT_EXCEEDS_OUTSTANDING,
            DebtValidator.validateRepayment(100_001L, outstandingMinor = 100_000L),
        )
        assertNull(DebtValidator.validateRepayment(100_000L, outstandingMinor = 100_000L))
    }

    @Test
    fun `the principal may not be lowered below the repaid total`() {
        val existing = Debt(
            id = 1L,
            personId = 1L,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            repayments = listOf(
                Repayment(id = 1L, debtId = 1L, amountMinor = 40_000L, paidOn = createdOn),
            ),
        )

        assertEquals(
            DebtValidationError.PRINCIPAL_BELOW_REPAID_TOTAL,
            DebtValidator.validatePrincipalEdit(existing, 30_000L, Currency.UZS),
        )
        assertNull(DebtValidator.validatePrincipalEdit(existing, 40_000L, Currency.UZS))
    }

    @Test
    fun `the currency may not change once money was repaid`() {
        val existing = Debt(
            id = 1L,
            personId = 1L,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
            repayments = listOf(
                Repayment(id = 1L, debtId = 1L, amountMinor = 10_000L, paidOn = createdOn),
            ),
        )

        assertEquals(
            DebtValidationError.CURRENCY_CHANGE_NOT_ALLOWED,
            DebtValidator.validatePrincipalEdit(existing, 100_000L, Currency.USD),
        )
    }

    @Test
    fun `the currency may change while nothing was repaid`() {
        val existing = Debt(
            id = 1L,
            personId = 1L,
            direction = DebtDirection.LENT,
            currency = Currency.UZS,
            principalMinor = 100_000L,
            createdOn = createdOn,
        )

        assertNull(DebtValidator.validatePrincipalEdit(existing, 100_000L, Currency.USD))
    }
}
