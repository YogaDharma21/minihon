package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import eu.kanade.domain.ui.model.AppAccent
import eu.kanade.domain.ui.model.AppPalette

internal object SlateColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFF506384),
        onPrimary = Color(0xFFF2F2F5),
        primaryContainer = Color(0xFF242430),
        onPrimaryContainer = Color(0xFFF2F2F5),
        inversePrimary = Color(0xFF93ADD4),
        secondary = Color(0xFF93ADD4),
        onSecondary = Color(0xFF14141B),
        secondaryContainer = Color(0xFF242430),
        onSecondaryContainer = Color(0xFFF2F2F5),
        tertiary = Color(0xFF86BF96),
        onTertiary = Color(0xFF14141B),
        tertiaryContainer = Color(0xFF1D2922),
        onTertiaryContainer = Color(0xFF86BF96),
        background = Color(0xFF14141B),
        onBackground = Color(0xFFF2F2F5),
        surface = Color(0xFF14141B),
        onSurface = Color(0xFFF2F2F5),
        surfaceVariant = Color(0xFF242430),
        onSurfaceVariant = Color(0xFFA0A2B0),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFF242430),
        inverseOnSurface = Color(0xFFF2F2F5),
        error = Color(0xFFE28D82),
        onError = Color(0xFF14141B),
        errorContainer = Color(0xFF331D1B),
        onErrorContainer = Color(0xFFE28D82),
        outline = Color(0xFF313140),
        outlineVariant = Color(0xFF242430),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF242430),
        surfaceDim = Color(0xFF101016),
        surfaceContainerLowest = Color(0xFF101016),
        surfaceContainerLow = Color(0xFF14141B),
        surfaceContainer = Color(0xFF1C1C26),
        surfaceContainerHigh = Color(0xFF242430),
        surfaceContainerHighest = Color(0xFF2C2C3A),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFF506384),
        onPrimary = Color(0xFFFBFCFD),
        primaryContainer = Color(0xFFE6E8EF),
        onPrimaryContainer = Color(0xFF171820),
        inversePrimary = Color(0xFF93ADD4),
        secondary = Color(0xFF506384),
        onSecondary = Color(0xFFFBFCFD),
        secondaryContainer = Color(0xFFE6E8EF),
        onSecondaryContainer = Color(0xFF171820),
        tertiary = Color(0xFF4F7357),
        onTertiary = Color(0xFFFBFCFD),
        tertiaryContainer = Color(0xFFE3ECE5),
        onTertiaryContainer = Color(0xFF171820),
        background = Color(0xFFF3F4F7),
        onBackground = Color(0xFF171820),
        surface = Color(0xFFF3F4F7),
        onSurface = Color(0xFF171820),
        surfaceVariant = Color(0xFFE6E8EF),
        onSurfaceVariant = Color(0xFF5D606C),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFF1C1C26),
        inverseOnSurface = Color(0xFFF2F2F5),
        error = Color(0xFFA2544A),
        onError = Color(0xFFFBFCFD),
        errorContainer = Color(0xFFF4E6E4),
        onErrorContainer = Color(0xFF5A251F),
        outline = Color(0xFFD0D3DC),
        outlineVariant = Color(0xFFE6E8EF),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFFFBFCFD),
        surfaceDim = Color(0xFFE6E8EF),
        surfaceContainerLowest = Color(0xFFFBFCFD),
        surfaceContainerLow = Color(0xFFF7F8FA),
        surfaceContainer = Color(0xFFFBFCFD),
        surfaceContainerHigh = Color(0xFFE6E8EF),
        surfaceContainerHighest = Color(0xFFDDE0E8),
    )
}

internal object MinimalistDarkColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFFF2F1EC),
        onPrimary = Color(0xFF0A0A0B),
        primaryContainer = Color(0xFF1F2025),
        onPrimaryContainer = Color(0xFFF4F4F2),
        inversePrimary = Color(0xFF0A0A0B),
        secondary = Color(0xFFA6B0BD),
        onSecondary = Color(0xFF0A0A0B),
        secondaryContainer = Color(0xFF1F2025),
        onSecondaryContainer = Color(0xFFF4F4F2),
        tertiary = Color(0xFFA9BFA9),
        onTertiary = Color(0xFF0A0A0B),
        tertiaryContainer = Color(0xFF1B231B),
        onTertiaryContainer = Color(0xFFA9BFA9),
        background = Color(0xFF08090B),
        onBackground = Color(0xFFF4F4F2),
        surface = Color(0xFF08090B),
        onSurface = Color(0xFFF4F4F2),
        surfaceVariant = Color(0xFF17181C),
        onSurfaceVariant = Color(0xFFA1A3AA),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFF1F2025),
        inverseOnSurface = Color(0xFFF4F4F2),
        error = Color(0xFFC99A90),
        onError = Color(0xFF0A0A0B),
        errorContainer = Color(0xFF2E1715),
        onErrorContainer = Color(0xFFC99A90),
        outline = Color(0xFF2D2E33),
        outlineVariant = Color(0xFF1F2025),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF17181C),
        surfaceDim = Color(0xFF08090B),
        surfaceContainerLowest = Color(0xFF08090B),
        surfaceContainerLow = Color(0xFF0E0F11),
        surfaceContainer = Color(0xFF121316),
        surfaceContainerHigh = Color(0xFF17181C),
        surfaceContainerHighest = Color(0xFF1F2025),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFF506384),
        onPrimary = Color(0xFFFAF9F6),
        primaryContainer = Color(0xFFE8E6E0),
        onPrimaryContainer = Color(0xFF151514),
        inversePrimary = Color(0xFFA6B0BD),
        secondary = Color(0xFF506384),
        onSecondary = Color(0xFFFAF9F6),
        secondaryContainer = Color(0xFFE8E6E0),
        onSecondaryContainer = Color(0xFF151514),
        tertiary = Color(0xFF4F7357),
        onTertiary = Color(0xFFFAF9F6),
        tertiaryContainer = Color(0xFFE2E8E2),
        onTertiaryContainer = Color(0xFF151514),
        background = Color(0xFFF2F1ED),
        onBackground = Color(0xFF151514),
        surface = Color(0xFFF2F1ED),
        onSurface = Color(0xFF151514),
        surfaceVariant = Color(0xFFE8E6E0),
        onSurfaceVariant = Color(0xFF63615B),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFF121316),
        inverseOnSurface = Color(0xFFF4F4F2),
        error = Color(0xFFA2544A),
        onError = Color(0xFFFAF9F6),
        errorContainer = Color(0xFFF2E4E1),
        onErrorContainer = Color(0xFF5A251F),
        outline = Color(0xFFD5D2CA),
        outlineVariant = Color(0xFFE8E6E0),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFFFAF9F6),
        surfaceDim = Color(0xFFE8E6E0),
        surfaceContainerLowest = Color(0xFFFAF9F6),
        surfaceContainerLow = Color(0xFFF6F5F1),
        surfaceContainer = Color(0xFFFAF9F6),
        surfaceContainerHigh = Color(0xFFE8E6E0),
        surfaceContainerHighest = Color(0xFFDFDDD5),
    )
}

internal fun resolveAppColorScheme(
    palette: AppPalette = AppPalette.SLATE,
    accent: AppAccent = AppAccent.STEEL,
    isDark: Boolean = true,
): ColorScheme {
    val base = when (palette) {
        AppPalette.SLATE -> SlateColorScheme.getColorScheme(isDark = isDark)
        AppPalette.CHARCOAL -> MinimalistDarkColorScheme.getColorScheme(isDark = isDark)
    }
    return base.applyMineralAccent(palette = palette, accent = accent, isDark = isDark)
}

private fun ColorScheme.applyMineralAccent(
    palette: AppPalette,
    accent: AppAccent,
    isDark: Boolean,
): ColorScheme {
    if (isDark) {
        // Preserve Charcoal's monochrome primary CTA and neutral steel accent when Steel is selected.
        if (palette == AppPalette.CHARCOAL && accent == AppAccent.STEEL) {
            return this
        }
        val (pigment, signal) = when (accent) {
            AppAccent.STEEL -> Color(0xFF506384) to Color(0xFF93ADD4)
            AppAccent.SAGE -> Color(0xFF4E6B58) to Color(0xFF86BF96)
            AppAccent.AMBER -> Color(0xFF7C6742) to Color(0xFFDDB978)
            AppAccent.CLAY -> Color(0xFF7D4C47) to Color(0xFFE28D82)
        }
        return copy(
            primary = pigment,
            onPrimary = onBackground,
            inversePrimary = signal,
            secondary = signal,
            onSecondary = background,
        )
    }

    val lightAccent = when (accent) {
        AppAccent.STEEL -> Color(0xFF506384)
        AppAccent.SAGE -> Color(0xFF4F7357)
        AppAccent.AMBER -> Color(0xFF8A6B34)
        AppAccent.CLAY -> Color(0xFFA2544A)
    }
    return copy(
        primary = lightAccent,
        onPrimary = surfaceContainer,
        secondary = lightAccent,
        onSecondary = surfaceContainer,
    )
}
