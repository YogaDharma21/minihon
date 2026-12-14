package eu.kanade.presentation.browse.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import eu.kanade.presentation.util.ProvideCascadeScrollDirection
import eu.kanade.presentation.util.formattedMessage
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import kotlinx.coroutines.flow.StateFlow
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Help
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Refresh
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.StubSource
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.source.local.LocalSource

private val ActiveSegmentFillColor = Color(0xFFF2F1EC)
private val ActiveSegmentContentColor = Color(0xFF0A0A0B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseSourceSheet(
    source: Source?,
    listing: Listing,
    toolbarQuery: String?,
    filters: FilterList,
    mangaList: LazyPagingItems<StateFlow<Manga>>?,
    columns: GridCells,
    snackbarHostState: SnackbarHostState,
    onDismissRequest: () -> Unit,
    onSearchQueryChange: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectListing: (Listing) -> Unit,
    onUpdateFilters: (FilterList) -> Unit,
    onResetFilters: () -> Unit,
    onApplyFilters: (FilterList) -> Unit,
    onMangaClick: (Manga) -> Unit,
    onMangaLongClick: (Manga) -> Unit,
    onWebViewClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onHelpClick: () -> Unit,
    onLocalSourceHelpClick: () -> Unit,
    modifier: Modifier = Modifier,
    defaultFilters: List<Filter<*>> = remember(source?.id) { source?.getFilterList().orEmpty() },
    hasActiveFilters: Boolean = hasActiveSourceFilters(filters, defaultFilters),
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val context = LocalContext.current
    val filterDraftState = rememberSourceFilterDraftState(
        sourceId = source?.id,
        filters = filters,
    )
    val exitFilterMode = {
        filterDraftState.cancel(filters, onUpdateFilters)
    }
    val dismissSheet = {
        filterDraftState.dismiss(filters, onUpdateFilters, onDismissRequest)
    }
    val errorState = mangaList?.loadState?.refresh.takeIf { it is LoadState.Error }
        ?: mangaList?.loadState?.append.takeIf { it is LoadState.Error }

    LaunchedEffect(mangaList?.itemCount, errorState) {
        if (mangaList != null && mangaList.itemCount > 0 && errorState is LoadState.Error) {
            val result = snackbarHostState.showSnackbar(
                message = with(context) { errorState.error.formattedMessage },
                actionLabel = context.stringResource(MR.strings.action_retry),
                duration = SnackbarDuration.Indefinite,
            )
            when (result) {
                SnackbarResult.Dismissed -> snackbarHostState.currentSnackbarData?.dismiss()
                SnackbarResult.ActionPerformed -> mangaList.retry()
            }
        }
    }

    SourceDrawerShell(
        onDismissRequest = dismissSheet,
        modifier = modifier,
        sheetState = sheetState,
        shouldDismissOnBackPress = !filterDraftState.showFilters,
    ) {
        BackHandler(enabled = filterDraftState.showFilters) {
            exitFilterMode()
        }

        Column(modifier = Modifier.fillMaxSize()) {
            BrowseSourceSheetHeader(
                source = source,
                listing = listing,
                mangaList = mangaList,
                onWebViewClick = onWebViewClick,
                onSettingsClick = onSettingsClick,
                onLocalSourceHelpClick = onLocalSourceHelpClick,
                onHelpClick = onHelpClick,
                onDismissRequest = dismissSheet,
            )

            if (filterDraftState.showFilters && source != null && source !is StubSource) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.borderHairline)

                SourceFilterListContent(
                    filters = filters,
                    onReset = onResetFilters,
                    onCancel = exitFilterMode,
                    onFilter = {
                        filterDraftState.apply(filters, onApplyFilters)
                    },
                    onUpdate = onUpdateFilters,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            } else {
                if (source != null && source !is StubSource) {
                    Spacer(modifier = Modifier.height(10.dp))

                    BrowseSourceSearchPill(
                        sourceId = source.id,
                        toolbarQuery = toolbarQuery,
                        hasFilters = filters.isNotEmpty(),
                        hasActiveFilters = hasActiveFilters,
                        onSearchQueryChange = onSearchQueryChange,
                        onSearch = onSearch,
                        onClearSearch = onClearSearch,
                        onOpenFilter = {
                            filterDraftState.open(filters)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    )

                    if (source.supportsLatest) {
                        Spacer(modifier = Modifier.height(8.dp))
                        BrowseSourceSegmentedToggle(
                            listing = listing,
                            onSelectListing = onSelectListing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.borderHairline)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    when {
                        source == null -> {
                            LoadingScreen(modifier = Modifier.fillMaxSize())
                        }
                        source is StubSource -> {
                            BrowseSourceEmptyState(
                                message = stringResource(MR.strings.source_not_installed, source.toString()),
                                actions = emptyList(),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        mangaList == null ||
                            (mangaList.itemCount == 0 && mangaList.loadState.refresh is LoadState.Loading) -> {
                            LoadingScreen(modifier = Modifier.fillMaxSize())
                        }
                        mangaList.itemCount == 0 -> {
                            val emptyMessage = (errorState as? LoadState.Error)
                                ?.let { with(context) { it.error.formattedMessage } }
                                ?: stringResource(MR.strings.no_results_found)

                            val actions = if (source is LocalSource) {
                                listOf(
                                    SheetEmptyAction(
                                        label = stringResource(MR.strings.local_source_help_guide),
                                        icon = MaterialSymbols.AutoMirroredRounded.Help,
                                        onClick = onLocalSourceHelpClick,
                                    ),
                                )
                            } else {
                                buildList {
                                    add(
                                        SheetEmptyAction(
                                            label = stringResource(MR.strings.action_retry),
                                            icon = MaterialSymbols.Rounded.Refresh,
                                            isPrimary = true,
                                            onClick = {
                                                if (errorState != null) {
                                                    mangaList.retry()
                                                } else {
                                                    mangaList.refresh()
                                                }
                                            },
                                        ),
                                    )
                                    if (source is HttpSource) {
                                        add(
                                            SheetEmptyAction(
                                                label = stringResource(MR.strings.action_open_in_web_view),
                                                icon = MaterialSymbols.Rounded.Public,
                                                onClick = onWebViewClick,
                                            ),
                                        )
                                    }
                                    add(
                                        SheetEmptyAction(
                                            label = stringResource(MR.strings.label_help),
                                            icon = MaterialSymbols.AutoMirroredRounded.Help,
                                            onClick = onHelpClick,
                                        ),
                                    )
                                }
                            }

                            BrowseSourceEmptyState(
                                message = emptyMessage,
                                actions = actions,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        else -> {
                            ProvideCascadeScrollDirection { cascadeScrollModifier ->
                                BrowseSourceComfortableGrid(
                                    mangaList = mangaList,
                                    columns = columns,
                                    contentPadding = PaddingValues(
                                        start = 8.dp,
                                        top = 6.dp,
                                        end = 8.dp,
                                        bottom = 24.dp,
                                    ),
                                    onMangaClick = onMangaClick,
                                    onMangaLongClick = onMangaLongClick,
                                    modifier = cascadeScrollModifier.fillMaxSize(),
                                    cardColor = BentoCardDefaults.IconWellColor,
                                    cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                                )
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun BrowseSourceSheetHeader(
    source: Source?,
    listing: Listing,
    mangaList: LazyPagingItems<StateFlow<Manga>>?,
    onWebViewClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLocalSourceHelpClick: () -> Unit,
    onHelpClick: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val statusText = when {
        source is StubSource -> stringResource(MR.strings.loader_not_implemented_error)
        else -> {
            val isLoading = mangaList == null ||
                mangaList.loadState.refresh is LoadState.Loading ||
                mangaList.loadState.append is LoadState.Loading
            val hasError = mangaList?.loadState?.refresh is LoadState.Error ||
                mangaList?.loadState?.append is LoadState.Error
            formatBrowseSheetStatus(
                listing = listing,
                itemCount = mangaList?.itemCount ?: 0,
                isLoading = isLoading,
                hasError = hasError,
                popularLabel = stringResource(MR.strings.popular),
                latestLabel = stringResource(MR.strings.latest),
                searchLabel = stringResource(MR.strings.action_search),
                loadingLabel = stringResource(MR.strings.loading),
                errorLabel = stringResource(MR.strings.chapter_error),
            )
        }
    }

    SourceSheetHeader(
        source = source,
        statusText = statusText,
        onDismissRequest = onDismissRequest,
        onWebViewClick = onWebViewClick,
        onSettingsClick = onSettingsClick,
        onLocalSourceHelpClick = onLocalSourceHelpClick,
        onHelpClick = onHelpClick,
    )
}

@Composable
private fun BrowseSourceSearchPill(
    sourceId: Long,
    toolbarQuery: String?,
    hasFilters: Boolean,
    hasActiveFilters: Boolean,
    onSearchQueryChange: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onOpenFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchFieldState = key(sourceId) { rememberTextFieldState(toolbarQuery.orEmpty()) }
    val currentToolbarQuery by rememberUpdatedState(toolbarQuery)
    val currentOnSearchQueryChange by rememberUpdatedState(onSearchQueryChange)

    LaunchedEffect(searchFieldState) {
        snapshotFlow { searchFieldState.text.toString() }
            .collect { text ->
                if (text != currentToolbarQuery.orEmpty()) {
                    currentOnSearchQueryChange(text)
                }
            }
    }

    LaunchedEffect(toolbarQuery) {
        val target = toolbarQuery.orEmpty()
        if (target != searchFieldState.text.toString()) {
            searchFieldState.setTextAndPlaceCursorAtEnd(target)
        }
    }

    SourceSheetSearchPill(
        state = searchFieldState,
        placeholder = stringResource(MR.strings.action_search_hint),
        showFilterButton = hasFilters,
        hasActiveFilters = hasActiveFilters,
        onOpenFilter = onOpenFilter,
        modifier = modifier,
        showClearButton = !toolbarQuery.isNullOrEmpty() || searchFieldState.text.isNotEmpty(),
        onClear = {
            searchFieldState.clearText()
            onClearSearch()
        },
        onSearch = { query ->
            if (query.isNotEmpty()) {
                onSearch(query)
            }
        },
    )
}

@Composable
private fun BrowseSourceSegmentedToggle(
    listing: Listing,
    onSelectListing: (Listing) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = BentoCardDefaults.PillShape,
        color = BentoCardDefaults.IconWellColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SegmentedListingButton(
                label = stringResource(MR.strings.popular),
                selected = listing == Listing.Popular,
                onClick = { onSelectListing(Listing.Popular) },
                modifier = Modifier.weight(1f),
            )
            SegmentedListingButton(
                label = stringResource(MR.strings.latest),
                selected = listing == Listing.Latest,
                onClick = { onSelectListing(Listing.Latest) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SegmentedListingButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) ActiveSegmentFillColor else Color.Transparent,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "listingBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) ActiveSegmentContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "listingContent",
    )

    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = BentoCardDefaults.PillShape,
        color = backgroundColor,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                ),
            )
        }
    }
}

private data class SheetEmptyAction(
    val label: String,
    val icon: ImageVector,
    val isPrimary: Boolean = false,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrowseSourceEmptyState(
    message: String,
    actions: List<SheetEmptyAction>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )

        if (actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                actions.forEach { action ->
                    val containerColor = if (action.isPrimary) {
                        ActiveSegmentFillColor
                    } else {
                        BentoCardDefaults.IconWellColor
                    }
                    val contentColor = if (action.isPrimary) {
                        ActiveSegmentContentColor
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    val border = if (action.isPrimary) {
                        null
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline)
                    }
                    Surface(
                        onClick = action.onClick,
                        shape = BentoCardDefaults.PillShape,
                        color = containerColor,
                        border = border,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = action.label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentColor,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
