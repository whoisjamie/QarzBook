package uz.neopulsar.qarzbook.feature.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.domain.model.DebtDirection
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.ui.components.*
import uz.neopulsar.qarzbook.ui.currentLocale
import uz.neopulsar.qarzbook.ui.formatDate
import uz.neopulsar.qarzbook.ui.formatMoney
import uz.neopulsar.qarzbook.ui.theme.LocalQarzBookColors
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.format.DateTimeFormatter

@Composable
fun InsightsScreen(onOpenActivity: () -> Unit, onOpenUpcoming: () -> Unit, onOpenDebt: (Long) -> Unit, onOpenPerson: (Long) -> Unit,
    modifier: Modifier = Modifier, viewModel: InsightsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalQarzBookColors.current
    val summary = state.summary
    Column(modifier.fillMaxSize()) {
        QarzBookHeader(stringResource(R.string.insights_title), subtitle = stringResource(R.string.insights_subtitle))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (state.isLoading) item { LoadingState() }
            else {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.availableCurrencies.forEach { currency -> FilterChip(state.selectedCurrency == currency, { viewModel.selectCurrency(currency) }, label = { Text(currency.code) }) }
                    }
                }
                if (!state.hasData) item { EmptyState(stringResource(R.string.insights_no_data), stringResource(R.string.insights_no_data_body)) }
                if (summary != null) {
                    item { BalanceOverview(summary, state.selectedCurrency) }
                    if (summary.overdueCount > 0) item {
                        Surface(shape = MaterialTheme.shapes.large, color = colors.negativeContainer) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.insights_overdue_alert), style = MaterialTheme.typography.titleMedium, color = colors.negative)
                                Text(androidx.compose.ui.res.pluralStringResource(R.plurals.insights_overdue_body, summary.overdueCount, summary.overdueCount), style = MaterialTheme.typography.bodyMedium)
                                TextButton(onOpenUpcoming) { Text(stringResource(R.string.review_due_debts)) }
                            }
                        }
                    }
                    item {
                        QarzBookCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(stringResource(R.string.insights_asset_exposure), style = MaterialTheme.typography.titleMedium)
                                ExposureDonut(summary.receivableMinor, summary.payableMinor)
                                LabeledValue(stringResource(R.string.home_receivable), formatMoney(summary.receivableMinor, state.selectedCurrency), valueColor = colors.positive)
                                LabeledValue(stringResource(R.string.home_payable), formatMoney(summary.payableMinor, state.selectedCurrency), valueColor = colors.negative)
                            }
                        }
                    }
                    item { SectionHeader(stringResource(R.string.insights_by_month)) }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TimeHorizon.entries.forEach { horizon -> FilterChip(state.timeHorizon == horizon, { viewModel.setTimeHorizon(horizon) }, label = { Text(stringResource(horizon.labelRes())) }) }
                        }
                    }
                    item {
                        QarzBookCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                MonthlyChart(state.monthly, state.selectedCurrency)
                                Text(stringResource(R.string.chart_explanation), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        QarzBookCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(stringResource(R.string.insights_counts), style = MaterialTheme.typography.titleMedium)
                                LabeledValue(stringResource(R.string.debt_status_active), summary.activeCount.toString())
                                LabeledValue(stringResource(R.string.debt_status_overdue), summary.overdueCount.toString(), valueColor = colors.negative)
                                LabeledValue(stringResource(R.string.debt_status_settled), summary.settledCount.toString())
                            }
                        }
                    }
                    if (state.topContacts.isNotEmpty()) item { SectionHeader(stringResource(R.string.insights_top_contacts)) }
                    items(state.topContacts, key = { "person_${it.personId}" }) { contact ->
                        QarzBookCard(Modifier.fillMaxWidth(), onClick = { onOpenPerson(contact.personId) }) {
                            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                InitialsAvatar(contact.name)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(contact.name, style = MaterialTheme.typography.titleMedium)
                                    Text(formatMoney(contact.amountMinor, state.selectedCurrency), style = MaterialTheme.typography.bodyLarge, color = colors.positive)
                                }
                            }
                        }
                    }
                    if (state.upcoming.isNotEmpty()) item { SectionHeader(stringResource(R.string.home_upcoming), action = { TextButton(onOpenUpcoming) { Text(stringResource(R.string.home_view_all)) } }) }
                    items(state.upcoming.take(5), key = { "debt_${it.id}" }) { debt ->
                        QarzBookCard(Modifier.fillMaxWidth(), onClick = { onOpenDebt(debt.id) }) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(debt.personName, style = MaterialTheme.typography.titleMedium)
                                DirectionBadge(debt.direction)
                                Text(formatMoney(debt.amountMinor, debt.currency), style = MaterialTheme.typography.titleMedium,
                                    color = if (debt.direction == DebtDirection.LENT) colors.positive else colors.negative)
                                Text(formatDate(debt.dueOn), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item { OutlinedButton(onOpenActivity, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.activity_title)) } }
                item { OfflineNote() }
            }
        }
    }
}

@Composable
private fun ExposureDonut(receivable: Long, payable: Long) {
    val total = BigDecimal.valueOf(receivable).add(BigDecimal.valueOf(payable))
    val ratio = if (total.signum() == 0) 0f else BigDecimal.valueOf(receivable).divide(total, 6, RoundingMode.HALF_UP).toFloat()
    val colors = LocalQarzBookColors.current
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(132.dp)) {
            val stroke = Stroke(14.dp.toPx())
            drawArc(track, 0f, 360f, false, style = stroke)
            if (total.signum() > 0) {
                drawArc(colors.positive, -90f, 360f * ratio, false, style = stroke)
                drawArc(colors.negative, -90f + 360f * ratio, 360f * (1f - ratio), false, style = stroke)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.payment_portion, (ratio * 100).toInt()), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.home_receivable), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun MonthlyChart(points: List<MonthPoint>, currency: Currency) {
    val max = points.maxOfOrNull { maxOf(it.amountMinor, it.paidMinor) } ?: 0L
    val locale = currentLocale()
    val colors = LocalQarzBookColors.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.chart_received), color = colors.positive, style = MaterialTheme.typography.labelMedium)
        Text(stringResource(R.string.chart_paid), color = colors.negative, style = MaterialTheme.typography.labelMedium)
    }
    Row(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        points.forEach { point ->
            val label = point.month.atDay(1).format(DateTimeFormatter.ofPattern("MMM", locale))
            val description = stringResource(R.string.chart_point, label, formatMoney(point.amountMinor, currency), formatMoney(point.paidMinor, currency))
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = description }, horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    ChartBar(point.amountMinor, max, colors.positive, Modifier.weight(1f))
                    ChartBar(point.paidMinor, max, colors.negative, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
    Text(stringResource(R.string.insights_chart_max, formatMoney(max, currency)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    // Exact values are also available as text, not only through bar geometry or TalkBack.
    points.filter { it.amountMinor > 0 || it.paidMinor > 0 }.forEach { point ->
        val label = point.month.atDay(1).format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
        Text(stringResource(R.string.chart_point, label, formatMoney(point.amountMinor, currency), formatMoney(point.paidMinor, currency)), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ChartBar(value: Long, max: Long, color: Color, modifier: Modifier) {
    val fraction = if (max <= 0L) 0f else BigDecimal.valueOf(value).divide(BigDecimal.valueOf(max), 6, RoundingMode.HALF_UP).toFloat()
    Box(modifier.fillMaxHeight(if (value == 0L) 0.01f else fraction.coerceAtLeast(0.025f))
        .background(if (value == 0L) MaterialTheme.colorScheme.outlineVariant else color, RoundedCornerShape(4.dp)))
}

private fun TimeHorizon.labelRes() = when (this) {
    TimeHorizon.DAYS_7 -> R.string.horizon_7_days; TimeHorizon.DAYS_30 -> R.string.horizon_30_days
    TimeHorizon.MONTHS_6 -> R.string.horizon_6_months; TimeHorizon.YEAR_1 -> R.string.horizon_1_year
}
