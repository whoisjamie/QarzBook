package uz.neopulsar.qarzbook.feature.debts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.domain.debt.DebtCalculator
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtStatus
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.model.Repayment
import uz.neopulsar.qarzbook.domain.money.MoneyParseResult
import uz.neopulsar.qarzbook.domain.money.MoneyParser
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.InvalidDebtOperation
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import uz.neopulsar.qarzbook.domain.repository.RecordNotFound
import uz.neopulsar.qarzbook.navigation.Destinations
import uz.neopulsar.qarzbook.ui.UiText
import uz.neopulsar.qarzbook.ui.toUiText
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class DebtDetailUiState(
    val isLoading: Boolean = true,
    val debt: Debt? = null,
    val personName: String = "",
    val currency: Currency = Currency.default,
    val outstandingMinor: Long = 0L,
    val repaidMinor: Long = 0L,
    val principalMinor: Long = 0L,
    val repaymentCount: Int = 0,
    val status: DebtStatus = DebtStatus.ACTIVE,
    val dueSoon: Boolean = false,
    val repayments: List<Repayment> = emptyList(),
    val showRepaymentSheet: Boolean = false,
    val amountError: UiText? = null,
    val generalError: UiText? = null,
    val deleted: Boolean = false,
)

@HiltViewModel
class DebtDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val debtRepository: DebtRepository,
    personRepository: PersonRepository,
    preferencesRepository: PreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val debtId: Long = savedStateHandle.get<Long>(Destinations.ARG_DEBT_ID) ?: 0L

    private val transient = MutableStateFlow(TransientState())

    val state: StateFlow<DebtDetailUiState> = combine(
        debtRepository.observeDebt(debtId),
        personRepository.observePeople(),
        preferencesRepository.preferences,
        transient,
    ) { debt, people, preferences, local ->
        val today = LocalDate.now(clock)
        val owner = debt?.let { found -> people.firstOrNull { it.id == found.personId } }
        val outstanding = debt?.let { DebtCalculator.outstandingMinor(it) } ?: 0L
        val repaid = debt?.let { DebtCalculator.repaidMinor(it) } ?: 0L
        val status = debt?.let { DebtCalculator.status(it, today) } ?: DebtStatus.ACTIVE
        val dueSoon = debt?.let {
            DebtCalculator.isDueSoon(it, today, preferences.dueSoonDays.toLong())
        } ?: false

        DebtDetailUiState(
            isLoading = false,
            debt = debt,
            personName = owner?.name.orEmpty(),
            currency = debt?.currency ?: Currency.default,
            outstandingMinor = outstanding,
            repaidMinor = repaid,
            principalMinor = debt?.principalMinor ?: 0L,
            repaymentCount = debt?.repayments.orEmpty().size ?: 0,
            status = status,
            dueSoon = dueSoon,
            repayments = debt?.repayments.orEmpty(),
            showRepaymentSheet = local.showRepaymentSheet,
            amountError = local.amountError,
            generalError = local.generalError,
            deleted = local.deleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DebtDetailUiState(),
    )

    private data class TransientState(
        val showRepaymentSheet: Boolean = false,
        val amountError: UiText? = null,
        val generalError: UiText? = null,
        val deleted: Boolean = false,
    )

    fun openRepaymentSheet() {
        transient.update { it.copy(showRepaymentSheet = true, amountError = null, generalError = null) }
    }

    fun closeRepaymentSheet() {
        transient.update { it.copy(showRepaymentSheet = false, amountError = null) }
    }

    fun clearError() {
        transient.update { it.copy(generalError = null) }
    }

    /**
     * Records a repayment. The amount is parsed exactly; an amount that exceeds the remaining
     * balance is rejected by the repository.
     */
    fun addRepayment(amountInput: String, paidOn: LocalDate, note: String, onSuccess: () -> Unit) {
        val current = state.value
        val parsed = MoneyParser.parse(amountInput, current.currency)
        val amountMinor = when (parsed) {
            is MoneyParseResult.Success -> parsed.minor
            is MoneyParseResult.Failure -> {
                transient.update { it.copy(amountError = parsed.error.toUiText(current.currency)) }
                return
            }
        }
        viewModelScope.launch {
            try {
                debtRepository.addRepayment(
                    debtId = debtId,
                    amountMinor = amountMinor,
                    paidOn = paidOn,
                    note = note.trim().takeIf(String::isNotEmpty),
                )
                transient.update {
                    it.copy(showRepaymentSheet = false, amountError = null, generalError = null)
                }
                onSuccess()
            } catch (error: InvalidDebtOperation) {
                transient.update { it.copy(amountError = error.error.toUiText(current.currency)) }
            } catch (_: RecordNotFound) {
                transient.update { it.copy(generalError = UiText.Resource(R.string.error_not_found)) }
            } catch (_: Exception) {
                transient.update { it.copy(generalError = UiText.Resource(R.string.error_generic)) }
            }
        }
    }

    /** Settles the debt by recording the full remaining amount as a payment. */
    fun settleDebt() {
        val current = state.value
        viewModelScope.launch {
            try {
                debtRepository.settleDebt(
                    debtId = debtId,
                    paidOn = LocalDate.now(clock),
                    note = null,
                )
                transient.update { it.copy(generalError = null) }
            } catch (error: InvalidDebtOperation) {
                transient.update { it.copy(generalError = error.error.toUiText(current.currency)) }
            } catch (_: Exception) {
                transient.update { it.copy(generalError = UiText.Resource(R.string.error_generic)) }
            }
        }
    }

    fun deleteRepayment(repaymentId: Long) {
        viewModelScope.launch {
            try {
                debtRepository.deleteRepayment(repaymentId)
            } catch (_: Exception) {
                transient.update { it.copy(generalError = UiText.Resource(R.string.error_generic)) }
            }
        }
    }

    fun deleteDebt() {
        viewModelScope.launch {
            try {
                debtRepository.deleteDebt(debtId)
                transient.update { it.copy(deleted = true) }
            } catch (_: Exception) {
                transient.update { it.copy(generalError = UiText.Resource(R.string.error_generic)) }
            }
        }
    }
}
