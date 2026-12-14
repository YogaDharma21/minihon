package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.GlobalSearchCardRow
import eu.kanade.presentation.browse.components.GlobalSearchCollapsedEmptyCard
import eu.kanade.presentation.browse.components.GlobalSearchErrorCard
import eu.kanade.presentation.browse.components.GlobalSearchFilterSheet
import eu.kanade.presentation.browse.components.GlobalSearchJumpDock
import eu.kanade.presentation.browse.components.GlobalSearchLoadingResultItem
import eu.kanade.presentation.browse.components.GlobalSearchResultItem
import eu.kanade.presentation.browse.components.GlobalSearchSourceSheet
import eu.kanade.presentation.browse.components.GlobalSearchToolbar
import eu.kanade.presentation.browse.components.buildEmptySourcesSummary
import eu.kanade.presentation.browse.components.partitionEmptySourcesForDisplay
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchItemResult
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchResultPartitions
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchViewModel
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceFilter
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceSearchEntry
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.partitionSearchResults
import tachiyomi.domain.manga.model.Manga
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.util.plus

@Composable
fun GlobalSearchScreen(
    state: SearchViewModel.State,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onChangeSearchFilter: (SourceFilter) -> Unit = {},
    onToggleResults: () -> Unit,
    onSelectLanguage: (String?) -> Unit = {},
    onToggleHideInLibrary: () -> Unit = {},
    onResetFilters: () -> Unit = {},
    onSelectJumpItem: (Long?) -> Unit = {},
    onRetrySource: (Source) -> Unit = {},
    onOpenSourceSheet: (Long) -> Unit = {},
    onCloseSourceSheet: () -> Unit = {},
    onUpdateSourceFilters: (Long, FilterList) -> Unit = { _, _ -> },
    onResetSourceFilters: (Source) -> Unit = {},
    onApplySourceFilters: (Source, FilterList) -> Unit = { _, _ -> },
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    onWebViewClick: ((Source) -> Unit)? = null,
    onSettingsClick: ((Source) -> Unit)? = null,
    onLocalSourceHelpClick: (() -> Unit)? = null,
    onHelpClick: (() -> Unit)? = null,
) {
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = { scrollBehavior ->
            GlobalSearchToolbar(
                searchQuery = state.searchQuery,
                progress = state.progress,
                total = state.total,
                navigateUp = navigateUp,
                onChangeSearchQuery = onChangeSearchQuery,
                onSearch = onSearch,
                activeFilterCount = state.activeFilterCount,
                onOpenFilterSheet = { showFilterSheet = true },
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            if (state.jumpStripPills.isNotEmpty()) {
                GlobalSearchJumpDock(
                    jumpItems = state.jumpStripPills,
                    onSelectJumpItem = onSelectJumpItem,
                )
            }
        },
    ) { paddingValues ->
        GlobalSearchContent(
            items = state.visibleSourceResults,
            partitions = state.resultPartitions,
            onlyShowHasResults = state.onlyShowHasResults,
            focusedSourceId = state.effectiveFocusedSourceId,
            activeFilterSourceIds = state.activeFilterSourceIds,
            contentPadding = paddingValues,
            getManga = getManga,
            onClickSource = onClickSource,
            onClickViewAll = { source -> onOpenSourceSheet(source.id) },
            onRetrySource = onRetrySource,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
        )
    }

    if (showFilterSheet) {
        GlobalSearchFilterSheet(
            onlyShowHasResults = state.onlyShowHasResults,
            selectedLang = state.selectedLang,
            hideInLibrary = state.hideInLibrary,
            availableLanguages = state.availableLanguages,
            activeFilterCount = state.activeFilterCount,
            onToggleResults = onToggleResults,
            onSelectLanguage = onSelectLanguage,
            onToggleHideInLibrary = onToggleHideInLibrary,
            onResetFilters = onResetFilters,
            onDismissRequest = { showFilterSheet = false },
        )
    }

    GlobalSearchSourceSheetHost(
        state = state,
        getManga = getManga,
        onCloseSourceSheet = onCloseSourceSheet,
        onClickItem = onClickItem,
        onLongClickItem = onLongClickItem,
        onUpdateSourceFilters = onUpdateSourceFilters,
        onResetSourceFilters = onResetSourceFilters,
        onApplySourceFilters = onApplySourceFilters,
        onRetrySource = onRetrySource,
        onWebViewClick = onWebViewClick,
        onSettingsClick = onSettingsClick,
        onLocalSourceHelpClick = onLocalSourceHelpClick,
        onHelpClick = onHelpClick,
    )
}

@Composable
internal fun GlobalSearchSourceSheetHost(
    state: SearchViewModel.State,
    getManga: @Composable (Manga) -> State<Manga>,
    onCloseSourceSheet: () -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    onUpdateSourceFilters: (Long, FilterList) -> Unit,
    onResetSourceFilters: (Source) -> Unit,
    onApplySourceFilters: (Source, FilterList) -> Unit,
    onRetrySource: (Source) -> Unit,
    fromSourceId: Long? = null,
    onWebViewClick: ((Source) -> Unit)? = null,
    onSettingsClick: ((Source) -> Unit)? = null,
    onLocalSourceHelpClick: (() -> Unit)? = null,
    onHelpClick: (() -> Unit)? = null,
) {
    val sheetEntry = state.sheetSourceEntry ?: return
    val source = sheetEntry.source
    GlobalSearchSourceSheet(
        source = source,
        displayTitle = formatDisplaySourceName(source, fromSourceId),
        result = sheetEntry.result,
        filters = state.sourceFilters[source.id] ?: FilterList(),
        hasActiveFilters = source.id in state.activeFilterSourceIds,
        getManga = getManga,
        onDismissRequest = onCloseSourceSheet,
        onClickItem = onClickItem,
        onLongClickItem = onLongClickItem,
        onUpdateFilters = { onUpdateSourceFilters(source.id, it) },
        onResetFilters = { onResetSourceFilters(source) },
        onApplyFilters = { onApplySourceFilters(source, it) },
        onRetrySource = { onRetrySource(source) },
        onWebViewClick = onWebViewClick?.let { handler -> { handler(source) } },
        onSettingsClick = onSettingsClick?.let { handler -> { handler(source) } },
        onLocalSourceHelpClick = onLocalSourceHelpClick,
        onHelpClick = onHelpClick,
    )
}

@Composable
internal fun GlobalSearchContent(
    items: Map<Source, SearchItemResult>,
    contentPadding: PaddingValues,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    fromSourceId: Long? = null,
    partitions: SearchResultPartitions = partitionSearchResults(items),
    onlyShowHasResults: Boolean = false,
    focusedSourceId: Long? = null,
    activeFilterSourceIds: Set<Long> = emptySet(),
    onClickViewAll: (Source) -> Unit = {},
    onRetrySource: (Source) -> Unit = {},
) {
    val emptyPartition = partitionEmptySourcesForDisplay(
        emptyEntries = partitions.empty,
        activeFilterSourceIds = activeFilterSourceIds,
    )
    val emptySummary = buildEmptySourcesSummary(
        emptyEntries = partitions.empty,
        onlyShowHasResults = onlyShowHasResults,
        focusedSourceId = focusedSourceId,
        activeFilterSourceIds = activeFilterSourceIds,
    )
    val inlineEmptyEntries = if (focusedSourceId != null) {
        partitions.empty
    } else {
        emptyPartition.activeFiltered
    }

    LazyColumn(
        contentPadding = contentPadding + PaddingValues(vertical = 6.dp),
    ) {
        items(
            items = partitions.active,
            key = { it.source.id },
        ) { entry ->
            SourceSearchBentoSection(
                entry = entry,
                fromSourceId = fromSourceId,
                focusedSourceId = focusedSourceId,
                hasActiveFilters = entry.source.id in activeFilterSourceIds,
                getManga = getManga,
                onClickSource = onClickSource,
                onClickViewAll = onClickViewAll,
                onClickItem = onClickItem,
                onLongClickItem = onLongClickItem,
                modifier = Modifier.animateItem(),
            )
        }

        items(
            items = partitions.errored,
            key = { "error-${it.source.id}" },
        ) { entry ->
            val error = entry.result as SearchItemResult.Error
            val displayName = formatDisplaySourceName(entry.source, fromSourceId)
            GlobalSearchErrorCard(
                sourceName = displayName,
                message = error.throwable.message,
                onRetry = { onRetrySource(entry.source) },
                modifier = Modifier.animateItem(),
            )
        }

        items(
            items = inlineEmptyEntries,
            key = { it.source.id },
        ) { entry ->
            SourceSearchBentoSection(
                entry = entry,
                fromSourceId = fromSourceId,
                focusedSourceId = focusedSourceId,
                hasActiveFilters = entry.source.id in activeFilterSourceIds,
                getManga = getManga,
                onClickSource = onClickSource,
                onClickViewAll = onClickViewAll,
                onClickItem = onClickItem,
                onLongClickItem = onLongClickItem,
                modifier = Modifier.animateItem(),
            )
        }

        if (emptySummary != null) {
            item(key = "empty-sources-summary") {
                GlobalSearchCollapsedEmptyCard(
                    summary = emptySummary,
                    onClickSource = onClickSource,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun SourceSearchBentoSection(
    entry: SourceSearchEntry,
    fromSourceId: Long?,
    focusedSourceId: Long?,
    hasActiveFilters: Boolean,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickViewAll: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = entry.source
    val result = entry.result
    val isLoading = result is SearchItemResult.Loading
    val itemCount = (result as? SearchItemResult.Success)?.result?.size ?: 0

    GlobalSearchResultItem(
        title = formatDisplaySourceName(source, fromSourceId),
        langCode = source.lang,
        isLoading = isLoading,
        itemCount = itemCount,
        focusedSourceId = focusedSourceId,
        hasActiveFilters = hasActiveFilters,
        onClickSource = { onClickSource(source) },
        onClickViewAll = { onClickViewAll(source) },
        modifier = modifier,
    ) {
        when (result) {
            SearchItemResult.Loading -> {
                GlobalSearchLoadingResultItem()
            }
            is SearchItemResult.Success -> {
                GlobalSearchCardRow(
                    titles = result.result,
                    getManga = getManga,
                    onClick = onClickItem,
                    onLongClick = onLongClickItem,
                    focusedSourceId = focusedSourceId,
                    onClickViewAll = { onClickViewAll(source) },
                )
            }
            is SearchItemResult.Error -> Unit
        }
    }
}

internal fun formatDisplaySourceName(source: Source, fromSourceId: Long?): String {
    return fromSourceId?.let {
        "▶ ${source.name}".takeIf { source.id == fromSourceId }
    } ?: source.name
}
