package uz.neopulsar.qarzbook.feature.people

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.Person
import uz.neopulsar.qarzbook.domain.repository.InvalidDebtOperation
import uz.neopulsar.qarzbook.domain.repository.PersonHasDebts
import uz.neopulsar.qarzbook.domain.repository.PersonRepository
import uz.neopulsar.qarzbook.domain.repository.RecordNotFound
import uz.neopulsar.qarzbook.navigation.Destinations
import uz.neopulsar.qarzbook.ui.UiText
import uz.neopulsar.qarzbook.ui.toUiText
import uz.neopulsar.qarzbook.domain.model.Currency
import javax.inject.Inject

data class AddEditPersonUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val name: String = "",
    val phone: String = "",
    val note: String = "",
    val nameError: UiText? = null,
    val generalError: UiText? = null,
    val saved: Boolean = false,
    val deleted: Boolean = false,
)

@HiltViewModel
class AddEditPersonViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val personRepository: PersonRepository,
) : ViewModel() {

    private val personId: Long? = savedStateHandle.get<Long>(Destinations.ARG_PERSON_ID)
        ?.takeIf { it > 0L }

    private val _state = MutableStateFlow(AddEditPersonUiState(isEditing = personId != null, name = savedStateHandle["draft_name"] ?: "", phone = savedStateHandle["draft_phone"] ?: "", note = savedStateHandle["draft_note"] ?: ""))
    val state: StateFlow<AddEditPersonUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val person = personId?.let { personRepository.getPerson(it) }
            _state.update { current ->
                if (person == null) {
                    current.copy(isLoading = false)
                } else {
                    current.copy(
                        isLoading = false,
                        isEditing = true,
                        name = if (savedStateHandle.contains("draft_name")) current.name else person.name,
                        phone = if (savedStateHandle.contains("draft_phone")) current.phone else person.phone.orEmpty(),
                        note = if (savedStateHandle.contains("draft_note")) current.note else person.note.orEmpty(),
                    )
                }
            }
        }
    }

    fun setName(value: String) {
        savedStateHandle["draft_name"] = value
        _state.update { it.copy(name = value, nameError = null) }
    }

    fun setPhone(value: String) {
        savedStateHandle["draft_phone"] = value
        _state.update { it.copy(phone = value) }
    }

    fun setNote(value: String) {
        savedStateHandle["draft_note"] = value
        _state.update { it.copy(note = value) }
    }

    fun clearGeneralError() {
        _state.update { it.copy(generalError = null) }
    }

    /**
     * Deletes the person together with all their debts. The screen asks for a confirmation before
     * this is called, the deletion itself is never silent.
     */
    fun delete() {
        val id = personId ?: return
        val current = _state.value
        if (current.isSaving || current.isLoading) return

        _state.update { it.copy(isSaving = true, generalError = null) }
        viewModelScope.launch {
            try {
                personRepository.deletePerson(id, deleteDebts = true)
                _state.update { it.copy(isSaving = false, deleted = true) }
            } catch (error: PersonHasDebts) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        generalError = UiText.Quantity(
                            R.plurals.error_person_has_debts,
                            error.debtCount,
                        ),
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

    fun save() {
        val current = _state.value
        if (current.isSaving || current.isLoading) return

        val name = current.name.trim()
        if (name.isEmpty()) {
            _state.update { it.copy(nameError = UiText.Resource(R.string.error_name_required)) }
            return
        }

        _state.update { it.copy(isSaving = true, generalError = null) }
        viewModelScope.launch {
            try {
                val existingId = personId
                val existing = if (current.isEditing && existingId != null) {
                    personRepository.getPerson(existingId)
                } else {
                    null
                }
                if (current.isEditing && existing == null) throw RecordNotFound("Person missing")
                personRepository.upsertPerson(
                    Person(
                        id = existing?.id ?: 0L,
                        name = name,
                        phone = current.phone.trim().takeIf(String::isNotEmpty),
                        note = current.note.trim().takeIf(String::isNotEmpty),
                        createdAt = existing?.createdAt ?: 0L,
                        updatedAt = existing?.updatedAt ?: 0L,
                    ),
                )
                _state.update { it.copy(isSaving = false, saved = true) }
            } catch (error: InvalidDebtOperation) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        generalError = error.error.toUiText(Currency.default),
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
