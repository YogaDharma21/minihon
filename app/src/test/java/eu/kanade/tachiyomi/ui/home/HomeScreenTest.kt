package eu.kanade.tachiyomi.ui.home

import eu.kanade.tachiyomi.ui.activity.ActivityTab
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.history.HistoryTab
import eu.kanade.tachiyomi.ui.library.LibraryTab
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNot
import org.junit.jupiter.api.Test

class HomeScreenTest {

    @Test
    fun `home screen tabs contains 3 primary tabs`() {
        HomeScreen.TABS shouldBe listOf(
            LibraryTab,
            ActivityTab,
            BrowseTab,
        )
    }

    @Test
    fun `home screen tabs does not contain more tab`() {
        HomeScreen.TABS.contains(MoreTab) shouldBe false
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
    fun `more tab is a valid screen destination for top bar navigation`() {
        (MoreTab is cafe.adriel.voyager.core.screen.Screen) shouldBe true
    }

    @Test
    fun `quick settings indicator count matches active toggle states`() {
        HomeScreen.quickSettingsIndicatorCount(downloadedOnly = false, incognitoMode = false) shouldBe 0
        HomeScreen.quickSettingsIndicatorCount(downloadedOnly = true, incognitoMode = false) shouldBe 1
        HomeScreen.quickSettingsIndicatorCount(downloadedOnly = false, incognitoMode = true) shouldBe 1
        HomeScreen.quickSettingsIndicatorCount(downloadedOnly = true, incognitoMode = true) shouldBe 2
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
