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
import uz.neopulsar.qarzbook.domain.debt.RepaymentProgress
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
    val repaymentAmount: String = "",
    val repaymentDate: LocalDate = LocalDate.now(),
    val repaymentNote: String = "",
    val isSaving: Boolean = false,
    val previewRemaining: Long? = null,
    val editingRepaymentId: Long? = null,
    val availableForPayment: Long = 0L,
    val deleted: Boolean = false,
)

@HiltViewModel
class DebtDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val debtRepository: DebtRepository,
    personRepository: PersonRepository,
    preferencesRepository: PreferencesRepository,
    private val clock: Clock,
    dates: uz.neopulsar.qarzbook.core.time.DateProvider,
) : ViewModel() {

    private val debtId: Long = savedStateHandle.get<Long>(Destinations.ARG_DEBT_ID) ?: 0L

    private val transient = MutableStateFlow(TransientState(
        editingRepaymentId = savedStateHandle["payment_edit_id"],
        showRepaymentSheet = savedStateHandle["payment_open"] ?: false,
        repaymentAmount = savedStateHandle["payment_amount"] ?: "",
        repaymentDate = savedStateHandle.get<Long>("payment_date")?.let(LocalDate::ofEpochDay) ?: LocalDate.now(clock),
        repaymentNote = savedStateHandle["payment_note"] ?: "",
    ))

    val state: StateFlow<DebtDetailUiState> = combine(
        debtRepository.observeDebt(debtId),
        personRepository.observePeople(),
        preferencesRepository.preferences,
        transient,
        dates.today,
    ) { debt, people, preferences, local, today ->
        val owner = debt?.let { found -> people.firstOrNull { it.id == found.personId } }
        val outstanding = debt?.let { DebtCalculator.outstandingMinor(it) } ?: 0L
        val available = Math.addExact(outstanding, debt?.repayments?.firstOrNull { it.id == local.editingRepaymentId }?.amountMinor ?: 0L)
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
            repaymentCount = debt?.repayments.orEmpty().size,
            status = status,
            dueSoon = dueSoon,
            repayments = debt?.repayments.orEmpty(),
            showRepaymentSheet = local.showRepaymentSheet,
            amountError = local.amountError,
            generalError = local.generalError,
            editingRepaymentId = local.editingRepaymentId,
            availableForPayment = available,
            repaymentAmount = local.repaymentAmount,
            repaymentDate = local.repaymentDate,
            repaymentNote = local.repaymentNote,
            isSaving = local.isSaving,
            previewRemaining = (MoneyParser.parse(local.repaymentAmount, debt?.currency ?: Currency.default) as? MoneyParseResult.Success)
                ?.minor?.takeIf { it <= available }?.let { available - it },
            deleted = local.deleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DebtDetailUiState(),
    )

    private data class TransientState(
        val editingRepaymentId: Long? = null,
        val showRepaymentSheet: Boolean = false,
        val amountError: UiText? = null,
        val generalError: UiText? = null,
        val repaymentAmount: String = "",
        val repaymentDate: LocalDate = LocalDate.now(),
        val repaymentNote: String = "",
        val isSaving: Boolean = false,
        val deleted: Boolean = false,
    )

    fun openRepaymentSheet() {
        savedStateHandle["payment_open"] = true
        savedStateHandle["payment_edit_id"] = null
        savedStateHandle["payment_amount"] = ""
        savedStateHandle["payment_note"] = ""
        savedStateHandle["payment_date"] = LocalDate.now(clock).toEpochDay()
        transient.update { it.copy(showRepaymentSheet = true, editingRepaymentId = null, repaymentAmount = "", repaymentNote = "", repaymentDate = LocalDate.now(clock), amountError = null, generalError = null) }
    }

    fun editRepayment(payment: Repayment) {
        savedStateHandle["payment_open"] = true
        savedStateHandle["payment_edit_id"] = payment.id
        setRepaymentAmount(MoneyParser.toMajorString(payment.amountMinor, state.value.currency))
        setRepaymentDate(payment.paidOn)
        setRepaymentNote(payment.note.orEmpty())
        transient.update { it.copy(showRepaymentSheet = true, editingRepaymentId = payment.id, amountError = null, generalError = null) }
    }

    fun closeRepaymentSheet() {
        if (transient.value.isSaving) return
        savedStateHandle["payment_open"] = false
        transient.update { it.copy(showRepaymentSheet = false, amountError = null) }
    }

    fun setRepaymentAmount(value: String) {
        savedStateHandle["payment_amount"] = value
        transient.update { it.copy(repaymentAmount = value, amountError = null) }
    }
    fun setRepaymentDate(value: LocalDate?) {
        if (value == null) return
        savedStateHandle["payment_date"] = value.toEpochDay()
        transient.update { it.copy(repaymentDate = value) }
    }
    fun setRepaymentNote(value: String) {
        savedStateHandle["payment_note"] = value
        transient.update { it.copy(repaymentNote = value) }
    }
    fun choosePortion(percent: Int) {
        setRepaymentAmount(MoneyParser.toMajorString(RepaymentProgress.portion(state.value.availableForPayment, percent), state.value.currency))
    }
    fun submitRepayment() {
        val draft = transient.value
        addRepayment(draft.repaymentAmount, draft.repaymentDate, draft.repaymentNote) {}
    }

    fun clearError() {
        transient.update { it.copy(generalError = null) }
    }

    /**
     * Records a repayment. The amount is parsed exactly; an amount that exceeds the remaining
     * balance is rejected by the repository.
     */
    fun addRepayment(amountInput: String, paidOn: LocalDate, note: String, onSuccess: () -> Unit) {
        if (transient.value.isSaving) return
        val current = state.value
        val parsed = MoneyParser.parse(amountInput, current.currency)
        val amountMinor = when (parsed) {
            is MoneyParseResult.Success -> parsed.minor
            is MoneyParseResult.Failure -> {
                transient.update { it.copy(amountError = parsed.error.toUiText(current.currency)) }
                return
            }
        }
        transient.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val editId = transient.value.editingRepaymentId
                if (editId != null) debtRepository.updateRepayment(editId, amountMinor, paidOn, note.trim().takeIf(String::isNotEmpty))
                else debtRepository.addRepayment(
                    debtId = debtId,
                    amountMinor = amountMinor,
                    paidOn = paidOn,
                    note = note.trim().takeIf(String::isNotEmpty),
                )
                savedStateHandle["payment_edit_id"] = null
                savedStateHandle["payment_open"] = false
                savedStateHandle["payment_amount"] = ""
                savedStateHandle["payment_note"] = ""
                transient.update { it.copy(showRepaymentSheet = false, repaymentAmount = "", repaymentNote = "", amountError = null, generalError = null) }
                onSuccess()
            } catch (error: InvalidDebtOperation) {
                transient.update { it.copy(amountError = error.error.toUiText(current.currency)) }
            } catch (_: RecordNotFound) {
                transient.update { it.copy(generalError = UiText.Resource(R.string.error_not_found)) }
            } catch (_: Exception) {
                transient.update { it.copy(generalError = UiText.Resource(R.string.error_generic)) }
            } finally {
                transient.update { it.copy(isSaving = false) }
            }
        }
    }

    /** Settles the debt by recording the full remaining amount as a payment. */
    fun settleDebt() {
        if (transient.value.isSaving) return
        transient.update { it.copy(isSaving = true) }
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
            } finally {
                transient.update { it.copy(isSaving = false) }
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
