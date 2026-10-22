package uz.neopulsar.qarzbook.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.ui.components.DebtCard
import uz.neopulsar.qarzbook.ui.components.EmptyState
import uz.neopulsar.qarzbook.ui.components.LabeledValue
import uz.neopulsar.qarzbook.ui.components.QarzBookCard
import uz.neopulsar.qarzbook.ui.components.SectionHeader
import uz.neopulsar.qarzbook.ui.currencyLabel
import uz.neopulsar.qarzbook.ui.formatMoney
import uz.neopulsar.qarzbook.ui.theme.LocalQarzBookColors
import uz.neopulsar.qarzbook.ui.theme.QarzBookSpacing

/**
 * Overview of the ledger: what the user receives, what the user pays and the most urgent debts.
 *
 * Every figure is shown for one currency at a time – currencies are never summed together.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onAddDebt: () -> Unit,
    onOpenDebt: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onViewAllDebts: () -> Unit,
    onOpenPeople: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val extended = LocalQarzBookColors.current

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = QarzBookSpacing.screenHorizontalMargin,
                end = QarzBookSpacing.screenHorizontalMargin,
                top = 8.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(QarzBookSpacing.listItemSpacing),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                        )
                    }
                }
            }

            if (state.availableCurrencies.size > 1) {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.availableCurrencies.forEach { currency ->
                            FilterChip(
                                selected = currency == state.selectedCurrency,
                                onClick = { viewModel.selectCurrency(currency) },
                                label = { Text(text = "${currency.code} · ${currencyLabel(currency)}") },
                            )
                        }
                    }
                }
            }

            val summary = state.summary
            item {
                QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = state.selectedCurrency.code,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LabeledValue(
                            label = stringResource(R.string.home_receivable),
                            value = formatMoney(summary?.receivableMinor ?: 0L, state.selectedCurrency),
                            valueColor = extended.positive,
                        )
                        LabeledValue(
                            label = stringResource(R.string.home_payable),
                            value = formatMoney(summary?.payableMinor ?: 0L, state.selectedCurrency),
                            valueColor = extended.negative,
                        )
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        LabeledValue(
                            label = stringResource(R.string.home_net),
                            value = formatMoney(summary?.netMinor ?: 0L, state.selectedCurrency),
                        )
                    }
                }
            }

            if (summary != null && summary.debtCount > 0) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CountTile(
                            label = stringResource(R.string.home_count_active),
                            value = summary.activeCount,
                            modifier = Modifier.weight(1f),
                        )
                        CountTile(
                            label = stringResource(R.string.home_count_overdue),
                            value = summary.overdueCount,
                            modifier = Modifier.weight(1f),
                            emphasize = summary.overdueCount > 0,
                        )
                        CountTile(
                            label = stringResource(R.string.home_count_settled),
                            value = summary.settledCount,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Quick action buttons (Stitch design: Lend / Borrow)
            if (state.hasDebts || state.peopleCount > 0) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickActionButton(
                            label = stringResource(R.string.home_quick_lend),
                            icon = Icons.Filled.Add,
                            color = extended.positive,
                            onClick = onAddDebt,
                        )
                        QuickActionButton(
                            label = stringResource(R.string.home_quick_borrow),
                            icon = Icons.Filled.Add,
                            color = extended.negative,
                            onClick = onAddDebt,
                        )
                    }
                }
            }

            if (!state.hasDebts) {
                item {
                    EmptyState(
                        title = stringResource(R.string.home_no_debts_title),
                        body = stringResource(R.string.home_no_debts_body),
                        icon = Icons.Filled.Add,
                        action = {
                            TextButton(onClick = onAddDebt) {
                                Text(text = stringResource(R.string.debts_add))
                            }
                        },
                    )
                }
            }

            if (state.overdue.isNotEmpty()) {
                item {
                    SectionHeader(title = stringResource(R.string.home_overdue))
                }
                items(state.overdue, key = { it.id }) { item ->
                    DebtCard(item = item, onClick = { onOpenDebt(item.id) })
                }
            }

            if (state.dueSoon.isNotEmpty()) {
                item {
                    SectionHeader(title = stringResource(R.string.home_upcoming))
                }
                items(state.dueSoon, key = { it.id }) { item ->
                    DebtCard(item = item, onClick = { onOpenDebt(item.id) })
                }
            }

            if (state.recent.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.home_recent_debts),
                        action = {
                            TextButton(onClick = onViewAllDebts) {
                                Text(text = stringResource(R.string.home_view_all))
                            }
                        },
                    )
                }
                items(state.recent, key = { it.id }) { item ->
                    DebtCard(item = item, onClick = { onOpenDebt(item.id) })
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddDebt,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
            text = {
                Text(
                    text = stringResource(R.string.debts_add),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )
    }
}

@Composable
private fun CountTile(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false,
) {
    val extended = LocalQarzBookColors.current
    QarzBookCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = if (emphasize) extended.negative else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Quick action chip button for lending or borrowing money. */
@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = Color.White,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
