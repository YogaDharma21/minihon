package eu.kanade.presentation.reader.appbars

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.OpenInNew
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Share
import org.junit.jupiter.api.Test

class ReaderBottomBarTest {

    @Test
    fun `buildReaderOverflowActions returns empty list when all callbacks are null`() {
        val actions = buildReaderOverflowActions(
            onOpenInWebView = null,
            onOpenInBrowser = null,
            onShare = null,
            webViewTitle = "Open in WebView",
            browserTitle = "Open in browser",
            shareTitle = "Share",
        )

        actions.shouldBeEmpty()
    }

    @Test
    fun `buildReaderOverflowActions preserves order and titles for partial callbacks`() {
        val actions = buildReaderOverflowActions(
            onOpenInWebView = null,
            onOpenInBrowser = {},
            onShare = {},
            webViewTitle = "Open in WebView",
            browserTitle = "Open in browser",
            shareTitle = "Share",
        )

        actions shouldHaveSize 2
        actions[0].title shouldBe "Open in browser"
        actions[0].icon shouldBe MaterialSymbols.AutoMirroredRounded.OpenInNew
        actions[0].group shouldBe 0
        actions[1].title shouldBe "Share"
        actions[1].icon shouldBe MaterialSymbols.Rounded.Share
        actions[1].group shouldBe 1
    }

    @Test
    fun `buildReaderOverflowActions invokes exact callbacks when all are provided`() {
        var webViewClicks = 0
        var browserClicks = 0
        var shareClicks = 0

        val actions = buildReaderOverflowActions(
            onOpenInWebView = { webViewClicks++ },
            onOpenInBrowser = { browserClicks++ },
            onShare = { shareClicks++ },
            webViewTitle = "Open in WebView",
            browserTitle = "Open in browser",
            shareTitle = "Share",
        )

        actions shouldHaveSize 3
        actions.map { it.title } shouldBe listOf("Open in WebView", "Open in browser", "Share")
        actions.map { it.icon } shouldBe listOf(
            MaterialSymbols.Rounded.Public,
            MaterialSymbols.AutoMirroredRounded.OpenInNew,
            MaterialSymbols.Rounded.Share,
        )
        actions.map { it.group } shouldBe listOf(0, 0, 1)

        actions[0].onClick()
        webViewClicks shouldBe 1
        browserClicks shouldBe 0
        shareClicks shouldBe 0

        actions[1].onClick()
        webViewClicks shouldBe 1
        browserClicks shouldBe 1
        shareClicks shouldBe 0

        actions[2].onClick()
        webViewClicks shouldBe 1
        browserClicks shouldBe 1
        shareClicks shouldBe 1
    }
}
