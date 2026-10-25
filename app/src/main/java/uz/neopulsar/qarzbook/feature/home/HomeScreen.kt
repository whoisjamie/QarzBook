package uz.neopulsar.qarzbook.feature.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.*
import uz.neopulsar.qarzbook.ui.components.*
import uz.neopulsar.qarzbook.ui.theme.QarzBookTheme

@Composable
fun HomeScreen(
    onAddDebt: (DebtDirection) -> Unit,
    onOpenDebt: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onViewAllDebts: () -> Unit,
    onOpenUpcoming: () -> Unit,
    onOpenActivity: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(state, viewModel::selectCurrency, onAddDebt, onOpenDebt, onOpenSettings, onViewAllDebts, onOpenUpcoming, onOpenActivity, modifier)
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onCurrency: (Currency) -> Unit,
    onAddDebt: (DebtDirection) -> Unit,
    onOpenDebt: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onViewAllDebts: () -> Unit,
    onOpenUpcoming: () -> Unit,
    onOpenActivity: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                    Text(stringResource(R.string.brand_tagline), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalIconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, stringResource(R.string.settings_title))
                }
            }
        }
        if (state.isLoading) {
            item { LoadingState() }
        } else {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.availableCurrencies.forEach { currency ->
                        FilterChip(selected = currency == state.selectedCurrency, onClick = { onCurrency(currency) }, label = { Text(currency.code) })
                    }
                }
            }
            item { BalanceOverview(state.summary, state.selectedCurrency) }
            item {
                BoxWithConstraints {
                    val stacked = maxWidth < 340.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.2f
                    if (stacked) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuickDebtAction(DebtDirection.LENT, onAddDebt, Modifier.fillMaxWidth())
                            QuickDebtAction(DebtDirection.BORROWED, onAddDebt, Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickDebtAction(DebtDirection.LENT, onAddDebt, Modifier.weight(1f))
                            QuickDebtAction(DebtDirection.BORROWED, onAddDebt, Modifier.weight(1f))
                        }
                    }
                }
            }

            if (!state.hasDebts) {
                item { EmptyState(stringResource(R.string.home_no_debts_title), stringResource(R.string.home_no_debts_body), icon = Icons.Filled.Add) }
            }
            if (state.overdue.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.home_overdue), action = { TextButton(onOpenUpcoming) { Text(stringResource(R.string.home_view_all)) } }) }
                items(state.overdue.take(2), key = { "overdue_${it.id}" }) { debt -> DebtCard(debt, { onOpenDebt(debt.id) }) }
            }
            if (state.dueSoon.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.home_upcoming), action = { TextButton(onOpenUpcoming) { Text(stringResource(R.string.home_view_all)) } }) }
                items(state.dueSoon.take(2), key = { "upcoming_${it.id}" }) { debt -> DebtCard(debt, { onOpenDebt(debt.id) }) }
            }
            if (state.recent.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.home_recent_debts), action = { TextButton(onViewAllDebts) { Text(stringResource(R.string.home_view_all)) } }) }
                items(state.recent, key = { "recent_${it.id}" }) { debt -> DebtCard(debt, { onOpenDebt(debt.id) }) }
            }
            item {
                QarzBookCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(8.dp)) {
                        TextButton(onClick = onOpenUpcoming, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.upcoming_title)) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        TextButton(onClick = onOpenActivity, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.activity_title)) }
                    }
                }
            }
            item { OfflineNote() }
        }
    }
}

@Composable
private fun QuickDebtAction(direction: DebtDirection, onAddDebt: (DebtDirection) -> Unit, modifier: Modifier = Modifier) {
    val content: @Composable RowScope.() -> Unit = {
        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(if (direction == DebtDirection.LENT) R.string.home_quick_lend else R.string.home_quick_borrow))
    }
    if (direction == DebtDirection.LENT) {
        Button({ onAddDebt(direction) }, modifier.heightIn(min = 52.dp), content = content)
    } else {
        FilledTonalButton({ onAddDebt(direction) }, modifier.heightIn(min = 52.dp), content = content)
    }
}

@Preview(showBackground = true, widthDp = 393)
@Composable
private fun HomePreview() {
    QarzBookTheme {
        HomeContent(HomeUiState(isLoading = false, summary = CurrencySummary(Currency.UZS, receivableMinor = 2_100_000, payableMinor = 950_000)), {}, {}, {}, {}, {}, {}, {})
    }
}
