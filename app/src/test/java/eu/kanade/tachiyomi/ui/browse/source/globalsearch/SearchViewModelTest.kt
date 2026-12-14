package eu.kanade.tachiyomi.ui.browse.source.globalsearch

import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.components.restoreFilterStates
import eu.kanade.presentation.browse.components.snapshotFilterStates
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.ui.browse.migration.search.MigrateSearchViewModel
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.core.common.preference.Preference
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.interactor.GetLibraryManga
import tachiyomi.domain.manga.interactor.GetManga
import tachiyomi.domain.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.service.SourceManager
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var sourcePreferences: SourcePreferences
    private lateinit var sourceManager: SourceManager
    private lateinit var extensionManager: ExtensionManager
    private lateinit var networkToLocalManga: NetworkToLocalManga
    private lateinit var getManga: GetManga
    private lateinit var getLibraryManga: GetLibraryManga

    @BeforeEach
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        sourcePreferences = SourcePreferences(InMemoryPreferenceStore()).apply {
            enabledLanguages.set(setOf("en", "ja", "all"))
            disabledSources.set(emptySet())
            pinnedSources.set(emptySet())
        }
        sourceManager = mockk(relaxed = true)
        extensionManager = mockk(relaxed = true)
        networkToLocalManga = mockk {
            coEvery { this@mockk.invoke(any<List<Manga>>()) } answers { firstArg() }
        }
        getManga = mockk(relaxed = true)
        getLibraryManga = mockk {
            every { subscribe() } returns emptyFlow()
        }
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeSource(
        override val id: Long,
        override val name: String,
        override val lang: String = "en",
        override val supportsLatest: Boolean = false,
        var filterListFactory: () -> FilterList = { FilterList() },
        var searchBlock: suspend (Int, String, FilterList) -> MangasPage = { _, _, _ ->
            MangasPage(emptyList(), false)
        },
    ) : Source {
        var searchCallCount: Int = 0
            private set

        override fun getFilterList(): FilterList = filterListFactory()

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
            searchCallCount++
            return searchBlock(page, query, filters)
        }

        override suspend fun getMangaUpdate(
            manga: SManga,
            chapters: List<SChapter>,
            fetchDetails: Boolean,
            fetchChapters: Boolean,
        ): SMangaUpdate = SMangaUpdate(manga, chapters)

        override suspend fun getPageList(chapter: SChapter): List<Page> = emptyList()

        override fun equals(other: Any?): Boolean = other is FakeSource && id == other.id

        override fun hashCode(): Int = id.hashCode()
    }

    private class TestSearchViewModel(
        initialState: State = State(),
        sourcePreferences: SourcePreferences,
        sourceManager: SourceManager,
        extensionManager: ExtensionManager,
        networkToLocalManga: NetworkToLocalManga,
        getManga: GetManga,
        getLibraryManga: GetLibraryManga? = null,
        ioDispatcher: CoroutineDispatcher,
    ) : SearchViewModel(
        initialState = initialState,
        sourcePreferences = sourcePreferences,
        sourceManager = sourceManager,
        extensionManager = extensionManager,
        networkToLocalManga = networkToLocalManga,
        getManga = getManga,
        preferences = sourcePreferences,
        ioDispatcher = ioDispatcher,
        getLibraryManga = getLibraryManga,
    )

    private fun createSManga(url: String, title: String): SManga = SManga.create().apply {
        this.url = url
        this.title = title
    }

    private fun createManga(
        id: Long,
        sourceId: Long,
        title: String,
        url: String = "/manga/$id",
        favorite: Boolean = false,
    ): Manga = Manga.create().copy(
        id = id,
        source = sourceId,
        title = title,
        url = url,
        favoriteAt = if (favorite) Instant.fromEpochMilliseconds(1_000L) else null,
    )

    private fun createTestViewModel(
        initialState: SearchViewModel.State = SearchViewModel.State(),
        dispatcher: CoroutineDispatcher = testDispatcher,
        libraryInteractor: GetLibraryManga? = getLibraryManga,
    ): TestSearchViewModel = TestSearchViewModel(
        initialState = initialState,
        sourcePreferences = sourcePreferences,
        sourceManager = sourceManager,
        extensionManager = extensionManager,
        networkToLocalManga = networkToLocalManga,
        getManga = getManga,
        getLibraryManga = libraryInteractor,
        ioDispatcher = dispatcher,
    )

    private fun createLibraryManga(manga: Manga): LibraryManga = LibraryManga(
        manga = manga,
        categories = emptyList(),
        totalChapters = 0L,
        readCount = 0L,
        bookmarkCount = 0L,
        latestUpload = null,
        chapterFetchedAt = null,
        lastRead = null,
    )

    @Test
    fun `GlobalSearchViewModel defaults to SourceFilter All and searches all enabled sources`() = runBlocking<Unit> {
        val pinned = FakeSource(id = 1L, name = "Pinned", lang = "en") { _, q, _ ->
            MangasPage(listOf(createSManga("/p", "$q Pinned")), false)
        }
        val unpinned = FakeSource(id = 2L, name = "Unpinned", lang = "ja") { _, q, _ ->
            MangasPage(listOf(createSManga("/u", "$q Unpinned")), false)
        }
        val disabled = FakeSource(id = 3L, name = "Disabled", lang = "en")
        sourcePreferences.pinnedSources.set(setOf("1"))
        sourcePreferences.disabledSources.set(setOf("3"))
        coEvery { sourceManager.getAll() } returns listOf(pinned, unpinned, disabled)

        val blankVm = GlobalSearchViewModel(
            initialQuery = "",
            initialExtensionFilter = null,
            sourcePreferences = sourcePreferences,
            sourceManager = sourceManager,
            extensionManager = extensionManager,
            networkToLocalManga = networkToLocalManga,
            getManga = getManga,
            getLibraryManga = getLibraryManga,
            preferences = sourcePreferences,
        )
        blankVm.state.value.sourceFilter shouldBe SourceFilter.All

        val vm = GlobalSearchViewModel(
            initialQuery = "Dandadan",
            initialExtensionFilter = null,
            sourcePreferences = sourcePreferences,
            sourceManager = sourceManager,
            extensionManager = extensionManager,
            networkToLocalManga = networkToLocalManga,
            getManga = getManga,
            getLibraryManga = getLibraryManga,
            preferences = sourcePreferences,
        )

        val completedState = withTimeout(5_000) {
            vm.state.first { it.total == 2 && it.progress == 2 }
        }

        completedState.sourceFilter shouldBe SourceFilter.All
        completedState.items.keys.map { it.id } shouldContainExactly listOf(1L, 2L)
        pinned.searchCallCount shouldBe 1
        unpinned.searchCallCount shouldBe 1
        disabled.searchCallCount shouldBe 0
    }

    @Test
    fun `GlobalSearchViewModel restricts sources when initialExtensionFilter is provided`() = runBlocking<Unit> {
        val extSource = FakeSource(id = 10L, name = "ExtSource", lang = "en") { _, _, _ ->
            MangasPage(listOf(createSManga("/e", "Hit")), false)
        }
        val otherSource = FakeSource(id = 20L, name = "OtherSource", lang = "en")
        coEvery { sourceManager.getAll() } returns listOf(extSource, otherSource)
        val extension = mockk<Extension.Loaded> {
            every { pkgName } returns "eu.kanade.tachiyomi.extension.en.test"
            every { sources } returns listOf(extSource)
        }
        coEvery { extensionManager.getLoadedExtensions() } returns listOf(extension)

        val vm = GlobalSearchViewModel(
            initialQuery = "Frieren",
            initialExtensionFilter = "eu.kanade.tachiyomi.extension.en.test",
            sourcePreferences = sourcePreferences,
            sourceManager = sourceManager,
            extensionManager = extensionManager,
            networkToLocalManga = networkToLocalManga,
            getManga = getManga,
            getLibraryManga = getLibraryManga,
            preferences = sourcePreferences,
        )

        val completedState = withTimeout(5_000) {
            vm.state.first { it.total == 1 && it.progress == 1 }
        }

        completedState.sourceFilter shouldBe SourceFilter.All
        completedState.items.keys.map { it.id } shouldContainExactly listOf(10L)
        extSource.searchCallCount shouldBe 1
        otherSource.searchCallCount shouldBe 0
    }

    @Test
    fun `retrySource updates only target source and preserves sibling results`() = runTest(testDispatcher) {
        var shouldFail = true
        val gate = CompletableDeferred<Unit>()
        val failingSource = FakeSource(id = 1L, name = "Alpha", lang = "en") { _, _, _ ->
            if (shouldFail) {
                error("HTTP 503")
            } else {
                gate.await()
                MangasPage(listOf(createSManga("/a1", "Recovered")), false)
            }
        }
        val healthySource = FakeSource(id = 2L, name = "Beta", lang = "en") { _, _, _ ->
            MangasPage(listOf(createSManga("/b1", "Existing")), false)
        }
        coEvery { sourceManager.getAll() } returns listOf(failingSource, healthySource)

        val vm = createTestViewModel()
        vm.updateSearchQuery("chainsaw")
        vm.search()
        advanceUntilIdle()

        vm.state.value.items[failingSource].shouldBeInstanceOf<SearchItemResult.Error>()
        val healthyBefore = vm.state.value.items[healthySource].shouldBeInstanceOf<SearchItemResult.Success>()
        healthySource.searchCallCount shouldBe 1

        shouldFail = false
        vm.retrySource(failingSource)

        vm.state.value.items[failingSource] shouldBe SearchItemResult.Loading
        vm.state.value.items[healthySource] shouldBe healthyBefore

        gate.complete(Unit)
        advanceUntilIdle()

        val recovered = vm.state.value.items[failingSource].shouldBeInstanceOf<SearchItemResult.Success>()
        recovered.result.map { it.title } shouldContainExactly listOf("Recovered")
        vm.state.value.items[healthySource] shouldBe healthyBefore
        healthySource.searchCallCount shouldBe 1
        failingSource.searchCallCount shouldBe 2
    }

    @Test
    fun `selectLanguageFilter filters deterministically through available languages and resets on null`() = runTest(
        testDispatcher,
    ) {
        val en1 = FakeSource(id = 1L, name = "EnOne", lang = "en")
        val en2 = FakeSource(id = 2L, name = "EnTwo", lang = "en")
        val ja = FakeSource(id = 3L, name = "JaOne", lang = "ja")
        val multi = FakeSource(id = 4L, name = "Multi", lang = "all")
        val blank = FakeSource(id = 5L, name = "Blank", lang = "")

        val items = linkedMapOf<Source, SearchItemResult>(
            en1 to SearchItemResult.Success(emptyList()),
            en2 to SearchItemResult.Success(emptyList()),
            ja to SearchItemResult.Success(emptyList()),
            multi to SearchItemResult.Success(emptyList()),
            blank to SearchItemResult.Success(emptyList()),
        )
        val vm = createTestViewModel(SearchViewModel.State(items = items))

        vm.state.value.availableLanguages shouldContainExactly listOf("all", "en", "ja")
        vm.state.value.selectedLang shouldBe null

        vm.selectLanguageFilter("all")
        vm.state.value.selectedLang shouldBe "all"

        vm.selectLanguageFilter("en")
        vm.state.value.selectedLang shouldBe "en"

        vm.selectFocusedSource(en1.id)
        vm.state.value.focusedSourceId shouldBe en1.id

        vm.selectLanguageFilter("ja")
        vm.state.value.selectedLang shouldBe "ja"
        vm.state.value.focusedSourceId shouldBe null

        vm.selectLanguageFilter(null)
        vm.state.value.selectedLang shouldBe null
    }

    @Test
    fun `selectFocusedSource sets id, toggles off when tapped again, and resets on null`() = runTest(testDispatcher) {
        val vm = createTestViewModel()

        vm.state.value.focusedSourceId shouldBe null

        vm.selectFocusedSource(10L)
        vm.state.value.focusedSourceId shouldBe 10L

        vm.selectFocusedSource(20L)
        vm.state.value.focusedSourceId shouldBe 20L

        vm.selectFocusedSource(20L)
        vm.state.value.focusedSourceId shouldBe null

        vm.selectFocusedSource(10L)
        vm.selectFocusedSource(null)
        vm.state.value.focusedSourceId shouldBe null
    }

    @Test
    fun `visibleSourceResults applies hideInLibrary, onlyShowHasResults, selectedLang, and focusedSourceId`() = runTest(
        testDispatcher,
    ) {
        val enMixed = FakeSource(id = 1L, name = "EnMixed", lang = "en")
        val enAllLibrary = FakeSource(id = 2L, name = "EnLibOnly", lang = "en")
        val jaResults = FakeSource(id = 3L, name = "JaHits", lang = "ja")
        val enEmpty = FakeSource(id = 4L, name = "EnEmpty", lang = "en")
        val enError = FakeSource(id = 5L, name = "EnErr", lang = "en")
        val enLoading = FakeSource(id = 6L, name = "EnLoad", lang = "en")

        val libManga1 = createManga(id = 100L, sourceId = 1L, title = "InLib1", favorite = true)
        val nonLibManga = createManga(id = 101L, sourceId = 1L, title = "Fresh", favorite = false)
        val libManga2 = createManga(id = 102L, sourceId = 2L, title = "InLib2", favorite = true)
        val jaManga = createManga(id = 103L, sourceId = 3L, title = "JaTitle", favorite = false)

        val items = linkedMapOf<Source, SearchItemResult>(
            enMixed to SearchItemResult.Success(listOf(libManga1, nonLibManga)),
            enAllLibrary to SearchItemResult.Success(listOf(libManga2)),
            jaResults to SearchItemResult.Success(listOf(jaManga)),
            enEmpty to SearchItemResult.Success(emptyList()),
            enError to SearchItemResult.Error(RuntimeException("timeout")),
            enLoading to SearchItemResult.Loading,
        )

        val filterFlow = MutableStateFlow(false)
        val filterPref = mockk<Preference<Boolean>> {
            every { get() } answers { filterFlow.value }
            every { set(any()) } answers { filterFlow.value = firstArg() }
            every { changes() } returns filterFlow
        }
        val reactivePreferences = mockk<SourcePreferences> {
            every { enabledLanguages } returns sourcePreferences.enabledLanguages
            every { disabledSources } returns sourcePreferences.disabledSources
            every { pinnedSources } returns sourcePreferences.pinnedSources
            every { globalSearchFilterState } returns filterPref
        }
        val vm = TestSearchViewModel(
            initialState = SearchViewModel.State(items = items),
            sourcePreferences = reactivePreferences,
            sourceManager = sourceManager,
            extensionManager = extensionManager,
            networkToLocalManga = networkToLocalManga,
            getManga = getManga,
            ioDispatcher = testDispatcher,
        )

        vm.toggleHideInLibrary()
        vm.state.value.hideInLibrary shouldBe true

        val afterHideInLib = vm.state.value.visibleSourceResults
        afterHideInLib shouldContainExactly mapOf(
            enMixed to SearchItemResult.Success(listOf(nonLibManga)),
            enAllLibrary to SearchItemResult.Success(emptyList()),
            jaResults to SearchItemResult.Success(listOf(jaManga)),
            enEmpty to SearchItemResult.Success(emptyList()),
            enError to items.getValue(enError),
            enLoading to SearchItemResult.Loading,
        )

        vm.toggleFilterResults()
        advanceUntilIdle()
        vm.state.value.onlyShowHasResults shouldBe true

        vm.state.value.visibleSourceResults shouldContainExactly mapOf(
            enMixed to SearchItemResult.Success(listOf(nonLibManga)),
            jaResults to SearchItemResult.Success(listOf(jaManga)),
        )

        vm.selectLanguageFilter("en")
        vm.state.value.visibleSourceResults shouldContainExactly mapOf(
            enMixed to SearchItemResult.Success(listOf(nonLibManga)),
        )

        vm.selectFocusedSource(enMixed.id)
        vm.state.value.visibleSourceResults shouldContainExactly mapOf(
            enMixed to SearchItemResult.Success(listOf(nonLibManga)),
        )
    }

    @Test
    fun `resultPartitions and jumpStripPills project populated, loading, errored, empty, and pills accurately`() {
        val sHit = FakeSource(id = 1L, name = "MangaDex", lang = "en")
        val sAllLib = FakeSource(id = 2L, name = "AllLib", lang = "en")
        val sLoad = FakeSource(id = 3L, name = "LoadingSrc", lang = "en")
        val sErr = FakeSource(id = 4L, name = "BrokenSrc", lang = "en")
        val sEmpty = FakeSource(id = 5L, name = "EmptySrc", lang = "en")
        val sJa = FakeSource(id = 6L, name = "JapaneseSrc", lang = "ja")

        val m1 = createManga(id = 1L, sourceId = 1L, title = "Visible", favorite = false)
        val m2 = createManga(id = 2L, sourceId = 1L, title = "Hidden", favorite = true)
        val m3 = createManga(id = 3L, sourceId = 2L, title = "OnlyLib", favorite = true)
        val mJa = createManga(id = 4L, sourceId = 6L, title = "Raw", favorite = false)
        val error = SearchItemResult.Error(IllegalStateException("fail"))

        val baseState = SearchViewModel.State(
            items = linkedMapOf(
                sHit to SearchItemResult.Success(listOf(m1, m2)),
                sAllLib to SearchItemResult.Success(listOf(m3)),
                sJa to SearchItemResult.Success(listOf(mJa)),
                sLoad to SearchItemResult.Loading,
                sErr to error,
                sEmpty to SearchItemResult.Success(emptyList()),
            ),
            selectedLang = "en",
            hideInLibrary = true,
            focusedSourceId = sErr.id,
        )

        val partitions = baseState.resultPartitions
        partitions.populated shouldBe emptyList()
        partitions.loading shouldBe emptyList()
        partitions.empty shouldBe emptyList()
        partitions.errored shouldContainExactly listOf(SourceSearchEntry(sErr, error))

        // Jump strip omits All pill and ignores focusedSourceId so user can jump between all matching-lang pills
        baseState.jumpStripPills shouldContainExactly listOf(
            JumpStripPill.SourcePill(sHit, SourcePillStatus.Success(1), selected = false),
            JumpStripPill.SourcePill(sAllLib, SourcePillStatus.Success(0), selected = false),
            JumpStripPill.SourcePill(sLoad, SourcePillStatus.Loading, selected = false),
            JumpStripPill.SourcePill(sErr, SourcePillStatus.Error, selected = true),
            JumpStripPill.SourcePill(sEmpty, SourcePillStatus.Success(0), selected = false),
        )

        val unfocusedState = baseState.copy(focusedSourceId = null)
        val allPartitions = unfocusedState.resultPartitions
        allPartitions.populated shouldContainExactly listOf(
            SourceSearchEntry(sHit, SearchItemResult.Success(listOf(m1))),
        )
        allPartitions.loading shouldContainExactly listOf(
            SourceSearchEntry(sLoad, SearchItemResult.Loading),
        )
        allPartitions.active shouldContainExactly listOf(
            SourceSearchEntry(sHit, SearchItemResult.Success(listOf(m1))),
            SourceSearchEntry(sLoad, SearchItemResult.Loading),
        )
        allPartitions.errored shouldContainExactly listOf(
            SourceSearchEntry(sErr, error),
        )
        allPartitions.empty shouldContainExactly listOf(
            SourceSearchEntry(sAllLib, SearchItemResult.Success(emptyList())),
            SourceSearchEntry(sEmpty, SearchItemResult.Success(emptyList())),
        )
        unfocusedState.jumpStripPills.none { it.selected } shouldBe true
        unfocusedState.jumpStripPills.first() shouldBe JumpStripPill.SourcePill(
            sHit,
            SourcePillStatus.Success(1),
            selected = false,
        )

        SearchViewModel.State().jumpStripPills shouldBe emptyList()
    }

    @Test
    fun `MigrateSearchViewModel searches configured migrationSources`() = runBlocking<Unit> {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val originManga = createManga(id = 42L, sourceId = 99L, title = "Vagabond")
        val targetA = FakeSource(id = 10L, name = "TargetA", lang = "en") { _, q, _ ->
            MangasPage(listOf(createSManga("/a", "$q A")), false)
        }
        val targetB = FakeSource(id = 20L, name = "TargetB", lang = "en")
        sourcePreferences.migrationSources.set(listOf(10L, 20L))
        coEvery { getManga.await(42L) } returns originManga
        coEvery { sourceManager.get(10L) } returns targetA
        coEvery { sourceManager.get(20L) } returns targetB

        val vm = MigrateSearchViewModel(
            mangaId = 42L,
            sourcePreferences = sourcePreferences,
            extensionManager = extensionManager,
            networkToLocalManga = networkToLocalManga,
            getManga = getManga,
            getLibraryManga = getLibraryManga,
            preferences = sourcePreferences,
            sourceManager = sourceManager,
        )

        val completed = withTimeout(5_000) {
            vm.state.first { it.total == 2 && it.progress == 2 }
        }

        completed.from shouldBe originManga
        completed.searchQuery shouldBe "Vagabond"
        completed.items.keys.map { it.id } shouldContainExactly listOf(10L, 20L)
    }

    @Test
    fun `sheetSourceId tracks live visible results and resets on clear or new search`() = runTest(testDispatcher) {
        val enSource = FakeSource(id = 10L, name = "EnSource", lang = "en")
        val jaSource = FakeSource(id = 20L, name = "JaSource", lang = "ja")
        val libManga = createManga(id = 1L, sourceId = 10L, title = "InLib", favorite = true)
        val freshManga = createManga(id = 2L, sourceId = 10L, title = "Fresh", favorite = false)
        val jaManga = createManga(id = 3L, sourceId = 20L, title = "JaTitle", favorite = false)

        coEvery { sourceManager.getAll() } returns listOf(enSource, jaSource)

        val vm = createTestViewModel(
            initialState = SearchViewModel.State(
                searchQuery = "query",
                items = linkedMapOf(
                    enSource to SearchItemResult.Success(listOf(libManga, freshManga)),
                    jaSource to SearchItemResult.Success(listOf(jaManga)),
                ),
            ),
        )

        vm.openSourceSheet(enSource.id)
        vm.state.value.sheetSourceId shouldBe enSource.id
        (vm.state.value.sheetSourceEntry?.result as? SearchItemResult.Success)?.result shouldContainExactly listOf(
            libManga,
            freshManga,
        )

        // Live hideInLibrary update reflects inside sheetSourceEntry
        vm.toggleHideInLibrary()
        (vm.state.value.sheetSourceEntry?.result as? SearchItemResult.Success)?.result shouldContainExactly listOf(
            freshManga,
        )

        // Selecting language without sheet source resets sheetSourceId
        vm.selectLanguageFilter("en")
        vm.state.value.sheetSourceId shouldBe enSource.id
        vm.selectLanguageFilter("ja")
        vm.state.value.sheetSourceId shouldBe null

        // Clearing search query resets sheetSourceId
        vm.openSourceSheet(jaSource.id)
        vm.updateSearchQuery("   ")
        vm.state.value.sheetSourceId shouldBe null

        // Re-running search resets sheetSourceId
        vm.updateSearchQuery("new query")
        vm.openSourceSheet(enSource.id)
        vm.search()
        advanceUntilIdle()
        vm.state.value.sheetSourceId shouldBe null
    }

    @Test
    fun `live library subscription updates hideInLibrary projections on favorite and unfavorite`() = runTest(
        testDispatcher,
    ) {
        val source = FakeSource(id = 10L, name = "EnSource", lang = "en")
        // Cached search items retain initial favorite flags even after DB changes
        val initiallyFresh = createManga(id = 1L, sourceId = 10L, title = "Fresh", url = "/fresh", favorite = false)
        val initiallyFav = createManga(id = 2L, sourceId = 10L, title = "OldFav", url = "/old-fav", favorite = true)

        val libraryFlow = MutableStateFlow(listOf(createLibraryManga(initiallyFav)))
        val liveLibraryInteractor = mockk<GetLibraryManga> {
            every { subscribe() } returns libraryFlow
        }

        val vm = createTestViewModel(
            initialState = SearchViewModel.State(
                items = linkedMapOf(
                    source to SearchItemResult.Success(listOf(initiallyFresh, initiallyFav)),
                ),
                hideInLibrary = true,
            ),
            libraryInteractor = liveLibraryInteractor,
        )
        advanceUntilIdle()

        // Initial DB emission hides initiallyFav
        vm.state.value.isInLibrary(initiallyFav) shouldBe true
        vm.state.value.isInLibrary(initiallyFresh) shouldBe false
        (vm.state.value.visibleSourceResults[source] as SearchItemResult.Success).result shouldContainExactly listOf(
            initiallyFresh,
        )

        vm.openSourceSheet(source.id)

        // Favoriting initiallyFresh in DB hides it live across results, pills, and sheet
        libraryFlow.value = listOf(createLibraryManga(initiallyFav), createLibraryManga(initiallyFresh))
        advanceUntilIdle()
        vm.state.value.isInLibrary(initiallyFresh) shouldBe true
        (vm.state.value.visibleSourceResults[source] as SearchItemResult.Success).result shouldBe emptyList()
        (vm.state.value.sheetSourceEntry?.result as SearchItemResult.Success).result shouldBe emptyList()
        vm.state.value.jumpStripPills[0] shouldBe JumpStripPill.SourcePill(
            source = source,
            status = SourcePillStatus.Success(0),
            selected = false,
        )

        // Unfavoriting both in DB restores both live
        libraryFlow.value = emptyList()
        advanceUntilIdle()
        vm.state.value.isInLibrary(initiallyFav) shouldBe false
        vm.state.value.isInLibrary(initiallyFresh) shouldBe false
        (vm.state.value.visibleSourceResults[source] as SearchItemResult.Success).result shouldContainExactly listOf(
            initiallyFresh,
            initiallyFav,
        )
        (vm.state.value.sheetSourceEntry?.result as SearchItemResult.Success).result shouldContainExactly listOf(
            initiallyFresh,
            initiallyFav,
        )
    }

    @Test
    fun `search resets focusedSourceId on new query and preserves it on same query`() = runTest(testDispatcher) {
        val source = FakeSource(id = 10L, name = "Alpha", lang = "en") { _, q, _ ->
            MangasPage(listOf(createSManga("/a", q)), false)
        }
        coEvery { sourceManager.getAll() } returns listOf(source)

        val vm = createTestViewModel()
        vm.updateSearchQuery("first")
        vm.search()
        advanceUntilIdle()

        vm.selectFocusedSource(source.id)
        vm.state.value.focusedSourceId shouldBe source.id

        // Same query with changed SourceFilter preserves focusedSourceId
        vm.setSourceFilter(SourceFilter.All)
        advanceUntilIdle()
        vm.state.value.focusedSourceId shouldBe source.id

        // New query resets focusedSourceId
        vm.updateSearchQuery("second")
        vm.search()
        advanceUntilIdle()
        vm.state.value.focusedSourceId shouldBe null
    }

    @Test
    fun `activeFilterCount, selectLanguageFilter, and resetFilters manage filter state and focus`() = runTest(
        testDispatcher,
    ) {
        val enSource = FakeSource(id = 10L, name = "EnSource", lang = "en")
        val jaSource = FakeSource(id = 20L, name = "JaSource", lang = "ja")
        val items = linkedMapOf<Source, SearchItemResult>(
            enSource to SearchItemResult.Success(listOf(createManga(1L, sourceId = 10L, title = "EnHit"))),
            jaSource to SearchItemResult.Success(listOf(createManga(2L, sourceId = 20L, title = "JaHit"))),
        )

        val filterFlow = MutableStateFlow(false)
        val filterPref = mockk<Preference<Boolean>> {
            every { get() } answers { filterFlow.value }
            every { set(any()) } answers { filterFlow.value = firstArg() }
            every { changes() } returns filterFlow
        }
        val reactivePreferences = mockk<SourcePreferences> {
            every { enabledLanguages } returns sourcePreferences.enabledLanguages
            every { disabledSources } returns sourcePreferences.disabledSources
            every { pinnedSources } returns sourcePreferences.pinnedSources
            every { globalSearchFilterState } returns filterPref
        }

        val vm = TestSearchViewModel(
            initialState = SearchViewModel.State(items = items),
            sourcePreferences = reactivePreferences,
            sourceManager = sourceManager,
            extensionManager = extensionManager,
            networkToLocalManga = networkToLocalManga,
            getManga = getManga,
            ioDispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.state.value.activeFilterCount shouldBe 0

        vm.toggleFilterResults()
        advanceUntilIdle()
        vm.state.value.activeFilterCount shouldBe 1

        vm.toggleHideInLibrary()
        vm.state.value.activeFilterCount shouldBe 2

        // Selecting matching language preserves focusedSourceId and sheetSourceId
        vm.selectFocusedSource(enSource.id)
        vm.openSourceSheet(enSource.id)
        vm.selectLanguageFilter("en")
        vm.state.value.selectedLang shouldBe "en"
        vm.state.value.activeFilterCount shouldBe 3
        vm.state.value.focusedSourceId shouldBe enSource.id
        vm.state.value.sheetSourceId shouldBe enSource.id

        // Selecting excluding language clears focusedSourceId and sheetSourceId
        vm.selectLanguageFilter("ja")
        vm.state.value.selectedLang shouldBe "ja"
        vm.state.value.focusedSourceId shouldBe null
        vm.state.value.sheetSourceId shouldBe null

        // Selecting null restores Any language and keeps existing focus/sheet
        vm.selectFocusedSource(jaSource.id)
        vm.openSourceSheet(jaSource.id)
        vm.selectLanguageFilter(null)
        vm.state.value.selectedLang shouldBe null
        vm.state.value.focusedSourceId shouldBe jaSource.id
        vm.state.value.sheetSourceId shouldBe jaSource.id
        vm.state.value.activeFilterCount shouldBe 2

        // resetFilters clears all three filter flags including persisted globalSearchFilterState
        vm.selectLanguageFilter("ja")
        vm.state.value.activeFilterCount shouldBe 3
        vm.resetFilters()
        advanceUntilIdle()
        filterFlow.value shouldBe false
        vm.state.value.onlyShowHasResults shouldBe false
        vm.state.value.selectedLang shouldBe null
        vm.state.value.hideInLibrary shouldBe false
        vm.state.value.activeFilterCount shouldBe 0
    }

    @Test
    fun `focusedSourceId falls back when onlyShowHasResults or hideInLibrary excludes it`() = runTest(
        testDispatcher,
    ) {
        val emptySource = FakeSource(id = 1L, name = "EmptySrc", lang = "en")
        val libOnlySource = FakeSource(id = 2L, name = "LibOnlySrc", lang = "en")
        val freshSource = FakeSource(id = 3L, name = "FreshSrc", lang = "en")
        val libManga = createManga(id = 10L, sourceId = 2L, title = "InLib", favorite = true)
        val freshManga = createManga(id = 20L, sourceId = 3L, title = "Fresh", favorite = false)

        val items = linkedMapOf<Source, SearchItemResult>(
            emptySource to SearchItemResult.Success(emptyList()),
            libOnlySource to SearchItemResult.Success(listOf(libManga)),
            freshSource to SearchItemResult.Success(listOf(freshManga)),
        )

        // State projection itself guards against stale focusedSourceId
        val staleState = SearchViewModel.State(
            items = items,
            onlyShowHasResults = true,
            focusedSourceId = emptySource.id,
        )
        staleState.effectiveFocusedSourceId shouldBe null
        staleState.visibleSourceResults shouldContainExactly mapOf(
            libOnlySource to SearchItemResult.Success(listOf(libManga)),
            freshSource to SearchItemResult.Success(listOf(freshManga)),
        )
        staleState.jumpStripPills shouldContainExactly listOf(
            JumpStripPill.SourcePill(libOnlySource, SourcePillStatus.Success(1), selected = false),
            JumpStripPill.SourcePill(freshSource, SourcePillStatus.Success(1), selected = false),
        )

        // ViewModel clears focusedSourceId when onlyShowHasResults excludes it
        val filterFlow = MutableStateFlow(false)
        val filterPref = mockk<Preference<Boolean>> {
            every { get() } answers { filterFlow.value }
            every { set(any()) } answers { filterFlow.value = firstArg() }
            every { changes() } returns filterFlow
        }
        val reactivePreferences = mockk<SourcePreferences> {
            every { enabledLanguages } returns sourcePreferences.enabledLanguages
            every { disabledSources } returns sourcePreferences.disabledSources
            every { pinnedSources } returns sourcePreferences.pinnedSources
            every { globalSearchFilterState } returns filterPref
        }
        val vm = TestSearchViewModel(
            initialState = SearchViewModel.State(items = items),
            sourcePreferences = reactivePreferences,
            sourceManager = sourceManager,
            extensionManager = extensionManager,
            networkToLocalManga = networkToLocalManga,
            getManga = getManga,
            ioDispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.selectFocusedSource(emptySource.id)
        vm.state.value.focusedSourceId shouldBe emptySource.id

        vm.toggleFilterResults()
        advanceUntilIdle()
        vm.state.value.onlyShowHasResults shouldBe true
        vm.state.value.focusedSourceId shouldBe null
        vm.state.value.effectiveFocusedSourceId shouldBe null
        vm.state.value.visibleSourceResults shouldContainExactly mapOf(
            libOnlySource to SearchItemResult.Success(listOf(libManga)),
            freshSource to SearchItemResult.Success(listOf(freshManga)),
        )

        // ViewModel clears focusedSourceId when hideInLibrary empties it under onlyShowHasResults
        vm.selectFocusedSource(libOnlySource.id)
        vm.state.value.focusedSourceId shouldBe libOnlySource.id

        vm.toggleHideInLibrary()
        vm.state.value.hideInLibrary shouldBe true
        vm.state.value.focusedSourceId shouldBe null
        vm.state.value.effectiveFocusedSourceId shouldBe null
        vm.state.value.visibleSourceResults shouldContainExactly mapOf(
            freshSource to SearchItemResult.Success(listOf(freshManga)),
        )
        vm.state.value.jumpStripPills shouldContainExactly listOf(
            JumpStripPill.SourcePill(freshSource, SourcePillStatus.Success(1), selected = false),
        )
    }

    private class TestCheckBox(name: String, state: Boolean = false) : Filter.CheckBox(name, state)
    private class TestText(name: String, state: String = "") : Filter.Text(name, state)
    private class TestSelect(name: String, values: Array<String>, state: Int = 0) :
        Filter.Select<String>(name, values, state)
    private class TestTriState(name: String, state: Int = STATE_IGNORE) : Filter.TriState(name, state)
    private class TestSort(name: String, values: Array<String>, state: Selection? = null) :
        Filter.Sort(name, values, state)
    private class TestGroup(name: String, state: List<Filter<*>>) : Filter.Group<Filter<*>>(name, state)

    @Test
    fun `snapshotFilterStates and restoreFilterStates preserve and restore nested groups and leaf states`() {
        val original = FilterList(
            Filter.Header("Header"),
            Filter.Separator(),
            TestCheckBox("Completed", state = false),
            TestText("Author", state = ""),
            TestSelect("Type", arrayOf("All", "Manga", "Manhwa"), state = 0),
            TestSort("Sort", arrayOf("Popular", "Latest"), state = Filter.Sort.Selection(0, false)),
            TestGroup(
                "Genres",
                listOf(
                    TestTriState("Action", state = Filter.TriState.STATE_IGNORE),
                    TestGroup(
                        "Subgroup",
                        listOf(
                            TestCheckBox("Color", state = false),
                        ),
                    ),
                ),
            ),
        )

        val snapshot = snapshotFilterStates(original)

        (original[2] as TestCheckBox).state = true
        (original[3] as TestText).state = "Oda"
        (original[4] as TestSelect).state = 2
        (original[5] as TestSort).state = Filter.Sort.Selection(1, true)
        val genres = original[6] as TestGroup
        (genres.state[0] as TestTriState).state = Filter.TriState.STATE_INCLUDE
        val subGroup = genres.state[1] as TestGroup
        (subGroup.state[0] as TestCheckBox).state = true

        snapshotFilterStates(original) shouldBe listOf(
            0,
            0,
            true,
            "Oda",
            2,
            Filter.Sort.Selection(1, true),
            listOf(
                Filter.TriState.STATE_INCLUDE,
                listOf(true),
            ),
        )

        restoreFilterStates(original, snapshot)

        (original[2] as TestCheckBox).state shouldBe false
        (original[3] as TestText).state shouldBe ""
        (original[4] as TestSelect).state shouldBe 0
        (original[5] as TestSort).state shouldBe Filter.Sort.Selection(0, false)
        (genres.state[0] as TestTriState).state shouldBe Filter.TriState.STATE_IGNORE
        (subGroup.state[0] as TestCheckBox).state shouldBe false
    }

    @Test
    fun `openSourceSheet loads source filters once and preserves user edits across reopen`() = runTest(testDispatcher) {
        var getFilterCalls = 0
        val source = FakeSource(
            id = 10L,
            name = "Alpha",
            lang = "en",
            filterListFactory = {
                getFilterCalls++
                FilterList(TestCheckBox("Completed", state = false))
            },
        )
        val vm = createTestViewModel(
            initialState = SearchViewModel.State(
                searchQuery = "query",
                items = linkedMapOf(source to SearchItemResult.Success(emptyList())),
            ),
        )

        vm.openSourceSheet(source.id)
        vm.state.value.sheetSourceId shouldBe source.id
        advanceUntilIdle()

        getFilterCalls shouldBe 1
        val loaded = vm.state.value.sourceFilters[source.id]!!
        (loaded[0] as TestCheckBox).state shouldBe false

        (loaded[0] as TestCheckBox).state = true
        vm.updateSourceFilters(source.id, FilterList(loaded.list))
        vm.closeSourceSheet()
        vm.state.value.sheetSourceId shouldBe null

        vm.openSourceSheet(source.id)
        advanceUntilIdle()
        getFilterCalls shouldBe 1
        ((vm.state.value.sourceFilters[source.id]!!)[0] as TestCheckBox).state shouldBe true
    }

    @Test
    fun `applySourceFilters keeps sheetSourceEntry alive and retrySource preserves active filters`() = runTest(
        testDispatcher,
    ) {
        val gate = CompletableDeferred<Unit>()
        var failNext = false
        var lastReceivedFilterValue: Boolean? = null
        val source = FakeSource(
            id = 10L,
            name = "Alpha",
            lang = "en",
            filterListFactory = { FilterList(TestCheckBox("Completed", state = false)) },
            searchBlock = { _, _, filters ->
                lastReceivedFilterValue = (filters.firstOrNull() as? TestCheckBox)?.state
                gate.await()
                if (failNext) error("network error")
                MangasPage(emptyList(), false)
            },
        )
        val vm = createTestViewModel(
            initialState = SearchViewModel.State(
                searchQuery = "query",
                onlyShowHasResults = true,
                items = linkedMapOf(source to SearchItemResult.Success(listOf(createManga(1L, 10L, "Hit")))),
            ),
        )

        vm.openSourceSheet(source.id)
        advanceUntilIdle()

        val modifiedFilters = FilterList(TestCheckBox("Completed", state = true))
        vm.applySourceFilters(source, modifiedFilters)

        // Loading keeps sheetSourceEntry alive and marks source as having active filters
        vm.state.value.items[source] shouldBe SearchItemResult.Loading
        vm.state.value.activeFilterSourceIds shouldBe setOf(source.id)
        vm.state.value.sheetSourceId shouldBe source.id
        vm.state.value.sheetSourceEntry shouldBe SourceSearchEntry(source, SearchItemResult.Loading)
        vm.state.value.visibleSourceResults[source] shouldBe SearchItemResult.Loading

        gate.complete(Unit)
        advanceUntilIdle()

        // Empty Success with onlyShowHasResults = true remains visible and in sheetSourceEntry when filter is active
        lastReceivedFilterValue shouldBe true
        vm.state.value.items[source] shouldBe SearchItemResult.Success(emptyList())
        vm.state.value.sheetSourceEntry shouldBe SourceSearchEntry(source, SearchItemResult.Success(emptyList()))
        vm.state.value.visibleSourceResults[source] shouldBe SearchItemResult.Success(emptyList())

        // Error state also keeps sheetSourceEntry alive and retrySource preserves active filters
        failNext = true
        lastReceivedFilterValue = null
        vm.retrySource(source)
        advanceUntilIdle()

        lastReceivedFilterValue shouldBe true
        vm.state.value.items[source].shouldBeInstanceOf<SearchItemResult.Error>()
        vm.state.value.sheetSourceEntry?.result.shouldBeInstanceOf<SearchItemResult.Error>()
        vm.state.value.visibleSourceResults[source].shouldBeInstanceOf<SearchItemResult.Error>()
    }

    @Test
    fun `resetSourceFilters restores defaults and clears activeFilterSourceIds when applied`() = runTest(
        testDispatcher,
    ) {
        val source = FakeSource(
            id = 10L,
            name = "Alpha",
            lang = "en",
            filterListFactory = { FilterList(TestCheckBox("Completed", state = false)) },
            searchBlock = { _, _, _ -> MangasPage(emptyList(), false) },
        )
        val vm = createTestViewModel(
            initialState = SearchViewModel.State(
                searchQuery = "query",
                items = linkedMapOf(source to SearchItemResult.Success(emptyList())),
            ),
        )

        vm.openSourceSheet(source.id)
        advanceUntilIdle()

        vm.applySourceFilters(source, FilterList(TestCheckBox("Completed", state = true)))
        advanceUntilIdle()
        vm.state.value.activeFilterSourceIds shouldBe setOf(source.id)

        vm.resetSourceFilters(source)
        advanceUntilIdle()
        val resetFilters = vm.state.value.sourceFilters[source.id]!!
        (resetFilters[0] as TestCheckBox).state shouldBe false

        vm.applySourceFilters(source, resetFilters)
        advanceUntilIdle()
        vm.state.value.activeFilterSourceIds shouldBe emptySet()
    }

    @Test
    fun `new search query resets sourceFilters and activeFilterSourceIds while same query keeps them`() = runTest(
        testDispatcher,
    ) {
        val observedFilters = mutableListOf<Boolean?>()
        val pinnedSource = FakeSource(
            id = 10L,
            name = "Pinned",
            lang = "en",
            filterListFactory = { FilterList(TestCheckBox("Completed", state = false)) },
            searchBlock = { _, _, filters ->
                observedFilters += (filters.firstOrNull() as? TestCheckBox)?.state
                MangasPage(listOf(createSManga("/p", "Hit")), false)
            },
        )
        val otherSource = FakeSource(id = 20L, name = "Other", lang = "en")
        sourcePreferences.pinnedSources.set(setOf("10"))
        coEvery { sourceManager.getAll() } returns listOf(pinnedSource, otherSource)

        val vm = createTestViewModel()
        vm.updateSearchQuery("first")
        vm.search()
        advanceUntilIdle()

        vm.openSourceSheet(pinnedSource.id)
        advanceUntilIdle()
        vm.applySourceFilters(pinnedSource, FilterList(TestCheckBox("Completed", state = true)))
        advanceUntilIdle()

        vm.state.value.activeFilterSourceIds shouldBe setOf(pinnedSource.id)
        vm.state.value.sourceFilters.keys shouldBe setOf(pinnedSource.id)

        // Same query with different SourceFilter keeps sourceFilters and activeFilterSourceIds
        vm.setSourceFilter(SourceFilter.All)
        advanceUntilIdle()
        vm.state.value.activeFilterSourceIds shouldBe setOf(pinnedSource.id)
        vm.state.value.sourceFilters.keys shouldBe setOf(pinnedSource.id)

        // New query clears sourceFilters and activeFilterSourceIds and uses fresh default filters
        observedFilters.clear()
        vm.updateSearchQuery("second")
        vm.search()
        advanceUntilIdle()

        vm.state.value.sourceFilters shouldBe emptyMap()
        vm.state.value.activeFilterSourceIds shouldBe emptySet()
        observedFilters shouldContainExactly listOf(false)
    }
}
