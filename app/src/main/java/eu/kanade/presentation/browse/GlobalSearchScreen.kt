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
import eu.kanade.tachiyomi.source.Source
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
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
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

    val sheetEntry = state.sheetSourceEntry
    if (sheetEntry != null && sheetEntry.result is SearchItemResult.Success) {
        GlobalSearchSourceSheet(
            source = sheetEntry.source,
            items = sheetEntry.result.result,
            getManga = getManga,
            onDismissRequest = onCloseSourceSheet,
            onClickSource = onClickSource,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
        )
    }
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
    onClickViewAll: (Source) -> Unit = {},
    onRetrySource: (Source) -> Unit = {},
) {
    val emptySummary = buildEmptySourcesSummary(
        emptyEntries = partitions.empty,
        onlyShowHasResults = onlyShowHasResults,
        focusedSourceId = focusedSourceId,
    )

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

        if (emptySummary != null) {
            item(key = "empty-sources-summary") {
                GlobalSearchCollapsedEmptyCard(
                    summary = emptySummary,
                    onClickSource = onClickSource,
                    modifier = Modifier.animateItem(),
                )
            }
        } else if (focusedSourceId != null) {
            items(
                items = partitions.empty,
                key = { it.source.id },
            ) { entry ->
                SourceSearchBentoSection(
                    entry = entry,
                    fromSourceId = fromSourceId,
                    focusedSourceId = focusedSourceId,
                    getManga = getManga,
                    onClickSource = onClickSource,
                    onClickViewAll = onClickViewAll,
                    onClickItem = onClickItem,
                    onLongClickItem = onLongClickItem,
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
