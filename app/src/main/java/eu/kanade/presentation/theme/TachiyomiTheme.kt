package eu.kanade.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.AppAccent
import eu.kanade.domain.ui.model.AppPalette
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.presentation.theme.colorscheme.resolveAppColorScheme
import mihon.app.di.appGraph
import tachiyomi.presentation.core.util.collectAsState

private val ZenShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

@Composable
fun TachiyomiTheme(
    appTheme: AppTheme? = null,
    amoled: Boolean? = null,
    themeMode: ThemeMode? = null,
    appPalette: AppPalette? = null,
    appAccent: AppAccent? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val needsPrefs = themeMode == null || appPalette == null || appAccent == null
    val uiPreferences = if (needsPrefs) {
        remember(context) { context.appGraph.uiPreferences }
    } else {
        null
    }
    val resolvedThemeMode = themeMode ?: uiPreferences!!.themeMode.collectAsState().value
    val resolvedPalette = appPalette ?: uiPreferences!!.appPalette.collectAsState().value
    val resolvedAccent = appAccent ?: uiPreferences!!.appAccent.collectAsState().value
    val isDark = when (resolvedThemeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    BaseTachiyomiTheme(
        palette = resolvedPalette,
        accent = resolvedAccent,
        isDark = isDark,
        content = content,
    )
}

@Composable
fun TachiyomiPreviewTheme(
    appTheme: AppTheme = AppTheme.DEFAULT,
    isAmoled: Boolean = false,
    appPalette: AppPalette = AppPalette.SLATE,
    appAccent: AppAccent = AppAccent.STEEL,
    isDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) = BaseTachiyomiTheme(
    palette = appPalette,
    accent = appAccent,
    isDark = isDark,
    content = content,
)

@Composable
private fun BaseTachiyomiTheme(
    palette: AppPalette,
    accent: AppAccent,
    isDark: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialExpressiveTheme(
        colorScheme = resolveAppColorScheme(
            palette = palette,
            accent = accent,
            isDark = isDark,
        ),
        shapes = ZenShapes,
        content = content,
    )
}
