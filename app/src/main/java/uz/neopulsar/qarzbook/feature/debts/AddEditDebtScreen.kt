package uz.neopulsar.qarzbook.feature.debts

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import uz.neopulsar.qarzbook.ui.components.LoadingState
import uz.neopulsar.qarzbook.ui.components.OfflineNote
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.ui.asString
import uz.neopulsar.qarzbook.ui.components.CurrencySelector
import uz.neopulsar.qarzbook.ui.components.DatePickerField
import uz.neopulsar.qarzbook.ui.components.InfoNote
import uz.neopulsar.qarzbook.ui.components.MoneyInputField
import uz.neopulsar.qarzbook.ui.components.PersonPicker
import uz.neopulsar.qarzbook.ui.components.QarzBookHeader
import uz.neopulsar.qarzbook.ui.theme.QarzBookSpacing

/**
 * Form to create a new debt or to edit an existing one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditDebtScreen(
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditDebtViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var showNewPersonDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.saved) {
        if (state.saved) state.savedDebtId?.let(onSaved)
    }

    Column(modifier = modifier.fillMaxSize()) {
        QarzBookHeader(
            title = stringResource(
                if (state.isEditing) R.string.debt_form_title_edit else R.string.debt_form_title_new,
            ),
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = QarzBookSpacing.screenHorizontalMargin),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.isLoading) LoadingState()
            Text(
                text = stringResource(R.string.debt_direction_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                DebtDirection.entries.forEachIndexed { index, direction ->
                    SegmentedButton(
                        selected = state.direction == direction,
                        onClick = { viewModel.setDirection(direction) },
                        shape = SegmentedButtonDefaults.itemShape(index, DebtDirection.entries.size),
                        icon = {},
                    ) {
                        Text(
                            text = stringResource(
                                when (direction) {
                                    DebtDirection.LENT -> R.string.debt_direction_lent
                                    DebtDirection.BORROWED -> R.string.debt_direction_borrowed
                                },
                            ),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonPicker(
                    people = state.people,
                    enabled = !state.isEditing && !state.isSaving,
                    selectedId = state.personId,
                    onSelect = viewModel::selectPerson,
                    label = stringResource(R.string.debt_person_label),
                    placeholder = stringResource(R.string.debt_select_person),
                    errorText = state.personError?.asString(),
                )
                if (!state.isEditing) Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showNewPersonDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.debt_new_person),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            MoneyInputField(
                value = state.amountInput,
                onValueChange = viewModel::setAmount,
                label = stringResource(R.string.debt_amount_label),
                currency = state.currency,
                isError = state.amountError != null,
                supportingText = state.amountError?.asString(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.debt_currency_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CurrencySelector(
                    selected = state.currency,
                    onSelect = viewModel::setCurrency,
                    enabled = !state.currencyLocked,
                )
                if (state.currencyLocked) {
                    InfoNote(text = stringResource(R.string.error_currency_change))
                }
            }

            if (!state.isEditing) DatePickerField(
                value = state.createdOn,
                onValueChange = viewModel::setCreatedDate,
                label = stringResource(R.string.debt_created_date),
                clearable = false,
            )
            DatePickerField(
                value = state.dueOn,
                onValueChange = viewModel::setDueDate,
                label = stringResource(R.string.debt_due_date_label),
            )

            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::setNote,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.debt_note_label)) },
                minLines = 2,
                maxLines = 4,
            )

            state.generalError?.let { error ->
                InfoNote(text = error.asString(), isWarning = true)
            }

            Button(
                onClick = { focusManager.clearFocus(); keyboard?.hide(); viewModel.save() },
                enabled = !state.isSaving && !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .heightIn(min = 52.dp),
            ) {
                Text(text = stringResource(R.string.common_save))
            }
            OfflineNote()
        }
    }

    if (showNewPersonDialog) {
        NewPersonDialog(
            onDismiss = { showNewPersonDialog = false },
            onCreate = { name ->
                showNewPersonDialog = false
                viewModel.createPerson(name) {}
            },
        )
    }
}

@Composable
private fun NewPersonDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.debt_new_person)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(text = stringResource(R.string.person_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name) },
                enabled = name.isNotBlank(),
            ) {
                Text(text = stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.common_cancel))
            }
        },
    )
}
