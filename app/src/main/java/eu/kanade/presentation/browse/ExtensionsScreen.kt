package eu.kanade.presentation.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.browse.components.BentoFilterChip
import eu.kanade.presentation.browse.components.BrowseSkeletonScreen
import eu.kanade.presentation.browse.components.ExtensionIcon
import eu.kanade.presentation.browse.components.formatVersionTag
import eu.kanade.presentation.browse.components.isHttpWebUrl
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.WarningBanner
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresScreen
import eu.kanade.presentation.util.ProvideCascadeScrollDirection
import eu.kanade.presentation.util.cascadeItemMotion
import eu.kanade.presentation.util.rememberRequestPackageInstallsPermissionState
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.InstallStep
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.browse.extension.ExtensionUiModel
import eu.kanade.tachiyomi.ui.browse.extension.ExtensionsViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.launchRequestPackageInstallsPermission
import mihon.domain.extension.model.ContentWarning
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Block
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Storage
import mihon.icons.materialsymbols.roundedfilled.Warning
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.plus

@Composable
fun ExtensionScreen(
    state: ExtensionsViewModel.State,
    contentPadding: PaddingValues,
    searchQuery: String?,
    onLongClickItem: (Extension) -> Unit,
    onClickItemCancel: (Extension) -> Unit,
    onOpenWebView: (Extension.Available) -> Unit,
    onInstallExtension: (Extension.Available) -> Unit,
    onUninstallExtension: (Extension.Installed) -> Unit,
    onUpdateExtension: (Extension.Installed) -> Unit,
    onTrustExtension: (Extension.NotLoaded) -> Unit,
    onOpenExtension: (Extension.Loaded) -> Unit,
    onClickUpdateAll: () -> Unit,
    onRefresh: () -> Unit,
    navigator: Navigator = LocalNavigator.currentOrThrow,
    onOpenStores: () -> Unit = { navigator.push(ExtensionStoresScreen()) },
    onOpenSourceWebView: ((Extension.Available.Source) -> Unit)? = null,
) {
    PullRefresh(
        refreshing = state.isRefreshing,
        onRefresh = onRefresh,
        enabled = !state.isLoading,
    ) {
        when {
            state.isLoading -> BrowseSkeletonScreen(modifier = Modifier.padding(contentPadding))
            state.isEmpty -> {
                val msg = if (!searchQuery.isNullOrEmpty()) {
                    MR.strings.no_results_found
                } else {
                    MR.strings.empty_screen
                }
                EmptyScreen(
                    stringRes = msg,
                    modifier = Modifier.padding(contentPadding),
                    actions = listOf(
                        EmptyScreenAction(
                            stringRes = MR.strings.extensionStores,
                            icon = MaterialSymbols.Rounded.Storage,
                            onClick = onOpenStores,
                        ),
                    ),
                )
            }
            else -> {
                ExtensionContent(
                    state = state,
                    contentPadding = contentPadding,
                    onLongClickItem = onLongClickItem,
                    onClickItemCancel = onClickItemCancel,
                    onOpenWebView = onOpenWebView,
                    onOpenSourceWebView = onOpenSourceWebView,
                    onInstallExtension = onInstallExtension,
                    onUninstallExtension = onUninstallExtension,
                    onUpdateExtension = onUpdateExtension,
                    onTrustExtension = onTrustExtension,
                    onOpenExtension = onOpenExtension,
                    onClickUpdateAll = onClickUpdateAll,
                )
            }
        }
    }
}

@Composable
private fun ExtensionContent(
    state: ExtensionsViewModel.State,
    contentPadding: PaddingValues,
    onLongClickItem: (Extension) -> Unit,
    onClickItemCancel: (Extension) -> Unit,
    onOpenWebView: (Extension.Available) -> Unit,
    onOpenSourceWebView: ((Extension.Available.Source) -> Unit)?,
    onInstallExtension: (Extension.Available) -> Unit,
    onUninstallExtension: (Extension.Installed) -> Unit,
    onUpdateExtension: (Extension.Installed) -> Unit,
    onTrustExtension: (Extension.NotLoaded) -> Unit,
    onOpenExtension: (Extension.Loaded) -> Unit,
    onClickUpdateAll: () -> Unit,
) {
    val context = LocalContext.current
    var selectedPkgName by remember { mutableStateOf<String?>(null) }
    val installGranted = rememberRequestPackageInstallsPermissionState(initialValue = true)

    val consolidatedItems = remember(state.items) {
        consolidateExtensionItems(state.items)
    }

    val installedItems = remember(consolidatedItems) {
        consolidatedItems[ExtensionUiModel.Header.Resource(MR.strings.ext_installed)].orEmpty()
    }
    val notLoadedItems = remember(consolidatedItems) {
        consolidatedItems[ExtensionUiModel.Header.Resource(MR.strings.ext_not_loaded)].orEmpty()
    }
    val updateItems = remember(installedItems) {
        installedItems.filter { (it.extension as? Extension.Installed)?.hasUpdate == true }
    }
    val allItems = remember(consolidatedItems) {
        consolidatedItems.values.flatten()
    }

    val filterChips = remember(consolidatedItems, updateItems.size, installedItems.size, notLoadedItems.size) {
        buildExtensionFilterChips(
            catalogEntries = consolidatedItems,
            updatesCount = updateItems.size,
            installedCount = installedItems.size,
            notLoadedCount = notLoadedItems.size,
        )
    }

    val effectiveFilterId = remember(filterChips, state.selectedFilterId) {
        resolveEffectiveExtensionFilter(
            chips = filterChips,
            selectedFilterId = state.selectedFilterId,
        )
    }

    val displayedEntries = remember(
        consolidatedItems,
        effectiveFilterId,
        updateItems,
        installedItems,
        notLoadedItems,
    ) {
        filterCatalogEntries(
            catalogEntries = consolidatedItems,
            selectedFilterId = effectiveFilterId,
            updateItems = updateItems,
            installedItems = installedItems,
            notLoadedItems = notLoadedItems,
        )
    }

    val totalCatalogItemsCount = remember(displayedEntries) {
        displayedEntries.values.sumOf { it.size }
    }

    val extensionListState = rememberLazyListState()
    var streamingVisibleCount by remember(effectiveFilterId, totalCatalogItemsCount) {
        mutableIntStateOf(EXTENSION_STREAM_INITIAL_BATCH)
    }

    var previousFilterId by remember { mutableStateOf(effectiveFilterId) }
    LaunchedEffect(effectiveFilterId) {
        if (previousFilterId != effectiveFilterId) {
            previousFilterId = effectiveFilterId
            extensionListState.scrollToItem(0)
        }
    }

    LaunchedEffect(extensionListState, effectiveFilterId, totalCatalogItemsCount) {
        snapshotFlow {
            val layoutInfo = extensionListState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total to lastVisible
        }.collect { (total, lastVisible) ->
            if (streamingVisibleCount < totalCatalogItemsCount &&
                lastVisible >= total - EXTENSION_STREAM_PREFETCH_DISTANCE
            ) {
                streamingVisibleCount =
                    (streamingVisibleCount + EXTENSION_STREAM_BATCH_SIZE).coerceAtMost(totalCatalogItemsCount)
            }
        }
    }

    val streamedEntries = remember(displayedEntries, streamingVisibleCount, totalCatalogItemsCount) {
        if (totalCatalogItemsCount <= EXTENSION_STREAM_INITIAL_BATCH) {
            displayedEntries
        } else {
            var remaining = streamingVisibleCount
            buildMap {
                for ((header, items) in displayedEntries) {
                    if (remaining <= 0) break
                    val takeCount = items.size.coerceAtMost(remaining)
                    put(header, items.take(takeCount))
                    remaining -= takeCount
                }
            }
        }
    }

    val liveSelectedItem = remember(allItems, selectedPkgName) {
        resolveLiveExtensionItem(allItems, selectedPkgName)
    }
    LaunchedEffect(selectedPkgName, liveSelectedItem) {
        if (selectedPkgName != null && liveSelectedItem == null) {
            selectedPkgName = null
        }
    }

    ProvideCascadeScrollDirection { cascadeScrollModifier ->
        FastScrollLazyColumn(
            modifier = cascadeScrollModifier,
            state = extensionListState,
            contentPadding = contentPadding + PaddingValues(bottom = 96.dp),
            hasPendingItems = { streamingVisibleCount < totalCatalogItemsCount },
        ) {
            if (!installGranted && state.installer?.requiresSystemPermission == true) {
                item(
                    contentType = "warning-banner",
                    key = "extension-permissions-warning",
                ) {
                    WarningBanner(
                        textRes = MR.strings.ext_permission_install_apps_warning,
                        modifier = Modifier.clickable {
                            context.launchRequestPackageInstallsPermission()
                        },
                    )
                }
            }

            streamedEntries.forEach { (header, items) ->
                val headerKey = header.stableKey()
                val isInstalledSection = header is ExtensionUiModel.Header.Resource &&
                    header.textRes == MR.strings.ext_installed
                item(
                    contentType = "header",
                    key = "extensionHeader-$headerKey",
                ) {
                    val title = when (header) {
                        is ExtensionUiModel.Header.Resource -> stringResource(header.textRes)
                        is ExtensionUiModel.Header.Text -> header.text
                    }
                    ExtensionHeader(
                        text = title,
                        action = {
                            if (isInstalledSection && updateItems.isNotEmpty()) {
                                Text(
                                    text = "Update ${updateItems.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        fontFeatureSettings = "tnum",
                                        textDecoration = TextDecoration.Underline,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .clickable(onClick = onClickUpdateAll)
                                        .padding(vertical = 2.dp),
                                )
                            }
                        },
                    )
                }

                itemsIndexed(
                    items = items,
                    contentType = { _, _ -> "extension-row" },
                    key = { _, item -> "ext-row-$headerKey-${item.extension.key()}" },
                ) { index, item ->
                    val extension = item.extension
                    val hasUpdate = (extension as? Extension.Installed)?.hasUpdate == true
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .cascadeItemMotion(index = index),
                    ) {
                        ExtensionRow(
                            item = item,
                            hasUpdate = hasUpdate,
                            onClickRow = { selectedPkgName = it.pkgName },
                            onLongClickItem = onLongClickItem,
                            onInstallExtension = onInstallExtension,
                            onUpdateExtension = onUpdateExtension,
                            onClickItemCancel = onClickItemCancel,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.borderHairline,
                        )
                    }
                }
            }
        }
    }

    if (liveSelectedItem != null) {
        val dismiss = { selectedPkgName = null }
        AdaptiveSheet(onDismissRequest = dismiss) {
            ExtensionDetailsSheet(
                item = liveSelectedItem,
                onDismiss = dismiss,
                onInstallExtension = onInstallExtension,
                onUpdateExtension = onUpdateExtension,
                onUninstallExtension = {
                    onUninstallExtension(it)
                    dismiss()
                },
                onTrustExtension = onTrustExtension,
                onOpenExtension = {
                    onOpenExtension(it)
                    dismiss()
                },
                onClickItemCancel = onClickItemCancel,
                onOpenWebView = onOpenWebView,
                onOpenSourceWebView = onOpenSourceWebView,
            )
        }
    }
}

internal fun Extension.key(): String = when (this) {
    is Extension.Available -> "$pkgName-$apkUrl"
    else -> "$pkgName-$versionCode"
}

private fun ExtensionUiModel.Header.stableKey(): String = when (this) {
    is ExtensionUiModel.Header.Resource -> "res-${textRes.resourceId}"
    is ExtensionUiModel.Header.Text -> "text-$text"
}

internal fun formatInstalledEnginesHeader(count: Int): String = "Installed Engines ($count)"

internal fun formatRepoProvenance(badgeLabel: String?, storeName: String?): String {
    return badgeLabel?.ifBlank { storeName } ?: storeName ?: "Official"
}

internal fun formatExtensionVersion(rawVersion: String?): String? = formatVersionTag(rawVersion)

internal fun formatExtensionLanguage(lang: String?, localizedFallback: String? = null): String? {
    return when {
        lang.isNullOrBlank() -> null
        lang.equals("all", ignoreCase = true) -> "Multi"
        lang.length <= 3 -> lang.uppercase()
        else -> localizedFallback
    }
}

internal fun resolveExtensionLangLabel(
    extension: Extension,
    localizedFallbackResolver: (String) -> String? = { null },
): String? {
    val extLang = extension.lang
    return formatExtensionLanguage(
        lang = extLang,
        localizedFallback = if (extLang != null && extLang.length > 3 &&
            !extLang.equals("all", ignoreCase = true)
        ) {
            localizedFallbackResolver(extLang)
        } else {
            null
        },
    )
}

internal fun formatExtensionSublabel(
    notLoadedReasonLabel: String?,
    sourceCount: Int,
    primarySourceHost: String?,
    langLabel: String?,
): String? {
    if (!notLoadedReasonLabel.isNullOrBlank()) {
        return notLoadedReasonLabel
    }
    if (sourceCount > 1) {
        return if (!langLabel.isNullOrBlank()) {
            "$sourceCount sources · $langLabel"
        } else {
            "$sourceCount sources"
        }
    }
    return listOfNotNull(
        primarySourceHost?.takeIf { it.isNotBlank() },
        langLabel?.takeIf { it.isNotBlank() },
    ).joinToString(" · ").takeIf { it.isNotBlank() }
}

internal fun formatUpdatesReadyBanner(count: Int): String {
    return if (count == 1) "1 update ready" else "$count updates ready"
}

internal fun resolveLiveExtensionItem(
    items: List<ExtensionUiModel.Item>,
    selectedPkgName: String?,
): ExtensionUiModel.Item? {
    if (selectedPkgName.isNullOrBlank()) return null
    items.firstOrNull { it.extension.pkgName == selectedPkgName }?.let { return it }
    return items.firstOrNull { item ->
        val ext = item.extension
        ext is Extension.Installed &&
            selectedPkgName.startsWith("${ext.pkgName}-") &&
            selectedPkgName.removePrefix("${ext.pkgName}-").toLongOrNull() != null
    }
}

@Composable
private fun ExtensionRow(
    item: ExtensionUiModel.Item,
    hasUpdate: Boolean,
    onClickRow: (Extension) -> Unit,
    onLongClickItem: (Extension) -> Unit,
    onInstallExtension: (Extension.Available) -> Unit,
    onUpdateExtension: (Extension.Installed) -> Unit,
    onClickItemCancel: (Extension) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (extension, installStep) = item
    val rawVersion = extension.versionName.removePrefix("v").removePrefix("V")
    val notLoadedReason = (extension as? Extension.NotLoaded)?.reason?.shortLabel()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onClickRow(extension) },
                onLongClick = { onLongClickItem(extension) },
            )
            .padding(horizontal = 20.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = extension.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                if (extension.contentWarning == ContentWarning.NSFW) {
                    Text(
                        text = "18+",
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.crimson,
                    )
                }
            }
            if (!notLoadedReason.isNullOrBlank()) {
                Text(
                    text = notLoadedReason,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                    ),
                    color = MaterialTheme.colorScheme.crimson,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (rawVersion.isNotBlank()) {
                Text(
                    text = rawVersion,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.subtle,
                )
            }

            when {
                !installStep.isCompleted() -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onClickItemCancel(extension) },
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.5.dp,
                            color = MaterialTheme.colorScheme.amber,
                        )
                        Text(
                            text = stringResource(MR.strings.action_cancel),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                textDecoration = TextDecoration.Underline,
                            ),
                            color = MaterialTheme.colorScheme.subtle,
                        )
                    }
                }
                installStep == InstallStep.Error -> {
                    Text(
                        text = stringResource(MR.strings.action_retry),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            textDecoration = TextDecoration.Underline,
                        ),
                        color = MaterialTheme.colorScheme.crimson,
                        modifier = Modifier.clickable {
                            when (extension) {
                                is Extension.Available -> onInstallExtension(extension)
                                is Extension.Installed -> onUpdateExtension(extension)
                            }
                        },
                    )
                }
                hasUpdate && extension is Extension.Installed -> {
                    Text(
                        text = stringResource(MR.strings.ext_update),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            textDecoration = TextDecoration.Underline,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable { onUpdateExtension(extension) },
                    )
                }
                extension is Extension.NotLoaded -> {
                    val label = if (extension.reason is Extension.NotLoaded.Reason.Untrusted) {
                        stringResource(MR.strings.ext_trust)
                    } else {
                        stringResource(MR.strings.ext_not_loaded_details)
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            textDecoration = TextDecoration.Underline,
                        ),
                        color = MaterialTheme.colorScheme.crimson,
                        modifier = Modifier.clickable { onClickRow(extension) },
                    )
                }
                extension is Extension.Available -> {
                    Text(
                        text = stringResource(MR.strings.ext_install),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            textDecoration = TextDecoration.Underline,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable { onInstallExtension(extension) },
                    )
                }
            }
        }
    }
}

internal const val FILTER_ALL = "all"
internal const val FILTER_INSTALLED = "installed"
internal const val FILTER_ATTENTION = "attention"
internal const val FILTER_UPDATES = "updates"
internal const val FILTER_NSFW = "18+"

private const val EXTENSION_STREAM_INITIAL_BATCH = 25
private const val EXTENSION_STREAM_BATCH_SIZE = 20
private const val EXTENSION_STREAM_PREFETCH_DISTANCE = 8

internal fun consolidateExtensionItems(
    items: Map<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>,
): Map<ExtensionUiModel.Header, List<ExtensionUiModel.Item>> {
    return buildMap {
        val updates = items.entries.find { (h, _) ->
            h is ExtensionUiModel.Header.Resource && h.textRes == MR.strings.ext_updates_pending
        }?.value.orEmpty()
        val loaded = items.entries.find { (h, _) ->
            h is ExtensionUiModel.Header.Resource && h.textRes == MR.strings.ext_installed
        }?.value.orEmpty()

        val allInstalled = (updates + loaded)
            .distinctBy { it.extension.pkgName }
            .sortedWith(
                compareByDescending<ExtensionUiModel.Item> {
                    (it.extension as? Extension.Installed)?.hasUpdate == true
                }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.extension.name },
            )

        if (allInstalled.isNotEmpty()) {
            put(ExtensionUiModel.Header.Resource(MR.strings.ext_installed), allInstalled)
        }

        items.forEach { (header, headerItems) ->
            if (header is ExtensionUiModel.Header.Resource &&
                (header.textRes == MR.strings.ext_installed || header.textRes == MR.strings.ext_updates_pending)
            ) {
                // Handled in allInstalled
            } else {
                put(header, headerItems)
            }
        }
    }
}

internal fun resolveEffectiveExtensionFilter(
    chips: List<BentoFilterChip>,
    selectedFilterId: String,
): String {
    return if (chips.any { it.id == selectedFilterId }) selectedFilterId else FILTER_ALL
}

internal fun extensionSourceDotCount(sourceCount: Int): Int {
    return if (sourceCount <= 1) 0 else sourceCount.coerceAtMost(5)
}

internal fun buildExtensionFilterChips(
    catalogEntries: Map<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>,
    updatesCount: Int = 0,
    installedCount: Int = 0,
    notLoadedCount: Int = 0,
): List<BentoFilterChip> {
    val allCatalogItems = catalogEntries.values.flatten()
    val allAvailable = allCatalogItems.filter { it.extension is Extension.Available }
    val totalCount = allAvailable.size + installedCount + notLoadedCount

    val chips = mutableListOf<BentoFilterChip>()

    chips.add(
        BentoFilterChip(
            id = FILTER_ALL,
            label = "All ($totalCount)",
            count = totalCount,
            leadingIcon = MaterialSymbols.Rounded.DoneAll,
        ),
    )

    if (installedCount > 0) {
        chips.add(
            BentoFilterChip(
                id = FILTER_INSTALLED,
                label = "Installed ($installedCount)",
                count = installedCount,
                leadingIcon = MaterialSymbols.Rounded.Check,
            ),
        )
    }

    val attentionCount = updatesCount + notLoadedCount
    if (attentionCount > 0) {
        chips.add(
            BentoFilterChip(
                id = FILTER_ATTENTION,
                label = "Attention ($attentionCount)",
                count = attentionCount,
                leadingIcon = MaterialSymbols.RoundedFilled.Warning,
            ),
        )
    }

    catalogEntries.forEach { (header, items) ->
        if (header is ExtensionUiModel.Header.Text && items.isNotEmpty()) {
            val firstLang = items.firstOrNull()?.extension?.lang
            val isMulti = firstLang.equals("all", ignoreCase = true) ||
                header.text.contains("multi", ignoreCase = true) ||
                header.text.equals("all", ignoreCase = true)
            val displayName = if (isMulti) "Multi" else header.text
            val id = if (isMulti) "lang-multi" else "lang-${firstLang ?: header.text}"
            chips.add(
                BentoFilterChip(
                    id = id,
                    label = "$displayName (${items.size})",
                    count = items.size,
                    leadingIcon = MaterialSymbols.Rounded.Public,
                ),
            )
        }
    }

    val nsfwCount = allCatalogItems.count { it.extension.contentWarning == ContentWarning.NSFW }
    if (nsfwCount > 0) {
        chips.add(
            BentoFilterChip(
                id = FILTER_NSFW,
                label = "18+ ($nsfwCount)",
                count = nsfwCount,
                leadingIcon = MaterialSymbols.Rounded.Block,
            ),
        )
    }

    return chips.distinctBy { it.id }
}

internal fun filterCatalogEntries(
    catalogEntries: Map<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>,
    selectedFilterId: String,
    updateItems: List<ExtensionUiModel.Item> = emptyList(),
    installedItems: List<ExtensionUiModel.Item> = emptyList(),
    notLoadedItems: List<ExtensionUiModel.Item> = emptyList(),
): Map<ExtensionUiModel.Header, List<ExtensionUiModel.Item>> {
    return when (selectedFilterId) {
        FILTER_ALL -> catalogEntries
        FILTER_INSTALLED -> {
            if (installedItems.isNotEmpty()) {
                mapOf(ExtensionUiModel.Header.Resource(MR.strings.ext_installed) to installedItems)
            } else {
                emptyMap()
            }
        }
        FILTER_ATTENTION -> {
            val resolvedNotLoaded = notLoadedItems.ifEmpty {
                catalogEntries.values.flatten().filter { it.extension is Extension.NotLoaded }
            }
            buildMap {
                if (updateItems.isNotEmpty()) {
                    put(ExtensionUiModel.Header.Resource(MR.strings.ext_updates_pending), updateItems)
                }
                if (resolvedNotLoaded.isNotEmpty()) {
                    put(ExtensionUiModel.Header.Resource(MR.strings.ext_not_loaded), resolvedNotLoaded)
                }
            }
        }
        FILTER_UPDATES -> {
            if (updateItems.isNotEmpty()) {
                mapOf(ExtensionUiModel.Header.Resource(MR.strings.ext_updates_pending) to updateItems)
            } else {
                emptyMap()
            }
        }
        FILTER_NSFW -> {
            buildMap {
                catalogEntries.forEach { (header, items) ->
                    val nsfwItems = items.filter { it.extension.contentWarning == ContentWarning.NSFW }
                    if (nsfwItems.isNotEmpty()) {
                        put(header, nsfwItems)
                    }
                }
            }
        }
        else -> {
            catalogEntries.filter { (header, items) ->
                if (header is ExtensionUiModel.Header.Text && items.isNotEmpty()) {
                    val firstLang = items.firstOrNull()?.extension?.lang
                    val isMulti = firstLang.equals("all", ignoreCase = true) ||
                        header.text.contains("multi", ignoreCase = true) ||
                        header.text.equals("all", ignoreCase = true)
                    val id = if (isMulti) "lang-multi" else "lang-${firstLang ?: header.text}"
                    id == selectedFilterId
                } else {
                    false
                }
            }
        }
    }
}

@Composable
private fun ExtensionDetailsSheet(
    item: ExtensionUiModel.Item,
    onDismiss: () -> Unit,
    onInstallExtension: (Extension.Available) -> Unit,
    onUpdateExtension: (Extension.Installed) -> Unit,
    onUninstallExtension: (Extension.Installed) -> Unit,
    onTrustExtension: (Extension.NotLoaded) -> Unit,
    onOpenExtension: (Extension.Loaded) -> Unit,
    onClickItemCancel: (Extension) -> Unit,
    onOpenWebView: (Extension.Available) -> Unit,
    onOpenSourceWebView: ((Extension.Available.Source) -> Unit)?,
) {
    val (extension, installStep) = item
    val context = LocalContext.current
    val store = when (extension) {
        is Extension.Available -> extension.store
        is Extension.Installed -> extension.store
    }
    val repoProvenance = formatRepoProvenance(store?.badgeLabel, store?.name)
    val versionTag = formatExtensionVersion(extension.versionName)
    val langLabel = resolveExtensionLangLabel(extension) { LocaleHelper.getSourceDisplayName(it, context) }
    val hasUpdate = (extension as? Extension.Installed)?.hasUpdate == true
    val activeInstallStepLabel = if (!installStep.isCompleted()) {
        when (installStep) {
            InstallStep.Pending -> stringResource(MR.strings.ext_pending)
            InstallStep.Downloading -> stringResource(MR.strings.ext_downloading)
            InstallStep.Installing -> stringResource(MR.strings.ext_installing)
            else -> stringResource(MR.strings.ext_installing)
        }
    } else {
        null
    }
    val statusNote = when {
        activeInstallStepLabel != null -> activeInstallStepLabel
        installStep == InstallStep.Error -> stringResource(MR.strings.action_retry)
        hasUpdate -> stringResource(MR.strings.ext_update)
        extension is Extension.NotLoaded -> extension.reason.shortLabel()
        else -> null
    }
    val metaLine = listOfNotNull(
        repoProvenance,
        langLabel,
        versionTag,
        if (extension.contentWarning == ContentWarning.NSFW) "18+" else null,
        statusNote,
    ).joinToString(" · ")

    val colorScheme = MaterialTheme.colorScheme
    val onSurface = colorScheme.onSurface
    val subtle = colorScheme.subtle
    val amber = colorScheme.amber
    val crimson = colorScheme.crimson

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExtensionIcon(
                extension = extension,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(6.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = extension.name,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = onSurface,
                    ),
                )
                Text(
                    text = extension.pkgName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        color = subtle,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
        }

        if (metaLine.isNotBlank()) {
            Text(
                text = metaLine,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                    color = if (extension.contentWarning == ContentWarning.NSFW ||
                        installStep == InstallStep.Error ||
                        extension is Extension.NotLoaded
                    ) {
                        crimson
                    } else {
                        subtle
                    },
                ),
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }

        if (activeInstallStepLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.5.dp,
                    color = amber,
                )
                Text(
                    text = activeInstallStepLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = onSurface,
                    ),
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = colorScheme.borderHairline)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (extension) {
                is Extension.Loaded -> {
                    BundledSourcesSection(count = extension.sources.size) {
                        extension.sources.forEachIndexed { index, source ->
                            if (index > 0) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = colorScheme.borderHairline,
                                )
                            }
                            val homeUrl = (source as? HttpSource)?.getHomeUrl()
                            val sourceLang = formatExtensionLanguage(
                                lang = source.lang,
                                localizedFallback = LocaleHelper.getSourceDisplayName(source.lang, context),
                            )
                            Column(
                                modifier = Modifier.padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = source.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            color = onSurface,
                                        ),
                                    )
                                    if (sourceLang != null) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = sourceLang,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                color = subtle,
                                            ),
                                        )
                                    }
                                }
                                if (!homeUrl.isNullOrBlank()) {
                                    Text(
                                        text = homeUrl,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            color = subtle,
                                            fontFamily = FontFamily.Monospace,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
                is Extension.Available -> {
                    BundledSourcesSection(count = extension.sources.size) {
                        extension.sources.forEachIndexed { index, source ->
                            if (index > 0) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = colorScheme.borderHairline,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = source.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            color = onSurface,
                                        ),
                                    )
                                    if (source.baseUrl.isNotBlank()) {
                                        Text(
                                            text = source.baseUrl,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                color = subtle,
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                        )
                                    }
                                }
                                if (isHttpWebUrl(source.baseUrl)) {
                                    SheetTextAction(
                                        text = stringResource(MR.strings.action_web_view),
                                        color = subtle,
                                        underlined = true,
                                        onClick = {
                                            if (onOpenSourceWebView != null) {
                                                onOpenSourceWebView(source)
                                            } else {
                                                onOpenWebView(extension)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                is Extension.NotLoaded -> {
                    Text(
                        text = stringResource(MR.strings.ext_not_loaded_dialog),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            color = crimson,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Text(
                        text = stringResource(extension.reason.descriptionRes),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            color = onSurface,
                        ),
                    )
                    if (extension.reason is Extension.NotLoaded.Reason.Failed) {
                        val failed = extension.reason as Extension.NotLoaded.Reason.Failed
                        Text(
                            text = failed.message,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                color = subtle,
                                fontFamily = FontFamily.Monospace,
                            ),
                        )
                        if (failed.stackTrace.isNotBlank()) {
                            SheetTextAction(
                                text = stringResource(MR.strings.ext_copy_stacktrace),
                                color = onSurface,
                                underlined = true,
                                onClick = {
                                    context.copyToClipboard(
                                        label = context.stringResource(MR.strings.ext_copy_stacktrace),
                                        content = failed.stackTrace,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = colorScheme.borderHairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                !installStep.isCompleted() -> {
                    SheetTextAction(
                        text = stringResource(MR.strings.action_cancel),
                        color = crimson,
                        onClick = { onClickItemCancel(extension) },
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    SheetTextAction(
                        text = stringResource(MR.strings.action_close),
                        color = subtle,
                        onClick = onDismiss,
                    )
                }
                installStep == InstallStep.Error -> {
                    SheetTextAction(
                        text = stringResource(MR.strings.action_close),
                        color = subtle,
                        onClick = onDismiss,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    SheetTextAction(
                        text = stringResource(MR.strings.action_retry),
                        color = onSurface,
                        underlined = true,
                        onClick = {
                            when (extension) {
                                is Extension.Available -> onInstallExtension(extension)
                                is Extension.Installed -> onUpdateExtension(extension)
                            }
                        },
                    )
                }
                extension is Extension.Available -> {
                    SheetTextAction(
                        text = stringResource(MR.strings.action_close),
                        color = subtle,
                        onClick = onDismiss,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    SheetTextAction(
                        text = stringResource(MR.strings.ext_install),
                        color = onSurface,
                        underlined = true,
                        onClick = { onInstallExtension(extension) },
                    )
                }
                extension is Extension.Loaded -> {
                    SheetTextAction(
                        text = stringResource(MR.strings.ext_uninstall),
                        color = crimson,
                        onClick = { onUninstallExtension(extension) },
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    SheetTextAction(
                        text = stringResource(MR.strings.action_settings),
                        color = subtle,
                        onClick = { onOpenExtension(extension) },
                    )
                    if (extension.hasUpdate) {
                        SheetTextAction(
                            text = stringResource(MR.strings.ext_update),
                            color = onSurface,
                            underlined = true,
                            onClick = { onUpdateExtension(extension) },
                        )
                    }
                }
                extension is Extension.NotLoaded -> {
                    SheetTextAction(
                        text = stringResource(MR.strings.ext_uninstall),
                        color = crimson,
                        onClick = { onUninstallExtension(extension) },
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    when {
                        extension.reason is Extension.NotLoaded.Reason.Untrusted -> {
                            SheetTextAction(
                                text = stringResource(MR.strings.ext_trust),
                                color = onSurface,
                                underlined = true,
                                onClick = { onTrustExtension(extension) },
                            )
                        }
                        extension.hasUpdate -> {
                            SheetTextAction(
                                text = stringResource(MR.strings.ext_update),
                                color = onSurface,
                                underlined = true,
                                onClick = { onUpdateExtension(extension) },
                            )
                        }
                        else -> {
                            SheetTextAction(
                                text = stringResource(MR.strings.action_close),
                                color = subtle,
                                onClick = onDismiss,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetTextAction(
    text: String,
    color: Color,
    onClick: () -> Unit,
    underlined: Boolean = false,
) {
    Text(
        text = text,
        maxLines = 1,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 13.sp,
            fontWeight = if (underlined) FontWeight.Medium else FontWeight.Normal,
            textDecoration = if (underlined) TextDecoration.Underline else TextDecoration.None,
            color = color,
        ),
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    )
}

@Composable
private fun BundledSourcesSection(
    count: Int,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(MR.strings.label_sources),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.subtle,
                fontWeight = FontWeight.Medium,
            ),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.subtle,
                fontFeatureSettings = "tnum",
            ),
        )
    }
    if (count == 0) {
        Text(
            text = stringResource(MR.strings.no_results_found),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.subtle,
            ),
        )
    } else {
        content()
    }
}

@Composable
private fun ExtensionHeader(
    text: String,
    modifier: Modifier = Modifier,
    action: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
                color = MaterialTheme.colorScheme.subtle,
            ),
        )
        action()
    }
}

@Composable
private fun Extension.NotLoaded.Reason.shortLabel(): String = when (this) {
    is Extension.NotLoaded.Reason.Untrusted -> stringResource(MR.strings.ext_untrusted)
    Extension.NotLoaded.Reason.Filtered -> stringResource(MR.strings.ext_filtered)
    Extension.NotLoaded.Reason.Unsigned -> "Unsigned"
    Extension.NotLoaded.Reason.UnsupportedLibVersion -> "Unsupported"
    Extension.NotLoaded.Reason.Malformed -> "Malformed"
    is Extension.NotLoaded.Reason.Failed -> "Load failed"
}

private val Extension.NotLoaded.Reason.descriptionRes: StringResource
    get() = when (this) {
        is Extension.NotLoaded.Reason.Untrusted -> MR.strings.untrusted_extension_message
        Extension.NotLoaded.Reason.Filtered -> MR.strings.ext_filtered_message
        Extension.NotLoaded.Reason.Unsigned -> MR.strings.ext_unsigned_message
        Extension.NotLoaded.Reason.UnsupportedLibVersion -> MR.strings.ext_unsupported_message
        Extension.NotLoaded.Reason.Malformed -> MR.strings.ext_malformed_message
        is Extension.NotLoaded.Reason.Failed -> MR.strings.ext_load_failed_message
    }
