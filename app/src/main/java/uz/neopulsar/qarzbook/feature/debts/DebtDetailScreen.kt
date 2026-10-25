package uz.neopulsar.qarzbook.feature.debts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Surface
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import uz.neopulsar.qarzbook.ui.components.RepaymentProgressBar
import uz.neopulsar.qarzbook.ui.components.EmptyState
import uz.neopulsar.qarzbook.ui.components.LoadingState
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.DebtStatus
import uz.neopulsar.qarzbook.ui.asString
import uz.neopulsar.qarzbook.ui.components.ConfirmDialog
import uz.neopulsar.qarzbook.ui.components.DatePickerField
import uz.neopulsar.qarzbook.ui.components.DirectionBadge
import uz.neopulsar.qarzbook.ui.components.InfoNote
import uz.neopulsar.qarzbook.ui.components.LabeledValue
import uz.neopulsar.qarzbook.ui.components.MoneyInputField
import uz.neopulsar.qarzbook.ui.components.QarzBookCard
import uz.neopulsar.qarzbook.ui.components.QarzBookHeader
import uz.neopulsar.qarzbook.ui.components.SectionHeader
import uz.neopulsar.qarzbook.ui.components.StatusChip
import uz.neopulsar.qarzbook.ui.formatDate
import uz.neopulsar.qarzbook.ui.formatMoney
import uz.neopulsar.qarzbook.ui.theme.AmountTextStyle
import uz.neopulsar.qarzbook.ui.theme.LocalQarzBookColors
import uz.neopulsar.qarzbook.ui.theme.QarzBookSpacing
import java.time.LocalDate

/**
 * Detail of a single debt with its payment history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDetailScreen(
    debtId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DebtDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val extended = LocalQarzBookColors.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSettleDialog by remember { mutableStateOf(false) }
    var repaymentToDelete by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    Column(modifier = modifier.fillMaxSize()) {
        QarzBookHeader(
            title = state.personName,
            subtitle = stringResource(
                if (state.debt?.direction == DebtDirection.BORROWED) {
                    R.string.debt_direction_borrowed
                } else {
                    R.string.debt_direction_lent
                },
            ),
            onBack = onBack,
            actions = {
                IconButton(onClick = { onEdit(debtId) }) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.common_edit),
                    )
                }
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.common_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = QarzBookSpacing.screenHorizontalMargin,
                end = QarzBookSpacing.screenHorizontalMargin,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(QarzBookSpacing.listItemSpacing),
        ) {
            if (state.isLoading) item { LoadingState() }
            if (!state.isLoading && state.debt == null && !state.deleted) item {
                EmptyState(stringResource(R.string.error_not_found), stringResource(R.string.record_unavailable))
            }
            if (state.status == DebtStatus.SETTLED && state.debt != null) item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.Check, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.settlement_title), style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.settlement_body, state.personName), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (state.debt != null) item {
                QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DirectionBadge(direction = state.debt?.direction ?: DebtDirection.LENT)
                            StatusChip(status = state.status, dueSoon = state.dueSoon)
                        }
                        Text(
                            text = stringResource(R.string.debt_outstanding),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatMoney(state.outstandingMinor, state.currency),
                            style = AmountTextStyle,
                            color = when (state.debt?.direction) {
                                DebtDirection.LENT -> extended.positive
                                DebtDirection.BORROWED -> extended.negative
                                null -> MaterialTheme.colorScheme.onSurface
                            },
                        )

                        RepaymentProgressBar(state.repaidMinor, state.principalMinor)

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Sub-metrics: original principal and total repaid (Stitch two-column layout)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SubMetricCard(
                                modifier = Modifier.weight(1f),
                                label = stringResource(R.string.debt_original),
                                value = formatMoney(state.principalMinor, state.currency),
                                subtitle = state.debt?.createdOn?.let {
                                    stringResource(R.string.debt_created_on, formatDate(it))
                                } ?: "",
                            )
                            SubMetricCard(
                                modifier = Modifier.weight(1f),
                                label = stringResource(R.string.debt_repaid),
                                value = formatMoney(state.repaidMinor, state.currency),
                                valueColor = extended.positive,
                                subtitle = androidx.compose.ui.res.pluralStringResource(R.plurals.debt_repaid_count, state.repaymentCount, state.repaymentCount),
                            )
                        }

                        LabeledValue(
                            label = stringResource(R.string.debt_due_date),
                            value = state.debt?.dueOn?.let { formatDate(it) }
                                ?: stringResource(R.string.debt_no_due_date),
                        )
                        state.debt?.note?.takeIf { it.isNotBlank() }?.let { note ->
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (state.status != DebtStatus.SETTLED) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::openRepaymentSheet,
                        enabled = state.outstandingMinor > 0L && !state.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.repayment_submit))
                    }
                    if (state.outstandingMinor > 0L) {
                        OutlinedButton(
                            onClick = { showSettleDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(R.string.repayment_settle))
                        }
                    }
                }
            }

            state.generalError?.let { error ->
                item { InfoNote(text = error.asString(), isWarning = true) }
            }

            item {
                SectionHeader(title = stringResource(R.string.repayment_history))
            }

            if (state.repayments.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.repayment_no_history),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(state.repayments, key = { it.id }) { repayment ->
                    QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatMoney(repayment.amountMinor, state.currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extended.positive,
                                )
                                Text(
                                    text = formatDate(repayment.paidOn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                repayment.note?.takeIf { it.isNotBlank() }?.let { note ->
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.editRepayment(repayment) }) {
                                Icon(Icons.Filled.Edit, stringResource(R.string.common_edit))
                            }
                            IconButton(onClick = { repaymentToDelete = repayment.id }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.common_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showRepaymentSheet) {
        RepaymentSheet(
            state = state,
            onDismiss = viewModel::closeRepaymentSheet,
            onAmount = viewModel::setRepaymentAmount,
            onDate = viewModel::setRepaymentDate,
            onNote = viewModel::setRepaymentNote,
            onPortion = viewModel::choosePortion,
            onSubmit = viewModel::submitRepayment,
        )
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = stringResource(R.string.debt_delete_title),
            body = stringResource(R.string.debt_delete_body),
            confirmLabel = stringResource(R.string.common_delete),
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteDebt()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }

    if (showSettleDialog) {
        ConfirmDialog(
            destructive = false,
            title = stringResource(R.string.repayment_settled_title),
            body = stringResource(R.string.repayment_settled_body),
            confirmLabel = stringResource(R.string.repayment_settle),
            onConfirm = {
                showSettleDialog = false
                viewModel.settleDebt()
            },
            onDismiss = { showSettleDialog = false },
        )
    }

    repaymentToDelete?.let { repaymentId ->
        ConfirmDialog(
            title = stringResource(R.string.repayment_delete_title),
            body = stringResource(R.string.repayment_delete_body),
            confirmLabel = stringResource(R.string.common_delete),
            onConfirm = {
                repaymentToDelete = null
                viewModel.deleteRepayment(repaymentId)
            },
            onDismiss = { repaymentToDelete = null },
        )
    }
}

/**
 * Bottom sheet used to record a repayment.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepaymentSheet(
    state: DebtDetailUiState,
    onDismiss: () -> Unit,
    onAmount: (String) -> Unit,
    onDate: (LocalDate?) -> Unit,
    onNote: (String) -> Unit,
    onPortion: (Int) -> Unit,
    onSubmit: () -> Unit,
) {
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(if (state.editingRepaymentId == null) R.string.repayment_title else R.string.repayment_edit_title), style = MaterialTheme.typography.headlineSmall)
            Text(state.personName, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LabeledValue(stringResource(R.string.debt_outstanding), formatMoney(state.availableForPayment, state.currency))
            MoneyInputField(state.repaymentAmount, onAmount, stringResource(R.string.repayment_amount), currency = state.currency,
                isError = state.amountError != null, supportingText = state.amountError?.asString(), enabled = !state.isSaving)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25, 50, 100).forEach { portion ->
                    FilterChip(selected = false, onClick = { onPortion(portion) }, enabled = !state.isSaving,
                        label = { Text(if (portion == 100) stringResource(R.string.repayment_pay_full) else stringResource(R.string.payment_portion, portion)) })
                }
            }
            state.previewRemaining?.let { remaining ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.payment_after), style = MaterialTheme.typography.labelLarge)
                        Text(formatMoney(remaining, state.currency), style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
            DatePickerField(state.repaymentDate, onDate, stringResource(R.string.repayment_date), clearable = false)
            OutlinedTextField(state.repaymentNote, onNote, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.repayment_note)) }, maxLines = 3, enabled = !state.isSaving)
            state.generalError?.let { InfoNote(it.asString(), isWarning = true) }
            Button({ focusManager.clearFocus(); keyboard?.hide(); onSubmit() }, Modifier.testTag("repayment-submit").fillMaxWidth().heightIn(min = 52.dp), enabled = !state.isSaving) { Text(stringResource(if (state.editingRepaymentId == null) R.string.repayment_submit else R.string.common_save)) }
        }
    }
}

/** Two-column metric card showing a label, value, optional subtitle and value color. */
@Composable
private fun SubMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitle: String = "",
) {
    val extended = LocalQarzBookColors.current
    QarzBookCard(
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = valueColor,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
