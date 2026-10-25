package uz.neopulsar.qarzbook.feature.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.ActivityEvent
import uz.neopulsar.qarzbook.domain.model.ActivityType
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.ui.components.EmptyState
import uz.neopulsar.qarzbook.ui.components.QarzBookCard
import uz.neopulsar.qarzbook.ui.components.QarzBookHeader
import uz.neopulsar.qarzbook.ui.currentLocale
import uz.neopulsar.qarzbook.ui.formatMoney
import uz.neopulsar.qarzbook.ui.theme.QarzBookSpacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Durable history of everything that happened in the ledger.
 */
@Composable
fun ActivityScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActivityViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        QarzBookHeader(
            title = stringResource(R.string.activity_title),
            onBack = onBack,
        )

        if (state.events.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.activity_empty_title),
                body = stringResource(R.string.activity_empty_body),
                icon = Icons.Filled.Add,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = QarzBookSpacing.screenHorizontalMargin,
                    end = QarzBookSpacing.screenHorizontalMargin,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(QarzBookSpacing.itemSpacing),
            ) {
                items(state.events, key = { it.id }) { event ->
                    ActivityRow(event = event)
                }
            }
        }
    }
}

@Composable
private fun ActivityRow(
    event: ActivityEvent,
    modifier: Modifier = Modifier,
) {
    QarzBookCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = iconFor(event.type),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(labelFor(event.type)),
                    style = MaterialTheme.typography.titleSmall,
                )
                val details = detailsFor(event)
                if (details != null) {
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatTimestamp(event.occurredAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun detailsFor(event: ActivityEvent): String? {
    val name = event.personName.takeIf { it.isNotBlank() }
    val amount = event.amountMinor?.let { minor ->
        val currency = event.currencyCode?.let { code -> Currency.fromCode(code) }
            ?: Currency.default
        formatMoney(minor, currency)
    }
    return when {
        name != null && amount != null -> "$name · $amount"
        name != null -> name
        amount != null -> amount
        else -> null
    }
}

@Composable
private fun formatTimestamp(occurredAt: Long): String {
    val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(currentLocale())
    return Instant.ofEpochMilli(occurredAt)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}

private fun iconFor(type: ActivityType): ImageVector = when (type) {
    ActivityType.DEBT_CREATED -> Icons.Filled.Add
    ActivityType.DEBT_UPDATED -> Icons.Filled.Edit
    ActivityType.DEBT_DELETED -> Icons.Filled.Delete
    ActivityType.REPAYMENT_UPDATED -> Icons.Filled.Edit
    ActivityType.REPAYMENT_ADDED -> Icons.Filled.Check
    ActivityType.REPAYMENT_DELETED -> Icons.Filled.Delete
    ActivityType.DEBT_SETTLED -> Icons.Filled.Check
    ActivityType.PERSON_CREATED -> Icons.Filled.Person
    ActivityType.PERSON_UPDATED -> Icons.Filled.Edit
    ActivityType.PERSON_DELETED -> Icons.Filled.Delete
}

private fun labelFor(type: ActivityType): Int = when (type) {
    ActivityType.DEBT_CREATED -> R.string.activity_type_debt_created
    ActivityType.DEBT_UPDATED -> R.string.activity_type_debt_updated
    ActivityType.DEBT_DELETED -> R.string.activity_type_debt_deleted
    ActivityType.REPAYMENT_UPDATED -> R.string.activity_type_repayment_updated
    ActivityType.REPAYMENT_ADDED -> R.string.activity_type_repayment_added
    ActivityType.REPAYMENT_DELETED -> R.string.activity_type_repayment_deleted
    ActivityType.DEBT_SETTLED -> R.string.activity_type_debt_settled
    ActivityType.PERSON_CREATED -> R.string.activity_type_person_created
    ActivityType.PERSON_UPDATED -> R.string.activity_type_person_updated
    ActivityType.PERSON_DELETED -> R.string.activity_type_person_deleted
}
