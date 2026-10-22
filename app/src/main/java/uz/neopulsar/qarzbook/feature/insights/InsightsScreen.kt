package uz.neopulsar.qarzbook.feature.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.feature.insights.TimeHorizon
import uz.neopulsar.qarzbook.ui.components.EmptyState
import uz.neopulsar.qarzbook.ui.components.InitialsAvatar
import uz.neopulsar.qarzbook.ui.components.LabeledValue
import uz.neopulsar.qarzbook.ui.components.QarzBookCard
import uz.neopulsar.qarzbook.ui.components.QarzBookHeader
import uz.neopulsar.qarzbook.ui.components.SectionHeader
import uz.neopulsar.qarzbook.ui.currencyLabel
import uz.neopulsar.qarzbook.ui.currentLocale
import uz.neopulsar.qarzbook.ui.formatMoney
import uz.neopulsar.qarzbook.ui.theme.LocalQarzBookColors
import uz.neopulsar.qarzbook.ui.theme.QarzBookSpacing
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * Statistics about the ledger: totals per currency, the repayment history of the last months and
 * the people the user has the most money outstanding with.
 *
 * Aligned with the Emerald Ledger Stitch reference (financial_insights).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    onOpenActivity: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val extended = LocalQarzBookColors.current
    val summary = state.summary

    Column(modifier = modifier.fillMaxSize()) {
        QarzBookHeader(title = stringResource(R.string.insights_title))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = QarzBookSpacing.screenHorizontalMargin,
                end = QarzBookSpacing.screenHorizontalMargin,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(QarzBookSpacing.listItemSpacing),
        ) {
            // Currency switcher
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
                                label = {
                                    Text(text = "${currency.code} · ${currencyLabel(currency)}")
                                },
                            )
                        }
                    }
                }
            }

            // Time horizon filter chips
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TimeHorizon.entries.forEach { horizon ->
                        FilterChip(
                            selected = state.timeHorizon == horizon,
                            onClick = { viewModel.setTimeHorizon(horizon) },
                            label = {
                                Text(
                                    text = stringResource(when (horizon) {
                                        TimeHorizon.DAYS_7 -> R.string.horizon_7_days
                                        TimeHorizon.DAYS_30 -> R.string.horizon_30_days
                                        TimeHorizon.MONTHS_6 -> R.string.horizon_6_months
                                        TimeHorizon.YEAR_1 -> R.string.horizon_1_year
                                    }),
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                }
            }

            if (!state.hasData) {
                item {
                    EmptyState(
                        title = stringResource(R.string.insights_no_data),
                        body = stringResource(R.string.insights_no_data_body),
                    )
                }
            }

            // Key Metrics / Balance Overview Card
            if (summary != null) {
                item {
                    QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Net Capital Position Hero
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.insights_net_position),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatMoney(summary.netMinor, state.selectedCurrency),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = if (summary.netMinor >= 0L) extended.positive else extended.negative,
                                    )
                                    Text(
                                        text = stringResource(R.string.insights_net_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            if (summary.netMinor >= 0L) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(16.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (summary.netMinor >= 0L) "+" else "−",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (summary.netMinor >= 0L) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }

                            // Receivables & Payables Split Tiles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                InsightMetricTile(
                                    modifier = Modifier.weight(1f),
                                    label = stringResource(R.string.insights_receivable),
                                    value = formatMoney(summary.receivableMinor, state.selectedCurrency),
                                    subtitle = stringResource(R.string.insights_receivable_subtitle, summary.activeCount),
                                    color = extended.positive,
                                )
                                InsightMetricTile(
                                    modifier = Modifier.weight(1f),
                                    label = stringResource(R.string.insights_payable),
                                    value = formatMoney(summary.payableMinor, state.selectedCurrency),
                                    subtitle = stringResource(R.string.insights_payable_subtitle, summary.activeCount),
                                    color = extended.negative,
                                )
                            }

                            // Micro Metrics Ribbon
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MicroMetricChip(
                                    label = stringResource(R.string.insights_repaid_this_month, formatMoney(summary.repaidMinor, state.selectedCurrency)),
                                    color = extended.positive,
                                )
                                if (summary.overdueCount > 0) {
                                    MicroMetricChip(
                                        label = stringResource(R.string.insights_overdue_count, summary.overdueCount),
                                        color = extended.negative,
                                    )
                                }
                            }

                            androidx.compose.material3.HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )

                            // Asset Exposure Ratio (simplified)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = stringResource(R.string.insights_asset_exposure),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.insights_exposure_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                ExposureDonut(
                                    receivableMinor = summary.receivableMinor,
                                    payableMinor = summary.payableMinor,
                                    totalMinor = summary.receivableMinor + summary.payableMinor,
                                )
                            }

                            LabeledValue(
                                label = stringResource(R.string.insights_repaid),
                                value = formatMoney(
                                    summary.repaidMinor,
                                    state.selectedCurrency,
                                ),
                            )
                            LabeledValue(
                                label = stringResource(R.string.insights_counts),
                                value = summary.debtCount.toString(),
                            )
                        }
                    }
                }
            }

            // Critical Actionable Notification Cards
            item {
                UrgentCards(
                    overdueCount = summary?.overdueCount ?: 0,
                    repaidMinor = summary?.repaidMinor ?: 0L,
                    currency = state.selectedCurrency,
                )
            }

            // Repayment Velocity Bar Chart
            if (state.monthly.isNotEmpty() && state.hasData) {
                item {
                    SectionHeader(title = stringResource(R.string.insights_by_month))
                }
                item {
                    QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MonthlyChart(
                                points = state.monthly,
                                currency = state.selectedCurrency,
                            )
                        }
                    }
                }
            }

            // Ledger Health Portfolio (Status Breakdown)
            if (summary != null && summary.debtCount > 0) {
                item {
                    SectionHeader(title = stringResource(R.string.insights_ledger_health))
                }
                item {
                    QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.insights_health_score),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "80% Healthy",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = extended.positive,
                                )
                            }
                            // Segmented progress bar
                            Row(
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val total = summary.debtCount.toFloat()
                                Box(
                                    modifier = Modifier
                                        .weight(summary.activeCount / total)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(2.dp)),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(summary.overdueCount / total)
                                        .fillMaxHeight()
                                        .background(extended.negative, shape = RoundedCornerShape(2.dp)),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(summary.settledCount / total)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(2.dp)),
                                )
                            }
                            // Metric badges
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HealthBadge(
                                    color = MaterialTheme.colorScheme.primary,
                                    label = stringResource(R.string.insights_active_debts),
                                    value = summary.activeCount.toString(),
                                    subtitle = stringResource(R.string.insights_records_count, summary.activeCount),
                                )
                                HealthBadge(
                                    color = extended.negative,
                                    label = stringResource(R.string.insights_overdue),
                                    value = summary.overdueCount.toString(),
                                    subtitle = stringResource(R.string.insights_overdue_detail),
                                )
                                HealthBadge(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    label = stringResource(R.string.insights_settled),
                                    value = summary.settledCount.toString(),
                                    subtitle = stringResource(R.string.insights_historical_count),
                                )
                            }
                        }
                    }
                }
            }

            // Top Counterparty Exposure Ranking
            if (state.topContacts.isNotEmpty()) {
                item {
                    SectionHeader(title = stringResource(R.string.insights_top_contacts))
                }
                items(
                    count = state.topContacts.size,
                    key = { index -> state.topContacts[index].personId },
                ) { index ->
                    val contact = state.topContacts[index]
                    QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                InitialsAvatar(name = contact.name)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.insights_owes_you),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = formatMoney(contact.amountMinor, state.selectedCurrency),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extended.positive,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(2.dp)),
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Due Horizon
            if (state.upcoming.isNotEmpty()) {
                item {
                    SectionHeader(title = stringResource(R.string.insights_upcoming_horizon))
                }
                items(
                    count = state.upcoming.size,
                    key = { index -> state.upcoming[index].personName },
                ) { index ->
                    val upcoming = state.upcoming[index]
                    QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, shape = CircleShape),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = upcoming.personName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.insights_due_in,
                                        upcoming.daysUntilDue,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = formatMoney(upcoming.amountMinor, upcoming.currency),
                                style = MaterialTheme.typography.titleMedium,
                                color = extended.negative,
                            )
                        }
                    }
                }
            }

            item {
                TextButton(
                    onClick = onOpenActivity,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.activity_title))
                }
            }

            // Local Encryption & Privacy Guarantee Footer
            item {
                QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(16.dp).background(MaterialTheme.colorScheme.primary, shape = CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "✓",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                            Text(
                                text = stringResource(R.string.insights_on_device_analytics),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = stringResource(R.string.insights_privacy_footer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** Insight metric tile with label, value, subtitle and color. */
@Composable
private fun InsightMetricTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    subtitle: String,
    color: Color,
) {
    QarzBookCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier.size(16.dp).background(color, shape = RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "●",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = color,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Micro metric chip for the ribbon. */
@Composable
private fun MicroMetricChip(
    label: String,
    color: Color,
) {
    val extended = LocalQarzBookColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 12.dp)
            .background(
                if (color == extended.negative) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(8.dp),
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier.size(14.dp).background(color, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "●",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = color,
            )
        }
    }
}

/** Simplified exposure donut using Box arcs. */
@Composable
private fun ExposureDonut(
    receivableMinor: Long,
    payableMinor: Long,
    totalMinor: Long,
) {
    Box(
        modifier = Modifier.size(90.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Background track
        Box(
            modifier = Modifier.size(90.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.size(70.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, shape = CircleShape),
            )
        }
        // Center text
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (totalMinor > 0L) totalMinor.toString() else "0",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "soʻm",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Urgent cards: overdue alert and recovery velocity. */
@Composable
private fun UrgentCards(
    overdueCount: Int,
    repaidMinor: Long,
    currency: uz.neopulsar.qarzbook.domain.model.Currency,
) {
    val extended = LocalQarzBookColors.current

    // Overdue alert card
    if (overdueCount > 0) {
        QarzBookCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(20.dp).background(extended.negative, shape = CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "!",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                    Text(
                        text = stringResource(R.string.insights_overdue_alert),
                        style = MaterialTheme.typography.titleMedium,
                        color = extended.negative,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.insights_overdue_body,
                        overdueCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                androidx.compose.material3.Button(
                    onClick = {},
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = extended.negative,
                        contentColor = androidx.compose.ui.graphics.Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(text = stringResource(R.string.insights_send_reminder))
                }
            }
        }
    }

    // Recovery velocity card
    QarzBookCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, shape = CircleShape),
                )
                Text(
                    text = stringResource(R.string.insights_recovery_velocity),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stringResource(
                    R.string.insights_recovery_body,
                    formatMoney(repaidMinor, currency),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Health badge for the status breakdown. */
@Composable
private fun HealthBadge(
    color: Color,
    label: String,
    value: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(24.dp).background(color.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.size(12.dp).background(color, shape = RoundedCornerShape(6.dp)),
            )
        }
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun monthLabel(month: YearMonth, locale: java.util.Locale): String {
    val formatter = DateTimeFormatter.ofPattern("MMM", locale)
    return month.atDay(1).format(formatter)
}

/** Simple bar chart of the repaid amounts of the last months. */
@Composable
private fun MonthlyChart(
    points: List<MonthPoint>,
    currency: uz.neopulsar.qarzbook.domain.model.Currency,
) {
    val maxValue = points.maxOfOrNull { it.amountMinor } ?: 0L
    val locale = currentLocale()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            points.forEach { point ->
                val fraction = if (maxValue > 0L) {
                    (point.amountMinor.toDouble() / maxValue.toDouble()).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .fillMaxWidth()
                            .fillMaxHeight(if (point.amountMinor > 0L) fraction.coerceAtLeast(0.04f) else 0.02f)
                            .background(
                                if (point.amountMinor > 0L) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            points.forEach { point ->
                Text(
                    text = monthLabel(point.month, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Text(
            text = stringResource(
                R.string.insights_chart_max,
                formatMoney(maxValue, currency),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
