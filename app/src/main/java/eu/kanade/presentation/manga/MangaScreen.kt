package eu.kanade.presentation.manga

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastMap
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.manga.components.ChapterDownloadAction
import eu.kanade.presentation.manga.components.ChapterGroupHeader
import eu.kanade.presentation.manga.components.ChapterHeader
import eu.kanade.presentation.manga.components.ExpandableMangaDescription
import eu.kanade.presentation.manga.components.MangaActionRow
import eu.kanade.presentation.manga.components.MangaBottomActionMenu
import eu.kanade.presentation.manga.components.MangaChapterListItem
import eu.kanade.presentation.manga.components.MangaInfoBox
import eu.kanade.presentation.manga.components.MangaToolbar
import eu.kanade.presentation.manga.components.MissingChapterCountListItem
import eu.kanade.presentation.util.ProvideCascadeScrollDirection
import eu.kanade.presentation.util.cascadeItemMotion
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.manga.ChapterList
import eu.kanade.tachiyomi.ui.manga.MangaViewModel
import eu.kanade.tachiyomi.util.system.copyToClipboard
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.PlayArrow
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.StubSource
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.components.TwoPanelBox
import tachiyomi.presentation.core.components.VerticalFastScroller
import tachiyomi.presentation.core.components.material.LocalFloatingDockBottomPadding
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.shouldExpandFAB
import tachiyomi.source.local.isLocal

@Composable
fun MangaScreen(
    state: MangaViewModel.State.Success,
    snackbarHostState: SnackbarHostState,
    isTabletUi: Boolean,
    chapterSwipeStartAction: LibraryPreferences.ChapterSwipeAction,
    chapterSwipeEndAction: LibraryPreferences.ChapterSwipeAction,
    navigateUp: () -> Unit,
    onChapterClicked: (Chapter) -> Unit,
    onDownloadChapter: ((List<ChapterList.Item>, ChapterDownloadAction) -> Unit)?,
    downloadProgressProvider: (chapterId: Long) -> Int,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: () -> Unit,

    // For tags menu
    onTagSearch: (String) -> Unit,

    onFilterButtonClicked: () -> Unit,
    onRefresh: () -> Unit,
    onContinueReading: () -> Unit,
    onSearch: (query: String, global: Boolean) -> Unit,

    // For cover dialog
    onCoverClicked: () -> Unit,

    // For top action menu
    onShareClicked: (() -> Unit)?,
    onDownloadActionClicked: ((DownloadAction) -> Unit)?,
    onEditCategoryClicked: (() -> Unit)?,
    onMigrateClicked: (() -> Unit)?,
    onEditNotesClicked: () -> Unit,

    // For bottom action menu
    onMultiBookmarkClicked: (List<Chapter>, bookmarked: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<Chapter>, markAsRead: Boolean) -> Unit,
    onMarkPreviousAsReadClicked: (Chapter) -> Unit,
    onMultiDeleteClicked: (List<Chapter>) -> Unit,

    // For chapter swipe
    onChapterSwipe: (ChapterList.Item, LibraryPreferences.ChapterSwipeAction) -> Unit,

    // Chapter selection
    onChapterSelected: (ChapterList.Item, Boolean, Boolean) -> Unit,
    onAllChapterSelected: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
    onSearchQueryChange: (String) -> Unit = {},
    onToggleDuplicateChapterExpanded: (Long) -> Unit = {},
    onUnreadFilterToggle: () -> Unit = {},
) {
    val context = LocalContext.current
    val onCopyTagToClipboard: (tag: String) -> Unit = {
        if (it.isNotEmpty()) {
            context.copyToClipboard(it, it)
        }
    }

    if (!isTabletUi) {
        MangaScreenSmallImpl(
            state = state,
            snackbarHostState = snackbarHostState,
            chapterSwipeStartAction = chapterSwipeStartAction,
            chapterSwipeEndAction = chapterSwipeEndAction,
            navigateUp = navigateUp,
            onChapterClicked = onChapterClicked,
            onDownloadChapter = onDownloadChapter,
            downloadProgressProvider = downloadProgressProvider,
            onAddToLibraryClicked = onAddToLibraryClicked,
            onWebViewClicked = onWebViewClicked,
            onWebViewLongClicked = onWebViewLongClicked,
            onTrackingClicked = onTrackingClicked,
            onTagSearch = onTagSearch,
            onCopyTagToClipboard = onCopyTagToClipboard,
            onFilterClicked = onFilterButtonClicked,
            onRefresh = onRefresh,
            onContinueReading = onContinueReading,
            onSearch = onSearch,
            onCoverClicked = onCoverClicked,
            onShareClicked = onShareClicked,
            onDownloadActionClicked = onDownloadActionClicked,
            onEditCategoryClicked = onEditCategoryClicked,
            onMigrateClicked = onMigrateClicked,
            onEditNotesClicked = onEditNotesClicked,
            onMultiBookmarkClicked = onMultiBookmarkClicked,
            onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
            onMarkPreviousAsReadClicked = onMarkPreviousAsReadClicked,
            onMultiDeleteClicked = onMultiDeleteClicked,
            onChapterSwipe = onChapterSwipe,
            onChapterSelected = onChapterSelected,
            onAllChapterSelected = onAllChapterSelected,
            onInvertSelection = onInvertSelection,
            onSearchQueryChange = onSearchQueryChange,
            onToggleDuplicateChapterExpanded = onToggleDuplicateChapterExpanded,
            onUnreadFilterToggle = onUnreadFilterToggle,
        )
    } else {
        MangaScreenLargeImpl(
            state = state,
            snackbarHostState = snackbarHostState,
            chapterSwipeStartAction = chapterSwipeStartAction,
            chapterSwipeEndAction = chapterSwipeEndAction,
            navigateUp = navigateUp,
            onChapterClicked = onChapterClicked,
            onDownloadChapter = onDownloadChapter,
            downloadProgressProvider = downloadProgressProvider,
            onAddToLibraryClicked = onAddToLibraryClicked,
            onWebViewClicked = onWebViewClicked,
            onWebViewLongClicked = onWebViewLongClicked,
            onTrackingClicked = onTrackingClicked,
            onTagSearch = onTagSearch,
            onCopyTagToClipboard = onCopyTagToClipboard,
            onFilterButtonClicked = onFilterButtonClicked,
            onRefresh = onRefresh,
            onContinueReading = onContinueReading,
            onSearch = onSearch,
            onCoverClicked = onCoverClicked,
            onShareClicked = onShareClicked,
            onDownloadActionClicked = onDownloadActionClicked,
            onEditCategoryClicked = onEditCategoryClicked,
            onMigrateClicked = onMigrateClicked,
            onEditNotesClicked = onEditNotesClicked,
            onMultiBookmarkClicked = onMultiBookmarkClicked,
            onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
            onMarkPreviousAsReadClicked = onMarkPreviousAsReadClicked,
            onMultiDeleteClicked = onMultiDeleteClicked,
            onChapterSwipe = onChapterSwipe,
            onChapterSelected = onChapterSelected,
            onAllChapterSelected = onAllChapterSelected,
            onInvertSelection = onInvertSelection,
            onSearchQueryChange = onSearchQueryChange,
            onToggleDuplicateChapterExpanded = onToggleDuplicateChapterExpanded,
            onUnreadFilterToggle = onUnreadFilterToggle,
        )
    }
}

internal fun toolbarTitleAlpha(firstVisibleItemIndex: Int): Float =
    if (firstVisibleItemIndex == 0) 0f else 1f

internal val MANGA_BOTTOM_ACTION_MENU_DOCK_PADDING: Dp = 84.dp
internal const val MANGA_FAB_ENTER_DURATION_MS: Int = 220
internal const val MANGA_FAB_ENTER_DELAY_MS: Int = 120
internal const val MANGA_FAB_EXIT_DURATION_MS: Int = 150
internal const val MANGA_FAB_EXIT_DELAY_MS: Int = 0
internal const val MANGA_FAB_HIDDEN_SCALE: Float = 0.88f

internal val mangaFabEasing: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

internal val mangaFabEnterSpec: TweenSpec<Float> = tween(
    durationMillis = MANGA_FAB_ENTER_DURATION_MS,
    delayMillis = MANGA_FAB_ENTER_DELAY_MS,
    easing = mangaFabEasing,
)

internal val mangaFabExitSpec: TweenSpec<Float> = tween(
    durationMillis = MANGA_FAB_EXIT_DURATION_MS,
    delayMillis = MANGA_FAB_EXIT_DELAY_MS,
    easing = mangaFabEasing,
)

internal val mangaFabEnterTransition: EnterTransition =
    fadeIn(animationSpec = mangaFabEnterSpec) +
        scaleIn(initialScale = MANGA_FAB_HIDDEN_SCALE, animationSpec = mangaFabEnterSpec)

internal val mangaFabExitTransition: ExitTransition =
    fadeOut(animationSpec = mangaFabExitSpec) +
        scaleOut(targetScale = MANGA_FAB_HIDDEN_SCALE, animationSpec = mangaFabExitSpec)

internal fun isMangaFabVisible(
    hasChapters: Boolean,
    isAnySelected: Boolean,
): Boolean = hasChapters && !isAnySelected

internal fun mangaBottomActionMenuDockPadding(isAnySelected: Boolean): Dp =
    if (isAnySelected) MANGA_BOTTOM_ACTION_MENU_DOCK_PADDING else 0.dp

internal fun resolveMangaListBottomPadding(
    scaffoldBottomPadding: Dp,
    navigationBarsBottomPadding: Dp,
    isAnySelected: Boolean,
): Dp = maxOf(
    scaffoldBottomPadding,
    navigationBarsBottomPadding + mangaBottomActionMenuDockPadding(isAnySelected),
)

private const val CHAPTER_STREAM_INITIAL_BATCH = 35
private const val CHAPTER_STREAM_BATCH_SIZE = 25
private const val CHAPTER_STREAM_PREFETCH_DISTANCE = 10

@Composable
private fun MangaScreenSmallImpl(
    state: MangaViewModel.State.Success,
    snackbarHostState: SnackbarHostState,
    chapterSwipeStartAction: LibraryPreferences.ChapterSwipeAction,
    chapterSwipeEndAction: LibraryPreferences.ChapterSwipeAction,
    navigateUp: () -> Unit,
    onChapterClicked: (Chapter) -> Unit,
    onDownloadChapter: ((List<ChapterList.Item>, ChapterDownloadAction) -> Unit)?,
    downloadProgressProvider: (chapterId: Long) -> Int,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: () -> Unit,

    // For tags menu
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,

    onFilterClicked: () -> Unit,
    onRefresh: () -> Unit,
    onContinueReading: () -> Unit,
    onSearch: (query: String, global: Boolean) -> Unit,

    // For cover dialog
    onCoverClicked: () -> Unit,

    // For top action menu
    onShareClicked: (() -> Unit)?,
    onDownloadActionClicked: ((DownloadAction) -> Unit)?,
    onEditCategoryClicked: (() -> Unit)?,
    onMigrateClicked: (() -> Unit)?,
    onEditNotesClicked: () -> Unit,

    // For bottom action menu
    onMultiBookmarkClicked: (List<Chapter>, bookmarked: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<Chapter>, markAsRead: Boolean) -> Unit,
    onMarkPreviousAsReadClicked: (Chapter) -> Unit,
    onMultiDeleteClicked: (List<Chapter>) -> Unit,

    // For chapter swipe
    onChapterSwipe: (ChapterList.Item, LibraryPreferences.ChapterSwipeAction) -> Unit,

    // Chapter selection
    onChapterSelected: (ChapterList.Item, Boolean, Boolean) -> Unit,
    onAllChapterSelected: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleDuplicateChapterExpanded: (Long) -> Unit,
    onUnreadFilterToggle: () -> Unit,
) {
    val chapterListState = rememberLazyListState()
    val assemblyState = rememberMangaDetailAssemblyState(key = state.manga.id)

    val (chapters, listItem, isAnySelected) = remember(state) {
        Triple(
            first = state.processedChapters,
            second = state.chapterListItems,
            third = state.selectedChapters.isNotEmpty(),
        )
    }

    var streamingVisibleCount by remember(state.manga.id, state.searchQuery, state.filterActive) {
        mutableIntStateOf(CHAPTER_STREAM_INITIAL_BATCH)
    }
    LaunchedEffect(chapterListState, listItem.size) {
        snapshotFlow {
            val layoutInfo = chapterListState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total to lastVisible
        }.collect { (total, lastVisible) ->
            if (streamingVisibleCount < listItem.size && lastVisible >= total - CHAPTER_STREAM_PREFETCH_DISTANCE) {
                streamingVisibleCount = (streamingVisibleCount + CHAPTER_STREAM_BATCH_SIZE).coerceAtMost(listItem.size)
            }
        }
    }
    val streamedChapterListItems = remember(listItem, streamingVisibleCount) {
        if (listItem.size <= CHAPTER_STREAM_INITIAL_BATCH) {
            listItem
        } else {
            listItem.take(streamingVisibleCount)
        }
    }

    BackHandler(enabled = isAnySelected) {
        onAllChapterSelected(false)
    }

    var isSearchActive by remember { mutableStateOf(false) }

    MangaScreenScaffold(
        state = state,
        snackbarHostState = snackbarHostState,
        chapterListState = chapterListState,
        assemblyState = assemblyState,
        isSearchActive = isSearchActive,
        bottomMenuAlignment = Alignment.BottomCenter,
        bottomMenuFillFraction = 1f,
        topBar = {
            val titleAlpha by remember {
                derivedStateOf { toolbarTitleAlpha(chapterListState.firstVisibleItemIndex) }
            }
            MangaToolbar(
                modifier = assemblyState.topBarModifier,
                title = state.manga.title,
                hasFilters = state.filterActive,
                navigateUp = navigateUp,
                onClickFilter = onFilterClicked,
                onClickShare = onShareClicked,
                onClickDownload = onDownloadActionClicked,
                onClickEditCategory = onEditCategoryClicked,
                onClickRefresh = onRefresh,
                onClickMigrate = onMigrateClicked,
                onClickEditNotes = onEditNotesClicked,
                actionModeCounter = state.selectedChapters.size,
                onCancelActionMode = { onAllChapterSelected(false) },
                onSelectAll = { onAllChapterSelected(true) },
                onInvertSelection = { onInvertSelection() },
                titleAlphaProvider = { titleAlpha },
                searchQuery = if (isSearchActive || state.searchQuery.isNotEmpty()) state.searchQuery else null,
                onSearchQueryChange = { query ->
                    if (query == null) {
                        isSearchActive = false
                        onSearchQueryChange("")
                    } else {
                        isSearchActive = true
                        onSearchQueryChange(query)
                    }
                },
            )
        },
        onContinueReading = onContinueReading,
        onMultiBookmarkClicked = onMultiBookmarkClicked,
        onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
        onMarkPreviousAsReadClicked = onMarkPreviousAsReadClicked,
        onDownloadChapter = onDownloadChapter,
        onMultiDeleteClicked = onMultiDeleteClicked,
    ) { contentPadding, listBottomPadding ->
        val topPadding = contentPadding.calculateTopPadding()

        PullRefresh(
            refreshing = state.isRefreshingData,
            onRefresh = onRefresh,
            enabled = !isAnySelected,
            indicatorPadding = PaddingValues(top = topPadding),
        ) {
            val layoutDirection = LocalLayoutDirection.current
            ObserveScrollChromeBoundary(
                state = chapterListState,
                hasPendingItems = { streamingVisibleCount < listItem.size },
            )
            ProvideCascadeScrollDirection(resetKey = state.manga.id) { cascadeScrollModifier ->
                VerticalFastScroller(
                    listState = chapterListState,
                    topContentPadding = topPadding,
                    endContentPadding = contentPadding.calculateEndPadding(layoutDirection),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxHeight()
                            .then(cascadeScrollModifier),
                        state = chapterListState,
                        contentPadding = PaddingValues(
                            start = contentPadding.calculateStartPadding(layoutDirection),
                            end = contentPadding.calculateEndPadding(layoutDirection),
                            bottom = listBottomPadding,
                        ),
                    ) {
                        item(
                            key = MangaScreenItem.INFO_BOX,
                            contentType = MangaScreenItem.INFO_BOX,
                        ) {
                            MangaInfoBox(
                                isTabletUi = false,
                                appBarPadding = topPadding,
                                manga = state.manga,
                                source = remember { state.source },
                                sourceName = state.sourceName,
                                isStubSource = remember { state.source is StubSource },
                                chapterCount = state.totalChapterCount,
                                unreadChapterCount = state.unreadChapterCount,
                                onCoverClick = onCoverClicked,
                                doSearch = onSearch,
                                coverModifier = assemblyState.coverModifier,
                                titlesModifier = assemblyState.titlesModifier,
                            )
                        }

                        item(
                            key = MangaScreenItem.ACTION_ROW,
                            contentType = MangaScreenItem.ACTION_ROW,
                        ) {
                            MangaActionRow(
                                favorite = state.manga.favorite,
                                trackingCount = state.trackingCount,
                                onAddToLibraryClicked = onAddToLibraryClicked,
                                onWebViewClicked = onWebViewClicked,
                                onWebViewLongClicked = onWebViewLongClicked,
                                onTrackingClicked = onTrackingClicked,
                                onEditCategory = onEditCategoryClicked,
                                modifier = assemblyState.actionButtonsModifier,
                            )
                        }

                        item(
                            key = MangaScreenItem.DESCRIPTION_WITH_TAG,
                            contentType = MangaScreenItem.DESCRIPTION_WITH_TAG,
                        ) {
                            ExpandableMangaDescription(
                                defaultExpandState = state.isFromSource,
                                description = state.manga.description,
                                tagsProvider = { state.manga.genre },
                                notes = state.manga.notes,
                                onTagSearch = onTagSearch,
                                onCopyTagToClipboard = onCopyTagToClipboard,
                                onEditNotes = onEditNotesClicked,
                                modifier = assemblyState.descriptionModifier,
                            )
                        }

                        item(
                            key = MangaScreenItem.CHAPTER_HEADER,
                            contentType = MangaScreenItem.CHAPTER_HEADER,
                        ) {
                            ChapterHeader(
                                enabled = !isAnySelected,
                                chapterCount = chapters.size,
                                missingChapterCount = state.missingChapterCount,
                                unreadCount = state.unreadChapterCount,
                                unreadFilterActive = state.manga.unreadFilter == TriState.ENABLED_IS,
                                onUnreadFilterToggle = onUnreadFilterToggle,
                                searchQuery = state.searchQuery,
                                onSearchQueryChange = null,
                                onClick = onFilterClicked,
                                modifier = assemblyState.chaptersModifier,
                            )
                        }

                        sharedChapterItems(
                            manga = state.manga,
                            chapters = streamedChapterListItems,
                            isAnyChapterSelected = isAnySelected,
                            chapterSwipeStartAction = chapterSwipeStartAction,
                            chapterSwipeEndAction = chapterSwipeEndAction,
                            expandedDuplicateChapterIds = state.expandedDuplicateChapterIds,
                            onToggleDuplicateChapterExpanded = onToggleDuplicateChapterExpanded,
                            onChapterClicked = onChapterClicked,
                            onDownloadChapter = onDownloadChapter,
                            downloadProgressProvider = downloadProgressProvider,
                            onChapterSelected = onChapterSelected,
                            onChapterSwipe = onChapterSwipe,
                            itemModifier = assemblyState.chaptersModifier,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MangaScreenLargeImpl(
    state: MangaViewModel.State.Success,
    snackbarHostState: SnackbarHostState,
    chapterSwipeStartAction: LibraryPreferences.ChapterSwipeAction,
    chapterSwipeEndAction: LibraryPreferences.ChapterSwipeAction,
    navigateUp: () -> Unit,
    onChapterClicked: (Chapter) -> Unit,
    onDownloadChapter: ((List<ChapterList.Item>, ChapterDownloadAction) -> Unit)?,
    downloadProgressProvider: (chapterId: Long) -> Int,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: () -> Unit,

    // For tags menu
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,

    onFilterButtonClicked: () -> Unit,
    onRefresh: () -> Unit,
    onContinueReading: () -> Unit,
    onSearch: (query: String, global: Boolean) -> Unit,

    // For cover dialog
    onCoverClicked: () -> Unit,

    // For top action menu
    onShareClicked: (() -> Unit)?,
    onDownloadActionClicked: ((DownloadAction) -> Unit)?,
    onEditCategoryClicked: (() -> Unit)?,
    onMigrateClicked: (() -> Unit)?,
    onEditNotesClicked: () -> Unit,

    // For bottom action menu
    onMultiBookmarkClicked: (List<Chapter>, bookmarked: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<Chapter>, markAsRead: Boolean) -> Unit,
    onMarkPreviousAsReadClicked: (Chapter) -> Unit,
    onMultiDeleteClicked: (List<Chapter>) -> Unit,

    // For swipe actions
    onChapterSwipe: (ChapterList.Item, LibraryPreferences.ChapterSwipeAction) -> Unit,

    // Chapter selection
    onChapterSelected: (ChapterList.Item, Boolean, Boolean) -> Unit,
    onAllChapterSelected: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleDuplicateChapterExpanded: (Long) -> Unit,
    onUnreadFilterToggle: () -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current

    val (chapters, listItem, isAnySelected) = remember(state) {
        Triple(
            first = state.processedChapters,
            second = state.chapterListItems,
            third = state.selectedChapters.isNotEmpty(),
        )
    }

    val chapterListState = rememberLazyListState()

    var streamingVisibleCount by remember(state.manga.id, state.searchQuery, state.filterActive) {
        mutableIntStateOf(CHAPTER_STREAM_INITIAL_BATCH)
    }
    LaunchedEffect(chapterListState, listItem.size) {
        snapshotFlow {
            val layoutInfo = chapterListState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total to lastVisible
        }.collect { (total, lastVisible) ->
            if (streamingVisibleCount < listItem.size && lastVisible >= total - CHAPTER_STREAM_PREFETCH_DISTANCE) {
                streamingVisibleCount = (streamingVisibleCount + CHAPTER_STREAM_BATCH_SIZE).coerceAtMost(listItem.size)
            }
        }
    }
    val streamedChapterListItems = remember(listItem, streamingVisibleCount) {
        if (listItem.size <= CHAPTER_STREAM_INITIAL_BATCH) {
            listItem
        } else {
            listItem.take(streamingVisibleCount)
        }
    }

    val insetPadding = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues()
    var topBarHeight by remember { mutableIntStateOf(0) }

    val assemblyState = rememberMangaDetailAssemblyState(key = state.manga.id)

    BackHandler(enabled = isAnySelected) {
        onAllChapterSelected(false)
    }

    var isSearchActive by remember { mutableStateOf(false) }

    MangaScreenScaffold(
        state = state,
        snackbarHostState = snackbarHostState,
        chapterListState = chapterListState,
        assemblyState = assemblyState,
        isSearchActive = isSearchActive,
        bottomMenuAlignment = Alignment.BottomEnd,
        bottomMenuFillFraction = 0.5f,
        topBar = {
            MangaToolbar(
                modifier = Modifier
                    .onSizeChanged { topBarHeight = it.height }
                    .then(assemblyState.topBarModifier),
                title = state.manga.title,
                hasFilters = state.filterActive,
                navigateUp = navigateUp,
                onClickFilter = onFilterButtonClicked,
                onClickShare = onShareClicked,
                onClickDownload = onDownloadActionClicked,
                onClickEditCategory = onEditCategoryClicked,
                onClickRefresh = onRefresh,
                onClickMigrate = onMigrateClicked,
                onClickEditNotes = onEditNotesClicked,
                onCancelActionMode = { onAllChapterSelected(false) },
                actionModeCounter = state.selectedChapters.size,
                onSelectAll = { onAllChapterSelected(true) },
                onInvertSelection = { onInvertSelection() },
                titleAlphaProvider = { 1f },
                searchQuery = if (isSearchActive || state.searchQuery.isNotEmpty()) state.searchQuery else null,
                onSearchQueryChange = { query ->
                    if (query == null) {
                        isSearchActive = false
                        onSearchQueryChange("")
                    } else {
                        isSearchActive = true
                        onSearchQueryChange(query)
                    }
                },
            )
        },
        onContinueReading = onContinueReading,
        onMultiBookmarkClicked = onMultiBookmarkClicked,
        onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
        onMarkPreviousAsReadClicked = onMarkPreviousAsReadClicked,
        onDownloadChapter = onDownloadChapter,
        onMultiDeleteClicked = onMultiDeleteClicked,
    ) { contentPadding, listBottomPadding ->
        PullRefresh(
            refreshing = state.isRefreshingData,
            onRefresh = onRefresh,
            enabled = !isAnySelected,
            indicatorPadding = PaddingValues(
                start = insetPadding.calculateStartPadding(layoutDirection),
                top = with(density) { topBarHeight.toDp() },
                end = insetPadding.calculateEndPadding(layoutDirection),
            ),
        ) {
            TwoPanelBox(
                modifier = Modifier.padding(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    end = contentPadding.calculateEndPadding(layoutDirection),
                ),
                startContent = {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = contentPadding.calculateBottomPadding()),
                    ) {
                        MangaInfoBox(
                            isTabletUi = true,
                            appBarPadding = contentPadding.calculateTopPadding(),
                            manga = state.manga,
                            source = remember { state.source },
                            sourceName = state.sourceName,
                            isStubSource = remember { state.source is StubSource },
                            chapterCount = state.totalChapterCount,
                            unreadChapterCount = state.unreadChapterCount,
                            onCoverClick = onCoverClicked,
                            doSearch = onSearch,
                            coverModifier = assemblyState.coverModifier,
                            titlesModifier = assemblyState.titlesModifier,
                        )
                        MangaActionRow(
                            favorite = state.manga.favorite,
                            trackingCount = state.trackingCount,
                            onAddToLibraryClicked = onAddToLibraryClicked,
                            onWebViewClicked = onWebViewClicked,
                            onWebViewLongClicked = onWebViewLongClicked,
                            onTrackingClicked = onTrackingClicked,
                            onEditCategory = onEditCategoryClicked,
                            modifier = assemblyState.actionButtonsModifier,
                        )
                        ExpandableMangaDescription(
                            defaultExpandState = true,
                            description = state.manga.description,
                            tagsProvider = { state.manga.genre },
                            notes = state.manga.notes,
                            onTagSearch = onTagSearch,
                            onCopyTagToClipboard = onCopyTagToClipboard,
                            onEditNotes = onEditNotesClicked,
                            modifier = assemblyState.descriptionModifier,
                        )
                    }
                },
                endContent = {
                    ObserveScrollChromeBoundary(
                        state = chapterListState,
                        hasPendingItems = { streamingVisibleCount < listItem.size },
                    )
                    ProvideCascadeScrollDirection(resetKey = state.manga.id) { cascadeScrollModifier ->
                        VerticalFastScroller(
                            listState = chapterListState,
                            topContentPadding = contentPadding.calculateTopPadding(),
                            modifier = assemblyState.chaptersModifier,
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .then(cascadeScrollModifier),
                                state = chapterListState,
                                contentPadding = PaddingValues(
                                    top = contentPadding.calculateTopPadding(),
                                    bottom = listBottomPadding,
                                ),
                            ) {
                                item(
                                    key = MangaScreenItem.CHAPTER_HEADER,
                                    contentType = MangaScreenItem.CHAPTER_HEADER,
                                ) {
                                    ChapterHeader(
                                        enabled = !isAnySelected,
                                        chapterCount = chapters.size,
                                        missingChapterCount = state.missingChapterCount,
                                        unreadCount = state.unreadChapterCount,
                                        unreadFilterActive = state.manga.unreadFilter == TriState.ENABLED_IS,
                                        onUnreadFilterToggle = onUnreadFilterToggle,
                                        searchQuery = state.searchQuery,
                                        onSearchQueryChange = null,
                                        onClick = onFilterButtonClicked,
                                    )
                                }

                                sharedChapterItems(
                                    manga = state.manga,
                                    chapters = streamedChapterListItems,
                                    isAnyChapterSelected = isAnySelected,
                                    chapterSwipeStartAction = chapterSwipeStartAction,
                                    chapterSwipeEndAction = chapterSwipeEndAction,
                                    expandedDuplicateChapterIds = state.expandedDuplicateChapterIds,
                                    onToggleDuplicateChapterExpanded = onToggleDuplicateChapterExpanded,
                                    onChapterClicked = onChapterClicked,
                                    onDownloadChapter = onDownloadChapter,
                                    downloadProgressProvider = downloadProgressProvider,
                                    onChapterSelected = onChapterSelected,
                                    onChapterSwipe = onChapterSwipe,
                                )
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun MangaScreenScaffold(
    state: MangaViewModel.State.Success,
    snackbarHostState: SnackbarHostState,
    chapterListState: LazyListState,
    assemblyState: MangaDetailAssemblyState,
    isSearchActive: Boolean,
    bottomMenuAlignment: Alignment,
    bottomMenuFillFraction: Float,
    topBar: @Composable () -> Unit,
    onContinueReading: () -> Unit,
    onMultiBookmarkClicked: (List<Chapter>, bookmarked: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<Chapter>, markAsRead: Boolean) -> Unit,
    onMarkPreviousAsReadClicked: (Chapter) -> Unit,
    onDownloadChapter: ((List<ChapterList.Item>, ChapterDownloadAction) -> Unit)?,
    onMultiDeleteClicked: (List<Chapter>) -> Unit,
    content: @Composable (contentPadding: PaddingValues, listBottomPadding: Dp) -> Unit,
) {
    val isAnySelected = state.selectedChapters.isNotEmpty()
    CompositionLocalProvider(
        LocalFloatingDockBottomPadding provides mangaBottomActionMenuDockPadding(isAnySelected),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ScrollChromeScaffold(
                isTopBarPinned = isAnySelected || isSearchActive || state.searchQuery.isNotEmpty(),
                topBar = topBar,
                // Keep the bottom action menu out of Scaffold's bottomBar slot so its 700ms exit
                // does not reserve height and push the FAB up when selection closes.
                bottomBar = {},
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    MangaFloatingActionButton(
                        hasChapters = state.chapters.isNotEmpty(),
                        hasReadChapters = state.hasReadChapters,
                        isAnySelected = isAnySelected,
                        expanded = chapterListState.shouldExpandFAB(),
                        onClick = onContinueReading,
                        modifier = assemblyState.fabModifier,
                    )
                },
            ) { contentPadding ->
                val listBottomPadding = resolveMangaListBottomPadding(
                    scaffoldBottomPadding = contentPadding.calculateBottomPadding(),
                    navigationBarsBottomPadding = WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding(),
                    isAnySelected = isAnySelected,
                )
                content(contentPadding, listBottomPadding)
            }

            Box(modifier = Modifier.align(bottomMenuAlignment)) {
                SharedMangaBottomActionMenu(
                    selected = state.selectedChapters,
                    onMultiBookmarkClicked = onMultiBookmarkClicked,
                    onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
                    onMarkPreviousAsReadClicked = onMarkPreviousAsReadClicked,
                    onDownloadChapter = onDownloadChapter,
                    onMultiDeleteClicked = onMultiDeleteClicked,
                    fillFraction = bottomMenuFillFraction,
                )
            }
        }
    }
}

@Composable
private fun MangaFloatingActionButton(
    hasChapters: Boolean,
    hasReadChapters: Boolean,
    isAnySelected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = isMangaFabVisible(hasChapters = hasChapters, isAnySelected = isAnySelected),
        enter = mangaFabEnterTransition,
        exit = mangaFabExitTransition,
    ) {
        SmallExtendedFloatingActionButton(
            text = {
                Text(
                    text = stringResource(
                        if (hasReadChapters) MR.strings.action_resume else MR.strings.action_start,
                    ),
                )
            },
            icon = { Icon(imageVector = MaterialSymbols.RoundedFilled.PlayArrow, contentDescription = null) },
            onClick = onClick,
            expanded = expanded,
            modifier = modifier,
        )
    }
}

@Composable
private fun SharedMangaBottomActionMenu(
    selected: List<ChapterList.Item>,
    onMultiBookmarkClicked: (List<Chapter>, bookmarked: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<Chapter>, markAsRead: Boolean) -> Unit,
    onMarkPreviousAsReadClicked: (Chapter) -> Unit,
    onDownloadChapter: ((List<ChapterList.Item>, ChapterDownloadAction) -> Unit)?,
    onMultiDeleteClicked: (List<Chapter>) -> Unit,
    fillFraction: Float,
    modifier: Modifier = Modifier,
) {
    MangaBottomActionMenu(
        visible = selected.isNotEmpty(),
        modifier = modifier.fillMaxWidth(fillFraction),
        onBookmarkClicked = {
            onMultiBookmarkClicked.invoke(selected.fastMap { it.chapter }, true)
        }.takeIf { selected.fastAny { !it.chapter.bookmark } },
        onRemoveBookmarkClicked = {
            onMultiBookmarkClicked.invoke(selected.fastMap { it.chapter }, false)
        }.takeIf { selected.isNotEmpty() && selected.fastAll { it.chapter.bookmark } },
        onMarkAsReadClicked = {
            onMultiMarkAsReadClicked(selected.fastMap { it.chapter }, true)
        }.takeIf { selected.fastAny { !it.chapter.read } },
        onMarkAsUnreadClicked = {
            onMultiMarkAsReadClicked(selected.fastMap { it.chapter }, false)
        }.takeIf { selected.fastAny { it.chapter.read || it.chapter.lastPageRead > 0 } },
        onMarkPreviousAsReadClicked = {
            onMarkPreviousAsReadClicked(selected[0].chapter)
        }.takeIf { selected.size == 1 },
        onDownloadClicked = {
            onDownloadChapter!!(selected.toList(), ChapterDownloadAction.START)
        }.takeIf {
            onDownloadChapter != null && selected.fastAny { it.downloadState != Download.State.DOWNLOADED }
        },
        onDeleteClicked = {
            onMultiDeleteClicked(selected.fastMap { it.chapter })
        }.takeIf {
            selected.fastAny { it.downloadState == Download.State.DOWNLOADED }
        },
    )
}

private fun LazyListScope.sharedChapterItems(
    manga: Manga,
    chapters: List<ChapterList>,
    isAnyChapterSelected: Boolean,
    chapterSwipeStartAction: LibraryPreferences.ChapterSwipeAction,
    chapterSwipeEndAction: LibraryPreferences.ChapterSwipeAction,
    expandedDuplicateChapterIds: Set<Long>,
    onToggleDuplicateChapterExpanded: (Long) -> Unit,
    onChapterClicked: (Chapter) -> Unit,
    onDownloadChapter: ((List<ChapterList.Item>, ChapterDownloadAction) -> Unit)?,
    downloadProgressProvider: (chapterId: Long) -> Int,
    onChapterSelected: (ChapterList.Item, Boolean, Boolean) -> Unit,
    onChapterSwipe: (ChapterList.Item, LibraryPreferences.ChapterSwipeAction) -> Unit,
    itemModifier: Modifier = Modifier,
) {
    itemsIndexed(
        items = chapters,
        key = { _, item ->
            when (item) {
                is ChapterList.MissingCount -> "missing-count-${item.id}"
                is ChapterList.GroupHeader -> item.id
                is ChapterList.Item -> "chapter-${item.id}"
            }
        },
        contentType = { _, item ->
            when (item) {
                is ChapterList.GroupHeader -> MangaScreenItem.CHAPTER_GROUP_HEADER
                else -> MangaScreenItem.CHAPTER
            }
        },
    ) { index, item ->
        val haptic = LocalHapticFeedback.current
        val motionModifier = itemModifier.cascadeItemMotion(index = index)

        when (item) {
            is ChapterList.MissingCount -> {
                MissingChapterCountListItem(
                    count = item.count,
                    modifier = motionModifier,
                )
            }
            is ChapterList.GroupHeader -> {
                ChapterGroupHeader(
                    title = item.label,
                    modifier = motionModifier,
                )
            }
            is ChapterList.Item -> {
                val isExpanded = item.id in expandedDuplicateChapterIds
                MangaChapterListItem(
                    title = if (manga.displayMode == Manga.CHAPTER_DISPLAY_NUMBER) {
                        stringResource(
                            MR.strings.display_mode_chapter,
                            formatChapterNumber(item.chapter.chapterNumber),
                        )
                    } else {
                        item.chapter.name
                    },
                    date = relativeDateText(item.chapter.dateUpload),
                    readProgress = item.chapter.lastPageRead
                        .takeIf { !item.isStoryRead && it > 0L }
                        ?.let {
                            stringResource(
                                MR.strings.chapter_progress,
                                it + 1,
                            )
                        },
                    scanlator = item.chapter.scanlator.takeIf { !it.isNullOrBlank() },
                    read = item.isStoryRead,
                    bookmark = item.chapter.bookmark,
                    selected = item.selected,
                    downloadIndicatorEnabled = !isAnyChapterSelected && !manga.isLocal(),
                    downloadStateProvider = { item.downloadState },
                    downloadProgressProvider = { downloadProgressProvider(item.id) },
                    chapterSwipeStartAction = chapterSwipeStartAction,
                    chapterSwipeEndAction = chapterSwipeEndAction,
                    onLongClick = {
                        onChapterSelected(item, !item.selected, true)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onClick = {
                        onChapterItemClick(
                            chapterItem = item,
                            isAnyChapterSelected = isAnyChapterSelected,
                            onToggleSelection = { onChapterSelected(item, !item.selected, false) },
                            onChapterClicked = onChapterClicked,
                        )
                    },
                    onDownloadClick = if (onDownloadChapter != null) {
                        { onDownloadChapter(listOf(item), it) }
                    } else {
                        null
                    },
                    onChapterSwipe = {
                        onChapterSwipe(item, it)
                    },
                    versions = item.versions,
                    isExpanded = isExpanded,
                    onToggleExpand = { onToggleDuplicateChapterExpanded(item.id) },
                    onVersionClick = { version ->
                        onChapterItemClick(
                            chapterItem = version,
                            isAnyChapterSelected = isAnyChapterSelected,
                            onToggleSelection = { onChapterSelected(version, !version.selected, false) },
                            onChapterClicked = onChapterClicked,
                        )
                    },
                    onVersionLongClick = { version ->
                        onChapterSelected(version, !version.selected, true)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onVersionDownloadClick = if (onDownloadChapter != null) {
                        { version, action -> onDownloadChapter(listOf(version), action) }
                    } else {
                        null
                    },
                    versionDownloadProgressProvider = downloadProgressProvider,
                    isSubChapter = item.isSubChapter,
                    modifier = motionModifier,
                )
            }
        }
    }
}

private fun onChapterItemClick(
    chapterItem: ChapterList.Item,
    isAnyChapterSelected: Boolean,
    onToggleSelection: (Boolean) -> Unit,
    onChapterClicked: (Chapter) -> Unit,
) {
    when {
        chapterItem.selected -> onToggleSelection(false)
        isAnyChapterSelected -> onToggleSelection(true)
        else -> onChapterClicked(chapterItem.chapter)
    }
}
