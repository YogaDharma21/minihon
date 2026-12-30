package tachiyomi.domain.history.interactor

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.history.repository.HistoryRepository
import tachiyomi.domain.manga.interactor.GetManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover

class GetNextChaptersTest {

    private lateinit var getChaptersByMangaId: GetChaptersByMangaId
    private lateinit var getManga: GetManga
    private lateinit var historyRepository: HistoryRepository
    private lateinit var getNextChapters: GetNextChapters

    private val manga = Manga.create().copy(
        id = 1L,
        chapterFlags = Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC,
    )

    @BeforeEach
    fun beforeEach() {
        getChaptersByMangaId = mockk()
        getManga = mockk()
        historyRepository = mockk()
        getNextChapters = GetNextChapters(
            getChaptersByMangaId = getChaptersByMangaId,
            getManga = getManga,
            historyRepository = historyRepository,
        )

        coEvery { getManga.await(1L) } returns manga
    }

    private fun createChapter(
        id: Long,
        chapterNumber: Double,
        read: Boolean = false,
        scanlator: String? = "Group $id",
    ): Chapter {
        return Chapter.create().copy(
            id = id,
            mangaId = 1L,
            chapterNumber = chapterNumber,
            read = read,
            scanlator = scanlator,
            name = "Chapter $chapterNumber",
        )
    }

    @Test
    fun `await with onlyUnread true excludes unread alt scanlators of story-read chapters`() = runTest {
        val ch1Read = createChapter(id = 1L, chapterNumber = 1.0, read = true)
        val ch1AltUnread = createChapter(id = 2L, chapterNumber = 1.0, read = false)
        val ch2Unread = createChapter(id = 3L, chapterNumber = 2.0, read = false)
        val extraRead = createChapter(id = 4L, chapterNumber = -1.0, read = true)
        val extraUnread = createChapter(id = 5L, chapterNumber = -1.0, read = false)

        coEvery { getChaptersByMangaId.await(1L, applyScanlatorFilter = true) } returns listOf(
            ch2Unread,
            ch1AltUnread,
            ch1Read,
            extraUnread,
            extraRead,
        )

        val result = getNextChapters.await(mangaId = 1L, onlyUnread = true)

        result.map { it.id } shouldBe listOf(5L, 3L)
    }

    @Test
    fun `await fromChapterId with onlyUnread false advances past siblings when fromChapter is read`() = runTest {
        val ch1Read = createChapter(id = 1L, chapterNumber = 1.0, read = true)
        val ch2Read = createChapter(id = 2L, chapterNumber = 2.0, read = true)
        val ch2AltUnread = createChapter(id = 3L, chapterNumber = 2.0, read = false)
        val ch3Unread = createChapter(id = 4L, chapterNumber = 3.0, read = false)

        coEvery { getChaptersByMangaId.await(1L, applyScanlatorFilter = true) } returns listOf(
            ch1Read,
            ch2Read,
            ch2AltUnread,
            ch3Unread,
        )

        val result = getNextChapters.await(mangaId = 1L, fromChapterId = 2L, onlyUnread = false)

        result.map { it.id } shouldBe listOf(4L)
    }

    @Test
    fun `await fromChapterId with onlyUnread false advances past siblings when fromChapter is unread but story-read`() =
        runTest {
            val ch2Read = createChapter(id = 2L, chapterNumber = 2.0, read = true)
            val ch2AltUnread = createChapter(id = 3L, chapterNumber = 2.0, read = false)
            val ch3Unread = createChapter(id = 4L, chapterNumber = 3.0, read = false)

            coEvery { getChaptersByMangaId.await(1L, applyScanlatorFilter = true) } returns listOf(
                ch2Read,
                ch2AltUnread,
                ch3Unread,
            )

            val result = getNextChapters.await(mangaId = 1L, fromChapterId = 3L, onlyUnread = false)

            result.map { it.id } shouldBe listOf(4L)
        }

    @Test
    fun `await fromChapterId with onlyUnread false keeps unread fromChapter when no sibling is read`() = runTest {
        val ch2UnreadA = createChapter(id = 2L, chapterNumber = 2.0, read = false)
        val ch2UnreadB = createChapter(id = 3L, chapterNumber = 2.0, read = false)
        val ch3Unread = createChapter(id = 4L, chapterNumber = 3.0, read = false)

        coEvery { getChaptersByMangaId.await(1L, applyScanlatorFilter = true) } returns listOf(
            ch2UnreadA,
            ch2UnreadB,
            ch3Unread,
        )

        val result = getNextChapters.await(mangaId = 1L, fromChapterId = 2L, onlyUnread = false)

        result.map { it.id } shouldBe listOf(2L, 3L, 4L)
    }

    @Test
    fun `await fromChapterId with onlyUnread false does not skip non-positive siblings`() = runTest {
        val extraRead = createChapter(id = 1L, chapterNumber = -1.0, read = true)
        val extraUnread = createChapter(id = 2L, chapterNumber = -1.0, read = false)
        val ch1Unread = createChapter(id = 3L, chapterNumber = 1.0, read = false)

        coEvery { getChaptersByMangaId.await(1L, applyScanlatorFilter = true) } returns listOf(
            extraRead,
            extraUnread,
            ch1Unread,
        )

        val result = getNextChapters.await(mangaId = 1L, fromChapterId = 1L, onlyUnread = false)

        result.map { it.id } shouldBe listOf(2L, 3L)
    }

    @Test
    fun `await fromChapterId with onlyUnread false returns fromChapter when caught up on duplicate last chapter`() =
        runTest {
            val ch2Read = createChapter(id = 2L, chapterNumber = 2.0, read = true)
            val ch2AltUnread = createChapter(id = 3L, chapterNumber = 2.0, read = false)

            coEvery { getChaptersByMangaId.await(1L, applyScanlatorFilter = true) } returns listOf(
                ch2Read,
                ch2AltUnread,
            )

            val result = getNextChapters.await(mangaId = 1L, fromChapterId = 2L, onlyUnread = false)

            result.map { it.id } shouldBe listOf(2L)
        }

    @Test
    fun `await using last history advances past story-read siblings`() = runTest {
        val ch2Read = createChapter(id = 2L, chapterNumber = 2.0, read = true)
        val ch2AltUnread = createChapter(id = 3L, chapterNumber = 2.0, read = false)
        val ch3Unread = createChapter(id = 4L, chapterNumber = 3.0, read = false)

        coEvery { historyRepository.getLastHistory() } returns HistoryWithRelations(
            id = 10L,
            chapterId = 2L,
            mangaId = 1L,
            title = "Test Manga",
            chapterNumber = 2.0,
            readAt = null,
            readDuration = 0L,
            coverData = manga.asMangaCover(),
        )
        coEvery { getChaptersByMangaId.await(1L, applyScanlatorFilter = true) } returns listOf(
            ch2Read,
            ch2AltUnread,
            ch3Unread,
        )

        val result = getNextChapters.await(onlyUnread = false)

        result.map { it.id } shouldBe listOf(4L)
    }
}
