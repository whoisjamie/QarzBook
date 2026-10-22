package uz.neopulsar.qarzbook.domain.money

import uz.neopulsar.qarzbook.domain.model.Currency
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/**
 * Locale aware rendering of money amounts.
 *
 * Amounts are formatted from exact integer minor units, never from floating point values, so no
 * rounding artefacts can leak into the UI. The currency label is passed in by the caller so it can
 * be localized (for example Uzbek Latin `soʻm`).
 */
object MoneyFormatter {

    const val DEFAULT_UZS_LABEL: String = "so\u02BBm"

    /**
     * Formats [minor] units of [currency] for [locale].
     *
     * UZS is rendered as `1 800 000 soʻm`, USD as `$120.00`, EUR as `€150.00`.
     */
    fun format(
        minor: Long,
        currency: Currency,
        locale: Locale = Locale.getDefault(),
        uzsLabel: String = DEFAULT_UZS_LABEL,
    ): String {
        val value = BigDecimal.valueOf(minor, currency.fractionDigits)
        val number = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = currency.fractionDigits
            maximumFractionDigits = currency.fractionDigits
            isGroupingUsed = true
        }.format(value)

        return when (currency) {
            Currency.UZS -> "$number $uzsLabel"
            Currency.USD -> "$$number"
            Currency.EUR -> "\u20AC$number"
        }
    }

    /**
     * Formats [minor] units without the currency label. Used for inputs and charts where the
     * currency is already stated by the surrounding UI.
     */
    fun formatAmountOnly(
        minor: Long,
        currency: Currency,
        locale: Locale = Locale.getDefault(),
    ): String {
        val value = BigDecimal.valueOf(minor, currency.fractionDigits)
        return NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = currency.fractionDigits
            maximumFractionDigits = currency.fractionDigits
            isGroupingUsed = true
        }.format(value)
    }
}
