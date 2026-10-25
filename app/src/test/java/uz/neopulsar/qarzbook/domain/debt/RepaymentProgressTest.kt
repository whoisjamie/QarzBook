package uz.neopulsar.qarzbook.domain.debt

import org.junit.Assert.*
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.Currency

class RepaymentProgressTest {
    @Test fun zeroPartialAndFullProgress() {
        assertEquals(0, RepaymentProgress.percent(0, 100))
        assertEquals(28, RepaymentProgress.percent(700_000, 2_500_000))
        assertEquals(100, RepaymentProgress.percent(100, 100))
    }
    @Test fun largeValuesDoNotOverflow() {
        assertEquals(100, RepaymentProgress.percent(Long.MAX_VALUE, Long.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, RepaymentProgress.portion(Long.MAX_VALUE, 100))
        assertEquals(Long.MAX_VALUE / 2, RepaymentProgress.portion(Long.MAX_VALUE, 50))
    }
    @Test fun portionsNeverInventFractionalMinorUnits() {
        assertEquals(2L, RepaymentProgress.portion(11, 25))
        assertEquals(0L, RepaymentProgress.portion(1, 25))
    }
    @Test fun capacityIsCheckedPerCurrency() {
        assertTrue(LedgerCapacity.fits(listOf(Currency.UZS to Long.MAX_VALUE, Currency.USD to Long.MAX_VALUE)))
        assertFalse(LedgerCapacity.fits(listOf(Currency.UZS to Long.MAX_VALUE, Currency.UZS to 1L)))
    }
}
