package uz.neopulsar.qarzbook.data.prefs

import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** Persistent user preferences backed by DataStore. */
interface PreferencesRepository {

    val preferences: Flow<UserPreferences>

    suspend fun setLocale(localeTag: String)

    suspend fun setThemeMode(themeMode: ThemeMode)

    suspend fun setDefaultCurrency(currency: Currency)

    suspend fun setOnboardingComplete(complete: Boolean)

    suspend fun setRemindersEnabled(enabled: Boolean)

    suspend fun setReminderTime(hour: Int, minute: Int)

    suspend fun setDueSoonDays(days: Int)
}
