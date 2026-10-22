package uz.neopulsar.qarzbook.feature.debts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.ui.components.DebtCard
import uz.neopulsar.qarzbook.ui.components.EmptyState
import uz.neopulsar.qarzbook.ui.components.QarzBookHeader
import uz.neopulsar.qarzbook.ui.theme.QarzBookSpacing

/**
 * List of all debts with a direction filter, a search field and sorting.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    onAddDebt: () -> Unit,
    onOpenDebt: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DebtsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        QarzBookHeader(
            title = stringResource(R.string.debts_title),
            actions = {
                Box {
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.debts_sort),
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                    ) {
                        DebtSort.entries.forEach { sort ->
                            DropdownMenuItem(
                                text = { Text(text = stringResource(sort.labelRes())) },
                                onClick = {
                                    viewModel.setSort(sort)
                                    sortMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            },
        )

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QarzBookSpacing.screenHorizontalMargin),
            placeholder = { Text(text = stringResource(R.string.debts_search_hint)) },
            leadingIcon = {
                Icon(imageVector = Icons.Filled.Search, contentDescription = null)
            },
            singleLine = true,
        )

        PrimaryTabRow(
            selectedTabIndex = state.filter.ordinal,
            modifier = Modifier.padding(top = 8.dp),
        ) {
            DebtFilter.entries.forEach { filter ->
                Tab(
                    selected = state.filter == filter,
                    onClick = { viewModel.setFilter(filter) },
                    text = { Text(text = stringResource(filter.labelRes())) },
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                !state.hasAnyDebt -> EmptyState(
                    title = stringResource(R.string.debts_empty_title),
                    body = stringResource(R.string.debts_empty_body),
                    icon = Icons.Filled.Add,
                )

                state.items.isEmpty() -> EmptyState(
                    title = stringResource(R.string.debts_no_results_title),
                    body = stringResource(R.string.debts_no_results_body),
                    icon = Icons.Filled.Search,
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = QarzBookSpacing.screenHorizontalMargin,
                        end = QarzBookSpacing.screenHorizontalMargin,
                        top = QarzBookSpacing.listItemSpacing,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(QarzBookSpacing.itemSpacing),
                ) {
                    items(state.items, key = { it.id }) { item ->
                        DebtCard(item = item, onClick = { onOpenDebt(item.id) })
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = onAddDebt,
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.BottomEnd)
                    .padding(20.dp),
                icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
                text = { Text(text = stringResource(R.string.debts_add)) },
            )
        }
    }
}

private fun DebtFilter.labelRes(): Int = when (this) {
    DebtFilter.ALL -> R.string.debts_tab_all
    DebtFilter.LENT -> R.string.debts_tab_lent
    DebtFilter.BORROWED -> R.string.debts_tab_borrowed
}

private fun DebtSort.labelRes(): Int = when (this) {
    DebtSort.RECENT -> R.string.debts_sort_recent
    DebtSort.DUE_DATE -> R.string.debts_sort_due
    DebtSort.AMOUNT -> R.string.debts_sort_amount
}
