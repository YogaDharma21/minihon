package eu.kanade.tachiyomi.util.chapter

import eu.kanade.domain.chapter.model.applyFilters
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.manga.ChapterList
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.manga.model.Manga

class ChapterGetNextUnreadTest {

    private lateinit var downloadManager: DownloadManager

    @BeforeEach
    fun beforeEach() {
        downloadManager = mockk()
        every { downloadManager.isChapterDownloaded(any(), any(), any(), any(), any()) } returns false
    }

    private fun createManga(
        chapterFlags: Long = Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_ASC,
    ): Manga {
        return Manga.create().copy(
            id = 1L,
            source = 1L,
            title = "Test Manga",
            chapterFlags = chapterFlags,
        )
    }

    private fun createChapter(
        id: Long,
        chapterNumber: Double,
        read: Boolean = false,
        bookmark: Boolean = false,
        scanlator: String? = "Scanlator $id",
        name: String = "Chapter $chapterNumber ($id)",
    ): Chapter {
        return Chapter.create().copy(
            id = id,
            mangaId = 1L,
            chapterNumber = chapterNumber,
            read = read,
            bookmark = bookmark,
            scanlator = scanlator,
            name = name,
            url = "/chapter/$id",
        )
    }

    private fun createItem(
        chapter: Chapter,
        downloadState: Download.State = Download.State.NOT_DOWNLOADED,
        isStoryRead: Boolean = chapter.read,
    ): ChapterList.Item {
        return ChapterList.Item(
            chapter = chapter,
            downloadState = downloadState,
            isStoryRead = isStoryRead,
        )
    }

    @Test
    fun `getNextUnread on chapters skips unread alt scanlator of read chapter in ascending and descending order`() {
        val ch1Read = createChapter(id = 1L, chapterNumber = 1.0, read = true, scanlator = "Group A")
        val ch1AltUnread = createChapter(id = 2L, chapterNumber = 1.0, read = false, scanlator = "Group B")
        val ch2Unread = createChapter(id = 3L, chapterNumber = 2.0, read = false, scanlator = "Group A")

        val chapters = listOf(ch1Read, ch1AltUnread, ch2Unread)

        chapters.getNextUnread(
            manga = createManga(Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_ASC),
            downloadedOnly = false,
            downloadManager = downloadManager,
        )?.id shouldBe 3L

        chapters.getNextUnread(
            manga = createManga(Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC),
            downloadedOnly = false,
            downloadManager = downloadManager,
        )?.id shouldBe 3L
    }

    @Test
    fun `getNextUnread on items skips unread alt scanlator of read chapter`() {
        val ch1Read = createItem(createChapter(id = 1L, chapterNumber = 1.0, read = true, scanlator = "Group A"))
        val ch1AltUnread = createItem(createChapter(id = 2L, chapterNumber = 1.0, read = false, scanlator = "Group B"))
        val ch2Unread = createItem(createChapter(id = 3L, chapterNumber = 2.0, read = false, scanlator = "Group A"))

        val items = listOf(ch1Read, ch1AltUnread, ch2Unread)

        items.getNextUnread(
            manga = createManga(Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_ASC),
            downloadedOnly = false,
        )?.id shouldBe 3L

        items.getNextUnread(
            manga = createManga(Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC),
            downloadedOnly = false,
        )?.id shouldBe 3L
    }

    @Test
    fun `getNextUnread computes storyReadChapterNumbers before download filtering removes read sibling`() {
        val ch1ReadNotDownloaded = createChapter(
            id = 1L,
            chapterNumber = 1.0,
            read = true,
            scanlator = "Group A",
            name = "Ch 1 A",
        )
        val ch1AltDownloaded = createChapter(
            id = 2L,
            chapterNumber = 1.0,
            read = false,
            scanlator = "Group B",
            name = "Ch 1 B",
        )
        val ch2Downloaded = createChapter(
            id = 3L,
            chapterNumber = 2.0,
            read = false,
            scanlator = "Group A",
            name = "Ch 2 A",
        )

        every {
            downloadManager.isChapterDownloaded(
                match { it == "Ch 1 B" || it == "Ch 2 A" },
                any(),
                any(),
                any(),
                any(),
            )
        } returns true

        val downloadedManga = createManga(
            Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_ASC or Manga.CHAPTER_SHOW_DOWNLOADED,
        )

        listOf(ch1ReadNotDownloaded, ch1AltDownloaded, ch2Downloaded).getNextUnread(
            manga = downloadedManga,
            downloadedOnly = false,
            downloadManager = downloadManager,
        )?.id shouldBe 3L

        listOf(
            createItem(ch1ReadNotDownloaded, Download.State.NOT_DOWNLOADED),
            createItem(ch1AltDownloaded, Download.State.DOWNLOADED),
            createItem(ch2Downloaded, Download.State.DOWNLOADED),
        ).getNextUnread(
            manga = downloadedManga,
            downloadedOnly = false,
        )?.id shouldBe 3L
    }

    @Test
    fun `getNextUnread keeps non-positive chapters per-chapter`() {
        val extraRead = createChapter(id = 1L, chapterNumber = -1.0, read = true, name = "Special 1")
        val extraUnread = createChapter(id = 2L, chapterNumber = -1.0, read = false, name = "Special 2")
        val ch1Unread = createChapter(id = 3L, chapterNumber = 1.0, read = false)

        val chapters = listOf(extraRead, extraUnread, ch1Unread)

        chapters.getNextUnread(
            manga = createManga(Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_ASC),
            downloadedOnly = false,
            downloadManager = downloadManager,
        )?.id shouldBe 2L
    }

    @Test
    fun `applyFilters excludes story-read alt scanlators for unread filter and includes for read filter`() {
        val ch1Read = createChapter(id = 1L, chapterNumber = 1.0, read = true, scanlator = "Group A")
        val ch1AltUnread = createChapter(
            id = 2L,
            chapterNumber = 1.0,
            read = false,
            bookmark = true,
            scanlator = "Group B",
        )
        val ch2Unread = createChapter(id = 3L, chapterNumber = 2.0, read = false, scanlator = "Group A")
        val extraUnread = createChapter(id = 4L, chapterNumber = -1.0, read = false, name = "Special")
        val extraRead = createChapter(id = 5L, chapterNumber = -1.0, read = true, name = "Special Read")

        val chapters = listOf(ch1Read, ch1AltUnread, ch2Unread, extraUnread, extraRead)
        val items = chapters.map { createItem(it) }

        val unreadManga = createManga(
            Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_ASC or Manga.CHAPTER_SHOW_UNREAD,
        )
        chapters.applyFilters(unreadManga, downloadedOnly = false, downloadManager = downloadManager)
            .map { it.id } shouldBe listOf(4L, 3L)

        val filteredUnreadItems = items.applyFilters(unreadManga, downloadedOnly = false).toList()
        filteredUnreadItems.map { it.id } shouldBe listOf(4L, 3L)
        filteredUnreadItems.all { !it.isStoryRead } shouldBe true

        val readManga = createManga(
            Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_ASC or Manga.CHAPTER_SHOW_READ,
        )
        chapters.applyFilters(readManga, downloadedOnly = false, downloadManager = downloadManager)
            .map { it.id } shouldBe listOf(5L, 1L, 2L)

        val filteredReadItems = items.applyFilters(readManga, downloadedOnly = false).toList()
        filteredReadItems.map { it.id } shouldBe listOf(5L, 1L, 2L)
        filteredReadItems.all { it.isStoryRead } shouldBe true

        val readAndBookmarkedManga = createManga(
            Manga.CHAPTER_SORTING_NUMBER or
                Manga.CHAPTER_SORT_ASC or
                Manga.CHAPTER_SHOW_READ or
                Manga.CHAPTER_SHOW_BOOKMARKED,
        )
        items.applyFilters(readAndBookmarkedManga, downloadedOnly = false)
            .map { it.id }
            .toList() shouldBe listOf(2L)
    }

    @Test
    fun `getNextUnread returns null when CHAPTER_SHOW_UNREAD filters out all story-read chapters`() {
        val ch1Read = createChapter(id = 1L, chapterNumber = 1.0, read = true, scanlator = "Group A")
        val ch1AltUnread = createChapter(id = 2L, chapterNumber = 1.0, read = false, scanlator = "Group B")

        val unreadManga = createManga(
            Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_ASC or Manga.CHAPTER_SHOW_UNREAD,
        )

        listOf(ch1Read, ch1AltUnread).getNextUnread(
            manga = unreadManga,
            downloadedOnly = false,
            downloadManager = downloadManager,
        ) shouldBe null

        listOf(createItem(ch1Read), createItem(ch1AltUnread)).getNextUnread(
            manga = unreadManga,
            downloadedOnly = false,
        ) shouldBe null
    }
}
