package uz.neopulsar.qarzbook

import android.os.Bundle
import javax.inject.Inject
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import uz.neopulsar.qarzbook.core.time.DateProvider
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint
import uz.neopulsar.qarzbook.ui.AppViewModel
import uz.neopulsar.qarzbook.ui.LocaleContextWrapper
import uz.neopulsar.qarzbook.ui.QarzBookApp
import uz.neopulsar.qarzbook.ui.theme.QarzBookTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var dates: DateProvider

    override fun onResume() {
        super.onResume()
        dates.refresh()
    }


    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LocaleContextWrapper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    dates.refresh()
                    val now = java.time.ZonedDateTime.now()
                    val untilMidnight = java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.zone)).toMillis()
                    delay(untilMidnight.coerceIn(1L, 60_000L))
                }
            }
        }
        setContent {
            val appViewModel: AppViewModel = hiltViewModel()
            val preferences by appViewModel.preferences.collectAsStateWithLifecycle()
            QarzBookTheme(themeMode = preferences.themeMode) {
                val lightBars = MaterialTheme.colorScheme.background.luminance() > 0.5f
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = lightBars
                        isAppearanceLightNavigationBars = lightBars
                    }
                }
                QarzBookApp(preferences = preferences)
            }
        }
    }
}
