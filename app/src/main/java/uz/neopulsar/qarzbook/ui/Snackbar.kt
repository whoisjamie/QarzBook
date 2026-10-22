package uz.neopulsar.qarzbook.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember

/**
 * The snackbar of the application.
 *
 * The root scaffold owns the [SnackbarHostState] and shares it with every screen, so that a
 * screen can report a result without adding another scaffold.
 */
val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState?> { null }

/** Returns a function that shows a short message at the bottom of the screen. */
@Composable
fun rememberMessageSender(): suspend (String) -> Unit {
    val hostState = LocalSnackbarHostState.current
    return remember(hostState) {
        { text -> hostState?.showSnackbar(text) }
    }
}
