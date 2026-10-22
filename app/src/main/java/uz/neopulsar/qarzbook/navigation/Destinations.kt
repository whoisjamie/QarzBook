package uz.neopulsar.qarzbook.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import uz.neopulsar.qarzbook.R

/**
 * All routes of the app.
 *
 * The routes are plain strings instead of a serialized model: the app deliberately avoids an extra
 * serialization dependency and keeps the whole navigation surface small and explicit.
 */
object Destinations {

    const val START = "start"
    const val ONBOARDING = "onboarding"

    const val HOME = "home"
    const val DEBTS = "debts"
    const val PEOPLE = "people"
    const val INSIGHTS = "insights"
    const val ACTIVITY = "activity"
    const val SETTINGS = "settings"

    const val DEBT_DETAIL = "debt/{debtId}"
    const val DEBT_FORM = "debt_form?debtId={debtId}"
    const val PERSON_DETAIL = "person/{personId}"
    const val PERSON_FORM = "person_form?personId={personId}"

    const val ARG_DEBT_ID = "debtId"
    const val ARG_PERSON_ID = "personId"

    fun debtDetail(debtId: Long): String = "debt/$debtId"

    fun debtForm(debtId: Long? = null): String =
        if (debtId == null) "debt_form" else "debt_form?debtId=$debtId"

    fun personDetail(personId: Long): String = "person/$personId"

    fun personForm(personId: Long? = null): String =
        if (personId == null) "person_form" else "person_form?personId=$personId"
}

/** The entries of the bottom navigation bar. */
enum class BottomTab(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME(Destinations.HOME, R.string.nav_home, Icons.Filled.Home),
    DEBTS(Destinations.DEBTS, R.string.nav_debts, Icons.AutoMirrored.Filled.List),
    PEOPLE(Destinations.PEOPLE, R.string.nav_people, Icons.Filled.Person),
    INSIGHTS(Destinations.INSIGHTS, R.string.nav_insights, Icons.Filled.Star),
    ;

    companion object {
        fun fromRoute(route: String?): BottomTab? = entries.firstOrNull { it.route == route }
    }
}
