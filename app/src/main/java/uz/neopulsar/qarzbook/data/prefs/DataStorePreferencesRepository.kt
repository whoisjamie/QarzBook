package uz.neopulsar.qarzbook.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

class DataStorePreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val localeCache: LocaleCache,
) : PreferencesRepository {

    override val preferences: Flow<UserPreferences> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { prefs -> prefs.toUserPreferences() }

    override suspend fun setLocale(localeTag: String) {
        dataStore.edit { prefs ->
            prefs[Keys.LOCALE] = localeTag
        }
        // Keep the synchronous cache in sync so the next activity picks the language up instantly.
        localeCache.localeTag = localeTag
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        dataStore.edit { prefs -> prefs[Keys.THEME] = themeMode.name }
    }

    override suspend fun setDefaultCurrency(currency: Currency) {
        dataStore.edit { prefs -> prefs[Keys.CURRENCY] = currency.code }
    }

    override suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.ONBOARDING_COMPLETE] = complete }
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.REMINDERS_ENABLED] = enabled }
    }

    override suspend fun setReminderTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    override suspend fun setDueSoonDays(days: Int) {
        dataStore.edit { prefs -> prefs[Keys.DUE_SOON_DAYS] = days.coerceIn(1, 30) }
    }

    private fun Preferences.toUserPreferences(): UserPreferences = UserPreferences(
        localeTag = this[Keys.LOCALE] ?: UserPreferences.DEFAULT_LOCALE,
        themeMode = this[Keys.THEME]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.SYSTEM,
        defaultCurrency = this[Keys.CURRENCY]?.let { code ->
            Currency.fromCode(code)
        } ?: Currency.default,
        onboardingComplete = this[Keys.ONBOARDING_COMPLETE] ?: false,
        remindersEnabled = this[Keys.REMINDERS_ENABLED] ?: false,
        reminderHour = this[Keys.REMINDER_HOUR] ?: UserPreferences.DEFAULT_REMINDER_HOUR,
        reminderMinute = this[Keys.REMINDER_MINUTE] ?: UserPreferences.DEFAULT_REMINDER_MINUTE,
        dueSoonDays = this[Keys.DUE_SOON_DAYS] ?: UserPreferences.DEFAULT_DUE_SOON_DAYS,
    )

    private object Keys {
        val LOCALE = stringPreferencesKey("locale")
        val THEME = stringPreferencesKey("theme_mode")
        val CURRENCY = stringPreferencesKey("default_currency")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val DUE_SOON_DAYS = intPreferencesKey("due_soon_days")
    }
}
