package uz.neopulsar.qarzbook.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.DebtStatus
import uz.neopulsar.qarzbook.ui.formatDate
import uz.neopulsar.qarzbook.ui.formatMoney
import uz.neopulsar.qarzbook.ui.model.DebtItem
import uz.neopulsar.qarzbook.ui.theme.AmountTextStyle
import uz.neopulsar.qarzbook.ui.theme.LocalQarzBookColors

/**
 * Row of the debt list.
 *
 * Shows the owner, the direction, the derived status, a repayment progress bar and the exact
 * remaining amount — following the Emerald Ledger Stitch reference.
 */
@Composable
fun DebtCard(
    item: DebtItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    QarzBookCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top row: avatar, name/direction, status, amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                InitialsAvatar(name = item.personName)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = item.personName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DirectionBadge(direction = item.direction)
                        StatusChip(status = item.status, dueSoon = item.dueSoon)
                    }
                    Text(
                        text = buildSubtitle(item),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AmountText(
                    text = formatMoney(item.outstandingMinor, item.currency),
                    positive = when (item.direction) {
                        DebtDirection.LENT -> true
                        DebtDirection.BORROWED -> false
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.size(width = 130.dp, height = 40.dp),
                )
            }

            // Repayment progress bar (shown only when not settled and principal > 0)
            if (item.principalMinor > 0L && item.status != DebtStatus.SETTLED) {
                RepaymentProgressRow(
                    principalMinor = item.principalMinor,
                    repaidMinor = item.repaidMinor,
                    currency = item.currency,
                )
            }
        }
    }
}

@Composable
private fun RepaymentProgressRow(
    principalMinor: Long,
    repaidMinor: Long,
    currency: uz.neopulsar.qarzbook.domain.model.Currency,
) {
    val extended = LocalQarzBookColors.current
    val percent = if (principalMinor > 0L) (repaidMinor * 100 / principalMinor).toFloat() else 0f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$percent% repaid",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Orig: ${formatMoney(principalMinor, currency)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Background track
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(2.dp),
                    ),
            )
            // Filled portion
            Box(
                modifier = Modifier
                    .weight(percent.coerceAtLeast(0f).coerceAtMost(100f) / 100f)
                    .height(4.dp)
                    .background(
                        color = extended.positive,
                        shape = RoundedCornerShape(2.dp),
                    ),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun buildSubtitle(item: DebtItem): String {
    val original = formatMoney(item.principalMinor, item.currency)
    val due = item.dueOn?.let { formatDate(it) }
    return if (due != null) {
        "$original · $due"
    } else {
        original
    }
}
