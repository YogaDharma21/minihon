package eu.kanade.tachiyomi.ui.reader.viewer

import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import eu.kanade.tachiyomi.ui.reader.model.InsertPage
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.model.ViewerChapters
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerItems
import eu.kanade.tachiyomi.ui.reader.viewer.pager.PagerPageTracker
import eu.kanade.tachiyomi.ui.reader.viewer.webgpu.shouldKeepExistingViewerPage
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.Chapter

class ViewerChapterSwitchTest {

    private fun loadedChapter(id: Long, number: Double, pageCount: Int = 6): ReaderChapter {
        val chapter = ReaderChapter(
            Chapter.create().copy(
                id = id,
                mangaId = 1L,
                name = "Ch $number",
                chapterNumber = number,
            ),
        )
        val pages = List(pageCount) { index ->
            ReaderPage(index, imageUrl = "https://example.com/$id/$index.jpg").apply {
                this.chapter = chapter
            }
        }
        chapter.state = ReaderChapter.State.Loaded(pages)
        return chapter
    }

    @Test
    fun `PagerItems moves to requestedPage on explicit jump to adjacent or distant chapter`() {
        val ch1 = loadedChapter(1L, 1.0)
        val ch2 = loadedChapter(2L, 2.0)
        val ch5 = loadedChapter(5L, 5.0)
        val pagerItems = PagerItems(isReversed = false)

        // Initial load on ch1, user reads to index 5 (prev transition at 0, pages at 1..6)
        pagerItems.setChapters(ViewerChapters(ch1, null, ch2), forceTransition = false, currentPosition = 0)
        val ch1Page4Pos = pagerItems.items.indexOf(ch1.pages!![4])

        // Jump to adjacent ch2 with requestedPage = 0
        ch2.requestedPage = 0
        val updateToCh2 = pagerItems.setChapters(
            ViewerChapters(ch2, ch1, null),
            forceTransition = false,
            currentPosition = ch1Page4Pos,
        )
        val expectedCh2Page0Pos = pagerItems.items.indexOf(ch2.pages!![0])
        updateToCh2.position shouldBe expectedCh2Page0Pos

        // Jump to distant ch5 with requestedPage = 0
        ch5.requestedPage = 0
        val updateToCh5 = pagerItems.setChapters(
            ViewerChapters(ch5, null, null),
            forceTransition = false,
            currentPosition = expectedCh2Page0Pos,
        )
        val expectedCh5Page0Pos = pagerItems.items.indexOf(ch5.pages!![0])
        updateToCh5.position shouldBe expectedCh5Page0Pos
    }

    @Test
    fun `PagerItems preserves current page on seamless cross-chapter scroll`() {
        val ch1 = loadedChapter(1L, 1.0)
        val ch2 = loadedChapter(2L, 2.0)
        val ch3 = loadedChapter(3L, 3.0)
        val pagerItems = PagerItems(isReversed = false)

        pagerItems.setChapters(ViewerChapters(ch1, null, ch2), forceTransition = false, currentPosition = 0)
        val ch2Page0Pos = pagerItems.items.indexOf(ch2.pages!![0])

        val update = pagerItems.setChapters(
            ViewerChapters(ch2, ch1, ch3),
            forceTransition = false,
            currentPosition = ch2Page0Pos,
        )
        // ch1 + ch2 are already in items, so ch2 page 0 stays at ch2Page0Pos (position is null when unchanged)
        val newPos = update.position ?: ch2Page0Pos
        pagerItems.items[newPos] shouldBe ch2.pages!![0]
    }

    @Test
    fun `PagerItems does not hijack explicit jump with preprocessed insertPage`() {
        val ch1 = loadedChapter(1L, 1.0)
        val ch2 = loadedChapter(2L, 2.0)
        val pagerItems = PagerItems(isReversed = false)

        pagerItems.setChapters(ViewerChapters(ch1, null, ch2), forceTransition = false, currentPosition = 0)
        val ch2Last = ch2.pages!!.last()
        pagerItems.onPageSplit(ch2Last, InsertPage(ch2Last))

        ch2.requestedPage = 0
        val ch1Page2Pos = pagerItems.items.indexOf(ch1.pages!![2])
        val update = pagerItems.setChapters(
            ViewerChapters(ch2, ch1, null),
            forceTransition = false,
            currentPosition = ch1Page2Pos,
        )
        update.insertPage shouldBe null
        update.position shouldBe pagerItems.items.indexOf(ch2.pages!![0])
    }

    @Test
    fun `PagerItems jumps from ChapterTransition to requestedPage when switching chapters`() {
        val ch1 = loadedChapter(1L, 1.0)
        val ch2 = loadedChapter(2L, 2.0)
        val pagerItems = PagerItems(isReversed = false)

        pagerItems.setChapters(ViewerChapters(ch1, null, ch2), forceTransition = true, currentPosition = 0)
        val transitionPos = pagerItems.items.indexOfFirst { it is ChapterTransition.Next }

        ch2.requestedPage = 0
        val update = pagerItems.setChapters(
            ViewerChapters(ch2, ch1, null),
            forceTransition = false,
            currentPosition = transitionPos,
        )
        update.position shouldBe pagerItems.items.indexOf(ch2.pages!![0])
    }

    @Test
    fun `PagerPageTracker applies external chapter switch immediately even when not idle`() {
        val ch1 = loadedChapter(1L, 1.0)
        val ch2 = loadedChapter(2L, 2.0)
        val activity = mockk<ReaderActivity>(relaxed = true)
        val pagerItems = PagerItems(isReversed = false)
        val applied = mutableListOf<ViewerChapters>()
        lateinit var tracker: PagerPageTracker
        tracker = PagerPageTracker(
            activity = activity,
            items = pagerItems,
            setChaptersNow = { chapters ->
                pagerItems.setChapters(chapters, forceTransition = false, currentPosition = 0)
                applied.add(chapters)
            },
            onPageHolderSelected = { _, _ -> },
        )

        tracker.setChapters(ViewerChapters(ch1, null, ch2))
        tracker.onPageChange(pagerItems.items.indexOf(ch1.pages!![3]))
        applied.clear()

        tracker.isIdle = false
        val ch2Chapters = ViewerChapters(ch2, ch1, null)
        tracker.setChapters(ch2Chapters)

        applied shouldBe listOf(ch2Chapters)
    }

    @Test
    fun `PagerPageTracker still defers seamless scroll setChapters until idle`() {
        val ch1 = loadedChapter(1L, 1.0)
        val ch2 = loadedChapter(2L, 2.0)
        val ch3 = loadedChapter(3L, 3.0)
        val activity = mockk<ReaderActivity>(relaxed = true)
        val pagerItems = PagerItems(isReversed = false)
        val applied = mutableListOf<ViewerChapters>()
        val tracker = PagerPageTracker(
            activity = activity,
            items = pagerItems,
            setChaptersNow = { chapters ->
                pagerItems.setChapters(chapters, forceTransition = false, currentPosition = 0)
                applied.add(chapters)
            },
            onPageHolderSelected = { _, _ -> },
        )

        tracker.setChapters(ViewerChapters(ch1, null, ch2))
        // User swiped onto ch2 page 0
        tracker.onPageChange(pagerItems.items.indexOf(ch2.pages!![0]))
        applied.clear()

        tracker.isIdle = false
        val ch2Chapters = ViewerChapters(ch2, ch1, ch3)
        tracker.setChapters(ch2Chapters)
        applied shouldBe emptyList()

        tracker.isIdle = true
        applied shouldBe listOf(ch2Chapters)
        verify(exactly = 1) { activity.onPageSelected(ch2.pages!![0]) }
    }

    @Test
    fun `shouldKeepExistingViewerPage keeps current page only for same chapter or seamless scroll`() {
        val ch1 = loadedChapter(1L, 1.0)
        val ch2 = loadedChapter(2L, 2.0)

        shouldKeepExistingViewerPage(
            existingPageExists = false,
            previousCurrChapter = null,
            newCurrChapter = ch1,
            existingPageChapter = null,
        ) shouldBe false

        shouldKeepExistingViewerPage(
            existingPageExists = true,
            previousCurrChapter = ch1,
            newCurrChapter = ch2,
            existingPageChapter = ch2,
        ) shouldBe true

        shouldKeepExistingViewerPage(
            existingPageExists = true,
            previousCurrChapter = ch1,
            newCurrChapter = ch2,
            existingPageChapter = ch1,
        ) shouldBe false

        shouldKeepExistingViewerPage(
            existingPageExists = true,
            previousCurrChapter = ch1,
            newCurrChapter = ch2,
            existingPageChapter = null,
        ) shouldBe false

        shouldKeepExistingViewerPage(
            existingPageExists = true,
            previousCurrChapter = ch1,
            newCurrChapter = ch1,
            existingPageChapter = null,
        ) shouldBe true
    }
}
