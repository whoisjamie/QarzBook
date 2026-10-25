package uz.neopulsar.qarzbook.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.CurrencySummary
import uz.neopulsar.qarzbook.ui.formatMoney
import uz.neopulsar.qarzbook.ui.theme.LocalQarzBookColors

@Composable
fun BalanceOverview(summary: CurrencySummary?, currency: Currency, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val moneyColors = LocalQarzBookColors.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(24.dp), color = scheme.primaryContainer) {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(scheme.primaryContainer, scheme.surfaceContainer))).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.home_net), style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer)
                    Text(currency.code, style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer)
                }
                Text(formatMoney(summary?.netMinor ?: 0L, currency), style = MaterialTheme.typography.headlineMedium,
                    color = scheme.onPrimaryContainer)
                Text(stringResource(R.string.balance_explanation), style = MaterialTheme.typography.bodySmall, color = scheme.onPrimaryContainer)
            }
        }
        BoxWithConstraints {
            val stacked = maxWidth < 340.dp || LocalDensity.current.fontScale > 1.2f
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BalanceMetric(stringResource(R.string.home_receivable), formatMoney(summary?.receivableMinor ?: 0, currency), moneyColors.positive)
                    BalanceMetric(stringResource(R.string.home_payable), formatMoney(summary?.payableMinor ?: 0, currency), moneyColors.negative)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BalanceMetric(stringResource(R.string.home_receivable), formatMoney(summary?.receivableMinor ?: 0, currency), moneyColors.positive, Modifier.weight(1f))
                    BalanceMetric(stringResource(R.string.home_payable), formatMoney(summary?.payableMinor ?: 0, currency), moneyColors.negative, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BalanceMetric(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    QarzBookCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        }
    }
}

@Composable
fun OfflineNote(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Lock, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.offline_note), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
    }
}
