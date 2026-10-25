package uz.neopulsar.qarzbook.feature.debts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.ui.components.*

@Composable
fun DebtsScreen(onAddDebt: () -> Unit, onOpenDebt: (Long) -> Unit, modifier: Modifier = Modifier, viewModel: DebtsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val addDebtLabel = stringResource(R.string.debts_add)
    var sortExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize()) {
        QarzBookHeader(stringResource(R.string.debts_title), subtitle = stringResource(R.string.ledger_subtitle), actions = {
            Box {
                IconButton({ sortExpanded = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.debts_sort)) }
                DropdownMenu(sortExpanded, { sortExpanded = false }) {
                    DebtSort.entries.forEach { sort ->
                        DropdownMenuItem(text = { Text(stringResource(sort.labelRes())) }, onClick = { viewModel.setSort(sort); sortExpanded = false },
                            leadingIcon = { if (sort == state.sort) Icon(Icons.Filled.Check, null) })
                    }
                }
            }
        })
        Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.testTag("ledger-list").fillMaxSize(), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    OutlinedTextField(state.query, viewModel::setQuery, Modifier.fillMaxWidth(), singleLine = true,
                        shape = MaterialTheme.shapes.large,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        placeholder = { Text(stringResource(R.string.debts_search_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        trailingIcon = { if (state.query.isNotEmpty()) IconButton({ viewModel.setQuery("") }) { Icon(Icons.Filled.Close, stringResource(R.string.search_clear)) } })
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DebtFilter.entries.forEach { filter ->
                            FilterChip(state.filter == filter, { viewModel.setFilter(filter) }, label = { Text(stringResource(filter.labelRes())) })
                        }
                    }
                }
                item {
                    LazyRow(modifier = Modifier.testTag("status-filters"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DebtStatusFilter.entries) { filter ->
                            FilterChip(state.filters.status == filter, { viewModel.setStatus(filter) }, label = { Text(stringResource(filter.labelRes())) })
                        }
                    }
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(state.filters.currency == null, { viewModel.setCurrency(null) }, label = { Text(stringResource(R.string.currency_all)) })
                        Currency.supported.forEach { currency -> FilterChip(state.filters.currency == currency, { viewModel.setCurrency(currency) }, label = { Text(currency.code) }) }
                    }
                }
                when {
                    state.isLoading -> item { LoadingState() }
                    !state.hasAnyDebt -> item { EmptyState(stringResource(R.string.debts_empty_title), stringResource(R.string.debts_empty_body), icon = Icons.Filled.Add) }
                    state.items.isEmpty() -> item {
                        EmptyState(stringResource(R.string.debts_no_results_title), stringResource(R.string.debts_no_results_body), icon = Icons.Filled.Search,
                            action = { TextButton(viewModel::clearFilters) { Text(stringResource(R.string.filters_clear)) } })
                    }
                    else -> {
                        item { Text(androidx.compose.ui.res.pluralStringResource(R.plurals.plurals_debt_count, state.items.size, state.items.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        items(state.items, key = { it.id }) { DebtCard(it, { onOpenDebt(it.id) }) }
                    }
                }
            }
            ExtendedFloatingActionButton(onClick = onAddDebt, modifier = Modifier.semantics { contentDescription = addDebtLabel }.align(Alignment.BottomEnd).padding(20.dp), icon = { Icon(Icons.Filled.Add, null) }, text = { Text(stringResource(R.string.debts_add)) })
        }
    }
}

private fun DebtFilter.labelRes() = when (this) { DebtFilter.ALL -> R.string.debts_tab_all; DebtFilter.LENT -> R.string.debts_tab_lent; DebtFilter.BORROWED -> R.string.debts_tab_borrowed }
private fun DebtSort.labelRes() = when (this) { DebtSort.RECENT -> R.string.debts_sort_recent; DebtSort.DUE_DATE -> R.string.debts_sort_due; DebtSort.AMOUNT -> R.string.debts_sort_amount }
private fun DebtStatusFilter.labelRes() = when (this) {
    DebtStatusFilter.ALL -> R.string.status_all
    DebtStatusFilter.ACTIVE -> R.string.debt_status_active
    DebtStatusFilter.OVERDUE -> R.string.debt_status_overdue
    DebtStatusFilter.DUE_SOON -> R.string.debt_status_due_soon
    DebtStatusFilter.SETTLED -> R.string.debt_status_settled
}
