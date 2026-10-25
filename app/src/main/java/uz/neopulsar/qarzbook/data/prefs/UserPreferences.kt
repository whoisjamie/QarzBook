package uz.neopulsar.qarzbook.data.prefs

import uz.neopulsar.qarzbook.domain.model.Currency
import uz.neopulsar.qarzbook.domain.model.ThemeMode

/** All user preferences of the app. */
data class UserPreferences(
    /** BCP 47 language tag, e.g. `en` or `uz-Latn`. */
    val localeTag: String = SYSTEM_LOCALE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultCurrency: Currency = Currency.default,
    val onboardingComplete: Boolean = false,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = DEFAULT_REMINDER_HOUR,
    val reminderMinute: Int = DEFAULT_REMINDER_MINUTE,
    /** Days before the due date at which a debt is flagged as due soon. */
    val dueSoonDays: Int = DEFAULT_DUE_SOON_DAYS,
) {
    companion object {
        const val SYSTEM_LOCALE = "system"
        const val DEFAULT_LOCALE = "en"
        const val UZBEK_LATIN_LOCALE = "uz-Latn"
        const val DEFAULT_REMINDER_HOUR = 9
        const val DEFAULT_REMINDER_MINUTE = 0
        const val DEFAULT_DUE_SOON_DAYS = 3
    }
}
