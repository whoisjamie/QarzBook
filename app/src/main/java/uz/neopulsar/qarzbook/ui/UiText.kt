package uz.neopulsar.qarzbook.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.debt.DebtValidationError
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.money.MoneyParseError
import uz.neopulsar.qarzbook.domain.repository.LedgerError

/**
 * A piece of text that is either a localized resource or a runtime value.
 *
 * View models never produce user visible strings directly – they return [UiText] so the
 * presentation layer can resolve them in the currently selected language.
 */
sealed interface UiText {

    data class Resource(@param:StringRes val id: Int, val args: List<Any> = emptyList()) : UiText

    data class Quantity(@param:androidx.annotation.PluralsRes val id: Int, val count: Int) : UiText

    data class Dynamic(val value: String) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Resource -> stringResource(id, *args.toTypedArray())
    is UiText.Dynamic -> value
    is UiText.Quantity -> androidx.compose.ui.res.pluralStringResource(id, count, count)
}

/** Maps a validation error to a localized message. */
fun DebtValidationError.toUiText(currency: Currency): UiText = when (this) {
    DebtValidationError.PERSON_NAME_BLANK -> UiText.Resource(R.string.error_name_required)
    DebtValidationError.AMOUNT_NOT_POSITIVE -> UiText.Resource(R.string.error_amount_not_positive)
    DebtValidationError.AMOUNT_TOO_LARGE -> UiText.Resource(R.string.error_amount_too_large)
    DebtValidationError.REPAYMENT_EXCEEDS_OUTSTANDING ->
        UiText.Resource(R.string.error_repayment_exceeds)

    DebtValidationError.PRINCIPAL_BELOW_REPAID_TOTAL ->
        UiText.Resource(R.string.error_principal_below_repaid)

    DebtValidationError.CURRENCY_CHANGE_NOT_ALLOWED ->
        UiText.Resource(R.string.error_currency_change)

    DebtValidationError.PAYMENT_DATE_INVALID -> UiText.Resource(R.string.error_payment_date)

    DebtValidationError.DUE_DATE_BEFORE_CREATION ->
        UiText.Resource(R.string.error_due_before_creation)
}

/** Maps a parsing error to a localized message. */
fun MoneyParseError.toUiText(currency: Currency): UiText = when (this) {
    MoneyParseError.EMPTY -> UiText.Resource(R.string.error_empty_input)
    MoneyParseError.NOT_A_NUMBER -> UiText.Resource(R.string.error_not_a_number)
    MoneyParseError.TOO_MANY_DECIMALS ->
        UiText.Resource(R.string.error_too_many_decimals, listOf(currency.fractionDigits))

    MoneyParseError.NOT_POSITIVE -> UiText.Resource(R.string.error_amount_not_positive)
    MoneyParseError.TOO_LARGE -> UiText.Resource(R.string.error_amount_too_large)
}

/** Maps a repository error to a localized message. */
fun LedgerError.toUiText(currency: Currency = Currency.default): UiText = when (this) {
    LedgerError.NotFound -> UiText.Resource(R.string.error_not_found)
    is LedgerError.Validation -> error.toUiText(currency)
    is LedgerError.PersonHasDebts ->
        UiText.Quantity(R.plurals.error_person_has_debts, debtCount)

    is LedgerError.Storage -> UiText.Resource(R.string.error_generic)
}
