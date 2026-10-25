package uz.neopulsar.qarzbook.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object QarzBookIcons {
    val Insights: ImageVector = ImageVector.Builder("Insights", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(4f, 13f); lineTo(8f, 13f); lineTo(8f, 21f); lineTo(4f, 21f); close()
            moveTo(10f, 8f); lineTo(14f, 8f); lineTo(14f, 21f); lineTo(10f, 21f); close()
            moveTo(16f, 3f); lineTo(20f, 3f); lineTo(20f, 21f); lineTo(16f, 21f); close()
        }
    }.build()
}
