package eu.kanade.presentation.browse

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.extractSourceHost
import eu.kanade.presentation.browse.components.isHttpWebUrl
import eu.kanade.presentation.browse.components.ledgerRowRoundedShape
import eu.kanade.presentation.browse.components.resolveMatteLedgerPalette
import eu.kanade.presentation.theme.colorscheme.MinimalistDarkColorScheme
import eu.kanade.presentation.theme.colorscheme.SlateColorScheme
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class MatteLedgerHelpersTest {

    @Test
    fun `isHttpWebUrl accepts valid http and https urls and rejects invalid inputs`() {
        isHttpWebUrl("https://mangadex.org") shouldBe true
        isHttpWebUrl("http://example.com/path?query=1") shouldBe true
        isHttpWebUrl("  HTTPS://EXAMPLE.COM/index.min.json  ") shouldBe true
        isHttpWebUrl("http://[::1]:8080/repo") shouldBe true

        isHttpWebUrl(null) shouldBe false
        isHttpWebUrl("") shouldBe false
        isHttpWebUrl("   ") shouldBe false
        isHttpWebUrl("https://") shouldBe false
        isHttpWebUrl("http://") shouldBe false
        isHttpWebUrl("https:///path") shouldBe false
        isHttpWebUrl("http://:8080") shouldBe false
        isHttpWebUrl("https://bad host/path") shouldBe false
        isHttpWebUrl("https://[::1") shouldBe false
        isHttpWebUrl("https:example.com") shouldBe false
        isHttpWebUrl("//example.com/path") shouldBe false
        isHttpWebUrl("ftp://example.com") shouldBe false
        isHttpWebUrl("javascript:alert(1)") shouldBe false
        isHttpWebUrl("file:///etc/passwd") shouldBe false
        isHttpWebUrl("example.com") shouldBe false
    }

    @Test
    fun `extractSourceHost normalizes host and handles malformed or non-http urls safely`() {
        extractSourceHost("https://www.mangadex.org/title/1") shouldBe "mangadex.org"
        extractSourceHost("  HTTPS://WWW.Example.COM/path?a=1#frag  ") shouldBe "example.com"
        extractSourceHost("http://sub.example.com:8080/path") shouldBe "sub.example.com"
        extractSourceHost("https://user:pass@www.example.org:8443/a") shouldBe "example.org"
        extractSourceHost("https://[::1]:8080/test") shouldBe "[::1]"

        extractSourceHost(null) shouldBe null
        extractSourceHost("") shouldBe null
        extractSourceHost("   ") shouldBe null
        extractSourceHost("not-a-url") shouldBe null
        extractSourceHost("https://") shouldBe null
        extractSourceHost("http://:8080") shouldBe null
        extractSourceHost("https:///path") shouldBe null
        extractSourceHost("https://www.") shouldBe null
        extractSourceHost("https://bad host/path") shouldBe null
        extractSourceHost("https://[::1") shouldBe null
        extractSourceHost("ftp://example.com") shouldBe null
        extractSourceHost("javascript:alert(1)") shouldBe null
        extractSourceHost("file:///etc/passwd") shouldBe null
    }

    @Test
    fun `ledgerRowRoundedShape maps single, first, middle, and last rows`() {
        ledgerRowRoundedShape(index = 0, lastIndex = 0) shouldBe RoundedCornerShape(18.dp)
        ledgerRowRoundedShape(index = 0, lastIndex = 2) shouldBe RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
        )
        ledgerRowRoundedShape(index = 1, lastIndex = 2) shouldBe RectangleShape
        ledgerRowRoundedShape(index = 2, lastIndex = 2) shouldBe RoundedCornerShape(
            bottomStart = 18.dp,
            bottomEnd = 18.dp,
        )
        ledgerRowRoundedShape(index = 0, lastIndex = 0, cornerRadius = 16.dp) shouldBe RoundedCornerShape(16.dp)
    }

    @Test
    fun `resolveMatteLedgerPalette derives dark and light tokens for slate and charcoal`() {
        val slateDark = resolveMatteLedgerPalette(SlateColorScheme.getColorScheme(isDark = true))
        slateDark.isLight shouldBe false
        slateDark.canvas shouldBe Color(0xFF14141B)
        slateDark.card shouldBe Color(0xFF1C1C26)
        slateDark.raised shouldBe Color(0xFF242430)
        slateDark.surfaceInset shouldBe Color(0xFF101016)
        slateDark.hairline shouldBe Color.White.copy(alpha = 0.07f)
        slateDark.divider shouldBe Color(0xFFF2F2F5).copy(alpha = 0.045f)
        slateDark.emerald shouldBe Color(0xFF86BF96)
        slateDark.emeraldBg shouldBe Color(0xFF86BF96).copy(alpha = 0.12f)
        slateDark.amber shouldBe Color(0xFFDDB978)
        slateDark.amberBg shouldBe Color(0xFFDDB978).copy(alpha = 0.12f)
        slateDark.crimson shouldBe Color(0xFFE28D82)
        slateDark.crimsonBg shouldBe Color(0xFFE28D82).copy(alpha = 0.13f)
        slateDark.steelBlue shouldBe Color(0xFF93ADD4)
        slateDark.steelBlueBg shouldBe Color(0xFF93ADD4).copy(alpha = 0.12f)

        val slateLight = resolveMatteLedgerPalette(SlateColorScheme.getColorScheme(isDark = false))
        slateLight.isLight shouldBe true
        slateLight.canvas shouldBe Color(0xFFF3F4F7)
        slateLight.card shouldBe Color(0xFFFBFCFD)
        slateLight.raised shouldBe Color(0xFFE6E8EF)
        slateLight.surfaceInset shouldBe Color(0xFF171820).copy(alpha = 0.04f)
        slateLight.hairline shouldBe Color(0xFF171820).copy(alpha = 0.09f)
        slateLight.divider shouldBe Color(0xFF171820).copy(alpha = 0.06f)
        slateLight.emerald shouldBe Color(0xFF4A6B51)
        slateLight.amber shouldBe Color(0xFF7D602E)
        slateLight.crimson shouldBe Color(0xFF984F45)
        slateLight.steelBlue shouldBe Color(0xFF506384)

        val charcoalDark = resolveMatteLedgerPalette(MinimalistDarkColorScheme.getColorScheme(isDark = true))
        charcoalDark.isLight shouldBe false
        charcoalDark.canvas shouldBe Color(0xFF08090B)
        charcoalDark.card shouldBe Color(0xFF121316)
        charcoalDark.raised shouldBe Color(0xFF17181C)
        charcoalDark.surfaceInset shouldBe Color(0x09FFFFFF)
        charcoalDark.hairline shouldBe Color.White.copy(alpha = 0.07f)
        charcoalDark.divider shouldBe Color(0xFFF4F4F2).copy(alpha = 0.045f)
        charcoalDark.emerald shouldBe Color(0xFFA9BFA9)
        charcoalDark.amber shouldBe Color(0xFFD2BD93)
        charcoalDark.crimson shouldBe Color(0xFFC99A90)
        charcoalDark.crimsonBg shouldBe Color(0xFFC99A90).copy(alpha = 0.13f)
        charcoalDark.steelBlue shouldBe Color(0xFFA6B0BD)

        val charcoalLight = resolveMatteLedgerPalette(MinimalistDarkColorScheme.getColorScheme(isDark = false))
        charcoalLight.isLight shouldBe true
        charcoalLight.canvas shouldBe Color(0xFFF2F1ED)
        charcoalLight.card shouldBe Color(0xFFFAF9F6)
        charcoalLight.raised shouldBe Color(0xFFE8E6E0)
        charcoalLight.surfaceInset shouldBe Color(0xFF151514).copy(alpha = 0.035f)
        charcoalLight.hairline shouldBe Color(0xFF151514).copy(alpha = 0.09f)
        charcoalLight.divider shouldBe Color(0xFF151514).copy(alpha = 0.06f)
        charcoalLight.emerald shouldBe Color(0xFF4A6B51)
        charcoalLight.amber shouldBe Color(0xFF7D602E)
        charcoalLight.crimson shouldBe Color(0xFF984F45)
        charcoalLight.steelBlue shouldBe Color(0xFF566573)
    }

    @Test
    fun `light mode badge text meets WCAG AA contrast over cards`() {
        val palettes = listOf(
            resolveMatteLedgerPalette(SlateColorScheme.getColorScheme(isDark = false)),
            resolveMatteLedgerPalette(MinimalistDarkColorScheme.getColorScheme(isDark = false)),
        )
        for (palette in palettes) {
            val tones = listOf(
                palette.emerald to palette.emeraldBg,
                palette.amber to palette.amberBg,
                palette.crimson to palette.crimsonBg,
                palette.steelBlue to palette.steelBlueBg,
            )
            for ((ink, tint) in tones) {
                contrastRatio(ink, tint.compositeOver(palette.card)) shouldBeGreaterThanOrEqual 4.5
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
