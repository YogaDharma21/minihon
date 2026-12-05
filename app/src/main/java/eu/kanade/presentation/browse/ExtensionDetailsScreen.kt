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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.extension.interactor.ExtensionSourceItem
import eu.kanade.presentation.browse.components.BentoCardDefaults
import eu.kanade.presentation.browse.components.BentoFilterRail
import eu.kanade.presentation.browse.components.BentoSheetBadgePill
import eu.kanade.presentation.browse.components.ExtensionIcon
import eu.kanade.presentation.browse.components.label
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.InstallStep
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.browse.extension.details.ExtensionDetailsViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.util.system.copyToClipboard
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
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.util.plus
import java.util.Locale

private val ForegroundColor = Color(0xFFF4F4F2)
private val MutedForegroundColor = Color(0xFF8A8C92)
private val SubtleForegroundColor = Color(0xFF5F6065)
private val InsetRowColor = Color(0x09FFFFFF)
private val SubtleDividerColor = Color(0x0BFFFFFF)
private val InactiveIndicatorColor = Color(0x14FFFFFF)

private val EmeraldColor = Color(0xFFA9BFA9)
private val EmeraldBgColor = Color(0x1FA9BFA9)
private val AmberColor = Color(0xFFD2BD93)
private val AmberBgColor = Color(0x1FD2BD93)
private val AmberBorderColor = Color(0x61D2BD93)
private val CrimsonColor = Color(0xFFC99A90)
private val CrimsonBgColor = Color(0x21C99A90)
private val CrimsonBorderColor = Color(0x57C99A90)
private val SteelBlueColor = Color(0xFFA6B0BD)
private val SteelBlueBgColor = Color(0x1FA6B0BD)

private val KpiCardShape = RoundedCornerShape(18.dp)
private val AlertStripShape = RoundedCornerShape(13.dp)
private val DrawerShape = RoundedCornerShape(14.dp)
private val BadgeWellShape = RoundedCornerShape(8.dp)
private val IdentityIconWellShape = RoundedCornerShape(14.dp)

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
        ?.takeIf { it.isNotBlank() }
        ?.let { website -> { uriHandler.openUri(website) } }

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
                    IconButton(onClick = onClickUninstall) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Delete,
                            contentDescription = stringResource(MR.strings.ext_uninstall),
                            tint = CrimsonColor,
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

    val labelProvider = remember(context) {
        { item: ExtensionSourceItem ->
            if (item.labelAsName) {
                item.source.toString()
            } else {
                LocaleHelper.getSourceDisplayName(item.source.lang, context)
            }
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (extension.isObsolete) {
            item(key = "alert-obsolete") {
                ObsoleteAlertStrip(
                    modifier = Modifier.padding(horizontal = 16.dp),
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
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        item(key = "identity") {
            ExtensionIdentityStrip(
                extension = extension,
                onCopyDebugInfo = onCopyDebugInfo,
                modifier = Modifier.padding(horizontal = 16.dp),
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
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item(key = "privacy-cookies") {
            PrivacyAndCookiesCard(
                incognitoMode = state.isIncognito,
                cookieCount = state.cookieCount,
                cookieDomains = state.cookieDomains,
                onClickIncognito = onClickIncognito,
                onClickClearCookies = onClickClearCookies,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item(key = "sources-header") {
            SourcesSectionHeader(
                enabledCount = enabledCount,
                totalCount = sources.size,
                onClickEnableAll = onClickEnableAll,
                onClickDisableAll = onClickDisableAll,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        if (showSourceFilters) {
            item(key = "sources-search") {
                SourceSearchPill(
                    query = searchQuery,
                    totalCount = sources.size,
                    onQueryChange = { searchQuery = it },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item(key = "sources-filter-rail") {
                BentoFilterRail(
                    chips = filterChips,
                    selectedFilterId = effectiveFilterId,
                    onSelectFilter = { selectedFilterId = it.id },
                )
            }
        }

        item(key = "sources-ledger") {
            SourcesLedgerCard(
                sources = filteredSources,
                labelProvider = labelProvider,
                onClickSource = onClickSource,
                onClickSourcePreferences = onClickSourcePreferences,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun ObsoleteAlertStrip(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AlertStripShape,
        color = CrimsonBgColor,
        border = BorderStroke(1.dp, CrimsonBorderColor),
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
                tint = CrimsonColor,
            )
            Text(
                text = stringResource(MR.strings.obsolete_extension_message),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = ForegroundColor,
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
    val isUpdating = !installStep.isCompleted()
    val isError = installStep == InstallStep.Error
    val installedTag = formatExtensionVersion(installedVersion) ?: installedVersion
    val nextTag = availableUpdateVersion?.let { formatExtensionVersion(it) ?: it }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AlertStripShape,
        color = AmberBgColor,
        border = BorderStroke(1.dp, AmberBorderColor),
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
                        color = AmberColor,
                    )
                    Text(
                        text = activeInstallStepLabel(installStep),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ForegroundColor,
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
                            color = AmberColor,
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
                color = if (isError) CrimsonBgColor else AmberBgColor,
                border = BorderStroke(1.dp, if (isError) CrimsonBorderColor else AmberBorderColor),
            ) {
                Text(
                    text = when {
                        isUpdating -> stringResource(MR.strings.action_cancel)
                        isError -> stringResource(MR.strings.action_retry)
                        else -> stringResource(MR.strings.ext_update)
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isError) CrimsonColor else AmberColor,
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(52.dp),
            shape = IdentityIconWellShape,
            color = BentoCardDefaults.IconWellColor,
            border = BentoCardDefaults.IconWellBorder,
        ) {
            Box(contentAlignment = Alignment.Center) {
                ExtensionIcon(
                    extension = extension,
                    density = DisplayMetrics.DENSITY_XXXHIGH,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            }
        }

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
                        color = ForegroundColor,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp,
                    ),
                )
                if (!extension.isShared) {
                    BentoSheetBadgePill(
                        text = stringResource(MR.strings.ext_installer_private),
                        containerColor = InsetRowColor,
                        contentColor = MutedForegroundColor,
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
                        color = MutedForegroundColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    ),
                )
                Icon(
                    imageVector = MaterialSymbols.Rounded.ContentCopy,
                    contentDescription = stringResource(MR.strings.action_copy_to_clipboard),
                    modifier = Modifier.size(13.dp),
                    tint = MutedForegroundColor,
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
    val isUpdating = !installStep.isCompleted()
    val versionDisplay = formatExtensionVersion(extension.versionName) ?: extension.versionName
    val nextVersionDisplay = availableUpdateVersion?.let { formatExtensionVersion(it) ?: it }
    val versionSubtext = "lib ${extension.libVersion} · #${extension.versionCode}"

    val advisoryTone = resolveExtensionAdvisoryTone(extension.contentWarning)
    val advisoryColor = when (advisoryTone) {
        ExtensionAdvisoryTone.SAFE -> EmeraldColor
        ExtensionAdvisoryTone.MIXED -> AmberColor
        ExtensionAdvisoryTone.NSFW -> CrimsonColor
    }
    val advisoryBg = when (advisoryTone) {
        ExtensionAdvisoryTone.SAFE -> EmeraldBgColor
        ExtensionAdvisoryTone.MIXED -> AmberBgColor
        ExtensionAdvisoryTone.NSFW -> CrimsonBgColor
    }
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
                badgeTint = if (extension.hasUpdate) AmberColor else MutedForegroundColor,
                badgeBackground = if (extension.hasUpdate) AmberBgColor else InsetRowColor,
                border = if (extension.hasUpdate) {
                    BorderStroke(1.dp, AmberBorderColor)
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
                            color = ForegroundColor,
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
                                color = MutedForegroundColor,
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
                                    color = AmberColor,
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
                badgeTint = EmeraldColor,
                badgeBackground = EmeraldBgColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                valueContent = {
                    Text(
                        text = formatCoverageCount(enabledCount, totalSourceCount),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = ForegroundColor,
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
                                color = MutedForegroundColor,
                                fontSize = 11.5.sp,
                            ),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$totalSourceCount total",
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MutedForegroundColor,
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
                badgeTint = SteelBlueColor,
                badgeBackground = SteelBlueBgColor,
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
                            color = if (extension.store != null) SteelBlueColor else MutedForegroundColor,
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
                                color = MutedForegroundColor,
                                fontSize = 11.5.sp,
                            ),
                        )
                        if (onClickStore != null) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Public,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MutedForegroundColor,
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
                    BorderStroke(1.dp, CrimsonBorderColor)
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
                            color = MutedForegroundColor,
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
                                    tint = MutedForegroundColor,
                                )
                            }
                        }
                    }

                    Text(
                        text = contentWarningLabel?.description?.let { stringResource(it) }
                            ?: "Extension contains standard catalog metadata with no adult advisory.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MutedForegroundColor,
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
                        color = MutedForegroundColor,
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
                    color = if (incognitoMode) EmeraldBgColor else InsetRowColor,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Eyeglasses2,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (incognitoMode) EmeraldColor else MutedForegroundColor,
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
                            color = ForegroundColor,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Text(
                        text = stringResource(MR.strings.pref_incognito_mode_extension_summary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MutedForegroundColor,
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
                color = SubtleDividerColor,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClickClearCookies)
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = BadgeWellShape,
                    color = InsetRowColor,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MutedForegroundColor,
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
                            color = ForegroundColor,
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
                                color = MutedForegroundColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                            ),
                        )
                    }
                }

                Surface(
                    shape = BentoCardDefaults.PillShape,
                    color = InsetRowColor,
                    border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
                ) {
                    Text(
                        text = cookieCount.toString(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MutedForegroundColor,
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
                    color = MutedForegroundColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                ),
            )
            Text(
                text = formatCoverageCount(enabledCount, totalCount),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = ForegroundColor,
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
                        color = ForegroundColor,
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
                        color = MutedForegroundColor,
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
        color = MaterialTheme.colorScheme.surfaceInset,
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
                tint = SubtleForegroundColor,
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
                            color = SubtleForegroundColor,
                            fontSize = 13.sp,
                        ),
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    state = searchFieldState,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = ForegroundColor,
                        fontSize = 13.sp,
                    ),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cursorBrush = SolidColor(ForegroundColor),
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
                            tint = SubtleForegroundColor,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SourcesLedgerCard(
    sources: List<ExtensionSourceItem>,
    labelProvider: (ExtensionSourceItem) -> String,
    onClickSource: (sourceId: Long) -> Unit,
    onClickSourcePreferences: (sourceId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = KpiCardShape,
        color = BentoCardDefaults.SurfaceColor,
        border = BorderStroke(1.dp, BentoCardDefaults.HairlineBorderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (sources.isEmpty()) {
                Text(
                    text = stringResource(MR.strings.no_results_found),
                    modifier = Modifier.padding(15.dp),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MutedForegroundColor,
                    ),
                )
            } else {
                sources.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = SubtleDividerColor,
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
        extractSourceHost((item.source as? HttpSource)?.getHomeUrl())
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .clip(BentoCardDefaults.PillShape)
                .background(if (item.enabled) EmeraldColor else InactiveIndicatorColor),
        )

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
                        color = ForegroundColor,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                Text(
                    text = item.source.lang.uppercase(Locale.ROOT),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = SubtleForegroundColor,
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
                        color = MutedForegroundColor,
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
                        tint = MutedForegroundColor,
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
