package eu.kanade.presentation.webview

import eu.kanade.presentation.theme.ScrollChromeState
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class WebViewScrollChromeBridgeTest {

    @Test
    fun `onScrollChanged hides chrome when scrolling down past threshold`() {
        val chromeState = ScrollChromeState(thresholdPx = 48f)
        val bridge = WebViewScrollChromeBridge(chromeState)
        bridge.register()

        bridge.onScrollChanged(scrollY = 60, oldScrollY = 0)

        bridge.atTop shouldBe false
        chromeState.isVisible shouldBe false
    }

    @Test
    fun `onScrollChanged reveals chrome when scrolling up past threshold`() {
        val chromeState = ScrollChromeState(thresholdPx = 48f)
        val bridge = WebViewScrollChromeBridge(chromeState)
        bridge.register()

        bridge.onScrollChanged(scrollY = 120, oldScrollY = 0)
        chromeState.isVisible shouldBe false

        bridge.onScrollChanged(scrollY = 60, oldScrollY = 120)

        bridge.atTop shouldBe false
        chromeState.isVisible shouldBe true
    }

    @Test
    fun `onScrollChanged ignores small scroll down below threshold when past top`() {
        val chromeState = ScrollChromeState(thresholdPx = 48f)
        val bridge = WebViewScrollChromeBridge(chromeState)
        bridge.register()

        bridge.onScrollChanged(scrollY = 10, oldScrollY = 0)
        bridge.atTop shouldBe false
        chromeState.isVisible shouldBe true

        bridge.onScrollChanged(scrollY = 30, oldScrollY = 10)
        bridge.atTop shouldBe false
        chromeState.isVisible shouldBe true
    }

    @Test
    fun `onScrollChanged at or above top reveals chrome and prevents hiding`() {
        val chromeState = ScrollChromeState(thresholdPx = 48f)
        val bridge = WebViewScrollChromeBridge(chromeState)
        bridge.register()

        bridge.onScrollChanged(scrollY = 100, oldScrollY = 0)
        chromeState.isVisible shouldBe false

        bridge.onScrollChanged(scrollY = 0, oldScrollY = 20)
        bridge.atTop shouldBe true
        chromeState.isVisible shouldBe true

        // Overscroll bounce above 0 still stays at boundary and prevents hiding.
        bridge.onScrollChanged(scrollY = -10, oldScrollY = -80)
        bridge.atTop shouldBe true
        chromeState.isVisible shouldBe true
    }

    @Test
    fun `isPinned prevents hiding when scrolling down past threshold`() {
        var showCloudflareHelp = true
        val chromeState = ScrollChromeState(
            thresholdPx = 48f,
            isPinned = { showCloudflareHelp },
        )
        val bridge = WebViewScrollChromeBridge(chromeState)
        bridge.register()

        bridge.onScrollChanged(scrollY = 120, oldScrollY = 0)

        bridge.atTop shouldBe false
        chromeState.isVisible shouldBe true

        showCloudflareHelp = false
        bridge.onScrollChanged(scrollY = 200, oldScrollY = 120)
        chromeState.isVisible shouldBe false
    }

    @Test
    fun `onWindowChanged reveals chrome updates atTop and notifies boundary`() {
        val chromeState = ScrollChromeState(thresholdPx = 48f)
        val bridge = WebViewScrollChromeBridge(chromeState)
        bridge.register()

        bridge.onScrollChanged(scrollY = 120, oldScrollY = 0)
        chromeState.isVisible shouldBe false
        bridge.atTop shouldBe false

        bridge.onWindowChanged(scrollY = 80)
        bridge.atTop shouldBe false
        chromeState.isVisible shouldBe true

        // Accumulated scroll delta was cleared on window change, so a small delta does not hide.
        bridge.onScrollChanged(scrollY = 100, oldScrollY = 80)
        chromeState.isVisible shouldBe true

        // Full threshold delta hides again, then switching to a top window reveals and updates atTop.
        bridge.onScrollChanged(scrollY = 160, oldScrollY = 100)
        chromeState.isVisible shouldBe false

        bridge.onWindowChanged(scrollY = 0)
        bridge.atTop shouldBe true
        chromeState.isVisible shouldBe true
    }
}
