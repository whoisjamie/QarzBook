package uz.neopulsar.qarzbook.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing grid of the app: an 8dp base grid with 20dp horizontal screen margins and 16dp card
 * radius.
 */
object QarzBookSpacing {
    val screenHorizontalMargin: Dp = 20.dp
    val cardRadius: Dp = 16.dp
    val itemSpacing: Dp = 8.dp
    val sectionSpacing: Dp = 24.dp
    val listItemSpacing: Dp = 12.dp
    val minimumTouchTarget: Dp = 48.dp
}

val QarzBookShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(QarzBookSpacing.cardRadius),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
