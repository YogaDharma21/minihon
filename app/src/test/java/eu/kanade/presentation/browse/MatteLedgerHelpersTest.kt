package eu.kanade.presentation.browse

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.extractSourceHost
import eu.kanade.presentation.browse.components.isHttpWebUrl
import eu.kanade.presentation.browse.components.ledgerRowRoundedShape
import eu.kanade.presentation.browse.components.resolveMatteLedgerPalette
import eu.kanade.presentation.theme.colorscheme.MinimalistDarkColorScheme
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
    fun `resolveMatteLedgerPalette derives dark and light tokens matching design system`() {
        val dark = resolveMatteLedgerPalette(MinimalistDarkColorScheme.getColorScheme())
        dark.isLight shouldBe false
        dark.canvas shouldBe Color(0xFF08090B)
        dark.card shouldBe Color(0xFF121316)
        dark.raised shouldBe Color(0xFF17181C)
        dark.surfaceInset shouldBe Color.White.copy(alpha = 0.035f)
        dark.hairline shouldBe Color.White.copy(alpha = 0.07f)
        dark.divider shouldBe Color.White.copy(alpha = 0.045f)
        dark.emerald shouldBe Color(0xFFA9BFA9)
        dark.emeraldBg shouldBe Color(0xFFA9BFA9).copy(alpha = 0.12f)
        dark.amber shouldBe Color(0xFFD2BD93)
        dark.amberBg shouldBe Color(0xFFD2BD93).copy(alpha = 0.12f)
        dark.crimson shouldBe Color(0xFFC99A90)
        dark.crimsonBg shouldBe Color(0xFFC2857B).copy(alpha = 0.13f)
        dark.steelBlue shouldBe Color(0xFFA6B0BD)
        dark.steelBlueBg shouldBe Color(0xFFA6B0BD).copy(alpha = 0.12f)

        val light = resolveMatteLedgerPalette(lightColorScheme())
        light.isLight shouldBe true
        light.canvas shouldBe Color(0xFFF2F1ED)
        light.card shouldBe Color(0xFFFAF9F6)
        light.raised shouldBe Color(0xFFE8E6E0)
        light.surfaceInset shouldBe Color(0xFF151514).copy(alpha = 0.035f)
        light.hairline shouldBe Color(0xFF151514).copy(alpha = 0.09f)
        light.divider shouldBe Color(0xFF151514).copy(alpha = 0.06f)
        light.emerald shouldBe Color(0xFF4F7357)
        light.emeraldBg shouldBe Color(0xFF4F7357).copy(alpha = 0.12f)
        light.amber shouldBe Color(0xFF8A6B34)
        light.amberBg shouldBe Color(0xFF8A6B34).copy(alpha = 0.12f)
        light.crimson shouldBe Color(0xFFA2544A)
        light.crimsonBg shouldBe Color(0xFFA2544A).copy(alpha = 0.13f)
        light.steelBlue shouldBe Color(0xFF5C6B7A)
        light.steelBlueBg shouldBe Color(0xFF5C6B7A).copy(alpha = 0.12f)
    }
}
