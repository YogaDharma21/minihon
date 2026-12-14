package eu.kanade.presentation.browse

import eu.kanade.presentation.browse.components.GLOBAL_SEARCH_PREVIEW_CAP
import eu.kanade.presentation.browse.components.SourceSheetOverflowOptions
import eu.kanade.presentation.browse.components.buildEmptySourcesSummary
import eu.kanade.presentation.browse.components.buildLanguageFilterOptions
import eu.kanade.presentation.browse.components.buildSearchCarouselPreview
import eu.kanade.presentation.browse.components.discardFilterDraft
import eu.kanade.presentation.browse.components.filterSourceSheetItems
import eu.kanade.presentation.browse.components.formatJumpStripPill
import eu.kanade.presentation.browse.components.formatSourceMonogram
import eu.kanade.presentation.browse.components.partitionEmptySourcesForDisplay
import eu.kanade.presentation.browse.components.resolveJumpPillClickTarget
import eu.kanade.presentation.browse.components.resolveSheetCountText
import eu.kanade.presentation.browse.components.resolveSourceHeaderActions
import eu.kanade.presentation.browse.components.resolveSourceSheetOverflowOptions
import eu.kanade.presentation.browse.components.shouldShowViewAllAction
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.JumpStripPill
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchItemResult
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourcePillStatus
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceSearchEntry
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.buildJumpStripPills
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.snapshotFilterStates
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import org.junit.jupiter.api.Test
import tachiyomi.domain.manga.model.Manga
import tachiyomi.source.local.LocalSource

class GlobalSearchBentoTest {

    private class FakeSource(
        override val id: Long,
        override val name: String,
        override val lang: String = "en",
        override val supportsLatest: Boolean = false,
    ) : Source {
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

    private fun createManga(id: Long, sourceId: Long = 1L): Manga {
        return Manga.create().copy(
            id = id,
            source = sourceId,
            title = "Title $id",
            url = "/manga/$id",
        )
    }

    @Test
    fun `buildJumpStripPills omits All pill and marks active source pill selected`() {
        val alpha = FakeSource(id = 1L, name = "Alpha", lang = "en")
        val beta = FakeSource(id = 2L, name = "Beta", lang = "en")
        val entries = linkedMapOf<Source, SearchItemResult>(
            alpha to SearchItemResult.Success(listOf(createManga(1L, sourceId = 1L))),
            beta to SearchItemResult.Loading,
        )

        buildJumpStripPills(emptyMap(), focusedSourceId = null) shouldBe emptyList()

        buildJumpStripPills(entries, focusedSourceId = null) shouldContainExactly listOf(
            JumpStripPill.SourcePill(alpha, SourcePillStatus.Success(1), selected = false),
            JumpStripPill.SourcePill(beta, SourcePillStatus.Loading, selected = false),
        )

        buildJumpStripPills(entries, focusedSourceId = beta.id) shouldContainExactly listOf(
            JumpStripPill.SourcePill(alpha, SourcePillStatus.Success(1), selected = false),
            JumpStripPill.SourcePill(beta, SourcePillStatus.Loading, selected = true),
        )
    }

    @Test
    fun `source jump pills format count, loading ellipsis, and crimson error indicator`() {
        val source = FakeSource(id = 42L, name = "MangaDex", lang = "en")

        val success = formatJumpStripPill(
            JumpStripPill.SourcePill(
                source = source,
                status = SourcePillStatus.Success(count = 24),
                selected = true,
            ),
        )
        success.label shouldBe "MangaDex"
        success.countLabel shouldBe "24"
        success.isError shouldBe false
        success.isLoading shouldBe false
        success.selected shouldBe true
        success.sourceId shouldBe 42L

        val loading = formatJumpStripPill(
            JumpStripPill.SourcePill(
                source = source,
                status = SourcePillStatus.Loading,
                selected = false,
            ),
        )
        loading.countLabel shouldBe "..."
        loading.isLoading shouldBe true
        loading.isError shouldBe false

        val error = formatJumpStripPill(
            JumpStripPill.SourcePill(
                source = source,
                status = SourcePillStatus.Error,
                selected = false,
            ),
        )
        error.countLabel shouldBe "!"
        error.isError shouldBe true
        error.isLoading shouldBe false

        resolveJumpPillClickTarget(success) shouldBe null
        resolveJumpPillClickTarget(loading) shouldBe 42L
    }

    @Test
    fun `buildLanguageFilterOptions prepends null for Any and normalizes available languages`() {
        buildLanguageFilterOptions(emptyList()) shouldContainExactly listOf(null)
        buildLanguageFilterOptions(listOf("en", "ja")) shouldContainExactly listOf(null, "en", "ja")
        buildLanguageFilterOptions(listOf("en", "  ", "en", " ja ")) shouldContainExactly listOf(null, "en", "ja")
    }

    @Test
    fun `carousel preview caps at 6 items with remaining count when unfocused and expands when focused`() {
        val tenItems = (1L..10L).map { createManga(it) }
        val sixItems = (1L..6L).map { createManga(it) }

        val capped = buildSearchCarouselPreview(items = tenItems, focusedSourceId = null)
        capped.visibleItems.map { it.id } shouldContainExactly (1L..6L).toList()
        capped.remainingCount shouldBe 4
        capped.totalCount shouldBe 10
        capped.hasOverflow shouldBe true
        shouldShowViewAllAction(itemCount = 10, focusedSourceId = null) shouldBe true

        val exactCap = buildSearchCarouselPreview(items = sixItems, focusedSourceId = null)
        exactCap.visibleItems.size shouldBe GLOBAL_SEARCH_PREVIEW_CAP
        exactCap.remainingCount shouldBe 0
        exactCap.hasOverflow shouldBe false
        shouldShowViewAllAction(itemCount = 6, focusedSourceId = null) shouldBe false

        val focused = buildSearchCarouselPreview(items = tenItems, focusedSourceId = 1L)
        focused.visibleItems.map { it.id } shouldContainExactly (1L..10L).toList()
        focused.remainingCount shouldBe 0
        focused.totalCount shouldBe 10
        focused.hasOverflow shouldBe false
        shouldShowViewAllAction(itemCount = 10, focusedSourceId = 1L) shouldBe false
    }

    @Test
    fun `empty source summary groups zero-hit sources only when unfiltered and unfocused`() {
        val emptyA = SourceSearchEntry(FakeSource(id = 1L, name = "Alpha"), SearchItemResult.Success(emptyList()))
        val emptyB = SourceSearchEntry(FakeSource(id = 2L, name = "Beta"), SearchItemResult.Success(emptyList()))
        val emptyEntries = listOf(emptyA, emptyB)

        val summary = buildEmptySourcesSummary(
            emptyEntries = emptyEntries,
            onlyShowHasResults = false,
            focusedSourceId = null,
        )
        summary?.count shouldBe 2
        summary?.sources?.map { it.name } shouldContainExactly listOf("Alpha", "Beta")

        buildEmptySourcesSummary(
            emptyEntries = emptyEntries,
            onlyShowHasResults = true,
            focusedSourceId = null,
        ) shouldBe null

        buildEmptySourcesSummary(
            emptyEntries = emptyEntries,
            onlyShowHasResults = false,
            focusedSourceId = 1L,
        ) shouldBe null

        buildEmptySourcesSummary(
            emptyEntries = emptyList(),
            onlyShowHasResults = false,
            focusedSourceId = null,
        ) shouldBe null
    }

    @Test
    fun `source monogram extracts two-character uppercase codes`() {
        formatSourceMonogram("MangaDex") shouldBe "MA"
        formatSourceMonogram("Manga Plus") shouldBe "MP"
        formatSourceMonogram("▶ Comic Park") shouldBe "CP"
        formatSourceMonogram("X") shouldBe "X"
        formatSourceMonogram("   ") shouldBe "?"
    }

    @Test
    fun `filterSourceSheetItems handles blank queries, trimming, case-insensitive matching, and empty matches`() {
        val items = listOf(
            createManga(1L).copy(title = "One Piece"),
            createManga(2L).copy(title = "ONE PIECE: Stampede"),
            createManga(3L).copy(title = "Vagabond"),
            createManga(4L).copy(title = "Chainsaw Man"),
        )

        filterSourceSheetItems(items, "") shouldContainExactly items
        filterSourceSheetItems(items, "   \t ") shouldContainExactly items

        filterSourceSheetItems(items, "one piece").map { it.id } shouldContainExactly listOf(1L, 2L)
        filterSourceSheetItems(items, "  vAgA  ").map { it.id } shouldContainExactly listOf(3L)

        filterSourceSheetItems(items, "Berserk") shouldBe emptyList()
        filterSourceSheetItems(emptyList(), "one") shouldBe emptyList()
    }

    private class TestCheckBox(name: String, state: Boolean = false) : Filter.CheckBox(name, state)
    private class TestTriState(name: String, state: Int = STATE_IGNORE) : Filter.TriState(name, state)
    private class TestText(name: String, state: String = "") : Filter.Text(name, state)
    private class TestSelect(name: String, values: Array<String>, state: Int = 0) :
        Filter.Select<String>(name, values, state)
    private class TestSort(name: String, values: Array<String>, state: Selection? = null) :
        Filter.Sort(name, values, state)
    private class TestGroup(name: String, state: List<Filter<*>>) : Filter.Group<Filter<*>>(name, state)

    @Test
    fun `discardFilterDraft restores baseline filter states including nested groups and notifies callback`() {
        val checkBox = TestCheckBox("Completed", state = true)
        val triState = TestTriState("Action", state = Filter.TriState.STATE_INCLUDE)
        val text = TestText("Author", state = "Oda")
        val select = TestSelect("Status", arrayOf("All", "Ongoing", "Completed"), state = 1)
        val sort = TestSort("Sort", arrayOf("Title", "Latest"), state = Filter.Sort.Selection(0, true))
        val nestedCheck = TestCheckBox("Shounen", state = false)
        val group = TestGroup("Genres", listOf(nestedCheck))

        val filters = FilterList(listOf(checkBox, triState, text, select, sort, group))
        val baseline = snapshotFilterStates(filters)

        checkBox.state = false
        triState.state = Filter.TriState.STATE_EXCLUDE
        text.state = "Miura"
        select.state = 2
        sort.state = Filter.Sort.Selection(1, false)
        nestedCheck.state = true

        var updatedFilters: FilterList? = null
        discardFilterDraft(filters, baseline) { updatedFilters = it }

        checkBox.state shouldBe true
        triState.state shouldBe Filter.TriState.STATE_INCLUDE
        text.state shouldBe "Oda"
        select.state shouldBe 1
        sort.state shouldBe Filter.Sort.Selection(0, true)
        nestedCheck.state shouldBe false
        updatedFilters shouldBe filters
    }

    @Test
    fun `resolveSheetCountText handles Loading, Error, and Success states`() {
        val formatCount = { count: Int -> if (count == 1) "1 result" else "$count results" }

        resolveSheetCountText(
            result = SearchItemResult.Loading,
            filteredCount = 5,
            searchingText = "Searching...",
            formatCount = formatCount,
        ) shouldBe "Searching..."

        resolveSheetCountText(
            result = SearchItemResult.Error(RuntimeException("Timeout")),
            filteredCount = 5,
            searchingText = "Searching...",
            formatCount = formatCount,
        ) shouldBe "0 results"

        resolveSheetCountText(
            result = SearchItemResult.Success(listOf(createManga(1L), createManga(2L))),
            filteredCount = 1,
            searchingText = "Searching...",
            formatCount = formatCount,
        ) shouldBe "1 result"

        resolveSheetCountText(
            result = SearchItemResult.Success(listOf(createManga(1L), createManga(2L))),
            filteredCount = 2,
            searchingText = "Searching...",
            formatCount = formatCount,
        ) shouldBe "2 results"
    }

    @Test
    fun `partitionEmptySourcesForDisplay and buildEmptySourcesSummary exclude active-filtered empty sources`() {
        val alpha = SourceSearchEntry(FakeSource(id = 1L, name = "Alpha"), SearchItemResult.Success(emptyList()))
        val beta = SourceSearchEntry(FakeSource(id = 2L, name = "Beta"), SearchItemResult.Success(emptyList()))
        val gamma = SourceSearchEntry(FakeSource(id = 3L, name = "Gamma"), SearchItemResult.Success(emptyList()))
        val entries = listOf(alpha, beta, gamma)

        val partition = partitionEmptySourcesForDisplay(
            emptyEntries = entries,
            activeFilterSourceIds = setOf(2L),
        )
        partition.activeFiltered.map { it.source.id } shouldContainExactly listOf(2L)
        partition.collapsible.map { it.source.id } shouldContainExactly listOf(1L, 3L)

        val partialSummary = buildEmptySourcesSummary(
            emptyEntries = entries,
            onlyShowHasResults = false,
            focusedSourceId = null,
            activeFilterSourceIds = setOf(2L),
        )
        partialSummary?.count shouldBe 2
        partialSummary?.sources?.map { it.id } shouldContainExactly listOf(1L, 3L)

        buildEmptySourcesSummary(
            emptyEntries = listOf(beta),
            onlyShowHasResults = false,
            focusedSourceId = null,
            activeFilterSourceIds = setOf(2L),
        ) shouldBe null
    }

    @Test
    fun `resolveSourceHeaderActions keeps filter reopen pill visible whenever hasActiveFilters is true`() {
        val unfocusedSmallWithFilters = resolveSourceHeaderActions(
            itemCount = 3,
            focusedSourceId = null,
            hasActiveFilters = true,
        )
        unfocusedSmallWithFilters.showViewAll shouldBe false
        unfocusedSmallWithFilters.showFilterReopen shouldBe true

        val focusedWithFilters = resolveSourceHeaderActions(
            itemCount = 12,
            focusedSourceId = 1L,
            hasActiveFilters = true,
        )
        focusedWithFilters.showViewAll shouldBe false
        focusedWithFilters.showFilterReopen shouldBe true

        val unfocusedOverflowWithFilters = resolveSourceHeaderActions(
            itemCount = 12,
            focusedSourceId = null,
            hasActiveFilters = true,
        )
        unfocusedOverflowWithFilters.showViewAll shouldBe true
        unfocusedOverflowWithFilters.showFilterReopen shouldBe true

        val unfocusedSmallWithoutFilters = resolveSourceHeaderActions(
            itemCount = 3,
            focusedSourceId = null,
            hasActiveFilters = false,
        )
        unfocusedSmallWithoutFilters.showViewAll shouldBe false
        unfocusedSmallWithoutFilters.showFilterReopen shouldBe false

        val unfocusedOverflowWithoutFilters = resolveSourceHeaderActions(
            itemCount = 12,
            focusedSourceId = null,
            hasActiveFilters = false,
        )
        unfocusedOverflowWithoutFilters.showViewAll shouldBe true
        unfocusedOverflowWithoutFilters.showFilterReopen shouldBe false
    }

    @Test
    fun `resolveSourceSheetOverflowOptions gates menu items by source capability and non-null callbacks`() {
        resolveSourceSheetOverflowOptions(
            source = null,
            hasWebViewAction = true,
            hasSettingsAction = true,
            hasLocalSourceHelpAction = true,
            hasHelpAction = true,
        ) shouldBe SourceSheetOverflowOptions()

        val httpSource = mockk<HttpSource>()
        val httpAllEnabled = resolveSourceSheetOverflowOptions(
            source = httpSource,
            hasWebViewAction = true,
            hasSettingsAction = true,
            hasLocalSourceHelpAction = true,
            hasHelpAction = true,
        )
        httpAllEnabled shouldBe SourceSheetOverflowOptions(
            showWebView = true,
            showSettings = false,
            showLocalSourceHelp = false,
            showHelp = true,
        )
        httpAllEnabled.hasAny shouldBe true

        val httpNoCallbacks = resolveSourceSheetOverflowOptions(
            source = httpSource,
            hasWebViewAction = false,
            hasSettingsAction = false,
            hasLocalSourceHelpAction = false,
            hasHelpAction = false,
        )
        httpNoCallbacks shouldBe SourceSheetOverflowOptions()
        httpNoCallbacks.hasAny shouldBe false

        val configurableHttpSource = mockk<HttpSource>(moreInterfaces = arrayOf(ConfigurableSource::class))
        resolveSourceSheetOverflowOptions(
            source = configurableHttpSource,
            hasWebViewAction = true,
            hasSettingsAction = true,
            hasLocalSourceHelpAction = true,
            hasHelpAction = false,
        ) shouldBe SourceSheetOverflowOptions(
            showWebView = true,
            showSettings = true,
            showLocalSourceHelp = false,
            showHelp = false,
        )

        val localSource = mockk<LocalSource>()
        resolveSourceSheetOverflowOptions(
            source = localSource,
            hasWebViewAction = true,
            hasSettingsAction = true,
            hasLocalSourceHelpAction = true,
            hasHelpAction = true,
        ) shouldBe SourceSheetOverflowOptions(
            showWebView = false,
            showSettings = false,
            showLocalSourceHelp = true,
            showHelp = true,
        )
    }
}
