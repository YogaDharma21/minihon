package eu.kanade.tachiyomi.ui.home

import eu.kanade.tachiyomi.ui.activity.ActivityTab
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.library.LibraryTab
import eu.kanade.tachiyomi.ui.more.MoreTab
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class HomeScreenTest {

    @Test
    fun `home screen tabs contains 4 primary tabs including more`() {
        HomeScreen.TABS shouldBe listOf(
            LibraryTab,
            ActivityTab,
            BrowseTab,
            MoreTab,
        )
    }

    @Test
    fun `home screen tab types support all navigation targets`() {
        HomeScreen.Tab.Library(1L).mangaIdToOpen shouldBe 1L
        HomeScreen.Tab.Updates shouldBe HomeScreen.Tab.Updates
        HomeScreen.Tab.History shouldBe HomeScreen.Tab.History
        HomeScreen.Tab.Browse(toExtensions = true).toExtensions shouldBe true
        HomeScreen.Tab.More(toDownloads = true).toDownloads shouldBe true
    }

    @Test
    fun `more tab is a valid screen destination for navigation`() {
        (MoreTab is cafe.adriel.voyager.core.screen.Screen) shouldBe true
    }

    @Test
    fun `format dock badge count hides non-positive counts`() {
        HomeScreen.formatDockBadgeCount(-1) shouldBe null
        HomeScreen.formatDockBadgeCount(0) shouldBe null
    }

    @Test
    fun `format dock badge count formats single and double digit counts`() {
        HomeScreen.formatDockBadgeCount(1) shouldBe "1"
        HomeScreen.formatDockBadgeCount(42) shouldBe "42"
        HomeScreen.formatDockBadgeCount(99) shouldBe "99"
    }

    @Test
    fun `format dock badge count caps counts at 99 plus`() {
        HomeScreen.formatDockBadgeCount(100) shouldBe "99+"
        HomeScreen.formatDockBadgeCount(226) shouldBe "99+"
        HomeScreen.formatDockBadgeCount(1500) shouldBe "99+"
    }
}
