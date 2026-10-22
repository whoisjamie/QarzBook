package uz.neopulsar.qarzbook.data.prefs

import android.content.Context
import android.content.SharedPreferences

/**
 * Synchronous mirror of the selected language.
 *
 * The language has to be applied while the activity is being attached, long before a DataStore
 * read could complete, therefore a tiny [SharedPreferences] entry keeps the last known tag
 * available immediately. DataStore stays the single source of truth – this cache is refreshed
 * whenever the preference changes.
 */
class LocaleCache(context: Context) {

    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** Last known language tag, e.g. `en` or `uz-Latn`. */
    var localeTag: String
        get() = preferences.getString(KEY_LOCALE, null) ?: UserPreferences.DEFAULT_LOCALE
        set(value) {
            preferences.edit().putString(KEY_LOCALE, value).apply()
        }

    private companion object {
        const val FILE_NAME = "qarzbook_locale_cache"
        const val KEY_LOCALE = "locale_tag"
    }
}
