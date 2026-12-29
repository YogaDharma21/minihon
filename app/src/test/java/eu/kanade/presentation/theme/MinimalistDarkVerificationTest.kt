package eu.kanade.presentation.theme

import androidx.compose.ui.graphics.Color
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.AppAccent
import eu.kanade.domain.ui.model.AppPalette
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.presentation.theme.colorscheme.MinimalistDarkColorScheme
import eu.kanade.presentation.theme.colorscheme.SlateColorScheme
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.base.delegate.ThemingDelegate
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore

class MinimalistDarkVerificationTest {

    @Test
    fun `ui preferences defaults to slate dark steel and visible nav labels`() {
        val preferences = UiPreferences(InMemoryPreferenceStore())
        preferences.themeMode.get() shouldBe ThemeMode.DARK
        preferences.appPalette.get() shouldBe AppPalette.SLATE
        preferences.appAccent.get() shouldBe AppAccent.STEEL
        preferences.showNavLabels.get() shouldBe true
    }

    @Test
    fun `theming delegate getThemeResIds returns only Theme_Tachiyomi regardless of parameters`() {
        ThemingDelegate.getThemeResIds() shouldBe listOf(R.style.Theme_Tachiyomi)
        for (theme in AppTheme.entries) {
            ThemingDelegate.getThemeResIds(theme, isAmoled = false) shouldBe listOf(R.style.Theme_Tachiyomi)
            ThemingDelegate.getThemeResIds(theme, isAmoled = true) shouldBe listOf(R.style.Theme_Tachiyomi)
        }
    }

    @Test
    fun `slate and charcoal surface ladders match design tokens`() {
        val slateDark = SlateColorScheme.getColorScheme(isDark = true)
        slateDark.background shouldBe Color(0xFF14141B)
        slateDark.surfaceContainer shouldBe Color(0xFF1C1C26)
        slateDark.surfaceContainerHigh shouldBe Color(0xFF242430)

        val slateLight = SlateColorScheme.getColorScheme(isDark = false)
        slateLight.background shouldBe Color(0xFFF3F4F7)
        slateLight.surfaceContainer shouldBe Color(0xFFFBFCFD)
        slateLight.surfaceContainerHigh shouldBe Color(0xFFE6E8EF)

        val charcoalDark = MinimalistDarkColorScheme.getColorScheme(isDark = true)
        charcoalDark.background shouldBe Color(0xFF08090B)
        charcoalDark.surfaceContainer shouldBe Color(0xFF121316)
        charcoalDark.surfaceContainerHigh shouldBe Color(0xFF17181C)
        charcoalDark.surfaceVariant shouldBe Color(0xFF17181C)

        val charcoalLight = MinimalistDarkColorScheme.getColorScheme(isDark = false)
        charcoalLight.background shouldBe Color(0xFFF2F1ED)
        charcoalLight.surfaceContainer shouldBe Color(0xFFFAF9F6)
        charcoalLight.surfaceContainerHigh shouldBe Color(0xFFE8E6E0)
    }
}
