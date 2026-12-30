package eu.kanade.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import eu.kanade.domain.ui.model.AppAccent
import eu.kanade.domain.ui.model.AppPalette
import eu.kanade.presentation.theme.colorscheme.MinimalistDarkColorScheme
import eu.kanade.presentation.theme.colorscheme.SlateColorScheme
import eu.kanade.presentation.theme.colorscheme.resolveAppColorScheme
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.pigment
import tachiyomi.presentation.core.theme.signal
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset

class MinimalistDarkColorSchemeTest {

    @Test
    fun `slate dark and light schemes match design tokens`() {
        val dark = SlateColorScheme.getColorScheme(isDark = true)
        dark.background shouldBe Color(0xFF14141B)
        dark.surfaceContainer shouldBe Color(0xFF1C1C26)
        dark.surfaceContainerHigh shouldBe Color(0xFF242430)
        dark.surfaceContainerLowest shouldBe Color(0xFF101016)
        dark.primary shouldBe Color(0xFF506384)
        dark.secondary shouldBe Color(0xFF93ADD4)
        dark.onBackground shouldBe Color(0xFFF2F2F5)
        dark.onSurfaceVariant shouldBe Color(0xFFA0A2B0)
        dark.error shouldBe Color(0xFFE28D82)
        dark.tertiary shouldBe Color(0xFF86BF96)

        val light = SlateColorScheme.getColorScheme(isDark = false)
        light.background shouldBe Color(0xFFF3F4F7)
        light.surfaceContainer shouldBe Color(0xFFFBFCFD)
        light.surfaceContainerHigh shouldBe Color(0xFFE6E8EF)
        light.primary shouldBe Color(0xFF506384)
        light.onBackground shouldBe Color(0xFF171820)
        light.onSurfaceVariant shouldBe Color(0xFF5D606C)
        light.error shouldBe Color(0xFF984F45)
        light.tertiary shouldBe Color(0xFF4A6B51)
    }

    @Test
    fun `charcoal dark and light schemes match design tokens`() {
        val dark = MinimalistDarkColorScheme.getColorScheme(isDark = true)
        dark.background shouldBe Color(0xFF08090B)
        dark.surfaceContainer shouldBe Color(0xFF121316)
        dark.surfaceContainerHigh shouldBe Color(0xFF17181C)
        dark.surfaceContainerHighest shouldBe Color(0xFF1F2025)
        dark.primary shouldBe Color(0xFFF2F1EC)
        dark.secondary shouldBe Color(0xFFA6B0BD)
        dark.onSecondary shouldBe Color(0xFF0A0A0B)
        dark.onBackground shouldBe Color(0xFFF4F4F2)
        dark.onSurfaceVariant shouldBe Color(0xFFA1A3AA)

        val light = MinimalistDarkColorScheme.getColorScheme(isDark = false)
        light.background shouldBe Color(0xFFF2F1ED)
        light.surfaceContainer shouldBe Color(0xFFFAF9F6)
        light.surfaceContainerHigh shouldBe Color(0xFFE8E6E0)
        light.primary shouldBe Color(0xFF506384)
        light.onBackground shouldBe Color(0xFF151514)
        light.onSurfaceVariant shouldBe Color(0xFF63615B)
    }

    @Test
    fun `semantic token extensions resolve per palette and mode`() {
        val slateDark = resolveAppColorScheme(AppPalette.SLATE, AppAccent.STEEL, isDark = true)
        slateDark.emerald shouldBe Color(0xFF86BF96)
        slateDark.crimson shouldBe Color(0xFFE28D82)
        slateDark.amber shouldBe Color(0xFFDDB978)
        slateDark.steelBlue shouldBe Color(0xFF93ADD4)
        slateDark.subtle shouldBe Color(0xFF8E91A2)
        slateDark.borderHairline shouldBe Color(0xFFFFFFFF).copy(alpha = 0.07f)
        slateDark.surfaceInset shouldBe Color(0xFF101016)
        slateDark.pigment shouldBe Color(0xFF506384)
        slateDark.signal shouldBe Color(0xFF93ADD4)

        val slateLight = resolveAppColorScheme(AppPalette.SLATE, AppAccent.STEEL, isDark = false)
        slateLight.emerald shouldBe Color(0xFF4A6B51)
        slateLight.crimson shouldBe Color(0xFF984F45)
        slateLight.amber shouldBe Color(0xFF7D602E)
        slateLight.steelBlue shouldBe Color(0xFF506384)
        slateLight.subtle shouldBe Color(0xFF656875)
        slateLight.borderHairline shouldBe Color(0xFF171820).copy(alpha = 0.09f)
        slateLight.surfaceInset shouldBe Color(0xFF171820).copy(alpha = 0.04f)
        slateLight.pigment shouldBe Color(0xFF506384)
        slateLight.signal shouldBe Color(0xFF506384)

        val charcoalDark = resolveAppColorScheme(AppPalette.CHARCOAL, AppAccent.STEEL, isDark = true)
        charcoalDark.emerald shouldBe Color(0xFFA9BFA9)
        charcoalDark.crimson shouldBe Color(0xFFC99A90)
        charcoalDark.amber shouldBe Color(0xFFD2BD93)
        charcoalDark.steelBlue shouldBe Color(0xFFA6B0BD)
        charcoalDark.subtle shouldBe Color(0xFF8A8C92)
        charcoalDark.borderHairline shouldBe Color(0xFFFFFFFF).copy(alpha = 0.07f)
        charcoalDark.surfaceInset shouldBe Color(0x09FFFFFF)

        val charcoalLight = resolveAppColorScheme(AppPalette.CHARCOAL, AppAccent.STEEL, isDark = false)
        charcoalLight.emerald shouldBe Color(0xFF4A6B51)
        charcoalLight.crimson shouldBe Color(0xFF984F45)
        charcoalLight.amber shouldBe Color(0xFF7D602E)
        charcoalLight.steelBlue shouldBe Color(0xFF566573)
        charcoalLight.subtle shouldBe Color(0xFF686660)
        charcoalLight.borderHairline shouldBe Color(0xFF151514).copy(alpha = 0.09f)
        charcoalLight.surfaceInset shouldBe Color(0xFF151514).copy(alpha = 0.035f)
    }

    @Test
    fun `mineral accents apply pigment and signal in dark mode and darkened ink in light mode`() {
        val expectedDark = mapOf(
            AppAccent.STEEL to (Color(0xFF506384) to Color(0xFF93ADD4)),
            AppAccent.SAGE to (Color(0xFF4E6B58) to Color(0xFF86BF96)),
            AppAccent.AMBER to (Color(0xFF7C6742) to Color(0xFFDDB978)),
            AppAccent.CLAY to (Color(0xFF7D4C47) to Color(0xFFE28D82)),
        )
        val expectedLight = mapOf(
            AppAccent.STEEL to Color(0xFF506384),
            AppAccent.SAGE to Color(0xFF4A6B51),
            AppAccent.AMBER to Color(0xFF7D602E),
            AppAccent.CLAY to Color(0xFF984F45),
        )

        for (accent in AppAccent.entries) {
            val (pigment, signal) = expectedDark.getValue(accent)
            val slateDark = resolveAppColorScheme(AppPalette.SLATE, accent, isDark = true)
            slateDark.primary shouldBe pigment
            slateDark.secondary shouldBe signal

            val charcoalDark = resolveAppColorScheme(AppPalette.CHARCOAL, accent, isDark = true)
            if (accent == AppAccent.STEEL) {
                charcoalDark.primary shouldBe Color(0xFFF2F1EC)
                charcoalDark.secondary shouldBe Color(0xFFA6B0BD)
            } else {
                charcoalDark.primary shouldBe pigment
                charcoalDark.secondary shouldBe signal
            }

            val lightAccent = expectedLight.getValue(accent)
            for (palette in AppPalette.entries) {
                val light = resolveAppColorScheme(palette, accent, isDark = false)
                light.primary shouldBe lightAccent
                light.secondary shouldBe lightAccent
            }
        }
    }

    @Test
    fun `all palette modes and accents meet WCAG AA text contrast`() {
        for (palette in AppPalette.entries) {
            for (isDark in listOf(true, false)) {
                for (accent in AppAccent.entries) {
                    val scheme = resolveAppColorScheme(palette, accent, isDark)
                    contrastRatio(scheme.onBackground, scheme.background) shouldBeGreaterThanOrEqual 4.5
                    contrastRatio(scheme.onSurface, scheme.surfaceContainer) shouldBeGreaterThanOrEqual 4.5
                    contrastRatio(scheme.onSurfaceVariant, scheme.background) shouldBeGreaterThanOrEqual 4.5
                    contrastRatio(scheme.onSurfaceVariant, scheme.surfaceContainer) shouldBeGreaterThanOrEqual 4.5
                    contrastRatio(scheme.onSurfaceVariant, scheme.surfaceContainerHigh) shouldBeGreaterThanOrEqual 4.5
                    contrastRatio(scheme.subtle, scheme.background) shouldBeGreaterThanOrEqual 4.5
                    contrastRatio(scheme.subtle, scheme.surfaceContainer) shouldBeGreaterThanOrEqual 4.5
                    contrastRatio(scheme.subtle, scheme.surfaceContainerHigh) shouldBeGreaterThanOrEqual 4.5
                    contrastRatio(scheme.onPrimary, scheme.primary) shouldBeGreaterThanOrEqual 4.5
                    contrastRatio(scheme.onSecondary, scheme.secondary) shouldBeGreaterThanOrEqual 4.5
                    if (!isDark) {
                        for (tone in listOf(scheme.emerald, scheme.amber, scheme.crimson, scheme.steelBlue)) {
                            contrastRatio(tone, scheme.background) shouldBeGreaterThanOrEqual 4.5
                            contrastRatio(tone, scheme.surfaceContainer) shouldBeGreaterThanOrEqual 4.5
                            contrastRatio(tone, scheme.surfaceContainerHigh) shouldBeGreaterThanOrEqual 4.5
                        }
                    }
                }
            }
        }
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val fg = foreground.luminance().toDouble()
        val bg = background.luminance().toDouble()
        val lighter = maxOf(fg, bg)
        val darker = minOf(fg, bg)
        return (lighter + 0.05) / (darker + 0.05)
    }
}
