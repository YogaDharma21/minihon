package eu.kanade.presentation.browse.components

import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing

fun hasActiveSourceFilters(
    current: List<Filter<*>>,
    defaults: List<Filter<*>>,
): Boolean {
    if (current.isEmpty()) return false
    if (defaults.isEmpty()) return current.any(::isNonDefaultFilter)
    if (current.size != defaults.size) return true
    return current.zip(defaults).any { (currentFilter, defaultFilter) ->
        isFilterModified(currentFilter, defaultFilter)
    }
}

private fun isFilterModified(
    current: Filter<*>,
    default: Filter<*>,
): Boolean {
    return when (current) {
        is Filter.Header -> default !is Filter.Header
        is Filter.Separator -> default !is Filter.Separator
        is Filter.CheckBox -> default !is Filter.CheckBox || current.state != default.state
        is Filter.Select<*> -> default !is Filter.Select<*> || current.state != default.state
        is Filter.Text -> default !is Filter.Text || current.state != default.state
        is Filter.TriState -> default !is Filter.TriState || current.state != default.state
        is Filter.Sort -> default !is Filter.Sort || current.state != default.state
        is Filter.Group<*> -> {
            if (default !is Filter.Group<*>) return true
            if (current.state.size != default.state.size) return true
            current.state.zip(default.state).any { (cItem, dItem) ->
                if (cItem is Filter<*> && dItem is Filter<*>) {
                    isFilterModified(cItem, dItem)
                } else {
                    cItem != dItem
                }
            }
        }
    }
}

private fun isNonDefaultFilter(filter: Filter<*>): Boolean {
    return when (filter) {
        is Filter.Header,
        is Filter.Separator,
        -> false
        is Filter.CheckBox -> filter.state
        is Filter.Select<*> -> filter.state != 0
        is Filter.Text -> filter.state.isNotEmpty()
        is Filter.TriState -> filter.state != Filter.TriState.STATE_IGNORE
        is Filter.Sort -> filter.state != null
        is Filter.Group<*> -> filter.state.filterIsInstance<Filter<*>>().any(::isNonDefaultFilter)
    }
}

fun formatBrowseSheetStatus(
    listing: Listing,
    itemCount: Int,
    isLoading: Boolean = false,
    hasError: Boolean = false,
    popularLabel: String = "Popular",
    latestLabel: String = "Latest",
    searchLabel: String = "Search",
    loadingLabel: String = "Loading...",
    errorLabel: String = "Error",
): String {
    val listingLabel = when (listing) {
        Listing.Popular -> popularLabel
        Listing.Latest -> latestLabel
        is Listing.Search -> searchLabel
    }
    val safeCount = itemCount.coerceAtLeast(0)
    return when {
        hasError && safeCount > 0 -> "$listingLabel · $safeCount · $errorLabel"
        hasError -> "$listingLabel · $errorLabel"
        isLoading && safeCount > 0 -> "$listingLabel · $safeCount · $loadingLabel"
        isLoading -> "$listingLabel · $loadingLabel"
        else -> "$listingLabel · $safeCount"
    }
}

fun resolveClearSearchListing(
    filters: List<Filter<*>>,
    defaults: List<Filter<*>>,
): Listing {
    return if (hasActiveSourceFilters(filters, defaults)) {
        Listing.Search(
            query = null,
            filters = filters as? FilterList ?: FilterList(filters),
        )
    } else {
        Listing.Popular
    }
}
