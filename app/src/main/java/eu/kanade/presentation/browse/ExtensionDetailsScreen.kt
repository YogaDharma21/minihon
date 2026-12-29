package eu.kanade.presentation.browse

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.DisplayMetrics
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.extension.interactor.ExtensionSourceItem
import eu.kanade.presentation.browse.components.BentoCardDefaults
import eu.kanade.presentation.browse.components.BentoFilterRail
import eu.kanade.presentation.browse.components.BentoSheetBadgePill
import eu.kanade.presentation.browse.components.ExtensionIcon
import eu.kanade.presentation.browse.components.LedgerStatusBar
import eu.kanade.presentation.browse.components.LedgerTone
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
import mihon.icons.materialsymbols.rounded.ArrowUpward
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.ContentCopy
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.DeleteSweep
import mihon.icons.materialsymbols.rounded.Eyeglasses2
import mihon.icons.materialsymbols.rounded.Info
import mihon.icons.materialsymbols.rounded.Numbers
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Search
import mihon.icons.materialsymbols.rounded.Security
import mihon.icons.materialsymbols.rounded.Settings
import mihon.icons.materialsymbols.rounded.Storage
import mihon.icons.materialsymbols.roundedfilled.Warning
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.util.plus
import java.util.Locale
import kotlin.math.min

private val KpiCardShape = RoundedCornerShape(18.dp)
private val AlertStripShape = RoundedCornerShape(13.dp)
private val DrawerShape = RoundedCornerShape(14.dp)
private val BadgeWellShape = RoundedCornerShape(8.dp)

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

    ScrollbarLazyColumn(
        contentPadding = contentPadding + PaddingValues(top = 4.dp, bottom = 24.dp),
    ) {
        if (extension.isObsolete) {
            item(key = "alert-obsolete") {
                ObsoleteAlertStrip(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }
        }

        if (extension.hasUpdate) {
            item(key = "alert-update") {
                UpdateAlertStrip(
                    installedVersion = extension.versionName,
                    availableUpdateVersion = state.availableUpdateVersion,
                    installStep = state.installStep,
                    onClickUpdate = onClickUpdate,
                    onClickCancelUpdate = onClickCancelUpdate,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }
        }

        item(key = "identity") {
            ExtensionIdentityStrip(
                extension = extension,
                onCopyDebugInfo = onCopyDebugInfo,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            )
        }

        item(key = "kpi-stage") {
            BentoKpiStage(
                extension = extension,
                availableUpdateVersion = state.availableUpdateVersion,
                installStep = state.installStep,
                enabledCount = enabledCount,
                totalSourceCount = sources.size,
                advisoryExpanded = advisoryExpanded,
                onToggleAdvisory = { advisoryExpanded = !advisoryExpanded },
                onClickUpdate = onClickUpdate,
                onClickCancelUpdate = onClickCancelUpdate,
                onClickStore = onClickStore,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            )
        }

        item(key = "privacy-cookies") {
            PrivacyAndCookiesCard(
                incognitoMode = state.isIncognito,
                cookieCount = state.cookieCount,
                cookieDomains = state.cookieDomains,
                onClickIncognito = onClickIncognito,
                onClickClearCookies = onClickClearCookies,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            )
        }

        item(key = "sources-header") {
            SourcesSectionHeader(
                enabledCount = enabledCount,
                totalCount = sources.size,
                onClickEnableAll = onClickEnableAll,
                onClickDisableAll = onClickDisableAll,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            )
        }

        if (showSourceFilters) {
            item(key = "sources-search") {
                SourceSearchPill(
                    query = searchQuery,
                    totalCount = sources.size,
                    onQueryChange = { searchQuery = it },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }

            item(key = "sources-filter-rail") {
                BentoFilterRail(
                    chips = filterChips,
                    selectedFilterId = effectiveFilterId,
                    onSelectFilter = { selectedFilterId = it.id },
                    modifier = Modifier.padding(bottom = 16.dp),
                )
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
private fun ObsoleteAlertStrip(
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val crimson = colorScheme.crimson
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AlertStripShape,
        color = crimson.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, crimson.copy(alpha = 0.34f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.Warning,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = crimson,
            )
            Text(
                text = stringResource(MR.strings.obsolete_extension_message),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colorScheme.onSurface,
                    fontSize = 12.5.sp,
                ),
            )
        }
    }
}

@Composable
private fun UpdateAlertStrip(
    installedVersion: String,
    availableUpdateVersion: String?,
    installStep: InstallStep,
    onClickUpdate: () -> Unit,
    onClickCancelUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val amber = colorScheme.amber
    val crimson = colorScheme.crimson
    val isUpdating = !installStep.isCompleted()
    val isError = installStep == InstallStep.Error
    val installedTag = formatExtensionVersion(installedVersion) ?: installedVersion
    val nextTag = availableUpdateVersion?.let { formatExtensionVersion(it) ?: it }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AlertStripShape,
        color = amber.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, amber.copy(alpha = 0.38f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = amber,
                    )
                    Text(
                        text = activeInstallStepLabel(installStep),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = colorScheme.onSurface,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                } else {
                    Text(
                        text = nextTag?.let { "$it · $installedTag" }
                            ?: stringResource(MR.strings.ext_updates_pending),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = amber,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }

            Surface(
                onClick = if (isUpdating) onClickCancelUpdate else onClickUpdate,
                shape = RoundedCornerShape(10.dp),
                color = if (isError) crimson.copy(alpha = 0.13f) else amber.copy(alpha = 0.12f),
                border = BorderStroke(
                    1.dp,
                    if (isError) crimson.copy(alpha = 0.34f) else amber.copy(alpha = 0.38f),
                ),
            ) {
                Text(
                    text = when {
                        isUpdating -> stringResource(MR.strings.action_cancel)
                        isError -> stringResource(MR.strings.action_retry)
                        else -> stringResource(MR.strings.ext_update)
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isError) crimson else amber,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ExtensionIdentityStrip(
    extension: Extension.Loaded,
    onCopyDebugInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExtensionIcon(
            extension = extension,
            density = DisplayMetrics.DENSITY_XXXHIGH,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp)),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = extension.name,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp,
                    ),
                )
                if (!extension.isShared) {
                    BentoSheetBadgePill(
                        text = stringResource(MR.strings.ext_installer_private),
                        containerColor = colorScheme.surfaceInset,
                        contentColor = colorScheme.onSurfaceVariant,
                        border = BentoCardDefaults.HairlineBorderColor,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onCopyDebugInfo)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = extension.pkgName,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    ),
                )
                Icon(
                    imageVector = MaterialSymbols.Rounded.ContentCopy,
                    contentDescription = stringResource(MR.strings.action_copy_to_clipboard),
                    modifier = Modifier.size(13.dp),
                    tint = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BentoKpiStage(
    extension: Extension.Loaded,
    availableUpdateVersion: String?,
    installStep: InstallStep,
    enabledCount: Int,
    totalSourceCount: Int,
    advisoryExpanded: Boolean,
    onToggleAdvisory: () -> Unit,
    onClickUpdate: () -> Unit,
    onClickCancelUpdate: () -> Unit,
    onClickStore: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val onSurface = colorScheme.onSurface
    val onSurfaceVariant = colorScheme.onSurfaceVariant
    val surfaceInset = colorScheme.surfaceInset
    val emerald = colorScheme.emerald
    val amber = colorScheme.amber
    val crimson = colorScheme.crimson
    val steelBlue = colorScheme.steelBlue
    val isUpdating = !installStep.isCompleted()
    val versionDisplay = formatExtensionVersion(extension.versionName) ?: extension.versionName
    val nextVersionDisplay = availableUpdateVersion?.let { formatExtensionVersion(it) ?: it }
    val versionSubtext = "lib ${extension.libVersion} · #${extension.versionCode}"

    val advisoryTone = resolveExtensionAdvisoryTone(extension.contentWarning)
    val advisoryColor = when (advisoryTone) {
        ExtensionAdvisoryTone.SAFE -> emerald
        ExtensionAdvisoryTone.MIXED -> amber
        ExtensionAdvisoryTone.NSFW -> crimson
    }
    val advisoryBg = advisoryColor.copy(alpha = 0.12f)
    val advisoryText = when (advisoryTone) {
        ExtensionAdvisoryTone.SAFE -> stringResource(MR.strings.ext_content_warning_safe)
        ExtensionAdvisoryTone.MIXED -> stringResource(MR.strings.ext_content_warning_mixed)
        ExtensionAdvisoryTone.NSFW -> stringResource(MR.strings.ext_content_warning_nsfw)
    }
    val contentWarningLabel = extension.contentWarning.label

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KpiCard(
                label = stringResource(MR.strings.ext_info_version),
                badgeIcon = if (extension.hasUpdate) {
                    MaterialSymbols.Rounded.ArrowUpward
                } else {
                    MaterialSymbols.Rounded.Numbers
                },
                badgeTint = if (extension.hasUpdate) amber else onSurfaceVariant,
                badgeBackground = if (extension.hasUpdate) amber.copy(alpha = 0.12f) else surfaceInset,
                border = if (extension.hasUpdate) {
                    BorderStroke(1.dp, amber.copy(alpha = 0.38f))
                } else {
                    BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor)
                },
                onClick = if (extension.hasUpdate) {
                    { if (isUpdating) onClickCancelUpdate() else onClickUpdate() }
                } else {
                    null
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                valueContent = {
                    Text(
                        text = versionDisplay,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = onSurface,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.6).sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                },
                subContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = versionSubtext,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = onSurfaceVariant,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        if (nextVersionDisplay != null) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "-> $nextVersionDisplay",
                                maxLines = 1,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = amber,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                },
            )

            KpiCard(
                label = stringResource(MR.strings.label_sources),
                badgeIcon = MaterialSymbols.Rounded.Public,
                badgeTint = emerald,
                badgeBackground = emerald.copy(alpha = 0.12f),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                valueContent = {
                    Text(
                        text = formatCoverageCount(enabledCount, totalSourceCount),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = onSurface,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.6).sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                },
                subContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = LocaleHelper.getSourceDisplayName(extension.lang, context),
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = onSurfaceVariant,
                                fontSize = 11.5.sp,
                            ),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$totalSourceCount total",
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = onSurfaceVariant,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KpiCard(
                label = "Repository",
                badgeIcon = MaterialSymbols.Rounded.Storage,
                badgeTint = steelBlue,
                badgeBackground = steelBlue.copy(alpha = 0.12f),
                onClick = onClickStore,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                valueContent = {
                    Text(
                        text = extension.store?.name ?: stringResource(MR.strings.local_source),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = if (extension.store != null) steelBlue else onSurfaceVariant,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp,
                        ),
                    )
                },
                subContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (extension.isShared) {
                                "Shared"
                            } else {
                                stringResource(MR.strings.ext_installer_private)
                            },
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = onSurfaceVariant,
                                fontSize = 11.5.sp,
                            ),
                        )
                        if (onClickStore != null) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Public,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = onSurfaceVariant,
                            )
                        }
                    }
                },
            )

            KpiCard(
                label = stringResource(MR.strings.ext_info_warning),
                badgeIcon = MaterialSymbols.Rounded.Security,
                badgeTint = advisoryColor,
                badgeBackground = advisoryBg,
                border = if (advisoryTone == ExtensionAdvisoryTone.NSFW) {
                    BorderStroke(1.dp, crimson.copy(alpha = 0.34f))
                } else {
                    BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor)
                },
                onClick = onToggleAdvisory,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                valueContent = {
                    Text(
                        text = advisoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = advisoryColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp,
                        ),
                    )
                },
                subContent = {
                    Text(
                        text = if (advisoryExpanded) "Hide note" else "Tap for details",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = onSurfaceVariant,
                            fontSize = 11.5.sp,
                        ),
                    )
                },
            )
        }

        AnimatedVisibility(visible = advisoryExpanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = DrawerShape,
                color = BentoCardDefaults.IconWellColor,
                border = BentoCardDefaults.IconWellBorder,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                contentWarningLabel?.title ?: MR.strings.ext_content_warning_safe,
                            ).uppercase(Locale.ROOT),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = advisoryColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.6.sp,
                            ),
                        )
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                            IconButton(
                                onClick = onToggleAdvisory,
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Close,
                                    contentDescription = stringResource(MR.strings.action_close),
                                    modifier = Modifier.size(14.dp),
                                    tint = onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Text(
                        text = contentWarningLabel?.description?.let { stringResource(it) }
                            ?: "Extension contains standard catalog metadata with no adult advisory.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = onSurfaceVariant,
                            fontSize = 13.sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    badgeIcon: ImageVector,
    badgeTint: Color,
    badgeBackground: Color,
    valueContent: @Composable () -> Unit,
    subContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    border: BorderStroke = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Surface(
        modifier = modifier.defaultMinSize(minHeight = 104.dp),
        shape = KpiCardShape,
        color = BentoCardDefaults.SurfaceColor,
        border = border,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(clickableModifier)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label.uppercase(Locale.ROOT),
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp,
                    ),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = BadgeWellShape,
                    color = badgeBackground,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = badgeTint,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            valueContent()
            Spacer(modifier = Modifier.height(6.dp))
            subContent()
        }
    }
}

@Composable
private fun PrivacyAndCookiesCard(
    incognitoMode: Boolean,
    cookieCount: Int,
    cookieDomains: List<String>,
    onClickIncognito: (Boolean) -> Unit,
    onClickClearCookies: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val onSurface = colorScheme.onSurface
    val onSurfaceVariant = colorScheme.onSurfaceVariant
    val surfaceInset = colorScheme.surfaceInset
    val emerald = colorScheme.emerald
    val canClearCookies = cookieCount > 0

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = KpiCardShape,
        color = BentoCardDefaults.SurfaceColor,
        border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClickIncognito(!incognitoMode) }
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = BadgeWellShape,
                    color = if (incognitoMode) emerald.copy(alpha = 0.12f) else surfaceInset,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Eyeglasses2,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (incognitoMode) emerald else onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = stringResource(MR.strings.pref_incognito_mode),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = onSurface,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Text(
                        text = stringResource(MR.strings.pref_incognito_mode_extension_summary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = onSurfaceVariant,
                            fontSize = 11.5.sp,
                        ),
                    )
                }

                Switch(
                    checked = incognitoMode,
                    onCheckedChange = onClickIncognito,
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = colorScheme.borderHairline,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        enabled = canClearCookies,
                        onClick = {
                            onClickClearCookies()
                            context.toast(MR.strings.cookies_cleared)
                        },
                    )
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = BadgeWellShape,
                    color = surfaceInset,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = stringResource(MR.strings.pref_clear_cookies),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (canClearCookies) onSurface else onSurfaceVariant,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    if (cookieDomains.isNotEmpty()) {
                        Text(
                            text = cookieDomains.joinToString(", "),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = onSurfaceVariant,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                            ),
                        )
                    }
                }

                Surface(
                    shape = BentoCardDefaults.PillShape,
                    color = surfaceInset,
                    border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
                ) {
                    Text(
                        text = cookieCount.toString(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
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
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(MR.strings.label_sources).uppercase(Locale.ROOT),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = onSurfaceVariant,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                ),
            )
            Text(
                text = formatCoverageCount(enabledCount, totalCount),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = onSurface,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (enabledCount < totalCount) {
                Text(
                    text = stringResource(MR.strings.action_enable_all),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onClickEnableAll)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = onSurface,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
            if (enabledCount > 0) {
                Text(
                    text = stringResource(MR.strings.action_disable_all),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onClickDisableAll)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SourceSearchPill(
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

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp),
        shape = CircleShape,
        color = colorScheme.surfaceInset,
        border = null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = null,
                tint = colorScheme.subtle,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (searchFieldState.text.isEmpty()) {
                    Text(
                        text = "Filter $totalCount sources...",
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
}

private fun LazyListScope.sourcesLedgerItems(
    sources: List<ExtensionSourceItem>,
    labelProvider: (ExtensionSourceItem) -> String,
    onClickSource: (sourceId: Long) -> Unit,
    onClickSourcePreferences: (sourceId: Long) -> Unit,
) {
    if (sources.isEmpty()) {
        item(key = "sources-ledger-empty") {
            Surface(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                shape = KpiCardShape,
                color = BentoCardDefaults.SurfaceColor,
                border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
            ) {
                Text(
                    text = stringResource(MR.strings.no_results_found),
                    modifier = Modifier.padding(15.dp),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
        return
    }

    itemsIndexed(
        items = sources,
        key = { _, item -> item.source.id },
        contentType = { _, _ -> "source-ledger-row" },
    ) { index, item ->
        val isFirst = index == 0
        val isLast = index == sources.lastIndex
        val rowShape = when {
            isFirst && isLast -> KpiCardShape
            isFirst -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
            isLast -> RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
            else -> RectangleShape
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(rowShape)
                .background(BentoCardDefaults.SurfaceColor)
                .ledgerItemBorder(
                    isFirst = isFirst,
                    isLast = isLast,
                    cornerRadius = 18.dp,
                    borderColor = BentoCardDefaults.HairlineBorderColor,
                ),
        ) {
            if (!isFirst) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.borderHairline,
                )
            }
            SourceLedgerRow(
                item = item,
                label = labelProvider(item),
                onClick = { onClickSource(item.source.id) },
                onClickPreferences = { onClickSourcePreferences(item.source.id) },
            )
        }
    }
}

private fun Modifier.ledgerItemBorder(
    isFirst: Boolean,
    isLast: Boolean,
    cornerRadius: Dp,
    borderColor: Color,
    strokeWidth: Dp = 1.dp,
): Modifier = drawWithContent {
    drawContent()
    val stroke = strokeWidth.toPx()
    val half = stroke / 2f
    val w = size.width
    val h = size.height
    val r = cornerRadius.toPx().coerceAtMost(min(w, h) / 2f)

    when {
        isFirst && isLast -> {
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(half, half),
                size = Size(w - stroke, h - stroke),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = stroke),
            )
        }
        isFirst -> {
            val path = Path().apply {
                moveTo(half, h)
                lineTo(half, half + r)
                arcTo(
                    rect = Rect(half, half, half + 2 * r, half + 2 * r),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false,
                )
                lineTo(w - half - r, half)
                arcTo(
                    rect = Rect(w - half - 2 * r, half, w - half, half + 2 * r),
                    startAngleDegrees = 270f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false,
                )
                lineTo(w - half, h)
            }
            drawPath(path = path, color = borderColor, style = Stroke(width = stroke))
        }
        isLast -> {
            val path = Path().apply {
                moveTo(half, 0f)
                lineTo(half, h - half - r)
                arcTo(
                    rect = Rect(half, h - half - 2 * r, half + 2 * r, h - half),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = -90f,
                    forceMoveTo = false,
                )
                lineTo(w - half - r, h - half)
                arcTo(
                    rect = Rect(w - half - 2 * r, h - half - 2 * r, w - half, h - half),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = -90f,
                    forceMoveTo = false,
                )
                lineTo(w - half, 0f)
            }
            drawPath(path = path, color = borderColor, style = Stroke(width = stroke))
        }
        else -> {
            drawLine(
                color = borderColor,
                start = Offset(half, 0f),
                end = Offset(half, h),
                strokeWidth = stroke,
            )
            drawLine(
                color = borderColor,
                start = Offset(w - half, 0f),
                end = Offset(w - half, h),
                strokeWidth = stroke,
            )
        }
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
            .padding(horizontal = 15.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LedgerStatusBar(tone = if (item.enabled) LedgerTone.Emerald else LedgerTone.Neutral)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                Text(
                    text = item.source.lang.uppercase(Locale.ROOT),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.subtle,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }

            if (!host.isNullOrBlank()) {
                Text(
                    text = host,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                    ),
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item.source is ConfigurableSource) {
                IconButton(onClick = onClickPreferences) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Settings,
                        contentDescription = stringResource(MR.strings.label_settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Switch(
                checked = item.enabled,
                onCheckedChange = null,
            )
        }
    }
}

@Composable
private fun activeInstallStepLabel(installStep: InstallStep): String = when (installStep) {
    InstallStep.Pending -> stringResource(MR.strings.ext_pending)
    InstallStep.Downloading -> stringResource(MR.strings.ext_downloading)
    InstallStep.Installing -> stringResource(MR.strings.ext_installing)
    else -> stringResource(MR.strings.ext_installing)
}
