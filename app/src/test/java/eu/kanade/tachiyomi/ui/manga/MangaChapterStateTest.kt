package eu.kanade.tachiyomi.ui.manga

import eu.kanade.presentation.manga.components.shouldShowUnreadFilterPill
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.util.chapter.getNextUnread
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.manga.model.Manga

class MangaChapterStateTest {

    private val mockSource: Source = mockk(relaxed = true)

    private fun createManga(
        chapterFlags: Long = Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC,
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
        name: String = "Chapter $chapterNumber",
        scanlator: String? = "Scanlator $id",
        read: Boolean = false,
        bookmark: Boolean = false,
        lastPageRead: Int = 0,
    ): Chapter {
        return Chapter.create().copy(
            id = id,
            mangaId = 1L,
            chapterNumber = chapterNumber,
            name = name,
            scanlator = scanlator,
            read = read,
            bookmark = bookmark,
            lastPageRead = lastPageRead,
            url = "/chapter/$id",
        )
    }

    private fun createItem(
        chapter: Chapter,
        downloadState: Download.State = Download.State.NOT_DOWNLOADED,
    ): ChapterList.Item {
        return ChapterList.Item(
            chapter = chapter,
            downloadState = downloadState,
        )
    }

    private fun createSuccessState(
        manga: Manga,
        chapters: List<ChapterList.Item>,
        availableScanlators: Set<String> = emptySet(),
        excludedScanlators: Set<String> = emptySet(),
        searchQuery: String = "",
        downloadedOnly: Boolean = false,
    ): MangaViewModel.State.Success {
        return MangaViewModel.State.Success(
            manga = manga,
            source = mockSource,
            sourceName = "Test Source",
            isFromSource = false,
            chapters = chapters,
            availableScanlators = availableScanlators,
            excludedScanlators = excludedScanlators,
            searchQuery = searchQuery,
            downloadedOnly = downloadedOnly,
        )
    }

    @Test
    fun `processedChapters under unread filter hides story-read Ch 160 mirrors while keeping unread chapters`() {
        val ch161 = createItem(createChapter(id = 1L, chapterNumber = 161.0, name = "Ep 161", read = false))
        val ch1605 = createItem(createChapter(id = 2L, chapterNumber = 160.5, name = "Ch 160.5", read = false))
        val ch160Hive = createItem(
            createChapter(id = 3L, chapterNumber = 160.0, scanlator = "HiveToons", read = true),
        )
        val ch160Alpha = createItem(
            createChapter(id = 4L, chapterNumber = 160.0, scanlator = "Alpha", read = false, lastPageRead = 4),
        )
        val ch160Asura = createItem(
            createChapter(id = 5L, chapterNumber = 160.0, scanlator = "Asura", read = false),
        )
        val ch157 = createItem(createChapter(id = 6L, chapterNumber = 157.0, name = "Ch 157", read = false))

        val manga = createManga(
            chapterFlags = Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC or Manga.CHAPTER_SHOW_UNREAD,
        )
        val state = createSuccessState(
            manga = manga,
            chapters = listOf(ch161, ch1605, ch160Hive, ch160Alpha, ch160Asura, ch157),
        )

        val processedIds = state.processedChapters.map { it.id }
        processedIds shouldBe listOf(1L, 2L, 6L)
    }

    @Test
    fun `processedChapters under show all groups Ch 160 and propagates isStoryRead to all versions`() {
        val ch160Hive = createItem(
            createChapter(id = 3L, chapterNumber = 160.0, scanlator = "HiveToons", read = true),
        )
        val ch160Alpha = createItem(
            createChapter(id = 4L, chapterNumber = 160.0, scanlator = "Alpha", read = false),
        )
        val ch160Asura = createItem(
            createChapter(id = 5L, chapterNumber = 160.0, scanlator = "Asura", read = false),
        )

        val state = createSuccessState(
            manga = createManga(),
            chapters = listOf(ch160Alpha, ch160Hive, ch160Asura),
        )

        state.processedChapters.size shouldBe 1
        val grouped = state.processedChapters.single()
        grouped.id shouldBe 3L
        grouped.isStoryRead shouldBe true
        grouped.versions.size shouldBe 3
        grouped.versions.all { it.isStoryRead } shouldBe true
    }

    @Test
    fun `hasUnreadChapters and unreadChapterCount count unique story-unread groups accurately`() {
        val ch161a = createItem(createChapter(id = 1L, chapterNumber = 161.0, scanlator = "Scan A", read = false))
        val ch161b = createItem(createChapter(id = 2L, chapterNumber = 161.0, scanlator = "Scan B", read = false))
        val ch1605 = createItem(createChapter(id = 3L, chapterNumber = 160.5, read = false))
        val ch160Hive = createItem(
            createChapter(id = 4L, chapterNumber = 160.0, scanlator = "HiveToons", read = true),
        )
        val ch160Alpha = createItem(
            createChapter(id = 5L, chapterNumber = 160.0, scanlator = "Alpha", read = false),
        )
        val ch160Asura = createItem(
            createChapter(id = 6L, chapterNumber = 160.0, scanlator = "Asura", read = false),
        )
        val ch157 = createItem(createChapter(id = 7L, chapterNumber = 157.0, read = false))

        val baseChapters = listOf(ch161a, ch161b, ch1605, ch160Hive, ch160Alpha, ch160Asura, ch157)

        val stateShowRead = createSuccessState(
            manga = createManga(Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC or Manga.CHAPTER_SHOW_READ),
            chapters = baseChapters,
        )
        stateShowRead.hasUnreadChapters shouldBe true
        stateShowRead.unreadChapterCount shouldBe 3

        val onlyStoryReadState = createSuccessState(
            manga = createManga(),
            chapters = listOf(ch160Hive, ch160Alpha, ch160Asura),
        )
        onlyStoryReadState.hasUnreadChapters shouldBe false
        onlyStoryReadState.unreadChapterCount shouldBe 0
    }

    @Test
    fun `getNextUnread skips Ch 160 mirrors and picks Ep 161 or buried Ch 157`() {
        val ch161 = createItem(createChapter(id = 1L, chapterNumber = 161.0, name = "Ep 161", read = false))
        val ch160Hive = createItem(
            createChapter(id = 2L, chapterNumber = 160.0, scanlator = "HiveToons", read = true),
        )
        val ch160Alpha = createItem(
            createChapter(id = 3L, chapterNumber = 160.0, scanlator = "Alpha", read = false),
        )
        val ch160Asura = createItem(
            createChapter(id = 4L, chapterNumber = 160.0, scanlator = "Asura", read = false),
        )
        val ch157Unread = createItem(createChapter(id = 5L, chapterNumber = 157.0, name = "Ch 157", read = false))
        val ch157Read = createItem(createChapter(id = 5L, chapterNumber = 157.0, name = "Ch 157", read = true))

        val descManga = createManga(Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC)

        val stateWithCaughtUp157 = createSuccessState(
            manga = descManga,
            chapters = listOf(ch161, ch160Hive, ch160Alpha, ch160Asura, ch157Read),
        )
        stateWithCaughtUp157.chaptersWithStoryRead.getNextUnread(
            stateWithCaughtUp157.manga,
            stateWithCaughtUp157.downloadedOnly,
        )?.id shouldBe 1L

        val stateWithBuried157 = createSuccessState(
            manga = descManga,
            chapters = listOf(ch161, ch160Hive, ch160Alpha, ch160Asura, ch157Unread),
        )
        stateWithBuried157.chaptersWithStoryRead.getNextUnread(
            stateWithBuried157.manga,
            stateWithBuried157.downloadedOnly,
        )?.id shouldBe 5L
    }

    @Test
    fun `unreadChapterCount stays invariant when toggling CHAPTER_SHOW_UNREAD`() {
        val ch161 = createItem(createChapter(id = 1L, chapterNumber = 161.0, read = false))
        val ch160Hive = createItem(createChapter(id = 2L, chapterNumber = 160.0, scanlator = "Hive", read = true))
        val ch160Alpha = createItem(createChapter(id = 3L, chapterNumber = 160.0, scanlator = "Alpha", read = false))
        val ch159 = createItem(createChapter(id = 4L, chapterNumber = 159.0, read = false))
        val chapters = listOf(ch161, ch160Hive, ch160Alpha, ch159)

        val baseFlags = Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC
        val showAllState = createSuccessState(
            manga = createManga(baseFlags),
            chapters = chapters,
        )
        val showUnreadState = createSuccessState(
            manga = createManga(baseFlags or Manga.CHAPTER_SHOW_UNREAD),
            chapters = chapters,
        )

        showAllState.unreadChapterCount shouldBe 2
        showUnreadState.unreadChapterCount shouldBe 2
        showUnreadState.processedChapters.map { it.id } shouldBe listOf(1L, 4L)
    }

    @Test
    fun `nextUnreadFilterState and ChapterHeader unread pill visibility follow toggle contract`() {
        nextUnreadFilterState(TriState.DISABLED) shouldBe TriState.ENABLED_IS
        nextUnreadFilterState(TriState.ENABLED_IS) shouldBe TriState.DISABLED
        nextUnreadFilterState(TriState.ENABLED_NOT) shouldBe TriState.ENABLED_IS

        shouldShowUnreadFilterPill(unreadCount = 0, unreadFilterActive = false, hasToggle = true) shouldBe false
        shouldShowUnreadFilterPill(unreadCount = 3, unreadFilterActive = false, hasToggle = true) shouldBe true
        shouldShowUnreadFilterPill(unreadCount = 0, unreadFilterActive = true, hasToggle = true) shouldBe true
        shouldShowUnreadFilterPill(unreadCount = 3, unreadFilterActive = true, hasToggle = false) shouldBe false
    }

    @Test
    fun `totalChapterCount deduplicates multi-source positive chapters`() {
        val ch2Sources = (1L..5L).map { id ->
            createItem(createChapter(id = id, chapterNumber = 2.0, scanlator = "Source $id"))
        }
        val ch1 = createItem(createChapter(id = 6L, chapterNumber = 1.0, scanlator = "Source 1"))

        val state = createSuccessState(
            manga = createManga(),
            chapters = ch2Sources + ch1,
        )

        state.totalChapterCount shouldBe 2
        state.processedChapters.size shouldBe 2
    }

    @Test
    fun `totalChapterCount remains unfiltered total when unread or search filter reduces processedChapters`() {
        val ch2Sources = (1L..5L).map { id ->
            createItem(
                createChapter(
                    id = id,
                    chapterNumber = 2.0,
                    scanlator = "Source $id",
                    read = id == 1L,
                ),
            )
        }
        val ch1 = createItem(createChapter(id = 6L, chapterNumber = 1.0, name = "Special Start", read = false))
        val chapters = ch2Sources + ch1

        val unreadFilteredState = createSuccessState(
            manga = createManga(
                Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC or Manga.CHAPTER_SHOW_UNREAD,
            ),
            chapters = chapters,
        )
        unreadFilteredState.processedChapters.size shouldBe 1
        unreadFilteredState.totalChapterCount shouldBe 2

        val searchFilteredState = createSuccessState(
            manga = createManga(),
            chapters = chapters,
            searchQuery = "Special",
        )
        searchFilteredState.processedChapters.size shouldBe 1
        searchFilteredState.totalChapterCount shouldBe 2
    }

    @Test
    fun `totalChapterCount counts non-positive chapters per row`() {
        val extra1 = createItem(createChapter(id = 1L, chapterNumber = -1.0, name = "Extra 1"))
        val extra2 = createItem(createChapter(id = 2L, chapterNumber = -1.0, name = "Extra 2"))
        val zero1 = createItem(createChapter(id = 3L, chapterNumber = 0.0, name = "Prologue 1"))
        val zero2 = createItem(createChapter(id = 4L, chapterNumber = 0.0, name = "Prologue 2"))
        val ch1a = createItem(createChapter(id = 5L, chapterNumber = 1.0, scanlator = "Source A"))
        val ch1b = createItem(createChapter(id = 6L, chapterNumber = 1.0, scanlator = "Source B"))

        val state = createSuccessState(
            manga = createManga(),
            chapters = listOf(extra1, extra2, zero1, zero2, ch1a, ch1b),
        )

        state.totalChapterCount shouldBe 5
    }

    @Test
    fun `totalChapterCount stays 2 and unreadChapterCount is 0 when each chapter has a read source`() {
        val ch2Sources = (1L..5L).map { id ->
            createItem(
                createChapter(
                    id = id,
                    chapterNumber = 2.0,
                    scanlator = "Source $id",
                    read = id == 1L,
                ),
            )
        }
        val ch1 = createItem(createChapter(id = 6L, chapterNumber = 1.0, read = true))

        val state = createSuccessState(
            manga = createManga(),
            chapters = ch2Sources + ch1,
        )

        state.totalChapterCount shouldBe 2
        state.unreadChapterCount shouldBe 0
    }

    @Test
    fun `unfiltered chapters with real gaps report missingChapterCount and emit MissingCount`() {
        val ch1 = createItem(createChapter(id = 1L, chapterNumber = 1.0))
        val ch5 = createItem(createChapter(id = 2L, chapterNumber = 5.0))

        val state = createSuccessState(
            manga = createManga(),
            chapters = listOf(ch5, ch1),
        )

        state.missingChapterCount shouldBe 3
        state.chapterListItems.filterIsInstance<ChapterList.MissingCount>().map { it.count } shouldBe listOf(3)
    }

    @Test
    fun `contiguous chapters with unread filter leaving 1 chapter suppress missing chapters`() {
        val chapters = (1..28).map { number ->
            createItem(
                createChapter(
                    id = number.toLong(),
                    chapterNumber = number.toDouble(),
                    read = number < 28,
                ),
            )
        }

        val state = createSuccessState(
            manga = createManga(
                Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC or Manga.CHAPTER_SHOW_UNREAD,
            ),
            chapters = chapters,
        )

        state.processedChapters.map { it.chapter.chapterNumber } shouldBe listOf(28.0)
        state.missingChapterCount shouldBe 0
        state.chapterListItems.filterIsInstance<ChapterList.MissingCount>() shouldBe emptyList()
    }

    @Test
    fun `active chapter filters suppress missing chapters even when chapter gaps exist`() {
        val baseFlags = Manga.CHAPTER_SORTING_NUMBER or Manga.CHAPTER_SORT_DESC
        val gappedUnreadChapters = listOf(
            createItem(createChapter(id = 1L, chapterNumber = 1.0, scanlator = "Scan A", read = false)),
            createItem(createChapter(id = 2L, chapterNumber = 5.0, scanlator = "Scan A", read = false)),
        )
        val gappedReadChapters = listOf(
            createItem(createChapter(id = 1L, chapterNumber = 1.0, read = true)),
            createItem(createChapter(id = 2L, chapterNumber = 5.0, read = true)),
        )
        val gappedDownloadedChapters = listOf(
            createItem(createChapter(id = 1L, chapterNumber = 1.0), downloadState = Download.State.DOWNLOADED),
            createItem(createChapter(id = 2L, chapterNumber = 5.0), downloadState = Download.State.DOWNLOADED),
        )
        val gappedBookmarkedChapters = listOf(
            createItem(createChapter(id = 1L, chapterNumber = 1.0, bookmark = true)),
            createItem(createChapter(id = 2L, chapterNumber = 5.0, bookmark = true)),
        )

        val states = listOf(
            createSuccessState(
                manga = createManga(baseFlags or Manga.CHAPTER_SHOW_UNREAD),
                chapters = gappedUnreadChapters,
            ),
            createSuccessState(
                manga = createManga(baseFlags or Manga.CHAPTER_SHOW_READ),
                chapters = gappedReadChapters,
            ),
            createSuccessState(
                manga = createManga(baseFlags or Manga.CHAPTER_SHOW_DOWNLOADED),
                chapters = gappedDownloadedChapters,
            ),
            createSuccessState(
                manga = createManga(baseFlags or Manga.CHAPTER_SHOW_BOOKMARKED),
                chapters = gappedBookmarkedChapters,
            ),
            createSuccessState(
                manga = createManga(baseFlags),
                chapters = gappedDownloadedChapters,
                downloadedOnly = true,
            ),
            createSuccessState(
                manga = createManga(baseFlags),
                chapters = gappedUnreadChapters,
                availableScanlators = setOf("Scan A", "Scan B"),
                excludedScanlators = setOf("Scan B"),
            ),
            createSuccessState(
                manga = createManga(baseFlags),
                chapters = gappedUnreadChapters,
                searchQuery = "Chapter",
            ),
        )

        states.forEach { state ->
            state.processedChapters.size shouldBe 2
            state.missingChapterCount shouldBe 0
            state.chapterListItems.filterIsInstance<ChapterList.MissingCount>() shouldBe emptyList()
        }
    }
}
