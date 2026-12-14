package eu.kanade.tachiyomi.ui.browse.source.browse

import eu.kanade.domain.source.interactor.GetIncognitoState
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.components.SourceFilterDraftState
import eu.kanade.presentation.browse.components.hasActiveSourceFilters
import eu.kanade.presentation.browse.components.resolveClearSearchListing
import eu.kanade.presentation.browse.components.snapshotFilterStates
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Dialog
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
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
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.source.interactor.GetRemoteManga
import tachiyomi.domain.source.service.SourceManager

@OptIn(ExperimentalCoroutinesApi::class)
class BrowseSourceViewModelTest {

    private class TestCheckBox(name: String, state: Boolean = false) : Filter.CheckBox(name, state)

    private class FakeSource(
        override val id: Long = 42L,
        override val name: String = "Test Source",
        override val lang: String = "en",
        override val supportsLatest: Boolean = true,
        private val filterFactory: () -> FilterList = { FilterList(TestCheckBox("Completed", false)) },
    ) : Source {
        override fun getFilterList(): FilterList = filterFactory()

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage =
            MangasPage(emptyList(), false)

        override suspend fun getMangaUpdate(
            manga: SManga,
            chapters: List<SChapter>,
            fetchDetails: Boolean,
            fetchChapters: Boolean,
        ): SMangaUpdate = SMangaUpdate(manga, chapters)

        override suspend fun getPageList(chapter: SChapter): List<Page> = emptyList()
    }

    private lateinit var appScope: CoroutineScope
    private lateinit var sourcePreferences: SourcePreferences
    private lateinit var libraryPreferences: LibraryPreferences
    private lateinit var sourceManager: SourceManager
    private lateinit var getIncognitoState: GetIncognitoState
    private lateinit var fakeSource: FakeSource

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        appScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
        val prefStore = InMemoryPreferenceStore()
        sourcePreferences = SourcePreferences(prefStore)
        libraryPreferences = LibraryPreferences(prefStore)
        fakeSource = FakeSource()
        sourceManager = mockk {
            coEvery { getOrStub(fakeSource.id) } returns fakeSource
        }
        getIncognitoState = mockk {
            coEvery { await(fakeSource.id) } returns false
        }
    }

    @AfterEach
    fun tearDown() {
        appScope.cancel()
        Dispatchers.resetMain()
    }

    private fun createViewModel(listingQuery: String? = GetRemoteManga.QUERY_POPULAR): BrowseSourceViewModel {
        return BrowseSourceViewModel(
            sourceId = fakeSource.id,
            listingQuery = listingQuery,
            appScope = appScope,
            sourceManager = sourceManager,
            sourcePreferences = sourcePreferences,
            libraryPreferences = libraryPreferences,
            coverCache = mockk(relaxed = true),
            getRemoteManga = mockk(relaxed = true),
            getDuplicateLibraryManga = mockk(relaxed = true),
            getCategories = mockk(relaxed = true),
            setMangaCategories = mockk(relaxed = true),
            setMangaDefaultChapterFlags = mockk(relaxed = true),
            getManga = mockk(relaxed = true),
            updateManga = mockk(relaxed = true),
            addTracks = mockk(relaxed = true),
            getIncognitoState = getIncognitoState,
        )
    }

    @Test
    fun `clear search returns to Popular when no filters are active and keeps Search when filters remain active`() =
        runBlocking<Unit> {
            val vm = createViewModel(GetRemoteManga.QUERY_POPULAR)
            val loaded = withTimeout(5_000) {
                vm.state.first { it.source != null }
            }
            val defaults = fakeSource.getFilterList()

            vm.search(query = "one piece", filters = loaded.filters)
            vm.state.value.listing shouldBe Listing.Search("one piece", loaded.filters)
            vm.state.value.toolbarQuery shouldBe "one piece"

            val clearedWithoutFilters = resolveClearSearchListing(vm.state.value.filters, defaults)
            vm.setListing(clearedWithoutFilters)
            vm.state.value.listing shouldBe Listing.Popular
            vm.state.value.toolbarQuery shouldBe null

            val activeFilters = FilterList(TestCheckBox("Completed", true))
            vm.setFilters(activeFilters)
            vm.search(query = "one piece", filters = vm.state.value.filters)
            val clearedWithFilters = resolveClearSearchListing(vm.state.value.filters, defaults)
            vm.setListing(clearedWithFilters)

            val searchListing = vm.state.value.listing.shouldBeInstanceOf<Listing.Search>()
            searchListing.query shouldBe null
            hasActiveSourceFilters(searchListing.filters, defaults) shouldBe true
            vm.state.value.toolbarQuery shouldBe null
        }

    @Test
    fun `switching listing resets filters and clears toolbar query`() = runBlocking<Unit> {
        val vm = createViewModel(GetRemoteManga.QUERY_POPULAR)
        withTimeout(5_000) {
            vm.state.first { it.source != null }
        }
        val defaults = fakeSource.getFilterList()

        vm.setFilters(FilterList(TestCheckBox("Completed", true)))
        vm.search(query = "bleach", filters = vm.state.value.filters)

        vm.resetFilters()
        vm.setListing(Listing.Latest)

        vm.state.value.listing shouldBe Listing.Latest
        vm.state.value.toolbarQuery shouldBe null
        hasActiveSourceFilters(vm.state.value.filters, defaults) shouldBe false
    }

    @Test
    fun `openFilterSheet and setDialog update active dialog state`() = runBlocking<Unit> {
        val vm = createViewModel()
        withTimeout(5_000) {
            vm.state.first { it.source != null }
        }

        vm.openFilterSheet()
        vm.state.value.dialog shouldBe Dialog.Filter

        vm.setDialog(null)
        vm.state.value.dialog shouldBe null
    }

    @Test
    fun `inline filter reset followed by cancel restores baseline without mutating active search listing`() =
        runBlocking<Unit> {
            val vm = createViewModel(GetRemoteManga.QUERY_POPULAR)
            withTimeout(5_000) {
                vm.state.first { it.source != null }
            }
            val defaults = fakeSource.getFilterList()

            val appliedFilters = FilterList(TestCheckBox("Completed", true))
            vm.setFilters(appliedFilters)
            vm.search(query = "one piece", filters = vm.state.value.filters)
            val baselineSnapshot = snapshotFilterStates(vm.state.value.filters)

            val draftState = SourceFilterDraftState()
            draftState.open(vm.state.value.filters)

            vm.resetFilters()
            draftState.showFilters shouldBe true
            hasActiveSourceFilters(vm.state.value.filters, defaults) shouldBe false
            val activeListingBeforeCancel = vm.state.value.listing.shouldBeInstanceOf<Listing.Search>()
            activeListingBeforeCancel.query shouldBe "one piece"
            hasActiveSourceFilters(activeListingBeforeCancel.filters, defaults) shouldBe true

            draftState.cancel(vm.state.value.filters, vm::setFilters)

            draftState.showFilters shouldBe false
            snapshotFilterStates(vm.state.value.filters) shouldBe baselineSnapshot
            val activeListingAfterCancel = vm.state.value.listing.shouldBeInstanceOf<Listing.Search>()
            activeListingAfterCancel.query shouldBe "one piece"
            hasActiveSourceFilters(activeListingAfterCancel.filters, defaults) shouldBe true
        }

    @Test
    fun `inline filter reset followed by apply commits default filters to search listing`() = runBlocking<Unit> {
        val vm = createViewModel(GetRemoteManga.QUERY_POPULAR)
        withTimeout(5_000) {
            vm.state.first { it.source != null }
        }
        val defaults = fakeSource.getFilterList()

        vm.setFilters(FilterList(TestCheckBox("Completed", true)))
        vm.search(filters = vm.state.value.filters)

        val draftState = SourceFilterDraftState()
        draftState.open(vm.state.value.filters)
        vm.resetFilters()
        draftState.apply(vm.state.value.filters) { applied ->
            vm.search(filters = applied)
        }

        draftState.showFilters shouldBe false
        hasActiveSourceFilters(vm.state.value.filters, defaults) shouldBe false
        val listing = vm.state.value.listing.shouldBeInstanceOf<Listing.Search>()
        hasActiveSourceFilters(listing.filters, defaults) shouldBe false
    }
}
