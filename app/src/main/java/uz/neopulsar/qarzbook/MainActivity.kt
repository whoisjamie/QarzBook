package uz.neopulsar.qarzbook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint
import uz.neopulsar.qarzbook.ui.AppViewModel
import uz.neopulsar.qarzbook.ui.LocaleContextWrapper
import uz.neopulsar.qarzbook.ui.QarzBookApp
import uz.neopulsar.qarzbook.ui.theme.QarzBookTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LocaleContextWrapper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val appViewModel: AppViewModel = hiltViewModel()
            val preferences by appViewModel.preferences.collectAsStateWithLifecycle()
            QarzBookTheme(themeMode = preferences.themeMode) {
                QarzBookApp(preferences = preferences)
            }
        }
    }
}
