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
import kotlinx.coroutines.flow.first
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
    val savedDebtId: Long? = null,
    val currencyLocked: Boolean = false,
) {
    val selectedPerson: Person? get() = people.firstOrNull { it.id == personId }
}

@HiltViewModel
class AddEditDebtViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val debtRepository: DebtRepository,
    private val personRepository: PersonRepository,
    private val preferencesRepository: PreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val debtId: Long? = savedStateHandle.get<Long>(Destinations.ARG_DEBT_ID)
        ?.takeIf { it > 0L }

    private val _state = MutableStateFlow(AddEditDebtUiState(
        isEditing = debtId != null,
        direction = runCatching { DebtDirection.valueOf(savedStateHandle.get<String>("draft_direction") ?: savedStateHandle.get<String>(Destinations.ARG_DIRECTION) ?: "LENT") }.getOrDefault(DebtDirection.LENT),
        amountInput = savedStateHandle["draft_amount"] ?: "",
        personId = savedStateHandle.get<Long>("draft_person") ?: savedStateHandle.get<Long>(Destinations.ARG_PERSON_ID)?.takeIf { it > 0 },
        currency = savedStateHandle.get<String>("draft_currency")?.let(Currency::fromCode) ?: Currency.default,
        note = savedStateHandle["draft_note"] ?: "",
        dueOn = savedStateHandle.get<Long>("draft_due")?.let(LocalDate::ofEpochDay),
        createdOn = savedStateHandle.get<Long>("draft_created")?.let(LocalDate::ofEpochDay),
    ))
    val state: StateFlow<AddEditDebtUiState> = _state.asStateFlow()

    private var loadedDebt: Debt? = null

    init {
        viewModelScope.launch {
            personRepository.observePeople().collect { list ->
                _state.update { current ->
                    current.copy(
                        people = list,
                        personId = current.personId,
                    )
                }
            }
        }
        viewModelScope.launch {
            val currency = preferencesRepository.preferences.first().defaultCurrency
            if (debtId == null && !savedStateHandle.contains("draft_currency")) {
                _state.update { it.copy(currency = currency) }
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
                    current.copy(isLoading = false, createdOn = current.createdOn ?: LocalDate.now(clock),
                        generalError = if (debtId != null) UiText.Resource(R.string.error_not_found) else null)
                } else {
                    current.copy(
                        isLoading = false,
                        isEditing = true,
                        direction = if (savedStateHandle.contains("draft_direction")) current.direction else debt.direction,
                        currency = if (savedStateHandle.contains("draft_currency") && debt.repayments.isEmpty()) current.currency else debt.currency,
                        amountInput = if (savedStateHandle.contains("draft_amount")) current.amountInput else MoneyParser.toMajorString(debt.principalMinor, debt.currency),
                        personId = debt.personId,
                        dueOn = if (savedStateHandle.contains("draft_due_set")) current.dueOn else debt.dueOn,
                        note = if (savedStateHandle.contains("draft_note")) current.note else debt.note.orEmpty(),
                        createdOn = debt.createdOn,
                        currencyLocked = debt.repayments.isNotEmpty(),
                    )
                }
            }
        }
    }

    fun setDirection(direction: DebtDirection) {
        savedStateHandle["draft_direction"] = direction.name
        _state.update { it.copy(direction = direction, generalError = null) }
    }

    fun setCurrency(currency: Currency) {
        if (_state.value.currencyLocked) return
        savedStateHandle["draft_currency"] = currency.code
        _state.update { it.copy(currency = currency, amountError = null) }
    }

    fun setAmount(value: String) {
        savedStateHandle["draft_amount"] = value
        _state.update { it.copy(amountInput = value, amountError = null) }
    }

    fun selectPerson(person: Person) {
        savedStateHandle["draft_person"] = person.id
        _state.update { it.copy(personId = person.id, personError = null) }
    }

    fun setDueDate(date: LocalDate?) {
        savedStateHandle["draft_due_set"] = true; savedStateHandle["draft_due"] = date?.toEpochDay()
        _state.update { it.copy(dueOn = date) }
    }

    fun setNote(value: String) {
        savedStateHandle["draft_note"] = value
        _state.update { it.copy(note = value) }
    }

    fun setCreatedDate(date: LocalDate?) {
        if (debtId != null || date == null) return
        savedStateHandle["draft_created"] = date.toEpochDay()
        _state.update { it.copy(createdOn = date) }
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
        if (current.isSaving || current.isLoading || (debtId != null && loadedDebt == null)) return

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
                val savedId = if (current.isEditing && debtId != null) {
                    debtRepository.updateDebt(
                        debtId = debtId,
                        direction = current.direction,
                        currency = current.currency,
                        principalMinor = amountMinor,
                        dueOn = current.dueOn,
                        note = current.note.trim().takeIf(String::isNotEmpty),
                    )
                    debtId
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
                _state.update { it.copy(isSaving = false, saved = true, savedDebtId = savedId) }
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
