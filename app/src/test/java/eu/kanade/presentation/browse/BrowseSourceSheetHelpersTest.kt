package eu.kanade.presentation.browse

import eu.kanade.presentation.browse.components.formatBrowseSheetStatus
import eu.kanade.presentation.browse.components.hasActiveSourceFilters
import eu.kanade.presentation.browse.components.resolveClearSearchListing
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

class BrowseSourceSheetHelpersTest {

    private class TestCheckBox(name: String, state: Boolean = false) : Filter.CheckBox(name, state)
    private class TestSelect(name: String, values: Array<String>, state: Int = 0) :
        Filter.Select<String>(name, values, state)
    private class TestText(name: String, state: String = "") : Filter.Text(name, state)
    private class TestTriState(name: String, state: Int = STATE_IGNORE) : Filter.TriState(name, state)
    private class TestSort(name: String, values: Array<String>, state: Selection? = null) :
        Filter.Sort(name, values, state)
    private class TestGroup(name: String, state: List<Filter<*>>) : Filter.Group<Filter<*>>(name, state)

    private fun buildSampleFilters(
        checked: Boolean = false,
        selectIndex: Int = 1,
        text: String = "",
        triState: Int = Filter.TriState.STATE_IGNORE,
        sortSelection: Filter.Sort.Selection? = Filter.Sort.Selection(0, ascending = false),
        nestedChecked: Boolean = false,
    ): FilterList = FilterList(
        Filter.Header("Options"),
        Filter.Separator(),
        TestCheckBox("Completed", checked),
        TestSelect("Status", arrayOf("All", "Ongoing", "Completed"), selectIndex),
        TestText("Author", text),
        TestTriState("Action", triState),
        TestSort("Sort", arrayOf("Popular", "Title"), sortSelection),
        TestGroup(
            "Genres",
            listOf(
                TestGroup(
                    "Demographics",
                    listOf(TestCheckBox("Shounen", nestedChecked)),
                ),
            ),
        ),
    )

    @Test
    fun `hasActiveSourceFilters returns false for empty or matching filter lists`() {
        hasActiveSourceFilters(emptyList(), emptyList()) shouldBe false
        hasActiveSourceFilters(emptyList(), buildSampleFilters()) shouldBe false

        val defaults = buildSampleFilters()
        val current = buildSampleFilters()
        // FilterList.equals() intentionally returns false, so helper must compare elements directly.
        (current == defaults) shouldBe false
        hasActiveSourceFilters(current, defaults) shouldBe false
    }

    @Test
    fun `hasActiveSourceFilters detects changes across every Filter subclass and nested groups`() {
        val defaults = buildSampleFilters()

        hasActiveSourceFilters(buildSampleFilters(checked = true), defaults) shouldBe true
        hasActiveSourceFilters(buildSampleFilters(selectIndex = 2), defaults) shouldBe true
        hasActiveSourceFilters(buildSampleFilters(text = "Oda"), defaults) shouldBe true
        hasActiveSourceFilters(
            buildSampleFilters(triState = Filter.TriState.STATE_INCLUDE),
            defaults,
        ) shouldBe true
        hasActiveSourceFilters(
            buildSampleFilters(triState = Filter.TriState.STATE_EXCLUDE),
            defaults,
        ) shouldBe true
        hasActiveSourceFilters(
            buildSampleFilters(sortSelection = Filter.Sort.Selection(0, ascending = true)),
            defaults,
        ) shouldBe true
        hasActiveSourceFilters(
            buildSampleFilters(sortSelection = Filter.Sort.Selection(1, ascending = false)),
            defaults,
        ) shouldBe true
        hasActiveSourceFilters(buildSampleFilters(sortSelection = null), defaults) shouldBe true
        hasActiveSourceFilters(buildSampleFilters(nestedChecked = true), defaults) shouldBe true
    }

    @Test
    fun `hasActiveSourceFilters handles empty defaults fallback cleanly`() {
        val untouched = listOf(
            Filter.Header("H"),
            TestCheckBox("A", false),
            TestSelect("S", arrayOf("X", "Y"), 0),
            TestText("T", ""),
            TestTriState("Tr", Filter.TriState.STATE_IGNORE),
            TestSort("So", arrayOf("P"), null),
        )
        hasActiveSourceFilters(untouched, emptyList()) shouldBe false

        val modified = listOf(
            TestGroup("G", listOf(TestCheckBox("A", true))),
        )
        hasActiveSourceFilters(modified, emptyList()) shouldBe true
    }

    @Test
    fun `formatBrowseSheetStatus formats listing, count, loading, and error states`() {
        formatBrowseSheetStatus(Listing.Popular, itemCount = 24) shouldBe "Popular · 24"
        formatBrowseSheetStatus(Listing.Latest, itemCount = 0) shouldBe "Latest · 0"
        formatBrowseSheetStatus(Listing.Search("one piece", FilterList()), itemCount = 12) shouldBe "Search · 12"

        formatBrowseSheetStatus(Listing.Popular, itemCount = 0, isLoading = true) shouldBe "Popular · Loading..."
        formatBrowseSheetStatus(Listing.Popular, itemCount = 24, isLoading = true) shouldBe "Popular · 24 · Loading..."

        formatBrowseSheetStatus(Listing.Latest, itemCount = 0, hasError = true) shouldBe "Latest · Error"
        formatBrowseSheetStatus(Listing.Search(null, FilterList()), itemCount = 24, hasError = true) shouldBe
            "Search · 24 · Error"

        formatBrowseSheetStatus(Listing.Popular, itemCount = -3) shouldBe "Popular · 0"
    }

    @Test
    fun `resolveClearSearchListing keeps Search when filters remain active and falls back to Popular otherwise`() {
        val defaults = buildSampleFilters()

        resolveClearSearchListing(buildSampleFilters(), defaults) shouldBe Listing.Popular

        val activeFilters = buildSampleFilters(checked = true)
        val resolved = resolveClearSearchListing(activeFilters, defaults)
        val searchListing = resolved.shouldBeInstanceOf<Listing.Search>()
        searchListing.query shouldBe null
        hasActiveSourceFilters(searchListing.filters, defaults) shouldBe true
    }
}
