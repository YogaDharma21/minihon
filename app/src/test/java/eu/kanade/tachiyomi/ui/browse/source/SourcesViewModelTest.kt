package eu.kanade.tachiyomi.ui.browse.source

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import eu.kanade.domain.source.interactor.GetEnabledSources
import eu.kanade.domain.source.interactor.ToggleSource
import eu.kanade.domain.source.interactor.ToggleSourcePin
import eu.kanade.presentation.browse.SOURCE_FILTER_ALL
import eu.kanade.presentation.browse.SOURCE_FILTER_PINNED
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.source.model.Source

@OptIn(ExperimentalCoroutinesApi::class)
class SourcesViewModelTest {

    private lateinit var getEnabledSources: GetEnabledSources
    private lateinit var toggleSource: ToggleSource
    private lateinit var toggleSourcePin: ToggleSourcePin

    private val sourceA = Source(
        id = 1L,
        lang = "en",
        name = "Source Alpha",
        supportsLatest = true,
        isStub = false,
    )
    private val sourceB = Source(
        id = 2L,
        lang = "ja",
        name = "Source Beta",
        supportsLatest = false,
        isStub = false,
    )

    private class DummySheetViewModel : ViewModel() {
        var clearedCount: Int = 0
            private set

        override fun onCleared() {
            clearedCount++
        }
    }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        getEnabledSources = mockk {
            every { subscribe() } returns flowOf(listOf(sourceA, sourceB))
        }
        toggleSource = mockk(relaxed = true)
        toggleSourcePin = mockk(relaxed = true)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): SourcesViewModel {
        return SourcesViewModel(
            getEnabledSources = getEnabledSources,
            toggleSource = toggleSource,
            toggleSourcePin = toggleSourcePin,
        )
    }

    private fun obtainDummySheetViewModel(owner: androidx.lifecycle.ViewModelStoreOwner): DummySheetViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DummySheetViewModel() as T
            }
        }
        return ViewModelProvider(owner, factory)[DummySheetViewModel::class.java]
    }

    @Test
    fun `openBrowseSheet updates activeSheet and keeps store for identical target`() = runBlocking<Unit> {
        val vm = createViewModel()
        val initialState = withTimeout(5_000) {
            vm.state.first { !it.isLoading }
        }
        initialState.activeSheet shouldBe null

        vm.openBrowseSheet(sourceA, "popular")
        val openedState = withTimeout(5_000) {
            vm.state.first { it.activeSheet != null }
        }
        openedState.activeSheet shouldBe SourcesViewModel.BrowseSheetTarget(sourceA, "popular")

        val sheetVm = obtainDummySheetViewModel(vm.sheetViewModelStoreOwner)
        vm.openBrowseSheet(sourceA, "popular")

        sheetVm.clearedCount shouldBe 0
        obtainDummySheetViewModel(vm.sheetViewModelStoreOwner) shouldBeSameInstanceAs sheetVm
    }

    @Test
    fun `openBrowseSheet clears sheetViewModelStore when switching listing or source`() = runBlocking<Unit> {
        val vm = createViewModel()

        vm.openBrowseSheet(sourceA, "popular")
        val firstSheetVm = obtainDummySheetViewModel(vm.sheetViewModelStoreOwner)

        // Switching listing query on the same source clears the previous store.
        vm.openBrowseSheet(sourceA, "latest")
        firstSheetVm.clearedCount shouldBe 1
        val secondSheetVm = obtainDummySheetViewModel(vm.sheetViewModelStoreOwner)
        secondSheetVm shouldNotBeSameInstanceAs firstSheetVm

        // Switching to another source clears the store again.
        vm.openBrowseSheet(sourceB, "latest")
        secondSheetVm.clearedCount shouldBe 1
        val latestState = withTimeout(5_000) {
            vm.state.first { it.activeSheet?.source?.id == sourceB.id }
        }
        latestState.activeSheet shouldBe SourcesViewModel.BrowseSheetTarget(sourceB, "latest")
    }

    @Test
    fun `closeBrowseSheet clears activeSheet and sheetViewModelStore`() = runBlocking<Unit> {
        val vm = createViewModel()

        vm.openBrowseSheet(sourceA, "popular")
        val sheetVm = obtainDummySheetViewModel(vm.sheetViewModelStoreOwner)

        vm.closeBrowseSheet()

        sheetVm.clearedCount shouldBe 1
        val closedState = withTimeout(5_000) {
            vm.state.first { !it.isLoading && it.activeSheet == null }
        }
        closedState.activeSheet shouldBe null
    }

    @Test
    fun `clearing parent ViewModelStore clears sheetViewModelStore`() {
        val parentStore = ViewModelStore()
        val vm = ViewModelProvider(
            parentStore,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return createViewModel() as T
                }
            },
        )[SourcesViewModel::class.java]

        vm.openBrowseSheet(sourceA, null)
        val sheetVm = obtainDummySheetViewModel(vm.sheetViewModelStoreOwner)

        parentStore.clear()

        sheetVm.clearedCount shouldBe 1
    }

    @Test
    fun `setViewFilter and resetViewFilter update selectedFilterId in state`() = runBlocking<Unit> {
        val vm = createViewModel()
        val initialState = withTimeout(5_000) {
            vm.state.first { !it.isLoading }
        }
        initialState.selectedFilterId shouldBe SOURCE_FILTER_ALL

        vm.setViewFilter(SOURCE_FILTER_PINNED)
        val pinnedState = withTimeout(5_000) {
            vm.state.first { it.selectedFilterId == SOURCE_FILTER_PINNED }
        }
        pinnedState.selectedFilterId shouldBe SOURCE_FILTER_PINNED

        vm.setViewFilter("lang-en")
        val langState = withTimeout(5_000) {
            vm.state.first { it.selectedFilterId == "lang-en" }
        }
        langState.selectedFilterId shouldBe "lang-en"

        vm.resetViewFilter()
        val resetState = withTimeout(5_000) {
            vm.state.first { it.selectedFilterId == SOURCE_FILTER_ALL }
        }
        resetState.selectedFilterId shouldBe SOURCE_FILTER_ALL
    }
}
