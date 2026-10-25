package uz.neopulsar.qarzbook.ui

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.*
import uz.neopulsar.qarzbook.feature.home.HomeContent
import uz.neopulsar.qarzbook.feature.home.HomeUiState
import uz.neopulsar.qarzbook.ui.model.DebtItem
import uz.neopulsar.qarzbook.ui.theme.QarzBookTheme
import java.time.LocalDate
import java.util.Locale

class HomeLayoutTest {
    @get:Rule val compose = createComposeRule()
    private val date = LocalDate.of(2026, 10, 24)
    private val overdue = DebtItem(1, 1, "Aziza Karimova", DebtDirection.LENT, Currency.UZS,
        2_500_000, 400_000, 2_100_000, DebtStatus.OVERDUE, date.minusDays(1), false, "Course materials", 1)
    private val upcoming = DebtItem(2, 2, "Sardor Aliyev", DebtDirection.BORROWED, Currency.UZS,
        950_000, 0, 950_000, DebtStatus.ACTIVE, date.plusDays(2), true, null, 2)
    private val fixture = HomeUiState(isLoading = false, hasDebts = true,
        availableCurrencies = listOf(Currency.UZS, Currency.USD),
        summary = CurrencySummary(Currency.UZS, receivableMinor = 2_100_000, payableMinor = 950_000),
        overdue = listOf(overdue), dueSoon = listOf(upcoming), recent = listOf(overdue, upcoming))

    @Test fun populatedDashboardRepeatsDebtsAcrossSectionsAndRoutesEachAction() {
        var direction: DebtDirection? = null
        compose.setContent { QarzBookTheme { Surface {
            HomeContent(fixture, {}, { direction = it }, {}, {}, {}, {}, {})
        } } }
        compose.onNodeWithText("Lend Money").performClick()
        assertEquals(DebtDirection.LENT, direction)
        compose.onNodeWithText("Borrow Money").performClick()
        assertEquals(DebtDirection.BORROWED, direction)
        compose.waitForIdle()
        captureReviewScreenshot("09-home-populated")
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(9)
        compose.onAllNodesWithText("Aziza Karimova").onLast().assertExists()
        compose.waitForIdle()
        captureReviewScreenshot("10-home-debt-cards")
    }

    @Test fun narrowLargeFontUzbekDarkDashboardKeepsAmountsAndActionsAccessible() {
        compose.setContent {
            val context = LocalContext.current
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag("uz-Latn")) }
            CompositionLocalProvider(
                LocalContext provides context.createConfigurationContext(config),
                LocalConfiguration provides config,
                LocalDensity provides Density(3.375f, 1.5f),
            ) {
                QarzBookTheme(themeMode = ThemeMode.DARK) { Surface {
                    HomeContent(fixture, {}, {}, {}, {}, {}, {}, {})
                } }
            }
        }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(2)
        compose.waitForIdle()
        captureReviewScreenshot("11-home-dark-uzbek-large-font")
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
        compose.onNodeWithText("Pul berish").assertExists()
        compose.onNodeWithText("Pul olish").assertExists()
        compose.waitForIdle()
        captureReviewScreenshot("12-actions-dark-uzbek-large-font")
    }
}
