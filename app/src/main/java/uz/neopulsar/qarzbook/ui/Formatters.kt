package uz.neopulsar.qarzbook.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.money.MoneyFormatter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** The locale currently used by the app. */
@Composable
fun currentLocale(): Locale {
    val configuration = LocalConfiguration.current
    return configuration.locales[0]
}

/** Formats a money amount with the localized currency label. */
@Composable
fun formatMoney(minor: Long, currency: Currency): String {
    val uzsLabel = stringResource(R.string.currency_uzs)
    return MoneyFormatter.format(minor, currency, currentLocale(), uzsLabel)
}

/** Formats a money amount without the currency label. */
@Composable
fun formatAmountOnly(minor: Long, currency: Currency): String =
    MoneyFormatter.formatAmountOnly(minor, currency, currentLocale())

/** Formats a date in a locale aware, medium length form. */
@Composable
fun formatDate(date: LocalDate): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(currentLocale())
        .format(date)

/** Localized short name of a currency, e.g. `soʻm`, `$` or `€`. */
@Composable
fun currencyLabel(currency: Currency): String = when (currency) {
    Currency.UZS -> stringResource(R.string.currency_uzs)
    Currency.USD -> stringResource(R.string.currency_usd)
    Currency.EUR -> stringResource(R.string.currency_eur)
}
