package eu.kanade.tachiyomi.ui.browse.source.browse

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.presentation.browse.components.BrowseSourceSheet
import eu.kanade.presentation.browse.components.RemoveMangaDialog
import eu.kanade.presentation.browse.components.hasActiveSourceFilters
import eu.kanade.presentation.browse.components.resolveClearSearchListing
import eu.kanade.presentation.category.components.ChangeCategoryDialog
import eu.kanade.presentation.manga.DuplicateMangaDialog
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.browse.extension.details.SourcePreferencesScreen
import eu.kanade.tachiyomi.ui.browse.source.SourcesViewModel
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import eu.kanade.tachiyomi.ui.category.CategoryScreen
import eu.kanade.tachiyomi.ui.home.HomeScreen
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.ui.webview.WebViewScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mihon.feature.migration.dialog.MigrateMangaDialog
import mihon.presentation.core.util.collectAsLazyPagingItems
import tachiyomi.core.common.Constants
import tachiyomi.source.local.LocalSource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Screen.BrowseSourceSheetHost(
    target: SourcesViewModel.BrowseSheetTarget,
    sheetViewModelStoreOwner: ViewModelStoreOwner,
    onDismissRequest: () -> Unit,
) {
    val navigator = LocalNavigator.currentOrThrow
    val tabNavigator = LocalTabNavigator.current
    val isHostActive = navigator.lastItem is HomeScreen && tabNavigator.current == BrowseTab
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    val configuration = LocalConfiguration.current

    key(target.source.id, target.listingQuery) {
        // Scope BrowseSourceViewModel to SourcesViewModel's sheet store so state survives child screen pushes.
        CompositionLocalProvider(
            LocalViewModelStoreOwner provides sheetViewModelStoreOwner,
        ) {
            val browseViewModel =
                assistedMetroViewModel<BrowseSourceViewModel, BrowseSourceViewModel.Factory> {
                    create(sourceId = target.source.id, listingQuery = target.listingQuery)
                }
            val state by browseViewModel.state.collectAsStateWithLifecycle()
            val source = state.source
            val defaultFilters = remember(source?.id) { source?.getFilterList().orEmpty() }
            var hasAppliedFilters by rememberSaveable(target.source.id, target.listingQuery) {
                mutableStateOf(false)
            }
            val snackbarHostState = remember { SnackbarHostState() }
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val mangaList = if (source != null) {
                browseViewModel.mangaPagerFlowFlow.collectAsLazyPagingItems()
            } else {
                null
            }

            if (!isHostActive) {
                return@CompositionLocalProvider
            }

            val onWebViewClick = f@{
                val httpSource = source as? HttpSource ?: return@f
                navigator.push(
                    WebViewScreen(
                        url = httpSource.getHomeUrl(),
                        initialTitle = httpSource.name,
                        sourceId = httpSource.id,
                    ),
                )
            }

            BrowseSourceSheet(
                source = source,
                listing = state.listing,
                toolbarQuery = state.toolbarQuery,
                filters = state.filters,
                mangaList = mangaList,
                columns = browseViewModel.getColumnsPreference(configuration.orientation),
                snackbarHostState = snackbarHostState,
                onDismissRequest = onDismissRequest,
                onSearchQueryChange = browseViewModel::setToolbarQuery,
                onSearch = { query ->
                    browseViewModel.search(query = query)
                },
                onClearSearch = {
                    if (state.listing is Listing.Search) {
                        if (hasAppliedFilters) {
                            val nextListing = resolveClearSearchListing(
                                filters = state.filters,
                                defaults = defaultFilters,
                            )
                            hasAppliedFilters = nextListing is Listing.Search
                            browseViewModel.setListing(nextListing)
                        } else {
                            browseViewModel.resetFilters()
                            browseViewModel.setListing(Listing.Popular)
                        }
                    } else {
                        browseViewModel.setToolbarQuery(null)
                    }
                },
                onSelectListing = { listing ->
                    hasAppliedFilters = false
                    browseViewModel.resetFilters()
                    browseViewModel.setListing(listing)
                },
                onOpenFilter = browseViewModel::openFilterSheet,
                onMangaClick = { navigator.push(MangaScreen(it.id, true)) },
                onMangaLongClick = { manga ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch(Dispatchers.IO) {
                        val duplicates = browseViewModel.getDuplicateLibraryManga(manga)
                        when {
                            manga.favorite -> browseViewModel.setDialog(BrowseSourceViewModel.Dialog.RemoveManga(manga))
                            duplicates.isNotEmpty() -> browseViewModel.setDialog(
                                BrowseSourceViewModel.Dialog.AddDuplicateManga(manga, duplicates),
                            )
                            else -> browseViewModel.addFavorite(manga)
                        }
                    }
                },
                onWebViewClick = onWebViewClick,
                onSettingsClick = { navigator.push(SourcePreferencesScreen(target.source.id)) },
                onHelpClick = { uriHandler.openUri(Constants.URL_HELP) },
                onLocalSourceHelpClick = { uriHandler.openUri(LocalSource.HELP_URL) },
                defaultFilters = defaultFilters,
                hasActiveFilters = hasAppliedFilters,
                sheetState = sheetState,
            )

            val onDismissDialog = { browseViewModel.setDialog(null) }
            when (val dialog = state.dialog) {
                is BrowseSourceViewModel.Dialog.Filter -> {
                    SourceFilterDialog(
                        onDismissRequest = onDismissDialog,
                        filters = state.filters,
                        onReset = browseViewModel::resetFilters,
                        onFilter = {
                            hasAppliedFilters = hasActiveSourceFilters(state.filters, defaultFilters)
                            browseViewModel.search(filters = state.filters)
                        },
                        onUpdate = browseViewModel::setFilters,
                    )
                }
                is BrowseSourceViewModel.Dialog.AddDuplicateManga -> {
                    DuplicateMangaDialog(
                        duplicates = dialog.duplicates,
                        onDismissRequest = onDismissDialog,
                        onConfirm = { browseViewModel.addFavorite(dialog.manga) },
                        onOpenManga = { navigator.push(MangaScreen(it.id)) },
                        onMigrate = {
                            browseViewModel.setDialog(BrowseSourceViewModel.Dialog.Migrate(dialog.manga, it))
                        },
                    )
                }
                is BrowseSourceViewModel.Dialog.Migrate -> {
                    MigrateMangaDialog(
                        current = dialog.current,
                        target = dialog.target,
                        // Initiated from the context of [dialog.target] so we show [dialog.current].
                        onClickTitle = { navigator.push(MangaScreen(dialog.current.id)) },
                        onDismissRequest = onDismissDialog,
                    )
                }
                is BrowseSourceViewModel.Dialog.RemoveManga -> {
                    RemoveMangaDialog(
                        onDismissRequest = onDismissDialog,
                        onConfirm = { browseViewModel.changeMangaFavorite(dialog.manga) },
                        mangaToRemove = dialog.manga,
                    )
                }
                is BrowseSourceViewModel.Dialog.ChangeMangaCategory -> {
                    ChangeCategoryDialog(
                        initialSelection = dialog.initialSelection,
                        onDismissRequest = onDismissDialog,
                        onEditCategories = { navigator.push(CategoryScreen()) },
                        onConfirm = { include, _ ->
                            browseViewModel.changeMangaFavorite(dialog.manga)
                            browseViewModel.moveMangaToCategories(dialog.manga, include)
                        },
                    )
                }
                null -> {}
            }
        }
    }
}
