package tachiyomi.presentation.core.components

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class StatusLineIndicatorTest {

    @Test
    fun `resolveStatusLineColors resolves light and dark tokens`() {
        val lightScheme = lightColorScheme()
        val light = resolveStatusLineColors(lightScheme)
        light.inactiveBar shouldBe lightScheme.onSurface.copy(alpha = 0.12f)
        light.emerald shouldBe Color(0xFF4F7357)
        light.amber shouldBe Color(0xFF8A6B34)
        light.crimson shouldBe Color(0xFFA2544A)
        light.steelBlue shouldBe Color(0xFF5C6B7A)

        val darkScheme = darkColorScheme()
        val dark = resolveStatusLineColors(darkScheme)
        dark.inactiveBar shouldBe darkScheme.onSurface.copy(alpha = 0.10f)
        dark.emerald shouldBe Color(0xFFA9BFA9)
        dark.amber shouldBe Color(0xFFD2BD93)
        dark.crimson shouldBe Color(0xFFC99A90)
        dark.steelBlue shouldBe Color(0xFFA6B0BD)
    }
}
