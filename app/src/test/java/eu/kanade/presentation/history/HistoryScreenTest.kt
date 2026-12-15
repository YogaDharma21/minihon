package eu.kanade.presentation.history

import eu.kanade.presentation.history.components.buildHistoryContextText
import eu.kanade.presentation.history.components.formatHistoryChapterLabel
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Test
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.manga.model.MangaCover

class HistoryScreenTest {

    private fun createHistoryItem(id: Long, mangaId: Long = id, chapterId: Long = id * 10): HistoryWithRelations {
        return HistoryWithRelations(
            id = id,
            chapterId = chapterId,
            mangaId = mangaId,
            title = "Manga $mangaId",
            chapterNumber = id.toDouble(),
            readAt = null,
            readDuration = 0L,
            coverData = MangaCover(mangaId, 1L, false, null, null),
        )
    }

    @Test
    fun `groupHistoryUiModels returns empty list for empty input`() {
        groupHistoryUiModels(emptyList()) shouldBe emptyList()
    }

    @Test
    fun `groupHistoryUiModels groups items by date with cumulative startIndex`() {
        val day1 = LocalDate(2026, 12, 2)
        val day2 = LocalDate(2026, 12, 1)
        val item1 = createHistoryItem(1L)
        val item2 = createHistoryItem(2L)
        val item3 = createHistoryItem(3L)
        val item4 = createHistoryItem(4L)
        val item5 = createHistoryItem(5L)

        val groups = groupHistoryUiModels(
            listOf(
                HistoryUiModel.Header(day1),
                HistoryUiModel.Item(item1),
                HistoryUiModel.Item(item2),
                HistoryUiModel.Header(day2),
                HistoryUiModel.Item(item3),
                HistoryUiModel.Item(item4),
                HistoryUiModel.Item(item5),
            ),
        )

        groups shouldBe listOf(
            HistoryGroup(date = day1, items = listOf(item1, item2), startIndex = 0),
            HistoryGroup(date = day2, items = listOf(item3, item4, item5), startIndex = 2),
        )
    }

    @Test
    fun `groupHistoryUiModels handles leading unheaded items before headed groups`() {
        val day1 = LocalDate(2026, 12, 2)
        val item1 = createHistoryItem(1L)
        val item2 = createHistoryItem(2L)
        val item3 = createHistoryItem(3L)

        val groups = groupHistoryUiModels(
            listOf(
                HistoryUiModel.Item(item1),
                HistoryUiModel.Item(item2),
                HistoryUiModel.Header(day1),
                HistoryUiModel.Item(item3),
            ),
        )

        groups shouldBe listOf(
            HistoryGroup(date = null, items = listOf(item1, item2), startIndex = 0),
            HistoryGroup(date = day1, items = listOf(item3), startIndex = 2),
        )
    }

    @Test
    fun `groupHistoryUiModels skips empty headers without shifting startIndex`() {
        val day1 = LocalDate(2026, 12, 2)
        val day2 = LocalDate(2026, 12, 1)
        val day3 = LocalDate(2026, 11, 30)
        val item1 = createHistoryItem(1L)
        val item2 = createHistoryItem(2L)

        val groups = groupHistoryUiModels(
            listOf(
                HistoryUiModel.Header(day1),
                HistoryUiModel.Header(day2),
                HistoryUiModel.Item(item1),
                HistoryUiModel.Header(day3),
                HistoryUiModel.Item(item2),
                HistoryUiModel.Header(LocalDate(2026, 11, 29)),
            ),
        )

        groups shouldBe listOf(
            HistoryGroup(date = day2, items = listOf(item1), startIndex = 0),
            HistoryGroup(date = day3, items = listOf(item2), startIndex = 1),
        )
    }

    @Test
    fun `formatHistoryChapterLabel formats numbered chapters and falls back to chapter name`() {
        formatHistoryChapterLabel(12.0, "Ch. 12") shouldBe "Chapter 12"
        formatHistoryChapterLabel(10.2, "Extra") shouldBe "Chapter 10.2"
        formatHistoryChapterLabel(0.0, "Prologue") shouldBe "Chapter 0"
        formatHistoryChapterLabel(-1.0, "Oneshot") shouldBe "Oneshot"
        formatHistoryChapterLabel(-2.0, "Special") shouldBe "Special"
    }

    @Test
    fun `buildHistoryContextText joins page and duration when present`() {
        buildHistoryContextText(
            pageLabel = "Page: 15",
            durationLabel = "12m",
            distinctChapterName = "The Beginning",
            fallbackLabel = "In library",
        ) shouldBe "Page: 15 · 12m"

        buildHistoryContextText(
            pageLabel = "Page: 8",
            durationLabel = null,
            distinctChapterName = "The Beginning",
            fallbackLabel = "In library",
        ) shouldBe "Page: 8"

        buildHistoryContextText(
            pageLabel = "",
            durationLabel = "4m 20s",
            distinctChapterName = "The Beginning",
            fallbackLabel = "In library",
        ) shouldBe "4m 20s"
    }

    @Test
    fun `buildHistoryContextText uses distinct chapter name or fallback without fabricating totals`() {
        buildHistoryContextText(
            pageLabel = null,
            durationLabel = null,
            distinctChapterName = "The Beginning",
            fallbackLabel = "In library",
        ) shouldBe "The Beginning"

        buildHistoryContextText(
            pageLabel = "",
            durationLabel = "   ",
            distinctChapterName = null,
            fallbackLabel = "In library",
        ) shouldBe "In library"

        buildHistoryContextText(
            pageLabel = null,
            durationLabel = null,
            distinctChapterName = "",
            fallbackLabel = null,
        ) shouldBe ""
    }
}
