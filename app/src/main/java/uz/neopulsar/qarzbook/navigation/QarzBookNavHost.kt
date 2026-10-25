package uz.neopulsar.qarzbook.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import uz.neopulsar.qarzbook.feature.activity.ActivityScreen
import uz.neopulsar.qarzbook.feature.upcoming.UpcomingScreen
import uz.neopulsar.qarzbook.feature.debts.AddEditDebtScreen
import uz.neopulsar.qarzbook.feature.debts.DebtDetailScreen
import uz.neopulsar.qarzbook.feature.debts.DebtsScreen
import uz.neopulsar.qarzbook.feature.home.HomeScreen
import uz.neopulsar.qarzbook.feature.insights.InsightsScreen
import uz.neopulsar.qarzbook.feature.onboarding.OnboardingScreen
import uz.neopulsar.qarzbook.feature.people.AddEditPersonScreen
import uz.neopulsar.qarzbook.feature.people.PeopleScreen
import uz.neopulsar.qarzbook.feature.people.PersonDetailScreen
import uz.neopulsar.qarzbook.feature.settings.SettingsScreen
import uz.neopulsar.qarzbook.feature.settings.SettingsSection
import uz.neopulsar.qarzbook.feature.start.StartScreen

@Composable
fun QarzBookNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Destinations.START,
        modifier = modifier,
    ) {
        composable(Destinations.START) {
            StartScreen(
                onFinished = { destination ->
                    navController.navigate(destination) {
                        popUpTo(Destinations.START) { inclusive = true }
                    }
                },
            )
        }

        composable(Destinations.ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(Destinations.HOME) {
                        popUpTo(Destinations.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(Destinations.HOME) {
            HomeScreen(
                onAddDebt = { direction -> navController.navigate(Destinations.debtForm(direction = direction)) },
                onOpenDebt = { debtId -> navController.navigate(Destinations.debtDetail(debtId)) },
                onOpenSettings = { navController.navigate(Destinations.SETTINGS) },
                onViewAllDebts = { navController.navigate(Destinations.DEBTS) },
                onOpenUpcoming = { navController.navigate(Destinations.UPCOMING) },
                onOpenActivity = { navController.navigate(Destinations.ACTIVITY) },
            )
        }

        composable(Destinations.DEBTS) {
            DebtsScreen(
                onAddDebt = { navController.navigate(Destinations.debtForm()) },
                onOpenDebt = { debtId -> navController.navigate(Destinations.debtDetail(debtId)) },
            )
        }

        composable(Destinations.PEOPLE) {
            PeopleScreen(
                onAddPerson = { navController.navigate(Destinations.personForm()) },
                onOpenPerson = { personId ->
                    navController.navigate(Destinations.personDetail(personId))
                },
            )
        }

        composable(Destinations.INSIGHTS) {
            InsightsScreen(
                onOpenActivity = { navController.navigate(Destinations.ACTIVITY) },
                onOpenUpcoming = { navController.navigate(Destinations.UPCOMING) },
                onOpenDebt = { navController.navigate(Destinations.debtDetail(it)) },
                onOpenPerson = { navController.navigate(Destinations.personDetail(it)) },
            )
        }

        composable(Destinations.UPCOMING) {
            UpcomingScreen(onBack = { navController.popBackStack() }, onOpenDebt = { navController.navigate(Destinations.debtDetail(it)) })
        }

        composable(Destinations.ACTIVITY) {
            ActivityScreen(onBack = { navController.popBackStack() })
        }

        composable(Destinations.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() }, onOpenSection = { navController.navigate("settings/${it.name}") })
        }

        composable("settings/{section}") { entry ->
            val section = SettingsSection.entries.firstOrNull { it.name == entry.arguments?.getString("section") }
            SettingsScreen(onBack = { navController.popBackStack() }, onOpenSection = {}, section = section)
        }

        composable(
            route = Destinations.DEBT_DETAIL,
            arguments = listOf(
                navArgument(Destinations.ARG_DEBT_ID) { type = NavType.LongType },
            ),
        ) { entry ->
            val debtId = entry.arguments?.getLong(Destinations.ARG_DEBT_ID) ?: 0L
            DebtDetailScreen(
                debtId = debtId,
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(Destinations.debtForm(id)) },
            )
        }

        composable(
            route = Destinations.DEBT_FORM,
            arguments = listOf(
                navArgument(Destinations.ARG_DEBT_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument(Destinations.ARG_DIRECTION) { type = NavType.StringType; defaultValue = "LENT" },
                navArgument(Destinations.ARG_PERSON_ID) { type = NavType.LongType; defaultValue = -1L },
            ),
        ) { entry ->
            val rawId = entry.arguments?.getLong(Destinations.ARG_DEBT_ID) ?: -1L
            AddEditDebtScreen(
                onBack = { navController.popBackStack() },
                onSaved = { id ->
                    navController.popBackStack()
                    if (rawId <= 0L) navController.navigate(Destinations.debtDetail(id))
                },
            )
        }

        composable(
            route = Destinations.PERSON_DETAIL,
            arguments = listOf(
                navArgument(Destinations.ARG_PERSON_ID) { type = NavType.LongType },
            ),
        ) { entry ->
            val personId = entry.arguments?.getLong(Destinations.ARG_PERSON_ID) ?: 0L
            PersonDetailScreen(
                personId = personId,
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(Destinations.personForm(id)) },
                onAddDebt = { navController.navigate(Destinations.debtForm(personId = personId)) },
                onOpenDebt = { debtId -> navController.navigate(Destinations.debtDetail(debtId)) },
            )
        }

        composable(
            route = Destinations.PERSON_FORM,
            arguments = listOf(
                navArgument(Destinations.ARG_PERSON_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                },
            ),
        ) { entry ->
            val rawId = entry.arguments?.getLong(Destinations.ARG_PERSON_ID) ?: -1L
            AddEditPersonScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
    }
}
