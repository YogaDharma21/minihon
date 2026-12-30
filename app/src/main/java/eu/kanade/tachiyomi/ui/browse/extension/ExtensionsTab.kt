package eu.kanade.tachiyomi.ui.browse.extension

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.ExtensionFilterSheet
import eu.kanade.presentation.browse.ExtensionScreen
import eu.kanade.presentation.browse.FILTER_ALL
import eu.kanade.presentation.browse.buildExtensionFilterChips
import eu.kanade.presentation.browse.components.isHttpWebUrl
import eu.kanade.presentation.browse.consolidateExtensionItems
import eu.kanade.presentation.browse.resolveEffectiveExtensionFilter
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresScreen
import eu.kanade.presentation.util.CascadeSurface
import eu.kanade.presentation.util.LocalCascadeMotionTrigger
import eu.kanade.presentation.util.rememberCascadeMotionTrigger
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.ui.browse.extension.details.ExtensionDetailsScreen
import eu.kanade.tachiyomi.ui.webview.WebViewScreen
import eu.kanade.tachiyomi.util.system.isPackageInstalled
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.Storage
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.active

@Composable
fun extensionsTab(
    extensionsViewModel: ExtensionsViewModel,
): TabContent {
    val navigator = LocalNavigator.currentOrThrow
    val context = LocalContext.current

    val state by extensionsViewModel.state.collectAsStateWithLifecycle()
    val updatesCount by extensionsViewModel.updatesCount.collectAsStateWithLifecycle()
    var privateExtensionToUninstall by remember { mutableStateOf<Extension.Installed?>(null) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }

    val consolidatedItems = remember(state.items) {
        consolidateExtensionItems(state.items)
    }
    val viewFilterChips = remember(consolidatedItems) {
        if (consolidatedItems.isEmpty()) {
            emptyList()
        } else {
            val installedItems = consolidatedItems[ExtensionUiModel.Header.Resource(MR.strings.ext_installed)].orEmpty()
            val notLoadedItems = consolidatedItems[
                ExtensionUiModel.Header.Resource(
                    MR.strings.ext_not_loaded,
                ),
            ].orEmpty()
            val pendingUpdatesCount = installedItems.count { (it.extension as? Extension.Installed)?.hasUpdate == true }
            buildExtensionFilterChips(
                catalogEntries = consolidatedItems,
                updatesCount = pendingUpdatesCount,
                installedCount = installedItems.size,
                notLoadedCount = notLoadedItems.size,
            )
        }
    }
    val effectiveViewFilterId = remember(viewFilterChips, state.selectedFilterId) {
        resolveEffectiveExtensionFilter(
            chips = viewFilterChips,
            selectedFilterId = state.selectedFilterId,
        )
    }
    val hasActiveViewFilter = effectiveViewFilterId != FILTER_ALL

    return TabContent(
        titleRes = MR.strings.label_extensions,
        badgeNumber = updatesCount.takeIf { it > 0 },
        searchEnabled = true,
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.action_filter),
                icon = MaterialSymbols.Rounded.FilterList,
                iconTint = if (hasActiveViewFilter) MaterialTheme.colorScheme.active else null,
                onClick = { showFilterSheet = true },
            ),
            AppBar.OverflowAction(
                title = stringResource(MR.strings.extensionStores),
                icon = MaterialSymbols.Rounded.Storage,
                onClick = { navigator.push(ExtensionStoresScreen()) },
            ),
        ),
        content = { contentPadding, _ ->
            BackHandler(enabled = state.searchQuery != null) {
                extensionsViewModel.search(null)
            }

            CompositionLocalProvider(
                LocalCascadeMotionTrigger provides rememberCascadeMotionTrigger(
                    surface = CascadeSurface.Extensions,
                    key = state.isLoading,
                ),
            ) {
                ExtensionScreen(
                    state = state,
                    contentPadding = contentPadding,
                    searchQuery = state.searchQuery,
                    onLongClickItem = { extension ->
                        when (extension) {
                            is Extension.Available -> extensionsViewModel.installExtension(extension)
                            is Extension.Installed -> {
                                if (context.isPackageInstalled(extension.pkgName)) {
                                    extensionsViewModel.uninstallExtension(extension)
                                } else {
                                    privateExtensionToUninstall = extension
                                }
                            }
                        }
                    },
                    onClickItemCancel = extensionsViewModel::cancelInstallUpdateExtension,
                    onClickUpdateAll = extensionsViewModel::updateAllExtensions,
                    onOpenWebView = { extension ->
                        extension.sources.getOrNull(0)?.takeIf { isHttpWebUrl(it.baseUrl) }?.let {
                            navigator.push(
                                WebViewScreen(
                                    url = it.baseUrl.trim(),
                                    initialTitle = it.name,
                                    sourceId = it.id,
                                ),
                            )
                        }
                    },
                    onOpenSourceWebView = { source ->
                        if (isHttpWebUrl(source.baseUrl)) {
                            navigator.push(
                                WebViewScreen(
                                    url = source.baseUrl.trim(),
                                    initialTitle = source.name,
                                    sourceId = source.id,
                                ),
                            )
                        }
                    },
                    onInstallExtension = extensionsViewModel::installExtension,
                    onOpenExtension = { navigator.push(ExtensionDetailsScreen(it.pkgName)) },
                    onTrustExtension = { extensionsViewModel.trustExtension(it) },
                    onUninstallExtension = { extensionsViewModel.uninstallExtension(it) },
                    onUpdateExtension = extensionsViewModel::updateExtension,
                    onRefresh = extensionsViewModel::findAvailableExtensions,
                    onOpenStores = { navigator.push(ExtensionStoresScreen()) },
                )
            }

            privateExtensionToUninstall?.let { extension ->
                ExtensionUninstallConfirmation(
                    extensionName = extension.name,
                    onClickConfirm = {
                        extensionsViewModel.uninstallExtension(extension)
                    },
                    onDismissRequest = {
                        privateExtensionToUninstall = null
                    },
                )
            }

            if (showFilterSheet) {
                val filterViewModel = metroViewModel<ExtensionFilterViewModel>()
                val filterState by filterViewModel.state.collectAsStateWithLifecycle()
                ExtensionFilterSheet(
                    state = filterState,
                    viewFilterChips = viewFilterChips,
                    selectedViewFilterId = effectiveViewFilterId,
                    hasActiveViewFilter = hasActiveViewFilter,
                    onSelectViewFilter = { extensionsViewModel.setViewFilter(it.id) },
                    onResetViewFilter = extensionsViewModel::resetViewFilter,
                    onClickToggle = filterViewModel::toggle,
                    onKeepEnglishOnly = filterViewModel::keepEnglishOnly,
                    onDismissRequest = { showFilterSheet = false },
                )
            }
        },
    )
}

@Composable
private fun ExtensionUninstallConfirmation(
    extensionName: String,
    onClickConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    AlertDialog(
        title = {
            Text(text = stringResource(MR.strings.ext_confirm_remove))
        },
        text = {
            Text(text = stringResource(MR.strings.remove_private_extension_message, extensionName))
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onClickConfirm()
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(MR.strings.ext_remove))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        onDismissRequest = onDismissRequest,
    )
}
