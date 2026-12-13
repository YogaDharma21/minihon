package eu.kanade.presentation.updates

import androidx.compose.ui.graphics.Color
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.updates.UpdatesItem
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.manga.model.MangaCover
import tachiyomi.domain.updates.model.UpdatesWithRelations
import kotlin.time.Instant

class UpdatesUiItemTest {

    private fun createUpdateItem(mangaId: Long, chapterId: Long, mangaTitle: String = "Manga $mangaId"): UpdatesItem {
        return UpdatesItem(
            update = UpdatesWithRelations(
                mangaId = mangaId,
                mangaTitle = mangaTitle,
                chapterId = chapterId,
                chapterName = "Chapter $chapterId",
                scanlator = null,
                chapterUrl = "/chapter/$chapterId",
                read = false,
                bookmark = false,
                lastPageRead = 0,
                sourceId = 1L,
                dateFetch = Instant.fromEpochMilliseconds(0),
                coverData = MangaCover(mangaId, 1L, false, null, null),
            ),
            downloadStateProvider = { Download.State.NOT_DOWNLOADED },
            downloadProgressProvider = { 0 },
        )
    }

    @Test
    fun `updates tray container constants match specification`() {
        UpdatesTrayContainerColor shouldBe Color(0xFF0D0E11)
    }

    @Test
    fun `groupUpdatesByManga returns empty list when input is empty`() {
        val groups = groupUpdatesByManga(emptyList())
        groups shouldBe emptyList()
    }

    @Test
    fun `groupUpdatesByManga groups consecutive chapters of same manga`() {
        val item1 = createUpdateItem(mangaId = 1L, chapterId = 101L)
        val item2 = createUpdateItem(mangaId = 1L, chapterId = 102L)
        val item3 = createUpdateItem(mangaId = 2L, chapterId = 201L)

        val groups = groupUpdatesByManga(listOf(item1, item2, item3))

        groups.size shouldBe 2
        groups[0] shouldBe listOf(item1, item2)
        groups[1] shouldBe listOf(item3)
    }

    @Test
    fun `groupUpdatesByManga separates non consecutive chapters of same manga`() {
        val item1 = createUpdateItem(mangaId = 1L, chapterId = 101L)
        val item2 = createUpdateItem(mangaId = 2L, chapterId = 201L)
        val item3 = createUpdateItem(mangaId = 1L, chapterId = 102L)

        val groups = groupUpdatesByManga(listOf(item1, item2, item3))

        groups.size shouldBe 3
        groups[0] shouldBe listOf(item1)
        groups[1] shouldBe listOf(item2)
        groups[2] shouldBe listOf(item3)
    }

    @Test
    fun `groupUpdatesByManga preserves all single chapter items as single element groups`() {
        val item1 = createUpdateItem(mangaId = 1L, chapterId = 101L)
        val item2 = createUpdateItem(mangaId = 2L, chapterId = 201L)
        val item3 = createUpdateItem(mangaId = 3L, chapterId = 301L)

        val groups = groupUpdatesByManga(listOf(item1, item2, item3))

        groups.size shouldBe 3
        groups.all { it.size == 1 } shouldBe true
    }

    @Test
    fun `groupUpdatesByManga detects multi chapter groups with size of 2 or more`() {
        val item1 = createUpdateItem(mangaId = 1L, chapterId = 101L)
        val item2 = createUpdateItem(mangaId = 1L, chapterId = 102L)
        val item3 = createUpdateItem(mangaId = 1L, chapterId = 103L)

        val groups = groupUpdatesByManga(listOf(item1, item2, item3))

        groups.size shouldBe 1
        groups.first().size shouldBe 3
    }

    @Test
    fun `buildUpdateContextText joins non-blank parts with middle dot`() {
        buildUpdateContextText(
            readProgress = "Page 12",
            scanlator = "Asura Scans",
            statusLabel = "Downloaded",
        ) shouldBe "Page 12 · Asura Scans · Downloaded"
    }

    @Test
    fun `buildUpdateContextText omits null and blank parts`() {
        buildUpdateContextText(
            readProgress = null,
            scanlator = "   ",
            statusLabel = "Unread",
        ) shouldBe "Unread"

        buildUpdateContextText(
            readProgress = "Page 4",
            scanlator = null,
            statusLabel = "Bookmarked",
        ) shouldBe "Page 4 · Bookmarked"
    }

    @Test
    fun `splitUpdateGroupChapters splits top 2 preview and remaining overflow`() {
        val items1 = listOf(createUpdateItem(1L, 101L))
        splitUpdateGroupChapters(items1) shouldBe (items1 to emptyList())

        val items2 = (101L..102L).map { createUpdateItem(1L, it) }
        splitUpdateGroupChapters(items2) shouldBe (items2 to emptyList())

        val items3 = (101L..103L).map { createUpdateItem(1L, it) }
        splitUpdateGroupChapters(items3) shouldBe (items3.take(2) to items3.drop(2))

        val items5 = (101L..105L).map { createUpdateItem(1L, it) }
        val (preview5, overflow5) = splitUpdateGroupChapters(items5)
        preview5.size shouldBe 2
        overflow5.size shouldBe 3
        preview5 shouldBe items5.take(2)
        overflow5 shouldBe items5.drop(2)
    }
}
