package tachiyomi.presentation.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue

data class StatusLineColors(
    val inactiveBar: Color,
    val emerald: Color,
    val amber: Color,
    val crimson: Color,
    val steelBlue: Color,
)

fun resolveStatusLineColors(colorScheme: ColorScheme): StatusLineColors {
    val isLight = colorScheme.surface.luminance() > 0.5f
    return if (isLight) {
        StatusLineColors(
            inactiveBar = Color(0xFF151514).copy(alpha = 0.12f),
            emerald = Color(0xFF4F7357),
            amber = Color(0xFF8A6B34),
            crimson = Color(0xFFA2544A),
            steelBlue = Color(0xFF5C6B7A),
        )
    } else {
        StatusLineColors(
            inactiveBar = Color.White.copy(alpha = 0.10f),
            emerald = colorScheme.emerald,
            amber = colorScheme.amber,
            crimson = colorScheme.crimson,
            steelBlue = colorScheme.steelBlue,
        )
    }
}

@Composable
fun rememberStatusLineColors(): StatusLineColors {
    val colorScheme = MaterialTheme.colorScheme
    return remember(colorScheme) { resolveStatusLineColors(colorScheme) }
}

@Composable
fun StatusLineIndicator(
    color: Color,
    modifier: Modifier = Modifier,
    width: Dp = 3.dp,
    height: Dp = 20.dp,
    contentDescription: String? = null,
) {
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }
    Box(
        modifier = semanticsModifier
            .width(width)
            .height(height)
            .clip(CircleShape)
            .background(color),
    )
}
