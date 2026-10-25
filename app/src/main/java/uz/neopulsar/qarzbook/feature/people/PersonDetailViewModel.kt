package uz.neopulsar.qarzbook.feature.people

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.repository.DebtRepository
import uz.neopulsar.qarzbook.domain.repository.InvalidDebtOperation
import uz.neopulsar.qarzbook.domain.repository.PersonHasDebts
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import uz.neopulsar.qarzbook.domain.repository.RecordNotFound
import uz.neopulsar.qarzbook.navigation.Destinations
import uz.neopulsar.qarzbook.ui.UiText
import uz.neopulsar.qarzbook.ui.model.DebtItem
import uz.neopulsar.qarzbook.ui.model.toItems
import uz.neopulsar.qarzbook.ui.toUiText
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class PersonDetailUiState(
    val isLoading: Boolean = true,
    val person: Person? = null,
    val debts: List<DebtItem> = emptyList(),
    val balances: List<CurrencyBalance> = emptyList(),
    val showDeleteDialog: Boolean = false,
    val generalError: UiText? = null,
    val deleted: Boolean = false,
)

@HiltViewModel
class PersonDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val personRepository: PersonRepository,
    debtRepository: DebtRepository,
    preferencesRepository: uz.neopulsar.qarzbook.data.prefs.PreferencesRepository,
    private val clock: Clock,
    dates: uz.neopulsar.qarzbook.core.time.DateProvider,
) : ViewModel() {

    private val personId: Long = savedStateHandle.get<Long>(Destinations.ARG_PERSON_ID) ?: 0L

    private val transient = MutableStateFlow(TransientState())

    val state: StateFlow<PersonDetailUiState> = combine(
        personRepository.observePerson(personId),
        debtRepository.observeDebts(),
        transient,
        dates.today,
        preferencesRepository.preferences,
    ) { person, debts, local, today, preferences ->
        val personDebts = debts.filter { it.personId == personId }
        val items = personDebts.toItems(
            people = mapOf(personId to (person ?: Person(id = personId, name = ""))),
            today = today,
            dueSoonDays = preferences.dueSoonDays,
        )

        PersonDetailUiState(
            isLoading = false,
            person = person,
            debts = items,
            balances = buildBalances(personDebts),
            showDeleteDialog = local.showDeleteDialog,
            generalError = local.generalError,
            deleted = local.deleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PersonDetailUiState(),
    )

    private data class TransientState(
        val showDeleteDialog: Boolean = false,
        val generalError: UiText? = null,
        val deleted: Boolean = false,
    )

    fun requestDelete() {
        transient.value = transient.value.copy(showDeleteDialog = true)
    }

    fun dismissDelete() {
        transient.value = transient.value.copy(showDeleteDialog = false)
    }

    fun clearError() {
        transient.value = transient.value.copy(generalError = null)
    }

    /**
     * Deletes the person. The debts of the person are deleted together with it, but only after the
     * user confirmed the dialog that states it explicitly.
     */
    fun deletePerson(deleteDebts: Boolean) {
        viewModelScope.launch {
            try {
                personRepository.deletePerson(personId, deleteDebts)
                transient.value = transient.value.copy(showDeleteDialog = false, deleted = true)
            } catch (error: PersonHasDebts) {
                transient.value = transient.value.copy(
                    showDeleteDialog = false,
                    generalError = UiText.Quantity(R.plurals.error_person_has_debts, error.debtCount),
                )
            } catch (error: InvalidDebtOperation) {
                transient.value = transient.value.copy(
                    showDeleteDialog = false,
                    generalError = error.error.toUiText(Currency.default),
                )
            } catch (_: RecordNotFound) {
                transient.value = transient.value.copy(
                    showDeleteDialog = false,
                    generalError = UiText.Resource(R.string.error_not_found),
                )
            } catch (_: Exception) {
                transient.value = transient.value.copy(
                    showDeleteDialog = false,
                    generalError = UiText.Resource(R.string.error_generic),
                )
            }
        }
    }

    private fun buildBalances(
        debts: List<uz.neopulsar.qarzbook.domain.model.Debt>,
    ): List<CurrencyBalance> {
        val balances = LinkedHashMap<Currency, CurrencyBalance>()
        for (debt in debts) {
            val outstanding = uz.neopulsar.qarzbook.domain.debt.DebtCalculator
                .outstandingMinor(debt)
            val current = balances[debt.currency] ?: CurrencyBalance(debt.currency)
            balances[debt.currency] = when (debt.direction) {
                DebtDirection.LENT -> current.copy(lentMinor = current.lentMinor + outstanding)
                DebtDirection.BORROWED -> current.copy(borrowedMinor = current.borrowedMinor + outstanding)
            }
        }
        return balances.values.filter { it.lentMinor > 0L || it.borrowedMinor > 0L }
    }
}
