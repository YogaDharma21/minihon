package tachiyomi.presentation.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val ColorScheme.isDarkPalette: Boolean
    get() = background.luminance() < 0.5f

private val ColorScheme.isSlatePalette: Boolean
    get() = background == Color(0xFF14141B) || background == Color(0xFFF3F4F7)

val ColorScheme.active: Color
    @Composable
    get() = secondary

val ColorScheme.pigment: Color
    get() = primary

val ColorScheme.signal: Color
    get() = secondary

val ColorScheme.emerald: Color
    get() = when {
        !isDarkPalette -> Color(0xFF4A6B51)
        isSlatePalette -> Color(0xFF86BF96)
        else -> Color(0xFFA9BFA9)
    }

val ColorScheme.crimson: Color
    get() = when {
        !isDarkPalette -> Color(0xFF984F45)
        isSlatePalette -> Color(0xFFE28D82)
        else -> Color(0xFFC99A90)
    }

val ColorScheme.amber: Color
    get() = when {
        !isDarkPalette -> Color(0xFF7D602E)
        isSlatePalette -> Color(0xFFDDB978)
        else -> Color(0xFFD2BD93)
    }

val ColorScheme.steelBlue: Color
    get() = when {
        !isDarkPalette && isSlatePalette -> Color(0xFF506384)
        !isDarkPalette -> Color(0xFF566573)
        isSlatePalette -> Color(0xFF93ADD4)
        else -> Color(0xFFA6B0BD)
    }

val ColorScheme.subtle: Color
    get() = when {
        !isDarkPalette && isSlatePalette -> Color(0xFF656875)
        !isDarkPalette -> Color(0xFF686660)
        isSlatePalette -> Color(0xFF8E91A2)
        else -> Color(0xFF8A8C92)
    }

val ColorScheme.borderHairline: Color
    get() = when {
        isDarkPalette -> Color(0xFFFFFFFF).copy(alpha = 0.07f)
        isSlatePalette -> Color(0xFF171820).copy(alpha = 0.09f)
        else -> Color(0xFF151514).copy(alpha = 0.09f)
    }

val ColorScheme.surfaceInset: Color
    get() = when {
        isDarkPalette && isSlatePalette -> Color(0xFF101016)
        isDarkPalette -> Color(0x09FFFFFF)
        isSlatePalette -> Color(0xFF171820).copy(alpha = 0.04f)
        else -> Color(0xFF151514).copy(alpha = 0.035f)
    }
