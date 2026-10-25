package uz.neopulsar.qarzbook.feature.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import uz.neopulsar.qarzbook.ui.asString
import uz.neopulsar.qarzbook.ui.components.InfoNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.ui.components.ConfirmDialog
import uz.neopulsar.qarzbook.ui.components.DebtCard
import uz.neopulsar.qarzbook.ui.components.InitialsAvatar
import uz.neopulsar.qarzbook.ui.components.LabeledValue
import uz.neopulsar.qarzbook.ui.components.QarzBookCard
import uz.neopulsar.qarzbook.ui.components.QarzBookHeader
import uz.neopulsar.qarzbook.ui.components.SectionHeader
import uz.neopulsar.qarzbook.ui.formatMoney
import uz.neopulsar.qarzbook.ui.theme.LocalQarzBookColors
import uz.neopulsar.qarzbook.ui.theme.QarzBookSpacing

/**
 * Detail of one person: their balances per currency and all their debts.
 */
@Composable
fun PersonDetailScreen(
    personId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenDebt: (Long) -> Unit,
    onAddDebt: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PersonDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val extended = LocalQarzBookColors.current
    val person = state.person

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    Column(modifier = modifier.fillMaxSize()) {
        QarzBookHeader(
            title = person?.name.orEmpty(),
            onBack = onBack,
            actions = {
                IconButton(onClick = { onEdit(personId) }, enabled = person != null) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.common_edit),
                    )
                }
                IconButton(onClick = viewModel::requestDelete, enabled = person != null) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.common_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = QarzBookSpacing.screenHorizontalMargin).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(QarzBookSpacing.listItemSpacing),
        ) {
            if (state.isLoading) uz.neopulsar.qarzbook.ui.components.LoadingState()
            if (!state.isLoading && person == null && !state.deleted) {
                uz.neopulsar.qarzbook.ui.components.EmptyState(stringResource(R.string.error_not_found), stringResource(R.string.record_unavailable))
            }
            if (person != null) QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InitialsAvatar(name = person.name)
                    Text(person.name, style = MaterialTheme.typography.titleLarge)
                    Text(androidx.compose.ui.res.pluralStringResource(R.plurals.plurals_debt_count, state.debts.size, state.debts.size),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    person?.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                        Text(
                            text = phone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    person?.note?.takeIf { it.isNotBlank() }?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            state.generalError?.let { InfoNote(it.asString(), isWarning = true) }
            Button(onClick = onAddDebt, modifier = Modifier.fillMaxWidth(), enabled = person != null) { Text(stringResource(R.string.debts_add)) }
            if (state.balances.isNotEmpty()) {
                SectionHeader(title = stringResource(R.string.person_totals))
                state.balances.forEach { balance ->
                    QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = balance.currency.code,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LabeledValue(
                                label = stringResource(R.string.person_lent),
                                value = formatMoney(balance.lentMinor, balance.currency),
                                valueColor = extended.positive,
                            )
                            LabeledValue(
                                label = stringResource(R.string.person_borrowed),
                                value = formatMoney(balance.borrowedMinor, balance.currency),
                                valueColor = extended.negative,
                            )
                            LabeledValue(
                                label = stringResource(R.string.person_outstanding),
                                value = formatMoney(
                                    balance.lentMinor + balance.borrowedMinor,
                                    balance.currency,
                                ),
                            )
                        }
                    }
                }
            }

            SectionHeader(title = stringResource(R.string.person_debts))
            if (state.debts.isEmpty()) {
                Text(
                    text = stringResource(R.string.person_no_debts),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.debts.forEach { item ->
                    DebtCard(item = item, onClick = { onOpenDebt(item.id) })
                }
            }

            Text(
                text = "",
                modifier = Modifier.padding(bottom = 32.dp),
            )
        }
    }

    if (state.showDeleteDialog && person != null) {
        ConfirmDialog(
            title = stringResource(R.string.person_delete_title, person.name),
            body = stringResource(R.string.person_delete_body),
            confirmLabel = stringResource(R.string.common_delete),
            onConfirm = {
                viewModel.dismissDelete()
                viewModel.deletePerson(deleteDebts = true)
            },
            onDismiss = { viewModel.dismissDelete() },
        )
    }
}
