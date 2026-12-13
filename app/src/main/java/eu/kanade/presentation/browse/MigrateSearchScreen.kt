package eu.kanade.presentation.browse

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import eu.kanade.presentation.browse.components.GlobalSearchToolbar
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchViewModel
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceFilter
import tachiyomi.domain.manga.model.Manga
import tachiyomi.presentation.core.components.material.Scaffold

@Composable
fun MigrateSearchScreen(
    state: SearchViewModel.State,
    fromSourceId: Long?,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onChangeSearchFilter: (SourceFilter) -> Unit = {},
    onToggleResults: () -> Unit,
    onCycleLanguage: () -> Unit = {},
    onToggleHideInLibrary: () -> Unit = {},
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
) {
    Scaffold(
        topBar = { scrollBehavior ->
            GlobalSearchToolbar(
                searchQuery = state.searchQuery,
                progress = state.progress,
                total = state.total,
                navigateUp = navigateUp,
                onChangeSearchQuery = onChangeSearchQuery,
                onSearch = onSearch,
                onlyShowHasResults = state.onlyShowHasResults,
                onToggleResults = onToggleResults,
                selectedLang = state.selectedLang,
                onCycleLanguage = onCycleLanguage,
                hideInLibrary = state.hideInLibrary,
                onToggleHideInLibrary = onToggleHideInLibrary,
                jumpItems = state.jumpStripPills,
                onSelectJumpItem = onSelectJumpItem,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        GlobalSearchContent(
            fromSourceId = fromSourceId,
            items = state.visibleSourceResults,
            partitions = state.resultPartitions,
            onlyShowHasResults = state.onlyShowHasResults,
            focusedSourceId = state.focusedSourceId,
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

    GlobalSearchSourceSheetHost(
        state = state,
        fromSourceId = fromSourceId,
        getManga = getManga,
        onCloseSourceSheet = onCloseSourceSheet,
        onClickSource = onClickSource,
        onClickItem = onClickItem,
        onLongClickItem = onLongClickItem,
        onUpdateSourceFilters = onUpdateSourceFilters,
        onResetSourceFilters = onResetSourceFilters,
        onApplySourceFilters = onApplySourceFilters,
        onRetrySource = onRetrySource,
    )
}
