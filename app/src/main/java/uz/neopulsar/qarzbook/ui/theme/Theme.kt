package uz.neopulsar.qarzbook.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import uz.neopulsar.qarzbook.domain.model.ThemeMode

private val LightColorScheme: ColorScheme = lightColorScheme(
    primary = QarzBookPalette.LightPrimary,
    onPrimary = QarzBookPalette.LightOnPrimary,
    primaryContainer = QarzBookPalette.LightPrimaryContainer,
    onPrimaryContainer = QarzBookPalette.LightOnPrimaryContainer,
    secondary = QarzBookPalette.LightSecondary,
    onSecondary = QarzBookPalette.LightOnSecondary,
    secondaryContainer = QarzBookPalette.LightSecondaryContainer,
    onSecondaryContainer = QarzBookPalette.LightOnSecondaryContainer,
    tertiary = QarzBookPalette.LightTertiary,
    onTertiary = QarzBookPalette.LightOnTertiary,
    tertiaryContainer = QarzBookPalette.LightTertiaryContainer,
    onTertiaryContainer = QarzBookPalette.LightOnTertiaryContainer,
    error = QarzBookPalette.LightError,
    onError = QarzBookPalette.LightOnError,
    errorContainer = QarzBookPalette.LightErrorContainer,
    onErrorContainer = QarzBookPalette.LightOnErrorContainer,
    background = QarzBookPalette.LightBackground,
    onBackground = QarzBookPalette.LightOnBackground,
    surface = QarzBookPalette.LightSurface,
    onSurface = QarzBookPalette.LightOnSurface,
    surfaceVariant = QarzBookPalette.LightSurfaceVariant,
    onSurfaceVariant = QarzBookPalette.LightOnSurfaceVariant,
    surfaceContainer = QarzBookPalette.LightSurfaceContainer,
    surfaceContainerHigh = QarzBookPalette.LightSurfaceContainerHigh,
    surfaceContainerHighest = QarzBookPalette.LightSurfaceVariant,
    surfaceContainerLow = QarzBookPalette.LightBackground,
    surfaceContainerLowest = QarzBookPalette.LightSurface,
    outline = QarzBookPalette.LightOutline,
    outlineVariant = QarzBookPalette.LightOutlineVariant,
    inverseSurface = QarzBookPalette.LightInverseSurface,
    inverseOnSurface = QarzBookPalette.LightInverseOnSurface,
    inversePrimary = QarzBookPalette.LightInversePrimary,
)

private val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = QarzBookPalette.DarkPrimary,
    onPrimary = QarzBookPalette.DarkOnPrimary,
    primaryContainer = QarzBookPalette.DarkPrimaryContainer,
    onPrimaryContainer = QarzBookPalette.DarkOnPrimaryContainer,
    secondary = QarzBookPalette.DarkSecondary,
    onSecondary = QarzBookPalette.DarkOnSecondary,
    secondaryContainer = QarzBookPalette.DarkSecondaryContainer,
    onSecondaryContainer = QarzBookPalette.DarkOnSecondaryContainer,
    tertiary = QarzBookPalette.DarkTertiary,
    onTertiary = QarzBookPalette.DarkOnTertiary,
    tertiaryContainer = QarzBookPalette.DarkTertiaryContainer,
    onTertiaryContainer = QarzBookPalette.DarkOnTertiaryContainer,
    error = QarzBookPalette.DarkError,
    onError = QarzBookPalette.DarkOnError,
    errorContainer = QarzBookPalette.DarkErrorContainer,
    onErrorContainer = QarzBookPalette.DarkOnErrorContainer,
    background = QarzBookPalette.DarkBackground,
    onBackground = QarzBookPalette.DarkOnBackground,
    surface = QarzBookPalette.DarkSurface,
    onSurface = QarzBookPalette.DarkOnSurface,
    surfaceVariant = QarzBookPalette.DarkSurfaceVariant,
    onSurfaceVariant = QarzBookPalette.DarkOnSurfaceVariant,
    surfaceContainer = QarzBookPalette.DarkSurfaceContainer,
    surfaceContainerHigh = QarzBookPalette.DarkSurfaceContainerHigh,
    surfaceContainerHighest = QarzBookPalette.DarkSurfaceVariant,
    surfaceContainerLow = QarzBookPalette.DarkSurface,
    surfaceContainerLowest = QarzBookPalette.DarkBackground,
    outline = QarzBookPalette.DarkOutline,
    outlineVariant = QarzBookPalette.DarkOutlineVariant,
    inverseSurface = QarzBookPalette.DarkInverseSurface,
    inverseOnSurface = QarzBookPalette.DarkInverseOnSurface,
    inversePrimary = QarzBookPalette.DarkInversePrimary,
)

/**
 * Semantic colours that Material 3 does not provide: money coming in and money going out.
 */
@Immutable
data class QarzBookColors(
    val positive: Color,
    val positiveContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
)

private val LightExtendedColors = QarzBookColors(
    positive = QarzBookPalette.LightPositive,
    positiveContainer = QarzBookPalette.LightPositiveContainer,
    negative = QarzBookPalette.LightNegative,
    negativeContainer = QarzBookPalette.LightNegativeContainer,
)

private val DarkExtendedColors = QarzBookColors(
    positive = QarzBookPalette.DarkPositive,
    positiveContainer = QarzBookPalette.DarkPositiveContainer,
    negative = QarzBookPalette.DarkNegative,
    negativeContainer = QarzBookPalette.DarkNegativeContainer,
)

val LocalQarzBookColors = staticCompositionLocalOf { LightExtendedColors }

/**
 * The app theme.
 *
 * The brand palette is fixed by design, therefore dynamic (wallpaper) colors are opt-in and off by
 * default.
 */
@Composable
fun QarzBookTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalQarzBookColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QarzBookTypography,
            shapes = QarzBookShapes,
            content = content,
        )
    }
}
