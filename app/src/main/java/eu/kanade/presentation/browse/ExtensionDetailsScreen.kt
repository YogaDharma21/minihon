package eu.kanade.presentation.browse

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.DisplayMetrics
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.extension.interactor.ExtensionSourceItem
import eu.kanade.presentation.browse.components.ExtensionIcon
import eu.kanade.presentation.browse.components.extractSourceHost
import eu.kanade.presentation.browse.components.isHttpWebUrl
import eu.kanade.presentation.browse.components.label
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.InstallStep
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.browse.extension.details.ExtensionDetailsViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.toast
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.ContentCopy
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Info
import mihon.icons.materialsymbols.rounded.Search
import mihon.icons.materialsymbols.rounded.Settings
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.util.plus

@Composable
fun ExtensionDetailsScreen(
    navigateUp: () -> Unit,
    state: ExtensionDetailsViewModel.State.Success,
    onClickSourcePreferences: (sourceId: Long) -> Unit,
    onClickEnableAll: () -> Unit,
    onClickDisableAll: () -> Unit,
    onClickClearCookies: () -> Unit,
    onClickUninstall: () -> Unit,
    onClickSource: (sourceId: Long) -> Unit,
    onClickIncognito: (Boolean) -> Unit,
    onClickUpdate: () -> Unit = {},
    onClickCancelUpdate: () -> Unit = {},
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val extension = state.extension
    var showUninstallDialog by rememberSaveable(extension.pkgName) { mutableStateOf(false) }

    val copyDebugInfo = {
        context.copyToClipboard(
            label = "Extension Debug information",
            content = buildExtensionDebugInfo(extension),
        )
    }
    val onClickAppInfo = {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", extension.pkgName, null)
            context.startActivity(this)
        }
        Unit
    }.takeIf { extension.isShared }

    val onClickStore = extension.store
        ?.contact
        ?.website
        ?.trim()
        ?.takeIf(::isHttpWebUrl)
        ?.let { website ->
            {
                runCatching { uriHandler.openUri(website) }
                Unit
            }
        }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.label_extension_info),
                navigateUp = navigateUp,
                actions = {
                    IconButton(onClick = copyDebugInfo) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.ContentCopy,
                            contentDescription = stringResource(MR.strings.action_copy_to_clipboard),
                        )
                    }
                    if (onClickAppInfo != null) {
                        IconButton(onClick = onClickAppInfo) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Info,
                                contentDescription = stringResource(MR.strings.ext_app_info),
                            )
                        }
                    }
                    IconButton(onClick = { showUninstallDialog = true }) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Delete,
                            contentDescription = stringResource(MR.strings.ext_uninstall),
                            tint = MaterialTheme.colorScheme.crimson,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        ExtensionDetailsContent(
            contentPadding = paddingValues,
            state = state,
            onCopyDebugInfo = copyDebugInfo,
            onClickStore = onClickStore,
            onClickUpdate = onClickUpdate,
            onClickCancelUpdate = onClickCancelUpdate,
            onClickIncognito = onClickIncognito,
            onClickClearCookies = onClickClearCookies,
            onClickEnableAll = onClickEnableAll,
            onClickDisableAll = onClickDisableAll,
            onClickUninstall = { showUninstallDialog = true },
            onClickSourcePreferences = onClickSourcePreferences,
            onClickSource = onClickSource,
        )
    }

    if (showUninstallDialog) {
        AlertDialog(
            onDismissRequest = { showUninstallDialog = false },
            title = {
                Text(text = stringResource(MR.strings.ext_confirm_remove))
            },
            text = {
                Text(text = stringResource(MR.strings.remove_private_extension_message, extension.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUninstallDialog = false
                        onClickUninstall()
                    },
                ) {
                    Text(text = stringResource(MR.strings.ext_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUninstallDialog = false }) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ExtensionDetailsContent(
    contentPadding: PaddingValues,
    state: ExtensionDetailsViewModel.State.Success,
    onCopyDebugInfo: () -> Unit,
    onClickStore: (() -> Unit)?,
    onClickUpdate: () -> Unit,
    onClickCancelUpdate: () -> Unit,
    onClickIncognito: (Boolean) -> Unit,
    onClickClearCookies: () -> Unit,
    onClickEnableAll: () -> Unit,
    onClickDisableAll: () -> Unit,
    onClickUninstall: () -> Unit,
    onClickSourcePreferences: (sourceId: Long) -> Unit,
    onClickSource: (sourceId: Long) -> Unit,
) {
    val context = LocalContext.current
    val extension = state.extension
    val sources = state.sources

    var advisoryExpanded by rememberSaveable(extension.pkgName) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(extension.pkgName) { mutableStateOf("") }
    var selectedFilterId by rememberSaveable(extension.pkgName) {
        mutableStateOf(EXTENSION_SOURCE_FILTER_ALL)
    }

    val enabledCount = remember(sources) { sources.count { it.enabled } }
    val configurableCount = remember(sources) { sources.count { it.source is ConfigurableSource } }
    val showSourceFilters = sources.size > 2

    val filterChips = remember(sources.size, enabledCount, configurableCount) {
        buildExtensionSourceFilterChips(
            totalCount = sources.size,
            enabledCount = enabledCount,
            configurableCount = configurableCount,
        )
    }
    val effectiveFilterId = if (showSourceFilters) {
        resolveEffectiveSourceFilterId(filterChips, selectedFilterId)
    } else {
        EXTENSION_SOURCE_FILTER_ALL
    }
    val effectiveQuery = if (showSourceFilters) searchQuery else ""

    val sourceLabels = remember(sources, context) {
        sources.associate { item ->
            val label = if (item.labelAsName) {
                item.source.toString()
            } else {
                LocaleHelper.getSourceDisplayName(item.source.lang, context)
            }
            item.source.id to label
        }
    }

    val labelProvider = remember(sourceLabels) {
        { item: ExtensionSourceItem ->
            sourceLabels[item.source.id] ?: item.source.toString()
        }
    }

    val filteredSources = remember(sources, effectiveFilterId, effectiveQuery, labelProvider) {
        filterExtensionSources(
            sources = sources,
            filterId = effectiveFilterId,
            query = effectiveQuery,
            labelProvider = labelProvider,
        )
    }

    val isUpdating = !state.installStep.isCompleted()
    val isUpdateError = state.installStep == InstallStep.Error
    val versionText = formatExtensionVersion(extension.versionName) ?: extension.versionName
    val advisoryTone = resolveExtensionAdvisoryTone(extension.contentWarning)
    val advisoryColor = when (advisoryTone) {
        ExtensionAdvisoryTone.SAFE -> MaterialTheme.colorScheme.emerald
        ExtensionAdvisoryTone.MIXED -> MaterialTheme.colorScheme.amber
        ExtensionAdvisoryTone.NSFW -> MaterialTheme.colorScheme.crimson
    }
    val advisoryText = when (advisoryTone) {
        ExtensionAdvisoryTone.SAFE -> stringResource(MR.strings.ext_content_warning_safe)
        ExtensionAdvisoryTone.MIXED -> stringResource(MR.strings.ext_content_warning_mixed)
        ExtensionAdvisoryTone.NSFW -> stringResource(MR.strings.ext_content_warning_nsfw)
    }

    ScrollbarLazyColumn(
        contentPadding = contentPadding + PaddingValues(bottom = 32.dp),
    ) {
        item(key = "identity") {
            ExtensionIdentityHeader(
                extension = extension,
                onCopyDebugInfo = onCopyDebugInfo,
            )
            HairlineDivider()
        }

        if (extension.isObsolete) {
            item(key = "alert-obsolete") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(MR.strings.obsolete_extension_message),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.crimson,
                        ),
                    )
                }
                HairlineDivider()
            }
        }

        item(key = "meta-version") {
            ExtensionKeyValueRow(
                label = stringResource(MR.strings.ext_info_version),
                value = versionText,
                trailingAction = if (extension.hasUpdate) {
                    {
                        if (isUpdating) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable(onClick = onClickCancelUpdate),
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
                                        textDecoration = TextDecoration.Underline,
                                    ),
                                    color = MaterialTheme.colorScheme.subtle,
                                )
                            }
                        } else {
                            UnderlinedActionText(
                                text = if (isUpdateError) {
                                    stringResource(MR.strings.action_retry)
                                } else {
                                    stringResource(MR.strings.ext_update)
                                },
                                color = if (isUpdateError) {
                                    MaterialTheme.colorScheme.crimson
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                onClick = onClickUpdate,
                            )
                        }
                    }
                } else {
                    null
                },
            )
            HairlineDivider()
        }

        item(key = "meta-language") {
            ExtensionKeyValueRow(
                label = stringResource(MR.strings.ext_info_language),
                value = LocaleHelper.getSourceDisplayName(extension.lang, context),
            )
            HairlineDivider()
        }

        item(key = "meta-sources") {
            ExtensionKeyValueRow(
                label = stringResource(MR.strings.label_sources),
                value = formatCoverageCount(enabledCount, sources.size),
            )
            HairlineDivider()
        }

        if (extension.store != null || onClickStore != null) {
            item(key = "meta-repository") {
                ExtensionKeyValueRow(
                    label = "Repository",
                    value = extension.store?.name ?: stringResource(MR.strings.local_source),
                    onClick = onClickStore,
                )
                HairlineDivider()
            }
        }

        item(key = "meta-warning") {
            Column(modifier = Modifier.fillMaxWidth()) {
                ExtensionKeyValueRow(
                    label = stringResource(MR.strings.ext_info_warning),
                    value = advisoryText,
                    valueColor = advisoryColor,
                    onClick = { advisoryExpanded = !advisoryExpanded },
                )
                AnimatedVisibility(visible = advisoryExpanded) {
                    val contentWarningLabel = extension.contentWarning.label
                    Text(
                        text = contentWarningLabel?.description?.let { stringResource(it) }
                            ?: "Extension contains standard catalog metadata with no adult advisory.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.subtle,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
                    )
                }
            }
            HairlineDivider()
        }

        item(key = "privacy-incognito") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClickIncognito(!state.isIncognito) }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(MR.strings.pref_incognito_mode),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                    Text(
                        text = stringResource(MR.strings.pref_incognito_mode_extension_summary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.subtle,
                        ),
                    )
                }
                Switch(
                    checked = state.isIncognito,
                    onCheckedChange = onClickIncognito,
                )
            }
            HairlineDivider()
        }

        item(key = "privacy-cookies") {
            val canClearCookies = state.cookieCount > 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(MR.strings.pref_clear_cookies),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = if (canClearCookies) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.subtle
                            },
                        ),
                    )
                    if (state.cookieDomains.isNotEmpty()) {
                        Text(
                            text = state.cookieDomains.joinToString(", "),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.subtle,
                            ),
                        )
                    }
                }
                Text(
                    text = state.cookieCount.toString(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                        color = MaterialTheme.colorScheme.subtle,
                    ),
                )
                if (canClearCookies) {
                    UnderlinedActionText(
                        text = stringResource(MR.strings.action_reset),
                        onClick = {
                            onClickClearCookies()
                            context.toast(MR.strings.cookies_cleared)
                        },
                    )
                }
            }
            HairlineDivider()
        }

        item(key = "action-uninstall") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 15.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = extension.pkgName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.subtle,
                    ),
                )
                Spacer(modifier = Modifier.width(12.dp))
                UnderlinedActionText(
                    text = stringResource(MR.strings.ext_uninstall),
                    color = MaterialTheme.colorScheme.crimson,
                    onClick = onClickUninstall,
                )
            }
            HairlineDivider()
        }

        item(key = "sources-header") {
            SourcesSectionHeader(
                enabledCount = enabledCount,
                totalCount = sources.size,
                onClickEnableAll = onClickEnableAll,
                onClickDisableAll = onClickDisableAll,
            )
            HairlineDivider()
        }

        if (showSourceFilters) {
            item(key = "sources-search") {
                SourceSearchRow(
                    query = searchQuery,
                    totalCount = sources.size,
                    onQueryChange = { searchQuery = it },
                )
                HairlineDivider()
            }

            item(key = "sources-filter-tabs") {
                val filterTabs = remember(filterChips) {
                    filterChips.map { SourceFilterTab(id = it.id, label = it.label.substringBefore(" (")) }
                }
                SourceFilterTabsRow(
                    chips = filterTabs,
                    selectedFilterId = effectiveFilterId,
                    onSelectFilter = { selectedFilterId = it.id },
                )
                HairlineDivider()
            }
        }

        sourcesLedgerItems(
            sources = filteredSources,
            labelProvider = labelProvider,
            onClickSource = onClickSource,
            onClickSourcePreferences = onClickSourcePreferences,
        )
    }
}

@Composable
private fun HairlineDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.borderHairline,
    )
}

@Composable
private fun UnderlinedActionText(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(
        text = text,
        maxLines = 1,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            textDecoration = TextDecoration.Underline,
            fontFeatureSettings = "tnum",
        ),
        color = color,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
    )
}

@Composable
private fun ExtensionIdentityHeader(
    extension: Extension.Loaded,
    onCopyDebugInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExtensionIcon(
            extension = extension,
            density = DisplayMetrics.DENSITY_XXXHIGH,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(6.dp)),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = extension.name,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Normal,
                ),
            )
            Text(
                text = "lib ${extension.libVersion} · #${extension.versionCode}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.subtle,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                ),
                modifier = Modifier.clickable(onClick = onCopyDebugInfo),
            )
        }
    }
}

@Composable
private fun ExtensionKeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.subtle,
            ),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum",
                color = valueColor,
            ),
        )
        if (trailingAction != null) {
            trailingAction()
        }
    }
}

@Composable
private fun SourcesSectionHeader(
    enabledCount: Int,
    totalCount: Int,
    onClickEnableAll: () -> Unit,
    onClickDisableAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(MR.strings.label_sources),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.subtle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Text(
                text = formatCoverageCount(enabledCount, totalCount),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.subtle,
                    fontSize = 11.sp,
                    fontFeatureSettings = "tnum",
                ),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (enabledCount < totalCount) {
                UnderlinedActionText(
                    text = stringResource(MR.strings.action_enable_all),
                    onClick = onClickEnableAll,
                )
            }
            if (enabledCount > 0) {
                UnderlinedActionText(
                    text = stringResource(MR.strings.action_disable_all),
                    color = MaterialTheme.colorScheme.subtle,
                    onClick = onClickDisableAll,
                )
            }
        }
    }
}

@Composable
private fun SourceSearchRow(
    query: String,
    totalCount: Int,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val searchFieldState = rememberTextFieldState(query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(searchFieldState) {
        snapshotFlow { searchFieldState.text.toString() }
            .collect { currentOnQueryChange(it) }
    }
    LaunchedEffect(query) {
        if (query != searchFieldState.text.toString()) {
            searchFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MaterialSymbols.Rounded.Search,
            contentDescription = null,
            tint = colorScheme.subtle,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (searchFieldState.text.isEmpty()) {
                Text(
                    text = "Filter $totalCount sources",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colorScheme.subtle,
                        fontSize = 13.sp,
                    ),
                    maxLines = 1,
                )
            }
            BasicTextField(
                state = searchFieldState,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = colorScheme.onSurface,
                    fontSize = 13.sp,
                ),
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = SolidColor(colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
        }
        if (searchFieldState.text.isNotEmpty()) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                IconButton(
                    onClick = {
                        searchFieldState.clearText()
                        onQueryChange("")
                    },
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = stringResource(MR.strings.action_cancel),
                        tint = colorScheme.subtle,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

private data class SourceFilterTab(
    val id: String,
    val label: String,
)

@Composable
private fun SourceFilterTabsRow(
    chips: List<SourceFilterTab>,
    selectedFilterId: String,
    onSelectFilter: (SourceFilterTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chips.forEach { chip ->
            val selected = chip.id == selectedFilterId
            Text(
                text = chip.label,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    fontFeatureSettings = "tnum",
                    textDecoration = if (selected) TextDecoration.Underline else TextDecoration.None,
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.subtle,
                modifier = Modifier
                    .clickable { onSelectFilter(chip) }
                    .padding(vertical = 2.dp),
            )
        }
    }
}

private fun LazyListScope.sourcesLedgerItems(
    sources: List<ExtensionSourceItem>,
    labelProvider: (ExtensionSourceItem) -> String,
    onClickSource: (sourceId: Long) -> Unit,
    onClickSourcePreferences: (sourceId: Long) -> Unit,
) {
    if (sources.isEmpty()) {
        item(key = "sources-ledger-empty") {
            Text(
                text = stringResource(MR.strings.no_results_found),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.subtle,
                ),
            )
        }
        return
    }

    items(
        items = sources,
        key = { item -> item.source.id },
        contentType = { "source-ledger-row" },
    ) { item ->
        SourceLedgerRow(
            item = item,
            label = labelProvider(item),
            onClick = { onClickSource(item.source.id) },
            onClickPreferences = { onClickSourcePreferences(item.source.id) },
        )
        HairlineDivider()
    }
}

@Composable
private fun SourceLedgerRow(
    item: ExtensionSourceItem,
    label: String,
    onClick: () -> Unit,
    onClickPreferences: () -> Unit,
) {
    val host = remember(item.source) {
        val homeUrl = (item.source as? HttpSource)?.let { httpSource ->
            runCatching { httpSource.getHomeUrl() }.getOrNull()
        }
        extractSourceHost(homeUrl)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                ),
            )
            if (!host.isNullOrBlank()) {
                Text(
                    text = host,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.subtle,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
        }

        if (item.source is ConfigurableSource) {
            IconButton(
                onClick = onClickPreferences,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Settings,
                    contentDescription = stringResource(MR.strings.label_settings),
                    tint = MaterialTheme.colorScheme.subtle,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Switch(
            checked = item.enabled,
            onCheckedChange = null,
        )
    }
}
