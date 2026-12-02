package eu.kanade.presentation.history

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
}
