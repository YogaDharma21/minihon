package eu.kanade.presentation.browse

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.browse.components.BentoCard
import eu.kanade.presentation.browse.components.BentoCardActionContainer
import eu.kanade.presentation.browse.components.BentoCardDefaults
import eu.kanade.presentation.browse.components.BentoCardIconWell
import eu.kanade.presentation.browse.components.BrowseSkeletonScreen
import eu.kanade.presentation.browse.components.ExtensionIcon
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
import mihon.icons.materialsymbols.rounded.ArrowUpward
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.ContentCopy
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Refresh
import mihon.icons.materialsymbols.rounded.Settings
import mihon.icons.materialsymbols.rounded.Storage
import mihon.icons.materialsymbols.rounded.VerifiedUser
import mihon.icons.materialsymbols.roundedfilled.Warning
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.theme.header
import tachiyomi.presentation.core.util.plus
import java.net.URI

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
        buildMap {
            val updates = state.items.entries.find { (h, _) ->
                h is ExtensionUiModel.Header.Resource && h.textRes == MR.strings.ext_updates_pending
            }?.value.orEmpty()
            val loaded = state.items.entries.find { (h, _) ->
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

            state.items.forEach { (header, items) ->
                if (header is ExtensionUiModel.Header.Resource &&
                    (header.textRes == MR.strings.ext_installed || header.textRes == MR.strings.ext_updates_pending)
                ) {
                    // Handled in allInstalled
                } else {
                    put(header, items)
                }
            }
        }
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

    var selectedFilterId by remember { mutableStateOf(FILTER_ALL) }
    val effectiveFilterId = if (filterChips.any { it.id == selectedFilterId }) selectedFilterId else FILTER_ALL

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

    LaunchedEffect(extensionListState, totalCatalogItemsCount) {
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
            contentPadding = contentPadding + topSmallPaddingValues + PaddingValues(bottom = 96.dp),
            hasPendingItems = { streamingVisibleCount < totalCatalogItemsCount },
        ) {
            if (!installGranted && state.installer?.requiresSystemPermission == true) {
                item(key = "extension-permissions-warning") {
                    WarningBanner(
                        textRes = MR.strings.ext_permission_install_apps_warning,
                        modifier = Modifier.clickable {
                            context.launchRequestPackageInstallsPermission()
                        },
                    )
                }
            }

            if (filterChips.isNotEmpty()) {
                item(
                    contentType = "filter-rail",
                    key = "extension-filter-rail",
                ) {
                    ExtensionsFilterRail(
                        chips = filterChips,
                        selectedFilterId = effectiveFilterId,
                        onSelectFilter = { selectedFilterId = it.id },
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }

            if (updateItems.isNotEmpty()) {
                item(
                    contentType = "update-banner",
                    key = "extension-update-banner",
                ) {
                    UpdateBanner(
                        updatesCount = updateItems.size,
                        onClickUpdateAll = onClickUpdateAll,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }

            streamedEntries.forEach { (header, items) ->
                val fullSectionCount = displayedEntries[header]?.size ?: items.size
                item(
                    contentType = "header",
                    key = "extensionHeader-${header.hashCode()}",
                ) {
                    when (header) {
                        is ExtensionUiModel.Header.Resource -> {
                            val title = if (header.textRes == MR.strings.ext_installed) {
                                formatInstalledEnginesHeader(fullSectionCount)
                            } else {
                                "${stringResource(header.textRes)} ($fullSectionCount)"
                            }
                            ExtensionHeader(text = title)
                        }
                        is ExtensionUiModel.Header.Text -> {
                            ExtensionHeader(text = "${header.text} ($fullSectionCount)")
                        }
                    }
                }

                val chunkedRows = items.chunked(2)
                itemsIndexed(
                    items = chunkedRows,
                    contentType = { _, _ -> "bento-deck-row" },
                    key = { _, row -> "bento-row-${header.hashCode()}-${row.first().extension.key()}" },
                ) { rowIndex, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .cascadeItemMotion(index = rowIndex),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (item in row) {
                            val extension = item.extension
                            val hasUpdate = (extension as? Extension.Installed)?.hasUpdate == true
                            BentoExtensionCard(
                                modifier = Modifier.weight(1f),
                                item = item,
                                hasUpdate = hasUpdate,
                                onClickCard = { selectedPkgName = it.pkgName },
                                onLongClickItem = onLongClickItem,
                                onInstallExtension = onInstallExtension,
                                onOpenExtension = onOpenExtension,
                                onUpdateExtension = onUpdateExtension,
                                onClickItemCancel = onClickItemCancel,
                            )
                        }
                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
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

internal fun formatInstalledEnginesHeader(count: Int): String = "Installed Engines ($count)"

internal fun formatRepoProvenance(badgeLabel: String?, storeName: String?): String {
    return badgeLabel?.ifBlank { storeName } ?: storeName ?: "Official"
}

internal fun formatExtensionVersion(rawVersion: String?): String? {
    return rawVersion?.takeIf { it.isNotBlank() }?.let {
        if (it.startsWith("v", ignoreCase = true)) it else "v$it"
    }
}

internal fun formatExtensionLanguage(lang: String?, localizedFallback: String? = null): String? {
    return when {
        lang.isNullOrBlank() -> null
        lang.equals("all", ignoreCase = true) -> "Multi"
        lang.length <= 3 -> lang.uppercase()
        else -> localizedFallback
    }
}

private val extensionMetadataCache = java.util.concurrent.ConcurrentHashMap<String, String>()
private val extensionLangLabelCache = java.util.concurrent.ConcurrentHashMap<String, String?>()

internal fun getCachedCatalogMetadata(extension: Extension, context: android.content.Context): String {
    return extensionMetadataCache.getOrPut(extension.key()) {
        val store = when (extension) {
            is Extension.Available -> extension.store
            is Extension.Installed -> extension.store
        }
        val repoProvenance = formatRepoProvenance(store?.badgeLabel, store?.name)
        val versionTag = formatExtensionVersion(extension.versionName)
        val extLang = extension.lang
        val langBadge = formatExtensionLanguage(
            lang = extLang,
            localizedFallback = if (extLang != null && extLang.length > 3 &&
                !extLang.equals("all", ignoreCase = true)
            ) {
                LocaleHelper.getSourceDisplayName(extLang, context)
            } else {
                null
            },
        )
        formatCatalogMetadata(repoProvenance, langBadge, versionTag)
    }
}

internal fun getCachedExtensionLangLabel(extension: Extension, context: android.content.Context): String? {
    return extensionLangLabelCache.getOrPut(extension.key()) {
        val extLang = extension.lang
        formatExtensionLanguage(
            lang = extLang,
            localizedFallback = if (extLang != null && extLang.length > 3 &&
                !extLang.equals("all", ignoreCase = true)
            ) {
                LocaleHelper.getSourceDisplayName(extLang, context)
            } else {
                null
            },
        )
    }
}

internal fun extractSourceHost(url: String?): String? {
    if (url.isNullOrBlank()) return null
    val trimmed = url.trim()
    val parsed = runCatching {
        URI(trimmed).host
    }.getOrNull()
    val rawHost = parsed ?: trimmed
        .substringAfter("://", "")
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore(':')
    return rawHost
        .removePrefix("www.")
        .takeIf { it.isNotBlank() }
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

private val ExtensionPillShape = RoundedCornerShape(9999.dp)
private val ExtensionUpdateBorder = BorderStroke(1.dp, Color(0x40D2BD93))
private val ExtensionNsfwBorder = BorderStroke(1.dp, Color(0x40C99A90))

@Composable
private fun UpdateBanner(
    updatesCount: Int,
    onClickUpdateAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = BentoCardDefaults.Shape,
        color = BentoCardDefaults.SurfaceColor,
        border = BentoCardDefaults.border(hasUpdate = false),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD2BD93)),
                )
                Text(
                    text = formatUpdatesReadyBanner(updatesCount),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFFF4F4F2),
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                onClick = onClickUpdateAll,
                shape = ExtensionPillShape,
                color = Color(0x1FD2BD93),
                border = ExtensionUpdateBorder,
            ) {
                Text(
                    text = stringResource(MR.strings.ext_update_all),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFFD2BD93),
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }
    }
}

@Composable
private fun BentoExtensionCard(
    item: ExtensionUiModel.Item,
    hasUpdate: Boolean,
    onClickCard: (Extension) -> Unit,
    onLongClickItem: (Extension) -> Unit,
    onInstallExtension: (Extension.Available) -> Unit,
    onOpenExtension: (Extension.Loaded) -> Unit,
    onUpdateExtension: (Extension.Installed) -> Unit,
    onClickItemCancel: (Extension) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (extension, installStep) = item
    val store = when (extension) {
        is Extension.Available -> extension.store
        is Extension.Installed -> extension.store
    }
    val repoProvenance = formatRepoProvenance(store?.badgeLabel, store?.name)
    val versionTag = formatExtensionVersion(extension.versionName)

    val context = LocalContext.current
    val langLabel = getCachedExtensionLangLabel(extension, context)

    val sourceCount = when (extension) {
        is Extension.Loaded -> extension.sources.size
        is Extension.Available -> extension.sources.size
        is Extension.NotLoaded -> 0
    }
    val primarySourceHost = when (extension) {
        is Extension.Loaded -> extractSourceHost((extension.sources.firstOrNull() as? HttpSource)?.getHomeUrl())
        is Extension.Available -> extractSourceHost(extension.sources.firstOrNull()?.baseUrl)
        is Extension.NotLoaded -> null
    }
    val notLoadedReasonLabel = (extension as? Extension.NotLoaded)?.reason?.shortLabel()
    val sublabelText = formatExtensionSublabel(
        notLoadedReasonLabel = notLoadedReasonLabel,
        sourceCount = sourceCount,
        primarySourceHost = primarySourceHost,
        langLabel = langLabel,
    ) ?: versionTag ?: repoProvenance

    val dotCount = extensionSourceDotCount(sourceCount)

    val typography = MaterialTheme.typography
    val titleStyle = remember(typography.bodyMedium) {
        typography.bodyMedium.copy(
            color = Color(0xFFF4F4F2),
            fontWeight = FontWeight.SemiBold,
        )
    }
    val sublabelStyle = remember(typography.bodySmall) {
        typography.bodySmall.copy(
            color = Color(0xFF8A8C92),
            fontFeatureSettings = "tnum",
        )
    }
    val footerProvenanceStyle = remember(typography.labelSmall) {
        typography.labelSmall.copy(
            color = Color(0xFFA6B0BD),
            fontWeight = FontWeight.Medium,
        )
    }
    val footerMetaStyle = remember(typography.labelSmall) {
        typography.labelSmall.copy(
            color = Color(0xFF8A8C92),
            fontFeatureSettings = "tnum",
        )
    }
    val nsfwStyle = remember(typography.labelSmall) {
        typography.labelSmall.copy(
            color = Color(0xFFC99A90),
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        )
    }

    BentoCard(
        modifier = modifier,
        onClick = { onClickCard(extension) },
        onLongClick = { onLongClickItem(extension) },
        hasUpdate = hasUpdate,
        icon = {
            BentoCardIconWell {
                ExtensionIcon(
                    extension = extension,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )
            }
        },
        action = {
            when {
                !installStep.isCompleted() -> {
                    BentoCardActionContainer(
                        onClick = { onClickItemCancel(extension) },
                        color = Color(0x1FD2BD93),
                        border = ExtensionUpdateBorder,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 1.75.dp,
                            color = Color(0xFFD2BD93),
                        )
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Close,
                            contentDescription = stringResource(MR.strings.action_cancel),
                            modifier = Modifier.size(9.dp),
                            tint = Color(0xFFF2F1EC),
                        )
                    }
                }
                installStep == InstallStep.Error -> {
                    BentoCardActionContainer(
                        onClick = {
                            when (extension) {
                                is Extension.Available -> onInstallExtension(extension)
                                is Extension.Installed -> onUpdateExtension(extension)
                            }
                        },
                        color = Color(0x21C99A90),
                        border = ExtensionNsfwBorder,
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Refresh,
                            contentDescription = stringResource(MR.strings.action_retry),
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFFC99A90),
                        )
                    }
                }
                hasUpdate -> {
                    BentoCardActionContainer(
                        onClick = {
                            if (extension is Extension.Installed) {
                                onUpdateExtension(extension)
                            }
                        },
                        color = Color(0x1FD2BD93),
                        border = ExtensionUpdateBorder,
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.ArrowUpward,
                            contentDescription = stringResource(MR.strings.ext_update),
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFFD2BD93),
                        )
                    }
                }
                extension is Extension.Loaded -> {
                    BentoCardActionContainer(
                        onClick = { onOpenExtension(extension) },
                        color = Color(0x1FA9BFA9),
                        border = BorderStroke(1.dp, Color(0x40A9BFA9)),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Check,
                            contentDescription = stringResource(MR.strings.action_settings),
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFFA9BFA9),
                        )
                    }
                }
                extension is Extension.NotLoaded -> {
                    BentoCardActionContainer(
                        onClick = { onClickCard(extension) },
                        color = Color(0x21C99A90),
                        border = ExtensionNsfwBorder,
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.RoundedFilled.Warning,
                            contentDescription = stringResource(MR.strings.ext_not_loaded_details),
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFFC99A90),
                        )
                    }
                }
                extension is Extension.Available -> {
                    BentoCardActionContainer(
                        onClick = { onInstallExtension(extension) },
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Download,
                            contentDescription = stringResource(MR.strings.ext_install),
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFFF2F1EC),
                        )
                    }
                }
            }
        },
        title = {
            Text(
                text = extension.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = titleStyle,
            )
        },
        subtitle = {
            Text(
                text = sublabelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = sublabelStyle,
            )
        },
        footer = {
            Text(
                text = repoProvenance,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = footerProvenanceStyle,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(8.dp))
            when {
                dotCount > 0 -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(dotCount) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFA6B0BD)),
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = sourceCount.toString(),
                            maxLines = 1,
                            style = footerMetaStyle,
                        )
                    }
                }
                extension.contentWarning == ContentWarning.NSFW -> {
                    Box(
                        modifier = Modifier
                            .background(Color(0x21C99A90), ExtensionPillShape)
                            .border(ExtensionNsfwBorder, ExtensionPillShape)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "18+",
                            style = nsfwStyle,
                        )
                    }
                }
                versionTag != null -> {
                    Text(
                        text = versionTag,
                        maxLines = 1,
                        style = footerMetaStyle,
                    )
                }
            }
        },
    )
}

data class ExtensionFilterChip(
    val id: String,
    val label: String,
    val count: Int,
)

internal const val FILTER_ALL = "all"
internal const val FILTER_INSTALLED = "installed"
internal const val FILTER_ATTENTION = "attention"
internal const val FILTER_UPDATES = "updates"
internal const val FILTER_NSFW = "18+"

private const val EXTENSION_STREAM_INITIAL_BATCH = 25
private const val EXTENSION_STREAM_BATCH_SIZE = 20
private const val EXTENSION_STREAM_PREFETCH_DISTANCE = 8

internal fun extensionSourceDotCount(sourceCount: Int): Int {
    return if (sourceCount <= 1) 0 else sourceCount.coerceAtMost(5)
}

internal fun buildExtensionFilterChips(
    catalogEntries: Map<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>,
    updatesCount: Int = 0,
    installedCount: Int = 0,
    notLoadedCount: Int = 0,
): List<ExtensionFilterChip> {
    val allCatalogItems = catalogEntries.values.flatten()
    val allAvailable = allCatalogItems.filter { it.extension is Extension.Available }
    val totalCount = allAvailable.size + installedCount + notLoadedCount

    val chips = mutableListOf<ExtensionFilterChip>()

    chips.add(
        ExtensionFilterChip(
            id = FILTER_ALL,
            label = "All ($totalCount)",
            count = totalCount,
        ),
    )

    if (installedCount > 0) {
        chips.add(
            ExtensionFilterChip(
                id = FILTER_INSTALLED,
                label = "Installed ($installedCount)",
                count = installedCount,
            ),
        )
    }

    val attentionCount = updatesCount + notLoadedCount
    if (attentionCount > 0) {
        chips.add(
            ExtensionFilterChip(
                id = FILTER_ATTENTION,
                label = "Attention ($attentionCount)",
                count = attentionCount,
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
                ExtensionFilterChip(
                    id = id,
                    label = "$displayName (${items.size})",
                    count = items.size,
                ),
            )
        }
    }

    val nsfwCount = allCatalogItems.count { it.extension.contentWarning == ContentWarning.NSFW }
    if (nsfwCount > 0) {
        chips.add(
            ExtensionFilterChip(
                id = FILTER_NSFW,
                label = "18+ ($nsfwCount)",
                count = nsfwCount,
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

internal fun filterExtensionItems(
    items: List<ExtensionUiModel.Item>,
    selectedFilterId: String,
): List<ExtensionUiModel.Item> {
    return when {
        selectedFilterId == FILTER_ALL -> items
        selectedFilterId == FILTER_INSTALLED -> items.filter { it.extension is Extension.Installed }
        selectedFilterId == FILTER_ATTENTION -> items.filter {
            (it.extension as? Extension.Installed)?.hasUpdate == true ||
                it.extension is Extension.NotLoaded
        }
        selectedFilterId == FILTER_UPDATES -> items.filter {
            (it.extension as? Extension.Installed)?.hasUpdate == true
        }
        selectedFilterId == FILTER_NSFW -> items.filter {
            it.extension.contentWarning == ContentWarning.NSFW
        }
        selectedFilterId.startsWith("lang-") -> {
            val targetLang = selectedFilterId.removePrefix("lang-")
            if (targetLang.equals("multi", ignoreCase = true)) {
                items.filter { it.extension.lang.equals("all", ignoreCase = true) }
            } else {
                items.filter { it.extension.lang.equals(targetLang, ignoreCase = true) }
            }
        }
        else -> emptyList()
    }
}

internal fun formatCatalogMetadata(
    repoProvenance: String,
    langBadge: String?,
    versionTag: String?,
): String {
    return listOfNotNull(
        repoProvenance.takeIf { it.isNotBlank() },
        langBadge?.takeIf { it.isNotBlank() },
        versionTag?.takeIf { it.isNotBlank() },
    ).joinToString(" • ")
}

@Composable
private fun ExtensionsFilterRail(
    chips: List<ExtensionFilterChip>,
    selectedFilterId: String,
    onSelectFilter: (ExtensionFilterChip) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = chips,
            key = { it.id },
        ) { chip ->
            val isSelected = chip.id == selectedFilterId
            Surface(
                onClick = { onSelectFilter(chip) },
                shape = RoundedCornerShape(9999.dp),
                color = if (isSelected) Color(0xFFF2F1EC) else Color(0x0AFFFFFF),
                border = if (isSelected) null else BorderStroke(1.dp, Color(0x12FFFFFF)),
            ) {
                Text(
                    text = chip.label,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (isSelected) Color(0xFF0A0A0B) else Color(0xFF8A8C92),
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    val langLabel = getCachedExtensionLangLabel(extension, context)
    val hasUpdate = (extension as? Extension.Installed)?.hasUpdate == true

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = RoundedCornerShape(12.dp),
                color = BentoCardDefaults.IconWellColor,
                border = BentoCardDefaults.IconWellBorder,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ExtensionIcon(
                        extension = extension,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = extension.name,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color(0xFFF4F4F2),
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Text(
                    text = extension.pkgName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF8A8C92),
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SheetBadgePill(
                text = repoProvenance,
                containerColor = Color(0x1FA6B0BD),
                contentColor = Color(0xFFA6B0BD),
            )
            if (langLabel != null) {
                SheetBadgePill(
                    text = langLabel,
                    containerColor = Color(0x0AFFFFFF),
                    contentColor = Color(0xFF8A8C92),
                    border = BentoCardDefaults.HairlineBorderColor,
                )
            }
            if (versionTag != null) {
                SheetBadgePill(
                    text = versionTag,
                    containerColor = Color(0x0AFFFFFF),
                    contentColor = Color(0xFF8A8C92),
                    border = BentoCardDefaults.HairlineBorderColor,
                )
            }
            if (extension.contentWarning == ContentWarning.NSFW) {
                SheetBadgePill(
                    text = "18+",
                    containerColor = Color(0x21C99A90),
                    contentColor = Color(0xFFC99A90),
                    border = Color(0x40C99A90),
                )
            }
            when {
                !installStep.isCompleted() -> {
                    val stepLabel = when (installStep) {
                        InstallStep.Pending -> stringResource(MR.strings.ext_pending)
                        InstallStep.Downloading -> stringResource(MR.strings.ext_downloading)
                        InstallStep.Installing -> stringResource(MR.strings.ext_installing)
                        else -> stringResource(MR.strings.ext_installing)
                    }
                    SheetBadgePill(
                        text = stepLabel,
                        containerColor = Color(0x1FD2BD93),
                        contentColor = Color(0xFFD2BD93),
                        border = Color(0x40D2BD93),
                    )
                }
                installStep == InstallStep.Error -> {
                    SheetBadgePill(
                        text = stringResource(MR.strings.action_retry),
                        containerColor = Color(0x21C99A90),
                        contentColor = Color(0xFFC99A90),
                        border = Color(0x40C99A90),
                    )
                }
                hasUpdate -> {
                    SheetBadgePill(
                        text = stringResource(MR.strings.ext_update),
                        containerColor = Color(0x1FD2BD93),
                        contentColor = Color(0xFFD2BD93),
                        border = Color(0x40D2BD93),
                    )
                }
                extension is Extension.Loaded -> {
                    SheetBadgePill(
                        text = stringResource(MR.strings.ext_installed),
                        containerColor = Color(0x1FA9BFA9),
                        contentColor = Color(0xFFA9BFA9),
                        border = Color(0x40A9BFA9),
                    )
                }
                extension is Extension.NotLoaded -> {
                    SheetBadgePill(
                        text = extension.reason.shortLabel(),
                        containerColor = Color(0x21C99A90),
                        contentColor = Color(0xFFC99A90),
                        border = Color(0x40C99A90),
                    )
                }
            }
        }

        if (!installStep.isCompleted()) {
            val stepText = when (installStep) {
                InstallStep.Pending -> stringResource(MR.strings.ext_pending)
                InstallStep.Downloading -> stringResource(MR.strings.ext_downloading)
                InstallStep.Installing -> stringResource(MR.strings.ext_installing)
                else -> stringResource(MR.strings.ext_installing)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0x0AFFFFFF),
                border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFFD2BD93),
                    )
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFFF4F4F2),
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = BentoCardDefaults.IconWellColor,
            border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (extension) {
                    is Extension.Loaded -> {
                        Text(
                            text = "Bundled sources (${extension.sources.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF8A8C92),
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        if (extension.sources.isEmpty()) {
                            Text(
                                text = "No sources bundled",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF5F6065)),
                            )
                        } else {
                            extension.sources.forEachIndexed { index, source ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = BentoCardDefaults.FooterDividerColor,
                                    )
                                }
                                val homeUrl = (source as? HttpSource)?.getHomeUrl()
                                val sourceLang = formatExtensionLanguage(
                                    lang = source.lang,
                                    localizedFallback = LocaleHelper.getSourceDisplayName(source.lang, context),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                                color = Color(0xFFF4F4F2),
                                                fontWeight = FontWeight.Medium,
                                            ),
                                        )
                                        if (sourceLang != null) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = sourceLang,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = Color(0xFF8A8C92),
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
                                                color = Color(0xFF8A8C92),
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is Extension.Available -> {
                        Text(
                            text = "Bundled sources (${extension.sources.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF8A8C92),
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        if (extension.sources.isEmpty()) {
                            Text(
                                text = "No sources bundled",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF5F6065)),
                            )
                        } else {
                            extension.sources.forEachIndexed { index, source ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = BentoCardDefaults.FooterDividerColor,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                                color = Color(0xFFF4F4F2),
                                                fontWeight = FontWeight.Medium,
                                            ),
                                        )
                                        if (source.baseUrl.isNotBlank()) {
                                            Text(
                                                text = source.baseUrl,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = Color(0xFF8A8C92),
                                                    fontFamily = FontFamily.Monospace,
                                                ),
                                            )
                                        }
                                    }
                                    if (source.baseUrl.isNotBlank()) {
                                        BentoCardActionContainer(
                                            onClick = {
                                                if (onOpenSourceWebView != null) {
                                                    onOpenSourceWebView(source)
                                                } else {
                                                    onOpenWebView(extension)
                                                }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = MaterialSymbols.Rounded.Public,
                                                contentDescription = stringResource(MR.strings.action_open_in_web_view),
                                                modifier = Modifier.size(15.dp),
                                                tint = Color(0xFFA6B0BD),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is Extension.NotLoaded -> {
                        Text(
                            text = stringResource(MR.strings.ext_not_loaded_dialog),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFFC99A90),
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Text(
                            text = stringResource(extension.reason.descriptionRes),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFFF4F4F2),
                            ),
                        )
                        if (extension.reason is Extension.NotLoaded.Reason.Failed) {
                            val failed = extension.reason as Extension.NotLoaded.Reason.Failed
                            Text(
                                text = failed.message,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFF8A8C92),
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                            Surface(
                                onClick = {
                                    context.copyToClipboard(
                                        label = context.stringResource(MR.strings.ext_copy_stacktrace),
                                        content = failed.stackTrace,
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x0AFFFFFF),
                                border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = MaterialSymbols.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = Color(0xFFA6B0BD),
                                    )
                                    Text(
                                        text = stringResource(MR.strings.ext_copy_stacktrace),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color(0xFFA6B0BD),
                                            fontWeight = FontWeight.Medium,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                !installStep.isCompleted() -> {
                    SheetButton(
                        text = stringResource(MR.strings.action_cancel),
                        onClick = { onClickItemCancel(extension) },
                        containerColor = Color(0x21C99A90),
                        contentColor = Color(0xFFC99A90),
                        border = BorderStroke(1.dp, Color(0x40C99A90)),
                        modifier = Modifier.weight(1f),
                    )
                    SheetButton(
                        text = "Done",
                        onClick = onDismiss,
                        containerColor = Color(0xFF17181C),
                        contentColor = Color(0xFFF4F4F2),
                        border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
                        modifier = Modifier.weight(1f),
                    )
                }
                installStep == InstallStep.Error -> {
                    SheetButton(
                        text = "Done",
                        onClick = onDismiss,
                        containerColor = Color(0xFF17181C),
                        contentColor = Color(0xFFF4F4F2),
                        border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
                        modifier = Modifier.weight(1f),
                    )
                    SheetButton(
                        text = stringResource(MR.strings.action_retry),
                        onClick = {
                            when (extension) {
                                is Extension.Available -> onInstallExtension(extension)
                                is Extension.Installed -> onUpdateExtension(extension)
                            }
                        },
                        containerColor = Color(0xFFF2F1EC),
                        contentColor = Color(0xFF0A0A0B),
                        modifier = Modifier.weight(1f),
                    )
                }
                extension is Extension.Available -> {
                    SheetButton(
                        text = "Done",
                        onClick = onDismiss,
                        containerColor = Color(0xFF17181C),
                        contentColor = Color(0xFFF4F4F2),
                        border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
                        modifier = Modifier.weight(1f),
                    )
                    SheetButton(
                        text = stringResource(MR.strings.ext_install),
                        onClick = { onInstallExtension(extension) },
                        containerColor = Color(0xFFF2F1EC),
                        contentColor = Color(0xFF0A0A0B),
                        modifier = Modifier.weight(1f),
                    )
                }
                extension is Extension.Loaded -> {
                    if (extension.hasUpdate) {
                        Surface(
                            onClick = { onUninstallExtension(extension) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x21C99A90),
                            border = BorderStroke(1.dp, Color(0x40C99A90)),
                        ) {
                            Box(
                                modifier = Modifier.padding(11.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Delete,
                                    contentDescription = stringResource(MR.strings.ext_uninstall),
                                    modifier = Modifier.size(18.dp),
                                    tint = Color(0xFFC99A90),
                                )
                            }
                        }
                        SheetButton(
                            text = stringResource(MR.strings.action_settings),
                            onClick = { onOpenExtension(extension) },
                            containerColor = Color(0xFF17181C),
                            contentColor = Color(0xFFF4F4F2),
                            border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
                            modifier = Modifier.weight(1f),
                        )
                        SheetButton(
                            text = stringResource(MR.strings.ext_update),
                            onClick = { onUpdateExtension(extension) },
                            containerColor = Color(0x1FD2BD93),
                            contentColor = Color(0xFFD2BD93),
                            border = ExtensionUpdateBorder,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        SheetButton(
                            text = stringResource(MR.strings.ext_uninstall),
                            onClick = { onUninstallExtension(extension) },
                            containerColor = Color(0x21C99A90),
                            contentColor = Color(0xFFC99A90),
                            border = BorderStroke(1.dp, Color(0x40C99A90)),
                            modifier = Modifier.weight(1f),
                        )
                        SheetButton(
                            text = stringResource(MR.strings.action_settings),
                            onClick = { onOpenExtension(extension) },
                            containerColor = Color(0xFFF2F1EC),
                            contentColor = Color(0xFF0A0A0B),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                extension is Extension.NotLoaded -> {
                    SheetButton(
                        text = stringResource(MR.strings.ext_uninstall),
                        onClick = { onUninstallExtension(extension) },
                        containerColor = Color(0x21C99A90),
                        contentColor = Color(0xFFC99A90),
                        border = BorderStroke(1.dp, Color(0x40C99A90)),
                        modifier = Modifier.weight(1f),
                    )
                    when {
                        extension.reason is Extension.NotLoaded.Reason.Untrusted -> {
                            SheetButton(
                                text = stringResource(MR.strings.ext_trust),
                                onClick = { onTrustExtension(extension) },
                                containerColor = Color(0xFFF2F1EC),
                                contentColor = Color(0xFF0A0A0B),
                                leadingIcon = MaterialSymbols.Rounded.VerifiedUser,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        extension.hasUpdate -> {
                            SheetButton(
                                text = stringResource(MR.strings.ext_update),
                                onClick = { onUpdateExtension(extension) },
                                containerColor = Color(0x1FD2BD93),
                                contentColor = Color(0xFFD2BD93),
                                border = ExtensionUpdateBorder,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        else -> {
                            SheetButton(
                                text = "Done",
                                onClick = onDismiss,
                                containerColor = Color(0xFF17181C),
                                contentColor = Color(0xFFF4F4F2),
                                border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetBadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    border: Color? = null,
) {
    Surface(
        shape = ExtensionPillShape,
        color = containerColor,
        border = border?.let { BorderStroke(1.dp, it) },
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
private fun SheetButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = border,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = contentColor,
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
    }
}

@Composable
private fun ExtensionHeader(
    text: String,
    modifier: Modifier = Modifier,
    action: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.padding(horizontal = 24.dp, vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier
                .padding(vertical = 8.dp)
                .weight(1f),
            style = MaterialTheme.typography.header.copy(
                color = Color(0xFF8A8C92),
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
