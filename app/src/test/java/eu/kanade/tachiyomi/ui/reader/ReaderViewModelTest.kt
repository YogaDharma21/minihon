package eu.kanade.tachiyomi.ui.reader

import androidx.lifecycle.SavedStateHandle
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.download.service.DownloadPreferences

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

    private fun createViewModel(): ReaderViewModel {
        val downloadPreferences = mockk<DownloadPreferences>(relaxed = true) {
            every { autoDownloadWhileReading.get() } returns 0
        }
        return ReaderViewModel(
            savedState = SavedStateHandle(),
            appScope = appScope,
            context = mockk(relaxed = true),
            sourceManager = mockk(relaxed = true),
            downloadManager = mockk(relaxed = true),
            downloadProvider = mockk(relaxed = true),
            imageSaver = mockk(relaxed = true),
            readerPreferences = mockk(relaxed = true),
            basePreferences = mockk(relaxed = true),
            downloadPreferences = downloadPreferences,
            trackPreferences = mockk(relaxed = true),
            trackChapter = mockk(relaxed = true),
            getManga = mockk(relaxed = true),
            getChaptersByMangaId = mockk(relaxed = true),
            getNextChapters = mockk(relaxed = true),
            upsertHistory = mockk(relaxed = true),
            updateChapter = mockk(relaxed = true),
            setMangaViewerFlags = mockk(relaxed = true),
            getIncognitoState = mockk(relaxed = true),
            libraryPreferences = mockk(relaxed = true),
            coverManager = mockk(relaxed = true),
            updateManga = mockk(relaxed = true),
            coverCache = mockk(relaxed = true),
            chapterCache = mockk(relaxed = true),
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
}
