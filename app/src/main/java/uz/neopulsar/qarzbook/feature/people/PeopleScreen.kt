package uz.neopulsar.qarzbook.feature.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.feature.people.PeopleFilter
import uz.neopulsar.qarzbook.ui.components.EmptyState
import uz.neopulsar.qarzbook.ui.components.InitialsAvatar
import uz.neopulsar.qarzbook.ui.components.QarzBookCard
import uz.neopulsar.qarzbook.ui.components.QarzBookHeader
import uz.neopulsar.qarzbook.ui.formatMoney
import uz.neopulsar.qarzbook.ui.theme.LocalQarzBookColors
import uz.neopulsar.qarzbook.ui.theme.QarzBookSpacing

/**
 * Directory of all people the user has debts with.
 */
@Composable
fun PeopleScreen(
    onAddPerson: () -> Unit,
    onOpenPerson: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PeopleViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val extended = LocalQarzBookColors.current
    val addPersonLabel = stringResource(R.string.people_add)

    Column(modifier = modifier.fillMaxSize()) {
        QarzBookHeader(title = stringResource(R.string.people_title), subtitle = stringResource(R.string.people_subtitle))

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QarzBookSpacing.screenHorizontalMargin),
            placeholder = { Text(text = stringResource(R.string.people_search_hint)) },
            leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )

        // Filter pills (Stitch design: All / Debtors / Creditors)
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QarzBookSpacing.screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PeopleFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.filter == filter,
                    onClick = { viewModel.setFilter(filter) },
                    label = {
                        Text(
                            text = when (filter) {
                                PeopleFilter.ALL -> stringResource(R.string.people_filter_all)
                                PeopleFilter.DEBTORS -> stringResource(R.string.people_filter_debtors)
                                PeopleFilter.CREDITORS -> stringResource(R.string.people_filter_creditors)
                            },
                            maxLines = 1,
                        )
                    },
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> uz.neopulsar.qarzbook.ui.components.LoadingState()
                !state.hasAnyPerson -> EmptyState(
                    title = stringResource(R.string.people_empty_title),
                    body = stringResource(R.string.people_empty_body),
                    icon = Icons.Filled.Add,
                )

                state.people.isEmpty() -> EmptyState(
                    title = stringResource(R.string.people_no_results_title),
                    body = stringResource(R.string.people_no_results_body),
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
                    items(state.people, key = { it.person.id }) { item ->
                        PersonCard(
                            item = item,
                            onClick = { onOpenPerson(item.person.id) },
                        )
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = onAddPerson,
                modifier = Modifier
                    .semantics { contentDescription = addPersonLabel }
                    .align(Alignment.BottomEnd)
                    .padding(20.dp),
                icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
                text = { Text(text = stringResource(R.string.people_add)) },
            )
        }
    }
}

@Composable
private fun PersonCard(
    item: PersonUiItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalQarzBookColors.current
    QarzBookCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InitialsAvatar(name = item.person.name)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.person.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                item.person.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                    Text(phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(androidx.compose.ui.res.pluralStringResource(R.plurals.plurals_debt_count, item.debtCount, item.debtCount), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val balance = item.primaryBalance
                Text(
                    text = if (balance == null) {
                        stringResource(R.string.person_no_debts)
                    } else {
                        formatMoney(balance.netMinor, balance.currency)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        balance == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        balance.netMinor > 0L -> extended.positive
                        balance.netMinor < 0L -> extended.negative
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (item.balances.size > 1) {
                    val extra = StringBuilder()
                    for (balance in item.balances.drop(1)) {
                        if (extra.isNotEmpty()) extra.append(" · ")
                        extra.append(balance.currency.code)
                        extra.append(": ")
                        extra.append(formatMoney(balance.netMinor, balance.currency))
                    }
                    Text(
                        text = extra.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
