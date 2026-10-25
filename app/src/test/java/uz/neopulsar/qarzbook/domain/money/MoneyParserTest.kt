package uz.neopulsar.qarzbook.domain.money

import org.junit.Assert.assertEquals
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.Currency

/**
 * Rules of the exact money parser.
 *
 * The parser is the only place where a user typed amount becomes a number, therefore every
 * ambiguity is tested explicitly.
 */
class MoneyParserTest {

    @Test
    fun `rejects malformed grouping without silently changing the amount`() {
        listOf("1,2.34", "1.2.000", "12,34,567", "-500").forEach { input ->
            assertEquals(MoneyParseResult.Failure(MoneyParseError.NOT_A_NUMBER), MoneyParser.parse(input, Currency.USD))
        }
    }

    @Test
    fun `parses valid mixed separators exactly`() {
        assertEquals(MoneyParseResult.Success(123456L), MoneyParser.parse("1,234.56", Currency.USD))
        assertEquals(MoneyParseResult.Success(123456L), MoneyParser.parse("1.234,56", Currency.EUR))
    }

    @Test
    fun `parses plain integer amounts`() {
        assertEquals(
            MoneyParseResult.Success(1_000L),
            MoneyParser.parse("1000", Currency.UZS),
        )
    }

    @Test
    fun `parses amounts with spaces as grouping separators`() {
        assertEquals(
            MoneyParseResult.Success(1_800_000L),
            MoneyParser.parse("1 800 000", Currency.UZS),
        )
    }

    @Test
    fun `parses amounts with dots as grouping separators`() {
        assertEquals(
            MoneyParseResult.Success(1_500_000L),
            MoneyParser.parse("1.500.000", Currency.UZS),
        )
    }

    @Test
    fun `parses amounts with commas as grouping separators`() {
        assertEquals(
            MoneyParseResult.Success(1_500_000L),
            MoneyParser.parse("1,500,000", Currency.UZS),
        )
    }

    @Test
    fun `parses decimal amounts for two digit currencies`() {
        assertEquals(
            MoneyParseResult.Success(1_234L),
            MoneyParser.parse("12.34", Currency.USD),
        )
        assertEquals(
            MoneyParseResult.Success(1_234L),
            MoneyParser.parse("12,34", Currency.USD),
        )
        assertEquals(
            MoneyParseResult.Success(150_000L),
            MoneyParser.parse("1500.00", Currency.USD),
        )
    }

    @Test
    fun `rejects empty input`() {
        assertEquals(
            MoneyParseResult.Failure(MoneyParseError.EMPTY),
            MoneyParser.parse("", Currency.UZS),
        )
        assertEquals(
            MoneyParseResult.Failure(MoneyParseError.EMPTY),
            MoneyParser.parse("   ", Currency.UZS),
        )
    }

    @Test
    fun `rejects values that are not numbers`() {
        assertEquals(
            MoneyParseResult.Failure(MoneyParseError.NOT_A_NUMBER),
            MoneyParser.parse("abc", Currency.UZS),
        )
        assertEquals(
            MoneyParseResult.Failure(MoneyParseError.NOT_A_NUMBER),
            MoneyParser.parse("-100", Currency.UZS),
        )
    }

    @Test
    fun `rejects zero and negative amounts`() {
        assertEquals(
            MoneyParseResult.Failure(MoneyParseError.NOT_POSITIVE),
            MoneyParser.parse("0", Currency.UZS),
        )
    }

    @Test
    fun `rejects more decimals than the currency supports`() {
        assertEquals(
            MoneyParseResult.Failure(MoneyParseError.TOO_MANY_DECIMALS),
            MoneyParser.parse("10.999", Currency.USD),
        )
        assertEquals(
            MoneyParseResult.Failure(MoneyParseError.TOO_MANY_DECIMALS),
            MoneyParser.parse("10.5", Currency.UZS),
        )
    }

    @Test
    fun `rejects amounts that do not fit into long`() {
        assertEquals(
            MoneyParseResult.Failure(MoneyParseError.TOO_LARGE),
            MoneyParser.parse("99999999999999999999", Currency.USD),
        )
    }

    @Test
    fun `converts minor units back to a plain decimal string`() {
        assertEquals("1800000", MoneyParser.toMajorString(1_800_000L, Currency.UZS))
        assertEquals("12.34", MoneyParser.toMajorString(1_234L, Currency.USD))
        assertEquals("15", MoneyParser.toMajorString(1_500L, Currency.USD))
    }

    @Test
    fun `round trips every supported currency`() {
        for (currency in Currency.supported) {
            val parsed = MoneyParser.parse("100", currency)
            assertEquals(MoneyParseResult.Success(100L * currency.minorUnitFactor), parsed)
        }
    }
}
