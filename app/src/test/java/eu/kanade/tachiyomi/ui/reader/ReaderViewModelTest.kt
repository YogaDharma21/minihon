package eu.kanade.tachiyomi.ui.reader

import androidx.lifecycle.SavedStateHandle
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.source.interactor.GetIncognitoState
import eu.kanade.domain.track.service.TrackPreferences
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import mihon.data.cache.ChapterCache
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.manga.interactor.GetManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.service.SourceManager

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var appScope: CoroutineScope

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appScope = CoroutineScope(SupervisorJob() + testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        appScope.cancel()
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        savedState: SavedStateHandle = SavedStateHandle(),
        sourceManager: SourceManager = mockk(relaxed = true),
        downloadManager: DownloadManager = mockk(relaxed = true),
        readerPreferences: ReaderPreferences = mockk(relaxed = true),
        basePreferences: BasePreferences = mockk(relaxed = true),
        trackPreferences: TrackPreferences = mockk(relaxed = true),
        getManga: GetManga = mockk(relaxed = true),
        getChaptersByMangaId: GetChaptersByMangaId = mockk(relaxed = true),
        getIncognitoState: GetIncognitoState = mockk(relaxed = true),
        chapterCache: ChapterCache = mockk(relaxed = true),
    ): ReaderViewModel {
        val downloadPreferences = mockk<DownloadPreferences>(relaxed = true) {
            every { autoDownloadWhileReading.get() } returns 0
            every { removeAfterReadSlots.get() } returns -1
        }
        return ReaderViewModel(
            savedState = savedState,
            appScope = appScope,
            context = mockk(relaxed = true),
            sourceManager = sourceManager,
            downloadManager = downloadManager,
            downloadProvider = mockk(relaxed = true),
            imageSaver = mockk(relaxed = true),
            readerPreferences = readerPreferences,
            basePreferences = basePreferences,
            downloadPreferences = downloadPreferences,
            trackPreferences = trackPreferences,
            trackChapter = mockk(relaxed = true),
            getManga = getManga,
            getChaptersByMangaId = getChaptersByMangaId,
            getNextChapters = mockk(relaxed = true),
            upsertHistory = mockk(relaxed = true),
            updateChapter = mockk(relaxed = true),
            setMangaViewerFlags = mockk(relaxed = true),
            getIncognitoState = getIncognitoState,
            libraryPreferences = mockk(relaxed = true),
            coverManager = mockk(relaxed = true),
            updateManga = mockk(relaxed = true),
            coverCache = mockk(relaxed = true),
            chapterCache = chapterCache,
            downloadCache = mockk(relaxed = true),
        )
    }

    @Test
    fun `dialog state transitions cover remaining dialogs and closeDialog clears dialog`() {
        val viewModel = createViewModel()
        val page = mockk<ReaderPage>(relaxed = true)

        viewModel.state.value.dialog shouldBe null

        viewModel.openSettingsDialog()
        viewModel.state.value.dialog shouldBe ReaderViewModel.Dialog.Settings

        viewModel.openReadingModeSelectDialog()
        viewModel.state.value.dialog shouldBe ReaderViewModel.Dialog.ReadingModeSelect

        viewModel.openOrientationModeSelectDialog()
        viewModel.state.value.dialog shouldBe ReaderViewModel.Dialog.OrientationModeSelect

        viewModel.openChapterListDialog()
        viewModel.state.value.dialog shouldBe ReaderViewModel.Dialog.ChapterList

        viewModel.openPageDialog(page)
        viewModel.state.value.dialog shouldBe ReaderViewModel.Dialog.PageActions(page)

        viewModel.closeDialog()
        viewModel.state.value.dialog shouldBe null
    }

    @Test
    fun `showMenus updates menuVisible in state`() {
        val viewModel = createViewModel()

        viewModel.state.value.menuVisible shouldBe false

        viewModel.showMenus(true)
        viewModel.state.value.menuVisible shouldBe true

        viewModel.showMenus(false)
        viewModel.state.value.menuVisible shouldBe false
    }

    @Test
    fun `loadNextChapter, loadPreviousChapter, and loadChapter return false without loader or adjacent chapters`() {
        runBlocking {
            val viewModel = createViewModel()
            val targetChapter = ReaderChapter(Chapter.create().copy(id = 2L, name = "Chapter 2"))

            viewModel.loadNextChapter() shouldBe false
            viewModel.loadPreviousChapter() shouldBe false
            viewModel.loadChapter(targetChapter) shouldBe false
        }
    }

    @Test
    fun `explicit loadChapter resets chapterPageIndex and currentPage to 1 and returns true`() {
        runBlocking {
            val manga = Manga.create().copy(id = 1L, source = 10L, title = "Manga")
            val ch1 = Chapter.create().copy(id = 1L, mangaId = 1L, name = "Ch 1", chapterNumber = 1.0, url = "/ch1")
            val ch2 = Chapter.create().copy(id = 2L, mangaId = 1L, name = "Ch 2", chapterNumber = 2.0, url = "/ch2")

            val source = mockk<HttpSource>(relaxed = true)
            val sourceManager = mockk<SourceManager>(relaxed = true) {
                coEvery { getOrStub(10L) } returns source
            }
            val downloadManager = mockk<DownloadManager>(relaxed = true) {
                coEvery { isChapterDownloadedOnDisk(any(), any(), any(), any(), any()) } returns false
                coEvery { getQueuedDownloadOrNull(any()) } returns null
            }
            val readerPreferences = mockk<ReaderPreferences>(relaxed = true) {
                every { skipRead.get() } returns false
                every { skipFiltered.get() } returns false
                every { skipDupe.get() } returns false
                every { loadAheadOnlyOverWifi.get() } returns false
            }
            val basePreferences = mockk<BasePreferences>(relaxed = true) {
                every { downloadedOnly.get() } returns false
            }
            val trackPreferences = mockk<TrackPreferences>(relaxed = true) {
                every { autoUpdateTrack.get() } returns false
            }
            val getManga = mockk<GetManga>(relaxed = true) {
                coEvery { await(1L) } returns manga
            }
            val getChaptersByMangaId = mockk<GetChaptersByMangaId>(relaxed = true) {
                coEvery { await(1L, applyScanlatorFilter = true) } returns listOf(ch1, ch2)
            }
            val getIncognitoState = mockk<GetIncognitoState>(relaxed = true) {
                coEvery { await(10L) } returns true
            }
            val chapterCache = mockk<ChapterCache>(relaxed = true) {
                coEvery { getPageList(any()) } returns List(6) { index ->
                    Page(index, imageUrl = "https://example.com/$index.jpg")
                }
            }
            val savedState = SavedStateHandle(mapOf("manga" to 1L, "chapter" to 1L))

            val viewModel = createViewModel(
                savedState = savedState,
                sourceManager = sourceManager,
                downloadManager = downloadManager,
                readerPreferences = readerPreferences,
                basePreferences = basePreferences,
                trackPreferences = trackPreferences,
                getManga = getManga,
                getChaptersByMangaId = getChaptersByMangaId,
                getIncognitoState = getIncognitoState,
                chapterCache = chapterCache,
            )

            val loadedState = withTimeout(5_000) {
                viewModel.state.first { it.viewerChapters != null || it.initError != null }
            }
            loadedState.initError?.let { throw it }
            val firstChapterPages = loadedState.currentChapter!!.pages!!
            viewModel.onPageSelected(firstChapterPages[5])

            viewModel.state.value.currentPage shouldBe 6
            savedState.get<Int>("page_index") shouldBe 5

            val targetChapter = viewModel.getChapters().first { it.chapter.id == 2L }
            val jumped = viewModel.loadChapter(targetChapter)

            jumped shouldBe true
            viewModel.state.value.currentChapter?.chapter?.id shouldBe 2L
            viewModel.state.value.currentPage shouldBe 1
            savedState.get<Int>("page_index") shouldBe -1
            targetChapter.requestedPage shouldBe 0
        }
    }

    @Test
    fun `loadNextChapter and loadPreviousChapter open unread chapters with lastPageRead at page 0`() {
        runBlocking {
            val manga = Manga.create().copy(id = 1L, source = 10L, title = "Manga")
            val ch1 = Chapter.create().copy(
                id = 1L,
                mangaId = 1L,
                name = "Ch 1",
                chapterNumber = 1.0,
                url = "/ch1",
                read = false,
                lastPageRead = 4,
            )
            val ch2 = Chapter.create().copy(
                id = 2L,
                mangaId = 1L,
                name = "Ch 2",
                chapterNumber = 2.0,
                url = "/ch2",
                read = false,
                lastPageRead = 3,
            )

            val source = mockk<HttpSource>(relaxed = true)
            val sourceManager = mockk<SourceManager>(relaxed = true) {
                coEvery { getOrStub(10L) } returns source
            }
            val downloadManager = mockk<DownloadManager>(relaxed = true) {
                coEvery { isChapterDownloadedOnDisk(any(), any(), any(), any(), any()) } returns false
                coEvery { getQueuedDownloadOrNull(any()) } returns null
            }
            val readerPreferences = mockk<ReaderPreferences>(relaxed = true) {
                every { skipRead.get() } returns false
                every { skipFiltered.get() } returns false
                every { skipDupe.get() } returns false
                every { loadAheadOnlyOverWifi.get() } returns false
            }
            val basePreferences = mockk<BasePreferences>(relaxed = true) {
                every { downloadedOnly.get() } returns false
            }
            val trackPreferences = mockk<TrackPreferences>(relaxed = true) {
                every { autoUpdateTrack.get() } returns false
            }
            val getManga = mockk<GetManga>(relaxed = true) {
                coEvery { await(1L) } returns manga
            }
            val getChaptersByMangaId = mockk<GetChaptersByMangaId>(relaxed = true) {
                coEvery { await(1L, applyScanlatorFilter = true) } returns listOf(ch1, ch2)
            }
            val getIncognitoState = mockk<GetIncognitoState>(relaxed = true) {
                coEvery { await(10L) } returns true
            }
            val chapterCache = mockk<ChapterCache>(relaxed = true) {
                coEvery { getPageList(any()) } returns List(6) { index ->
                    Page(index, imageUrl = "https://example.com/$index.jpg")
                }
            }
            val savedState = SavedStateHandle(mapOf("manga" to 1L, "chapter" to 1L))

            val viewModel = createViewModel(
                savedState = savedState,
                sourceManager = sourceManager,
                downloadManager = downloadManager,
                readerPreferences = readerPreferences,
                basePreferences = basePreferences,
                trackPreferences = trackPreferences,
                getManga = getManga,
                getChaptersByMangaId = getChaptersByMangaId,
                getIncognitoState = getIncognitoState,
                chapterCache = chapterCache,
            )

            val loadedState = withTimeout(5_000) {
                viewModel.state.first { it.viewerChapters != null || it.initError != null }
            }
            loadedState.initError?.let { throw it }

            // Initial open restores lastPageRead for ch1
            loadedState.currentChapter?.chapter?.id shouldBe 1L
            loadedState.currentChapter?.requestedPage shouldBe 4

            // Jump forward to unread ch2 (which has lastPageRead = 3): must open at page 0 / currentPage 1
            viewModel.loadNextChapter() shouldBe true
            val ch2Loaded = viewModel.state.value.currentChapter!!
            ch2Loaded.chapter.id shouldBe 2L
            ch2Loaded.requestedPage shouldBe 0
            viewModel.state.value.currentPage shouldBe 1
            savedState.get<Int>("page_index") shouldBe -1

            // Simulate reading page index 2 of ch2, then jump back to unread ch1 (which has lastPageRead = 4)
            viewModel.onPageSelected(ch2Loaded.pages!![2])
            viewModel.state.value.currentPage shouldBe 3

            viewModel.loadPreviousChapter() shouldBe true
            val ch1Loaded = viewModel.state.value.currentChapter!!
            ch1Loaded.chapter.id shouldBe 1L
            ch1Loaded.requestedPage shouldBe 0
            viewModel.state.value.currentPage shouldBe 1
            savedState.get<Int>("page_index") shouldBe -1
        }
    }

    @Test
    fun `explicit loadChapter on unread chapter with lastPageRead keeps requestedPage at 0`() {
        runBlocking {
            val manga = Manga.create().copy(id = 1L, source = 10L, title = "Manga")
            val ch1 = Chapter.create().copy(id = 1L, mangaId = 1L, name = "Ch 1", chapterNumber = 1.0, url = "/ch1")
            val ch2 = Chapter.create().copy(
                id = 2L,
                mangaId = 1L,
                name = "Ch 2",
                chapterNumber = 2.0,
                url = "/ch2",
                read = false,
                lastPageRead = 5,
            )

            val source = mockk<HttpSource>(relaxed = true)
            val sourceManager = mockk<SourceManager>(relaxed = true) {
                coEvery { getOrStub(10L) } returns source
            }
            val downloadManager = mockk<DownloadManager>(relaxed = true) {
                coEvery { isChapterDownloadedOnDisk(any(), any(), any(), any(), any()) } returns false
                coEvery { getQueuedDownloadOrNull(any()) } returns null
            }
            val readerPreferences = mockk<ReaderPreferences>(relaxed = true) {
                every { skipRead.get() } returns false
                every { skipFiltered.get() } returns false
                every { skipDupe.get() } returns false
                every { loadAheadOnlyOverWifi.get() } returns false
            }
            val basePreferences = mockk<BasePreferences>(relaxed = true) {
                every { downloadedOnly.get() } returns false
            }
            val trackPreferences = mockk<TrackPreferences>(relaxed = true) {
                every { autoUpdateTrack.get() } returns false
            }
            val getManga = mockk<GetManga>(relaxed = true) {
                coEvery { await(1L) } returns manga
            }
            val getChaptersByMangaId = mockk<GetChaptersByMangaId>(relaxed = true) {
                coEvery { await(1L, applyScanlatorFilter = true) } returns listOf(ch1, ch2)
            }
            val getIncognitoState = mockk<GetIncognitoState>(relaxed = true) {
                coEvery { await(10L) } returns true
            }
            val chapterCache = mockk<ChapterCache>(relaxed = true) {
                coEvery { getPageList(any()) } returns List(6) { index ->
                    Page(index, imageUrl = "https://example.com/$index.jpg")
                }
            }
            val savedState = SavedStateHandle(mapOf("manga" to 1L, "chapter" to 1L))

            val viewModel = createViewModel(
                savedState = savedState,
                sourceManager = sourceManager,
                downloadManager = downloadManager,
                readerPreferences = readerPreferences,
                basePreferences = basePreferences,
                trackPreferences = trackPreferences,
                getManga = getManga,
                getChaptersByMangaId = getChaptersByMangaId,
                getIncognitoState = getIncognitoState,
                chapterCache = chapterCache,
            )

            val loadedState = withTimeout(5_000) {
                viewModel.state.first { it.viewerChapters != null || it.initError != null }
            }
            loadedState.initError?.let { throw it }

            val targetChapter = viewModel.getChapters().first { it.chapter.id == 2L }
            viewModel.loadChapter(targetChapter) shouldBe true

            viewModel.state.value.currentChapter?.chapter?.id shouldBe 2L
            viewModel.state.value.currentPage shouldBe 1
            targetChapter.requestedPage shouldBe 0
            savedState.get<Int>("page_index") shouldBe -1
        }
    }
}
