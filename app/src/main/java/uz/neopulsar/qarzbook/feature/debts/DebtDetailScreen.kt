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
            item {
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

                        // Repayment progress (Stitch design: progress bar + percentage)
                        if (state.principalMinor > 0L && state.status != DebtStatus.SETTLED) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val progressPercent = if (state.principalMinor > 0L) {
                                    (state.repaidMinor * 100 / state.principalMinor.coerceAtLeast(1L)).toInt()
                                } else 0
                                Text(
                                    text = stringResource(
                                        R.string.debt_repaid_progress,
                                        progressPercent,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .background(
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                shape = RoundedCornerShape(2.dp),
                                            ),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(
                                                progressPercent.coerceIn(0, 100) / 100f,
                                            )
                                            .height(4.dp)
                                            .background(
                                                color = extended.positive,
                                                shape = RoundedCornerShape(2.dp),
                                            ),
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }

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
                                subtitle = stringResource(R.string.debt_repaid_count, state.repaymentCount),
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

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::openRepaymentSheet,
                        enabled = state.outstandingMinor > 0L,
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
            currency = state.currency,
            outstandingMinor = state.outstandingMinor,
            amountError = state.amountError?.asString(),
            onDismiss = viewModel::closeRepaymentSheet,
            onSubmit = { amount, date, note ->
                viewModel.addRepayment(amount, date, note) {}
            },
            onPayFull = { amount, date, note ->
                viewModel.addRepayment(amount, date, note) {}
            },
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
private fun RepaymentSheet(
    currency: uz.neopulsar.qarzbook.domain.model.Currency,
    outstandingMinor: Long,
    amountError: String?,
    onDismiss: () -> Unit,
    onSubmit: (String, LocalDate, String) -> Unit,
    onPayFull: (String, LocalDate, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = QarzBookSpacing.screenHorizontalMargin)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.repayment_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(
                    R.string.repayment_remaining,
                    formatMoney(outstandingMinor, currency),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MoneyInputField(
                value = amount,
                onValueChange = { amount = it },
                label = stringResource(R.string.repayment_amount),
                currency = currency,
                isError = amountError != null,
                supportingText = amountError,
            )
            DatePickerField(
                value = date,
                onValueChange = { date = it ?: date },
                label = stringResource(R.string.repayment_date),
                clearable = false,
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.repayment_note)) },
                minLines = 1,
                maxLines = 3,
            )
            TextButton(
                onClick = {
                    val full = uz.neopulsar.qarzbook.domain.money.MoneyParser.toMajorString(
                        outstandingMinor,
                        currency,
                    )
                    onPayFull(full, date, note)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.repayment_pay_full))
            }
            Button(
                onClick = { onSubmit(amount, date, note) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.repayment_submit))
            }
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
