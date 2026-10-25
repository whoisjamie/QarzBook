package uz.neopulsar.qarzbook.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import org.junit.Rule
import org.junit.Test
import uz.neopulsar.qarzbook.domain.model.*
import uz.neopulsar.qarzbook.ui.components.*
import uz.neopulsar.qarzbook.ui.theme.QarzBookTheme

class FinancialComponentsTest {
    @get:Rule val compose = createComposeRule()
    @Test fun zeroAndFullRepaymentBarsRenderWithoutInvalidWeights() {
        compose.setContent { QarzBookTheme { Column { RepaymentProgressBar(0, 100); RepaymentProgressBar(100, 100) } } }
        compose.onNodeWithText("0% repaid").assertIsDisplayed()
        compose.onNodeWithText("100% repaid").assertIsDisplayed()
    }
    @Test fun largeFontKeepsTheFullBalanceAccessible() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                QarzBookTheme(themeMode = ThemeMode.DARK) { Surface {
                    BalanceOverview(CurrencySummary(Currency.UZS, receivableMinor = 2_100_000, payableMinor = 950_000), Currency.UZS)
                } }
            }
        }
        compose.onNodeWithText("2,100,000 soʻm").assertIsDisplayed()
        compose.onNodeWithText("950,000 soʻm").assertIsDisplayed()
    }
}
