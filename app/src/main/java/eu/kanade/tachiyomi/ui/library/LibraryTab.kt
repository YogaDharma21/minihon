package eu.kanade.tachiyomi.ui.library

import androidx.activity.compose.BackHandler
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.library.DeleteLibraryMangaDialog
import eu.kanade.presentation.library.LibrarySettingsDialog
import eu.kanade.presentation.library.components.LibraryContent
import eu.kanade.presentation.library.components.LibraryTabs
import eu.kanade.presentation.library.components.LibraryToolbar
import eu.kanade.presentation.manga.components.LibraryBottomActionMenu
import eu.kanade.presentation.more.onboarding.GETTING_STARTED_URL
import eu.kanade.presentation.theme.HorizontalSwipeConnection
import eu.kanade.presentation.theme.LocalScrollChromeState
import eu.kanade.presentation.theme.rememberScrollChromeState
import eu.kanade.presentation.theme.topAppBarEnterTransition
import eu.kanade.presentation.theme.topAppBarExitTransition
import eu.kanade.presentation.util.CascadeSurface
import eu.kanade.presentation.util.LocalCascadeMotionTrigger
import eu.kanade.presentation.util.ProvideCascadeScrollDirection
import eu.kanade.presentation.util.Tab
import eu.kanade.presentation.util.rememberCascadeMotionTrigger
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.library.LibraryUpdateWorker
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.GlobalSearchScreen
import eu.kanade.tachiyomi.ui.category.CategoryScreen
import eu.kanade.tachiyomi.ui.home.HomeScreen
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import eu.kanade.tachiyomi.util.system.workManager
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mihon.feature.migration.config.MigrationConfigScreen
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Help
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LocalScrollChromeActive
import tachiyomi.presentation.core.components.LocalScrollChromeObserver
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.source.local.isLocal

private var cachedLibraryWithTabsHeaderHeightPx: Int = 0
private var cachedLibraryNoTabsHeaderHeightPx: Int = 0

data object LibraryTab : Tab {

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_library)
            return TabOptions(
                index = 0u,
                title = stringResource(MR.strings.label_library),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }

    override suspend fun onReselect(navigator: Navigator) {
        requestOpenSettingsSheet()
    }

    @Composable
    override fun Content() {
        CompositionLocalProvider(
            LocalCascadeMotionTrigger provides rememberCascadeMotionTrigger(CascadeSurface.Library),
        ) {
            val navigator = LocalNavigator.currentOrThrow
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val haptic = LocalHapticFeedback.current

            val viewModel = metroViewModel<LibraryViewModel>()
            val settingsViewModel = metroViewModel<LibrarySettingsViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()

            val snackbarHostState = remember { SnackbarHostState() }

            val onClickRefresh: suspend (Category?) -> Boolean = { category ->
                val started = LibraryUpdateWorker.startNow(context.workManager, category)
                scope.launch {
                    val msgRes = when {
                        !started -> MR.strings.update_already_running
                        category != null -> MR.strings.updating_category
                        else -> MR.strings.updating_library
                    }
                    snackbarHostState.showSnackbar(context.stringResource(msgRes))
                }
                started
            }

            val showCategoryTabs = (state.showCategoryTabs || !state.searchQuery.isNullOrEmpty()) &&
                state.displayedCategories.isNotEmpty() &&
                (state.displayedCategories.size > 1 || !state.displayedCategories.first().isSystemCategory)

            val pagerState = rememberPagerState(state.coercedActiveCategoryIndex) { state.displayedCategories.size }

            val title = state.getToolbarTitle(
                defaultTitle = stringResource(MR.strings.label_library),
                defaultCategoryTitle = stringResource(MR.strings.label_default),
                page = state.coercedActiveCategoryIndex,
            )
            val currentIsActive by rememberUpdatedState(LocalScrollChromeActive.current)

            Scaffold(
                bottomBar = {
                    LibraryBottomActionMenu(
                        visible = state.selectionMode,
                        onChangeCategoryClicked = viewModel::openChangeCategoryDialog,
                        onMarkAsReadClicked = { viewModel.markReadSelection(true) },
                        onMarkAsUnreadClicked = { viewModel.markReadSelection(false) },
                        onDownloadClicked = viewModel::performDownloadAction
                            .takeIf { state.selectedManga.fastAll { !it.isLocal() } },
                        onDeleteClicked = viewModel::openDeleteMangaDialog,
                        onMigrateClicked = {
                            val selection = state.selection
                            viewModel.clearSelection()
                            navigator.push(MigrationConfigScreen(selection))
                        },
                    )
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            ) { contentPadding ->
                val cachedHeight = if (showCategoryTabs) {
                    cachedLibraryWithTabsHeaderHeightPx
                } else {
                    cachedLibraryNoTabsHeaderHeightPx
                }
                var baseHeaderHeightPx by rememberSaveable(showCategoryTabs) { mutableIntStateOf(cachedHeight) }
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val fallbackHeight = statusBarTop + 76.dp + (if (showCategoryTabs) 48.dp else 0.dp)
                val headerHeight = if (baseHeaderHeightPx > 0) {
                    with(LocalDensity.current) { baseHeaderHeightPx.toDp() }
                } else {
                    fallbackHeight
                }
                val parentChromeState = LocalScrollChromeState.current
                val chromeState = parentChromeState ?: rememberScrollChromeState()
                val isSearching = state.searchQuery != null
                val isChromePinned by rememberUpdatedState(isSearching || state.selectionMode)

                DisposableEffect(chromeState) {
                    val unregister = chromeState.registerPin { currentIsActive() && isChromePinned }
                    onDispose(unregister)
                }

                val swipeNavigationConnection =
                    remember(state.selectionMode, isSearching, pagerState, state.displayedCategories.size) {
                        if (state.selectionMode || isSearching) {
                            null
                        } else {
                            HorizontalSwipeConnection(
                                onSwipeLeft = {
                                    val lastPageIndex = (state.displayedCategories.size - 1).coerceAtLeast(0)
                                    if (pagerState.currentPage >= lastPageIndex) {
                                        scope.launch { HomeScreen.openTab(HomeScreen.Tab.Updates) }
                                    }
                                },
                                onSwipeRight = {
                                    if (pagerState.currentPage <= 0) {
                                        scope.launch { HomeScreen.openTab(HomeScreen.Tab.Browse(toExtensions = true)) }
                                    }
                                },
                            )
                        }
                    }

                LaunchedEffect(pagerState.currentPage) {
                    if (currentIsActive()) {
                        chromeState.reveal()
                        chromeState.notifyBoundaryChanged()
                        HomeScreen.showBottomNav(!state.selectionMode)
                    }
                }

                LaunchedEffect(isSearching, state.selectionMode) {
                    if (currentIsActive()) {
                        chromeState.reveal()
                        chromeState.notifyBoundaryChanged()
                    }
                }

                ProvideCascadeScrollDirection(resetKey = pagerState.currentPage) { cascadeScrollModifier ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (parentChromeState == null) {
                                    Modifier.nestedScroll(chromeState.nestedScrollConnection)
                                } else {
                                    Modifier
                                },
                            )
                            .then(cascadeScrollModifier)
                            .then(
                                if (swipeNavigationConnection != null) {
                                    Modifier.nestedScroll(swipeNavigationConnection)
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        CompositionLocalProvider(
                            LocalScrollChromeState provides chromeState,
                            LocalScrollChromeObserver provides chromeState,
                        ) {
                            when {
                                state.isLoading -> {
                                    LoadingScreen(
                                        Modifier.padding(
                                            PaddingValues(
                                                top = headerHeight,
                                                bottom = contentPadding.calculateBottomPadding(),
                                            ),
                                        ),
                                    )
                                }
                                state.searchQuery.isNullOrEmpty() &&
                                    !state.hasActiveFilters &&
                                    state.isLibraryEmpty -> {
                                    val handler = LocalUriHandler.current
                                    EmptyScreen(
                                        stringRes = MR.strings.information_empty_library,
                                        modifier = Modifier.padding(
                                            PaddingValues(
                                                top = headerHeight,
                                                bottom = contentPadding.calculateBottomPadding(),
                                            ),
                                        ),
                                        actions = listOf(
                                            EmptyScreenAction(
                                                stringRes = MR.strings.getting_started_guide,
                                                icon = MaterialSymbols.AutoMirroredRounded.Help,
                                                onClick = { handler.openUri(GETTING_STARTED_URL) },
                                            ),
                                        ),
                                    )
                                }
                                else -> {
                                    LibraryContent(
                                        categories = state.displayedCategories,
                                        searchQuery = state.searchQuery,
                                        selection = state.selection,
                                        contentPadding = PaddingValues(
                                            top = headerHeight,
                                            bottom = contentPadding.calculateBottomPadding(),
                                        ),
                                        currentPage = state.coercedActiveCategoryIndex,
                                        hasActiveFilters = state.hasActiveFilters,
                                        showPageTabs = showCategoryTabs,
                                        onChangeCurrentPage = viewModel::updateActiveCategoryIndex,
                                        onClickManga = { navigator.push(MangaScreen(it)) },
                                        onContinueReadingClicked = { it: LibraryManga ->
                                            scope.launch {
                                                val chapter = viewModel.getNextUnreadChapter(it.manga)
                                                if (chapter != null) {
                                                    context.startActivity(
                                                        ReaderActivity.newIntent(context, chapter.mangaId, chapter.id),
                                                    )
                                                } else {
                                                    snackbarHostState.showSnackbar(
                                                        context.stringResource(MR.strings.no_next_chapter),
                                                    )
                                                }
                                            }
                                            Unit
                                        }.takeIf { state.showMangaContinueButton },
                                        onToggleSelection = viewModel::toggleSelection,
                                        onToggleRangeSelection = { category, manga ->
                                            viewModel.toggleRangeSelection(category, manga)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onRefresh = { onClickRefresh(state.activeCategory) },
                                        onGlobalSearchClicked = {
                                            navigator.push(GlobalSearchScreen(viewModel.state.value.searchQuery ?: ""))
                                        },
                                        getItemCountForCategory = { state.getItemCountForCategory(it) },
                                        getDisplayMode = { viewModel.getDisplayMode() },
                                        getColumnsForOrientation = { viewModel.getColumnsForOrientation(it) },
                                        getItemsForCategory = { state.getItemsForCategory(it) },
                                        pagerState = pagerState,
                                        filterToken = state.filterToken,
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .zIndex(10f),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            AnimatedVisibility(
                                visible = chromeState.isVisible || isSearching || state.selectionMode,
                                enter = topAppBarEnterTransition,
                                exit = topAppBarExitTransition,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.background)
                                        .onSizeChanged {
                                            if (it.height > 0) {
                                                baseHeaderHeightPx = it.height
                                                if (showCategoryTabs) {
                                                    cachedLibraryWithTabsHeaderHeightPx = it.height
                                                } else {
                                                    cachedLibraryNoTabsHeaderHeightPx = it.height
                                                }
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    LibraryToolbar(
                                        hasActiveFilters = state.hasActiveFilters,
                                        selectedCount = state.selection.size,
                                        title = title,
                                        onClickUnselectAll = viewModel::clearSelection,
                                        onClickSelectAll = viewModel::selectAll,
                                        onClickInvertSelection = viewModel::invertSelection,
                                        onClickFilter = viewModel::showSettingsDialog,
                                        onClickRefresh = { scope.launch { onClickRefresh(state.activeCategory) } },
                                        onClickGlobalUpdate = { scope.launch { onClickRefresh(null) } },
                                        onClickOpenRandomManga = {
                                            scope.launch {
                                                val randomItem = viewModel.getRandomLibraryItemForCurrentCategory()
                                                if (randomItem != null) {
                                                    navigator.push(MangaScreen(randomItem.libraryManga.manga.id))
                                                } else {
                                                    snackbarHostState.showSnackbar(
                                                        context.stringResource(MR.strings.information_no_entries_found),
                                                    )
                                                }
                                            }
                                        },
                                        searchQuery = state.searchQuery,
                                        onSearchQueryChange = viewModel::search,
                                        onClickSettings = null,
                                        scrollBehavior = null,
                                        showBottomDivider = !showCategoryTabs,
                                    )

                                    if (showCategoryTabs) {
                                        LibraryTabs(
                                            categories = state.displayedCategories,
                                            pagerState = pagerState,
                                            getItemCountForCategory = { state.getItemCountForCategory(it) },
                                            onTabItemClick = { scope.launch { pagerState.animateScrollToPage(it) } },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val onDismissRequest = viewModel::closeDialog
            when (val dialog = state.dialog) {
                is LibraryViewModel.Dialog.SettingsSheet -> run {
                    LibrarySettingsDialog(
                        onDismissRequest = onDismissRequest,
                        viewModel = settingsViewModel,
                        category = state.activeCategory,
                    )
                }
                is LibraryViewModel.Dialog.ChangeCategory -> {
                    ChangeCategoryDialog(
                        initialSelection = dialog.initialSelection,
                        onDismissRequest = onDismissRequest,
                        onEditCategories = {
                            viewModel.clearSelection()
                            navigator.push(CategoryScreen())
                        },
                        onConfirm = { include, exclude ->
                            viewModel.clearSelection()
                            viewModel.setMangaCategories(dialog.manga, include, exclude)
                        },
                    )
                }
                is LibraryViewModel.Dialog.DeleteManga -> {
                    DeleteLibraryMangaDialog(
                        containsLocalManga = dialog.manga.any(Manga::isLocal),
                        onDismissRequest = onDismissRequest,
                        onConfirm = { deleteManga, deleteChapter ->
                            viewModel.removeMangas(dialog.manga, deleteManga, deleteChapter)
                            viewModel.clearSelection()
                        },
                    )
                }
                null -> {}
            }

            BackHandler(enabled = state.selectionMode || state.searchQuery != null) {
                when {
                    state.selectionMode -> viewModel.clearSelection()
                    state.searchQuery != null -> viewModel.search(null)
                }
            }

            LaunchedEffect(state.selectionMode, state.dialog) {
                if (currentIsActive()) {
                    HomeScreen.showBottomNav(!state.selectionMode)
                }
            }

            LaunchedEffect(state.isLoading) {
                if (!state.isLoading) {
                    (context as? MainActivity)?.ready = true
                }
            }
            // Lets startup be measured up to the library, not just its loading screen
            ReportDrawnWhen { !state.isLoading }

            LaunchedEffect(Unit) {
                launch { queryEvent.receiveAsFlow().collect(viewModel::search) }
                launch { requestSettingsSheetEvent.receiveAsFlow().collectLatest { viewModel.showSettingsDialog() } }
            }
        }
    }

    // For invoking search from other screen
    private val queryEvent = Channel<String>()
    suspend fun search(query: String) = queryEvent.send(query)

    // For opening settings sheet in LibraryController
    private val requestSettingsSheetEvent = Channel<Unit>()
    private suspend fun requestOpenSettingsSheet() = requestSettingsSheetEvent.send(Unit)
}
