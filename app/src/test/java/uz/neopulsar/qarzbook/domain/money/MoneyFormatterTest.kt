package uz.neopulsar.qarzbook.domain.money

import org.junit.Assert.assertEquals
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.Currency
import java.util.Locale

/** Rendering rules of the money formatter. */
class MoneyFormatterTest {

    private val english = Locale.US

    @Test
    fun `renders uzs with grouping and the localized label`() {
        assertEquals(
            "1,800,000 so\u02BBm",
            MoneyFormatter.format(1_800_000L, Currency.UZS, english),
        )
    }

    @Test
    fun `renders usd with two decimals`() {
        assertEquals(
            "$12.34",
            MoneyFormatter.format(1_234L, Currency.USD, english),
        )
    }

    @Test
    fun `renders eur with two decimals`() {
        assertEquals(
            "\u20AC12.34",
            MoneyFormatter.format(1_234L, Currency.EUR, english),
        )
    }

    @Test
    fun `renders amounts without the currency label`() {
        assertEquals(
            "1,800,000",
            MoneyFormatter.formatAmountOnly(1_800_000L, Currency.UZS, english),
        )
        assertEquals(
            "12.34",
            MoneyFormatter.formatAmountOnly(1_234L, Currency.USD, english),
        )
    }

    @Test
    fun `never loses precision for large amounts`() {
        val formatted = MoneyFormatter.formatAmountOnly(
            999_999_999_999L,
            Currency.UZS,
            english,
        )
        assertEquals("999,999,999,999", formatted)
    }
}
