package uz.neopulsar.qarzbook.ui

import android.content.Context
import android.content.res.Configuration
import uz.neopulsar.qarzbook.data.prefs.LocaleCache
import java.util.Locale

/**
 * Applies the language chosen by the user.
 *
 * The activity has to be wrapped before it is created, therefore the last known language tag is
 * read from the synchronous [LocaleCache] mirror (the DataStore preference stays the source of
 * truth and refreshes the mirror).
 */
object LocaleContextWrapper {

    fun wrap(context: Context): Context {
        val tag = LocaleCache(context).localeTag
        val locale = if (tag == uz.neopulsar.qarzbook.data.prefs.UserPreferences.SYSTEM_LOCALE) {
            android.content.res.Resources.getSystem().configuration.locales[0]
        } else Locale.forLanguageTag(tag)
        if (locale.language.isNotEmpty()) {
            Locale.setDefault(locale)
        }
        val configuration = Configuration(context.resources.configuration)
        if (locale.language.isNotEmpty()) {
            configuration.setLocale(locale)
            configuration.setLayoutDirection(locale)
        }
        return context.createConfigurationContext(configuration)
    }
}
