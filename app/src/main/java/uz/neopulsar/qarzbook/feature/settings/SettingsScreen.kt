package uz.neopulsar.qarzbook.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import uz.neopulsar.qarzbook.ui.components.OfflineNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.neopulsar.qarzbook.R
import uz.neopulsar.qarzbook.data.export.ImportMode
import uz.neopulsar.qarzbook.data.prefs.UserPreferences
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.ThemeMode
import uz.neopulsar.qarzbook.ui.components.InfoNote
import uz.neopulsar.qarzbook.ui.components.QarzBookCard
import uz.neopulsar.qarzbook.ui.components.QarzBookHeader
import uz.neopulsar.qarzbook.ui.components.SectionHeader
import uz.neopulsar.qarzbook.ui.asString
import uz.neopulsar.qarzbook.ui.currentLocale
import uz.neopulsar.qarzbook.ui.currencyLabel
import uz.neopulsar.qarzbook.ui.findActivity
import uz.neopulsar.qarzbook.ui.rememberMessageSender
import uz.neopulsar.qarzbook.ui.theme.QarzBookSpacing
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Settings: language, theme, default currency, reminders and privacy information.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenSection: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier,
    section: SettingsSection? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val preferences = state.preferences
    var showTimePicker by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var importMode by remember { mutableStateOf(ImportMode.APPEND) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setRemindersEnabled(granted)
        if (!granted) showPermissionDialog = true
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> uri?.let(viewModel::exportCsv) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(viewModel::exportBackup) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            importMode = ImportMode.APPEND
            showImportDialog = true
        }
    }

    val sendMessage = rememberMessageSender()
    val message = state.message
    val messageText = message?.asString()
    LaunchedEffect(messageText) {
        if (messageText != null) {
            sendMessage(messageText)
            viewModel.onMessageShown()
        }
    }

    val enableReminders = {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setRemindersEnabled(true)
        }
    }

    if (section == null) {
        SettingsOverview(preferences, onBack, onOpenSection, modifier)
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        QarzBookHeader(
            title = stringResource(section.titleRes()),
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = QarzBookSpacing.screenHorizontalMargin),
            verticalArrangement = Arrangement.spacedBy(QarzBookSpacing.listItemSpacing),
        ) {
            if (section == SettingsSection.GENERAL) {
            SectionHeader(title = stringResource(R.string.settings_general))

            QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = preferences.localeTag == UserPreferences.SYSTEM_LOCALE,
                            onClick = { viewModel.setLanguage(UserPreferences.SYSTEM_LOCALE) { context.findActivity()?.recreate() } },
                            label = { Text(stringResource(R.string.language_system)) },
                        )
                        FilterChip(
                            selected = preferences.localeTag == UserPreferences.DEFAULT_LOCALE,
                            onClick = {
                                viewModel.setLanguage(UserPreferences.DEFAULT_LOCALE) {
                                    context.findActivity()?.recreate()
                                }
                            },
                            label = { Text(text = stringResource(R.string.language_english)) },
                        )
                        FilterChip(
                            selected = preferences.localeTag == UserPreferences.UZBEK_LATIN_LOCALE,
                            onClick = {
                                viewModel.setLanguage(UserPreferences.UZBEK_LATIN_LOCALE) {
                                    context.findActivity()?.recreate()
                                }
                            },
                            label = { Text(text = stringResource(R.string.language_uzbek)) },
                        )
                    }
                }
            }

            }
            if (section == SettingsSection.APPEARANCE) {
            QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = preferences.themeMode == mode,
                                onClick = { viewModel.setTheme(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                            ) {
                                Text(
                                    text = stringResource(
                                        when (mode) {
                                            ThemeMode.SYSTEM -> R.string.theme_system
                                            ThemeMode.LIGHT -> R.string.theme_light
                                            ThemeMode.DARK -> R.string.theme_dark
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            }
            if (section == SettingsSection.GENERAL) {
            QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_default_currency),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Currency.supported.forEach { currency ->
                            FilterChip(
                                selected = preferences.defaultCurrency == currency,
                                onClick = { viewModel.setDefaultCurrency(currency) },
                                label = {
                                    Text(text = "${currency.code} · ${currencyLabel(currency)}")
                                },
                            )
                        }
                    }
                }
            }

            }
            if (section == SettingsSection.REMINDERS) {
            SectionHeader(title = stringResource(R.string.settings_reminders))

            QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_reminders),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(R.string.settings_reminders_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = preferences.remindersEnabled,
                        onCheckedChange = { enabled ->
                            if (!enabled) {
                                viewModel.setRemindersEnabled(false)
                            } else {
                                enableReminders()
                            }
                        },
                    )
                }
            }

            QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_reminder_time),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = formatReminderTime(preferences.reminderHour, preferences.reminderMinute),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                    ) {
                        Text(text = stringResource(R.string.common_change))
                    }
                }
            }

            if (preferences.remindersEnabled && !notificationsAllowed(context)) {
                InfoNote(
                    text = stringResource(R.string.notification_permission_denied),
                    isWarning = true,
                )
            }

            QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_due_soon),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DUE_SOON_OPTIONS.forEach { days ->
                            FilterChip(
                                selected = preferences.dueSoonDays == days,
                                onClick = { viewModel.setDueSoonDays(days) },
                                label = {
                                    Text(
                                        text = androidx.compose.ui.res.pluralStringResource(
                                            R.plurals.settings_due_soon_value,
                                            days, days,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            }
            if (section == SettingsSection.DATA) {
            SectionHeader(title = stringResource(R.string.settings_data))
            if (state.isBusy) androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { csvLauncher.launch("qarzbook-${fileStamp()}.csv") },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.settings_export_csv))
                    }
                    OutlinedButton(
                        onClick = { backupLauncher.launch("qarzbook-backup-${fileStamp()}.json") },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.settings_export_json))
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.settings_import_json))
                    }
                    Text(
                        text = stringResource(R.string.settings_data_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            }
            if (section == SettingsSection.PRIVACY) {
            SectionHeader(title = stringResource(R.string.settings_privacy))
            InfoNote(text = stringResource(R.string.settings_privacy_body))

            SectionHeader(title = stringResource(R.string.settings_about))
            QarzBookCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.settings_about_body, appVersion()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            }
            OfflineNote()
            androidx.compose.foundation.layout.Spacer(
                modifier = Modifier.padding(bottom = 32.dp),
            )
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = {
                showImportDialog = false
                pendingImportUri = null
            },
            title = { Text(text = stringResource(R.string.import_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.import_dialog_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    ImportModeOption(
                        title = stringResource(R.string.import_mode_append),
                        summary = stringResource(R.string.import_mode_append_summary),
                        selected = importMode == ImportMode.APPEND,
                        onClick = { importMode = ImportMode.APPEND },
                    )
                    ImportModeOption(
                        title = stringResource(R.string.import_mode_replace),
                        summary = stringResource(R.string.import_mode_replace_summary),
                        selected = importMode == ImportMode.REPLACE,
                        onClick = { importMode = ImportMode.REPLACE },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uri = pendingImportUri
                        showImportDialog = false
                        pendingImportUri = null
                        if (uri != null) viewModel.importBackup(uri, importMode)
                    },
                ) {
                    Text(text = stringResource(R.string.import_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImportDialog = false
                        pendingImportUri = null
                    },
                ) {
                    Text(text = stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text(text = stringResource(R.string.notification_permission_title)) },
            text = { Text(text = stringResource(R.string.notification_permission_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionDialog = false
                        openAppNotificationSettings(context)
                    },
                ) {
                    Text(text = stringResource(R.string.notification_permission_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text(text = stringResource(R.string.common_close))
                }
            },
        )
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = preferences.reminderHour,
            initialMinute = preferences.reminderMinute,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(text = stringResource(R.string.settings_reminder_time)) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setReminderTime(timeState.hour, timeState.minute)
                        showTimePicker = false
                    },
                ) {
                    Text(text = stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(text = stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

private val DUE_SOON_OPTIONS = listOf(1, 3, 5, 7)

/** Reads the version name of the installed package. */
@Composable
private fun appVersion(): String {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
}

/** Formats the reminder time in the locale of the user. */
@Composable
private fun formatReminderTime(hour: Int, minute: Int): String {
    val locale = currentLocale()
    val formatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    return LocalTime.of(hour, minute).format(formatter)
}

/** True when the system allows the app to post notifications. */
private fun notificationsAllowed(context: Context): Boolean {
    if (!androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}

/** Timestamp used in the suggested file names of the export. */
private fun fileStamp(): String =
    DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")
        .withZone(ZoneId.systemDefault())
        .format(Instant.now())

/** Opens the system page where the notification permission can be granted. */
private fun openAppNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

/** One of the two ways a backup can be imported. */
@Composable
private fun ImportModeOption(
    title: String,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.padding(start = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}


enum class SettingsSection { GENERAL, APPEARANCE, REMINDERS, DATA, PRIVACY }

fun SettingsSection.titleRes(): Int = when (this) {
    SettingsSection.GENERAL -> R.string.settings_general
    SettingsSection.APPEARANCE -> R.string.settings_theme
    SettingsSection.REMINDERS -> R.string.settings_reminders
    SettingsSection.DATA -> R.string.settings_data
    SettingsSection.PRIVACY -> R.string.settings_privacy
}

@Composable
private fun SettingsOverview(preferences: UserPreferences, onBack: () -> Unit, onOpenSection: (SettingsSection) -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize()) {
        QarzBookHeader(stringResource(R.string.settings_title), onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            androidx.compose.material3.Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.settings_your_space), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.settings_space_body), style = MaterialTheme.typography.bodyMedium)
                }
            }
            SettingsSection.entries.forEach { section ->
                QarzBookCard(Modifier.fillMaxWidth(), onClick = { onOpenSection(section) }) {
                    Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(section.titleRes()), style = MaterialTheme.typography.titleMedium)
                            Text(when (section) {
                                SettingsSection.GENERAL -> stringResource(when (preferences.localeTag) { UserPreferences.UZBEK_LATIN_LOCALE -> R.string.language_uzbek; UserPreferences.SYSTEM_LOCALE -> R.string.language_system; else -> R.string.language_english }) + " · " + preferences.defaultCurrency.code
                                SettingsSection.APPEARANCE -> stringResource(when (preferences.themeMode) { ThemeMode.SYSTEM -> R.string.theme_system; ThemeMode.LIGHT -> R.string.theme_light; ThemeMode.DARK -> R.string.theme_dark })
                                SettingsSection.REMINDERS -> stringResource(R.string.settings_reminders_summary)
                                SettingsSection.DATA -> stringResource(R.string.settings_backup_hint)
                                SettingsSection.PRIVACY -> stringResource(R.string.offline_note)
                            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            OfflineNote()
        }
    }
}
