package eu.kanade.tachiyomi.ui.browse.source

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.SourceOptionsDialog
import eu.kanade.presentation.browse.SourcesScreen
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresScreen
import eu.kanade.presentation.util.CascadeSurface
import eu.kanade.presentation.util.LocalCascadeMotionTrigger
import eu.kanade.presentation.util.rememberCascadeMotionTrigger
import eu.kanade.tachiyomi.ui.browse.migration.sources.MigrateSourceScreen
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceSheetHost
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.GlobalSearchScreen
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.Storage
import mihon.icons.materialsymbols.rounded.SwapCalls
import mihon.icons.materialsymbols.rounded.TravelExplore
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun Screen.sourcesTab(): TabContent {
    val navigator = LocalNavigator.currentOrThrow
    val viewModel = metroViewModel<SourcesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    return TabContent(
        titleRes = MR.strings.label_sources,
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.action_global_search),
                icon = MaterialSymbols.Rounded.TravelExplore,
                onClick = { navigator.push(GlobalSearchScreen()) },
            ),
            AppBar.Action(
                title = stringResource(MR.strings.action_filter),
                icon = MaterialSymbols.Rounded.FilterList,
                onClick = { navigator.push(SourcesFilterScreen()) },
            ),
            AppBar.Action(
                title = stringResource(MR.strings.label_migration),
                icon = MaterialSymbols.Rounded.SwapCalls,
                onClick = { navigator.push(MigrateSourceScreen) },
            ),
            AppBar.Action(
                title = stringResource(MR.strings.extensionStores),
                icon = MaterialSymbols.Rounded.Storage,
                onClick = { navigator.push(ExtensionStoresScreen()) },
            ),
        ),
        content = { contentPadding, snackbarHostState ->
            CompositionLocalProvider(
                LocalCascadeMotionTrigger provides rememberCascadeMotionTrigger(CascadeSurface.Sources),
            ) {
                SourcesScreen(
                    state = state,
                    contentPadding = contentPadding,
                    onClickItem = { source, listing ->
                        viewModel.openBrowseSheet(source, listing.query)
                    },
                    onClickPin = viewModel::togglePin,
                    onLongClickItem = viewModel::showSourceDialog,
                )

                state.dialog?.let { dialog ->
                    val source = dialog.source
                    SourceOptionsDialog(
                        source = source,
                        onClickPopular = {
                            viewModel.closeDialog()
                            viewModel.openBrowseSheet(source, Listing.Popular.query)
                        },
                        onClickLatest = if (source.supportsLatest) {
                            {
                                viewModel.closeDialog()
                                viewModel.openBrowseSheet(source, Listing.Latest.query)
                            }
                        } else {
                            null
                        },
                        onClickPin = {
                            viewModel.togglePin(source)
                            viewModel.closeDialog()
                        },
                        onClickDisable = {
                            viewModel.toggleSource(source)
                            viewModel.closeDialog()
                        },
                        onDismiss = viewModel::closeDialog,
                    )
                }

                state.activeSheet?.let { sheetTarget ->
                    BrowseSourceSheetHost(
                        target = sheetTarget,
                        sheetViewModelStoreOwner = viewModel.sheetViewModelStoreOwner,
                        onDismissRequest = viewModel::closeBrowseSheet,
                    )
                }

                val internalErrString = stringResource(MR.strings.internal_error)
                LaunchedEffect(Unit) {
                    viewModel.events.collectLatest { event ->
                        when (event) {
                            SourcesViewModel.Event.FailedFetchingSources -> {
                                launch { snackbarHostState.showSnackbar(internalErrString) }
                            }
                        }
                    }
                }
            }
        },
    )
}
