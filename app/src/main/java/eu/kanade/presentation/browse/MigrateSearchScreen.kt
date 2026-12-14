package eu.kanade.presentation.browse

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import eu.kanade.presentation.browse.components.GlobalSearchFilterSheet
import eu.kanade.presentation.browse.components.GlobalSearchJumpDock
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
            fromSourceId = fromSourceId,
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
        fromSourceId = fromSourceId,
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
