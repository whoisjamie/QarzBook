package uz.neopulsar.qarzbook.domain.money

import uz.neopulsar.qarzbook.domain.model.Currency

/** Reason why a user supplied amount could not be parsed. */
enum class MoneyParseError {
    EMPTY,
    NOT_A_NUMBER,
    TOO_MANY_DECIMALS,
    NOT_POSITIVE,
    TOO_LARGE,
}

sealed interface MoneyParseResult {
    data class Success(val minor: Long) : MoneyParseResult
    data class Failure(val error: MoneyParseError) : MoneyParseResult
}

/**
 * Exact, locale tolerant parsing of a money amount into integer minor units.
 *
 * The parser never uses floating point arithmetic: the input is normalized to a plain decimal
 * string and converted with [java.math.BigDecimal] using `RoundingMode.UNNECESSARY`, so any value
 * that cannot be represented exactly in the currency scale is rejected instead of silently rounded.
 */
object MoneyParser {

    private val groupingCharacters = setOf(' ', '\u00A0', '\u202F', '\u2009', '\'', '\u2019', '_')

    /**
     * Parses [rawInput] into minor units of [currency].
     *
     * Accepted separators: `.` (decimal), `,` (decimal or grouping), space/`'` (grouping).
     * A single dot/comma is decimal; repeated separators must form valid three-digit groups.
     * Use spaces for unambiguous grouping (for example 1 500).
     */
    fun parse(rawInput: String, currency: Currency): MoneyParseResult {
        val input = rawInput.trim()
        if (input.isEmpty()) return MoneyParseResult.Failure(MoneyParseError.EMPTY)

        val normalized = normalize(input)
        if (normalized.isEmpty()) return MoneyParseResult.Failure(MoneyParseError.EMPTY)
        if (!DECIMAL_PATTERN.matches(normalized)) {
            return MoneyParseResult.Failure(MoneyParseError.NOT_A_NUMBER)
        }

        val value = try {
            java.math.BigDecimal(normalized)
        } catch (_: NumberFormatException) {
            return MoneyParseResult.Failure(MoneyParseError.NOT_A_NUMBER)
        }

        if (value.signum() <= 0) return MoneyParseResult.Failure(MoneyParseError.NOT_POSITIVE)

        val scale = value.scale()
        if (scale > currency.fractionDigits) {
            return MoneyParseResult.Failure(MoneyParseError.TOO_MANY_DECIMALS)
        }

        val minor = try {
            value.setScale(currency.fractionDigits, java.math.RoundingMode.UNNECESSARY)
                .movePointRight(currency.fractionDigits)
                .longValueExact()
        } catch (_: ArithmeticException) {
            return MoneyParseResult.Failure(MoneyParseError.TOO_LARGE)
        }

        if (minor <= 0L) return MoneyParseResult.Failure(MoneyParseError.NOT_POSITIVE)
        return MoneyParseResult.Success(minor)
    }

    /** Converts minor units back into a plain decimal string, e.g. `1800000` -> `1800000`. */
    fun toMajorString(minor: Long, currency: Currency): String {
        val value = java.math.BigDecimal.valueOf(minor, currency.fractionDigits)
        return value.stripTrailingZeros().toPlainString()
    }

    /**
     * Removes grouping separators and rewrites the decimal separator to `.`.
     */
    private fun normalize(input: String): String {
        val builder = StringBuilder(input.length)
        for (char in input) {
            if (char in groupingCharacters) continue
            builder.append(char)
        }
        var text = builder.toString()
        if (text.isEmpty()) return ""

        val dots = text.count { it == '.' }
        val commas = text.count { it == ',' }
        if (dots == 0 && commas == 0) return text
        if (dots > 0 && commas > 0) {
            val decimal = if (text.lastIndexOf('.') > text.lastIndexOf(',')) '.' else ','
            val grouping = if (decimal == '.') ',' else '.'
            val pieces = text.split(decimal)
            if (pieces.size != 2 || !validGrouping(pieces[0], grouping) || pieces[1].any { !it.isDigit() }) return "invalid"
            return pieces[0].replace(grouping.toString(), "") + "." + pieces[1]
        }
        val separator = if (dots > 0) '.' else ','
        if (dots + commas > 1) {
            if (!validGrouping(text, separator)) return "invalid"
            return text.replace(separator.toString(), "")
        }
        // A single separator is decimal. This avoids guessing whether 10.999 means 10999.
        return text.replace(',', '.')
    }

    private fun validGrouping(value: String, separator: Char): Boolean {
        val groups = value.split(separator)
        return groups.size > 1 && groups.first().length in 1..3 && groups.first().all(Char::isDigit) &&
            groups.drop(1).all { it.length == 3 && it.all(Char::isDigit) }
    }

    private val DECIMAL_PATTERN = Regex("^[0-9]+(\\.[0-9]+)?$")
}
