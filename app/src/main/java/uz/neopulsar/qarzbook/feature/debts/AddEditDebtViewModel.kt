package uz.neopulsar.qarzbook.feature.debts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.data.prefs.PreferencesRepository
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.Debt
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.money.MoneyParseResult
import uz.neopulsar.qarzbook.domain.money.MoneyParser
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.InvalidDebtOperation
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import uz.neopulsar.qarzbook.domain.repository.RecordNotFound
import uz.neopulsar.qarzbook.ui.UiText
import uz.neopulsar.qarzbook.ui.toUiText
import uz.neopulsar.qarzbook.navigation.Destinations
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class AddEditDebtUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val direction: DebtDirection = DebtDirection.LENT,
    val currency: Currency = Currency.default,
    val amountInput: String = "",
    val personId: Long? = null,
    val people: List<Person> = emptyList(),
    val dueOn: LocalDate? = null,
    val note: String = "",
    val createdOn: LocalDate? = null,
    val amountError: UiText? = null,
    val personError: UiText? = null,
    val generalError: UiText? = null,
    val saved: Boolean = false,
    val currencyLocked: Boolean = false,
) {
    val selectedPerson: Person? get() = people.firstOrNull { it.id == personId }
}

@HiltViewModel
class AddEditDebtViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val debtRepository: DebtRepository,
    private val personRepository: PersonRepository,
    private val preferencesRepository: PreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val debtId: Long? = savedStateHandle.get<Long>(Destinations.ARG_DEBT_ID)
        ?.takeIf { it > 0L }

    private val _state = MutableStateFlow(AddEditDebtUiState(isEditing = debtId != null))
    val state: StateFlow<AddEditDebtUiState> = _state.asStateFlow()

    private var loadedDebt: Debt? = null

    init {
        viewModelScope.launch {
            personRepository.observePeople().collect { list ->
                _state.update { current ->
                    current.copy(
                        people = list,
                        personId = current.personId ?: list.firstOrNull()?.id,
                    )
                }
            }
        }
        viewModelScope.launch {
            preferencesRepository.preferences
                .map { it.defaultCurrency }
                .distinctUntilChanged()
                .collect { currency ->
                    if (debtId == null) {
                        _state.update { current -> current.copy(currency = currency) }
                    }
                }
        }
        loadDebt()
    }

    private fun loadDebt() {
        viewModelScope.launch {
            val debt = debtId?.let { debtRepository.getDebt(it) }
            loadedDebt = debt
            _state.update { current ->
                if (debt == null) {
                    current.copy(isLoading = false)
                } else {
                    current.copy(
                        isLoading = false,
                        isEditing = true,
                        direction = debt.direction,
                        currency = debt.currency,
                        amountInput = MoneyParser.toMajorString(debt.principalMinor, debt.currency),
                        personId = debt.personId,
                        dueOn = debt.dueOn,
                        note = debt.note.orEmpty(),
                        createdOn = debt.createdOn,
                        currencyLocked = debt.repayments.isNotEmpty(),
                    )
                }
            }
        }
    }

    fun setDirection(direction: DebtDirection) {
        _state.update { it.copy(direction = direction, generalError = null) }
    }

    fun setCurrency(currency: Currency) {
        if (_state.value.currencyLocked) return
        _state.update { it.copy(currency = currency, amountError = null) }
    }

    fun setAmount(value: String) {
        _state.update { it.copy(amountInput = value, amountError = null) }
    }

    fun selectPerson(person: Person) {
        _state.update { it.copy(personId = person.id, personError = null) }
    }

    fun setDueDate(date: LocalDate?) {
        _state.update { it.copy(dueOn = date) }
    }

    fun setNote(value: String) {
        _state.update { it.copy(note = value) }
    }

    fun clearGeneralError() {
        _state.update { it.copy(generalError = null) }
    }

    /** Creates a person on the fly and selects it. */
    fun createPerson(name: String, onCreated: (Person) -> Unit) {
        viewModelScope.launch {
            try {
                val id = personRepository.upsertPerson(Person(name = name.trim()))
                val created = personRepository.getPerson(id)
                if (created != null) {
                    selectPerson(created)
                    onCreated(created)
                }
            } catch (error: InvalidDebtOperation) {
                _state.update {
                    it.copy(generalError = error.error.toUiText(_state.value.currency))
                }
            } catch (_: Exception) {
                _state.update { it.copy(generalError = UiText.Resource(R.string.error_generic)) }
            }
        }
    }

    fun save() {
        val current = _state.value
        if (current.isSaving) return

        val parsed = MoneyParser.parse(current.amountInput, current.currency)
        val amountMinor = when (parsed) {
            is MoneyParseResult.Success -> parsed.minor
            is MoneyParseResult.Failure -> {
                _state.update {
                    it.copy(amountError = parsed.error.toUiText(current.currency))
                }
                return
            }
        }
        val personId = current.personId
        if (personId == null) {
            _state.update { it.copy(personError = UiText.Resource(R.string.error_name_required)) }
            return
        }

        _state.update { it.copy(isSaving = true, generalError = null) }
        viewModelScope.launch {
            try {
                val today = LocalDate.now(clock)
                if (current.isEditing && debtId != null) {
                    debtRepository.updateDebt(
                        debtId = debtId,
                        direction = current.direction,
                        currency = current.currency,
                        principalMinor = amountMinor,
                        dueOn = current.dueOn,
                        note = current.note.trim().takeIf(String::isNotEmpty),
                    )
                } else {
                    debtRepository.createDebt(
                        personId = personId,
                        direction = current.direction,
                        currency = current.currency,
                        principalMinor = amountMinor,
                        createdOn = current.createdOn ?: today,
                        dueOn = current.dueOn,
                        note = current.note.trim().takeIf(String::isNotEmpty),
                    )
                }
                _state.update { it.copy(isSaving = false, saved = true) }
            } catch (error: InvalidDebtOperation) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        generalError = error.error.toUiText(current.currency),
                    )
                }
            } catch (_: RecordNotFound) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        generalError = UiText.Resource(R.string.error_not_found),
                    )
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        generalError = UiText.Resource(R.string.error_generic),
                    )
                }
            }
        }
    }
}
