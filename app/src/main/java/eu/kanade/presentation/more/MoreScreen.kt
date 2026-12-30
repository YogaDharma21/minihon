package eu.kanade.presentation.more

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.more.settings.DownloadQueueTone
import eu.kanade.presentation.more.settings.MoreHubEntry
import eu.kanade.presentation.more.settings.MoreResourceItem
import eu.kanade.presentation.more.settings.MoreUtilityItem
import eu.kanade.presentation.more.settings.SettingsHubRow
import eu.kanade.presentation.more.settings.SettingsMainDestination
import eu.kanade.presentation.more.settings.SettingsSectionList
import eu.kanade.presentation.more.settings.asString
import eu.kanade.presentation.more.settings.partitionMoreHubSections
import eu.kanade.presentation.more.settings.resolveDownloadQueuePresentation
import eu.kanade.presentation.more.settings.screen.about.AboutScreen
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import eu.kanade.presentation.more.settings.widget.SwitchPreferenceWidget
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.core.common.Constants
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.LocalFloatingDockBottomPadding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.amber
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.tabular

@Composable
fun MoreScreen(
    downloadQueueStateProvider: () -> DownloadQueueState,
    onClickDownloadQueue: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
    onClickAppearance: () -> Unit,
    onClickLibrarySettings: () -> Unit,
    onClickReaderSettings: () -> Unit,
    onClickDownloadsSettings: () -> Unit,
    onClickTrackingSettings: () -> Unit,
    onClickBrowseSettings: () -> Unit,
    onClickDataAndStorage: () -> Unit,
    onClickSecurity: () -> Unit,
    onClickAdvanced: () -> Unit,
    onClickSupport: () -> Unit,
    onClickAbout: () -> Unit,
    onClickSearch: (() -> Unit)? = null,
    onNavigateUp: (() -> Unit)? = null,
    downloadedOnly: Boolean = false,
    onToggleDownloadedOnly: (Boolean) -> Unit = {},
    incognitoMode: Boolean = false,
    onToggleIncognitoMode: (Boolean) -> Unit = {},
) {
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    val sections = remember { partitionMoreHubSections() }

    ScrollChromeScaffold(
        topBar = {
            AppBar(
                title = stringResource(MR.strings.label_settings),
                navigateUp = onNavigateUp,
                actions = {
                    if (onClickSearch != null) {
                        AppBarActions(
                            listOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_search),
                                    icon = MaterialSymbols.Rounded.Search,
                                    onClick = onClickSearch,
                                ),
                            ),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        ScrollbarLazyColumn(
            state = listState,
            contentPadding = contentPadding,
        ) {
            item(key = "header_quick_access") {
                PreferenceGroupHeader(title = stringResource(MR.strings.pref_section_quick_access))
            }
            item(key = "card_quick_toggles") {
                SettingsSectionList(items = listOf(0, 1)) { index ->
                    if (index == 0) {
                        SwitchPreferenceWidget(
                            title = stringResource(MR.strings.label_downloaded_only),
                            checked = downloadedOnly,
                            onCheckedChanged = onToggleDownloadedOnly,
                        )
                    } else {
                        SwitchPreferenceWidget(
                            title = stringResource(MR.strings.pref_incognito_mode),
                            checked = incognitoMode,
                            onCheckedChanged = onToggleIncognitoMode,
                        )
                    }
                }
            }
            item(key = "spacer_quick_toggles") {
                Spacer(modifier = Modifier.height(12.dp))
            }
            item(key = "card_quick_access") {
                SettingsSectionList(items = MoreUtilityItem.entries) { item ->
                    when (item) {
                        MoreUtilityItem.DownloadQueue -> {
                            DownloadQueueUtilityRow(
                                downloadQueueState = downloadQueueStateProvider(),
                                onClick = onClickDownloadQueue,
                            )
                        }
                        MoreUtilityItem.Categories,
                        MoreUtilityItem.Statistics,
                        -> {
                            SettingsHubRow(
                                title = stringResource(item.titleRes),
                                onClick = if (item == MoreUtilityItem.Categories) {
                                    onClickCategories
                                } else {
                                    onClickStats
                                },
                            )
                        }
                    }
                }
            }
            item(key = "spacer_quick_access") {
                Spacer(modifier = Modifier.height(16.dp))
            }

            sections.fastForEachIndexed { index, group ->
                item(key = "header_${group.section.name}") {
                    PreferenceGroupHeader(title = stringResource(group.section.titleRes))
                }
                item(key = "card_${group.section.name}") {
                    SettingsSectionList(items = group.items) { entry ->
                        when (entry) {
                            is MoreHubEntry.Settings -> {
                                val destination = entry.destination
                                val onClick = when (destination) {
                                    SettingsMainDestination.Appearance -> onClickAppearance
                                    SettingsMainDestination.Library -> onClickLibrarySettings
                                    SettingsMainDestination.Reader -> onClickReaderSettings
                                    SettingsMainDestination.Downloads -> onClickDownloadsSettings
                                    SettingsMainDestination.Tracking -> onClickTrackingSettings
                                    SettingsMainDestination.Browse -> onClickBrowseSettings
                                    SettingsMainDestination.DataAndStorage -> onClickDataAndStorage
                                    SettingsMainDestination.Security -> onClickSecurity
                                    SettingsMainDestination.Advanced -> onClickAdvanced
                                    SettingsMainDestination.About -> onClickAbout
                                }
                                val versionLabel = if (destination == SettingsMainDestination.About) {
                                    AboutScreen.getVersionName(buildTime = null)
                                } else {
                                    null
                                }
                                SettingsHubRow(
                                    title = stringResource(destination.titleRes),
                                    trailingContent = if (versionLabel != null) {
                                        {
                                            Text(
                                                text = versionLabel,
                                                color = MaterialTheme.colorScheme.subtle,
                                                style = MaterialTheme.typography.tabular.copy(
                                                    fontSize = 12.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                ),
                                                maxLines = 1,
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = onClick,
                                )
                            }
                            is MoreHubEntry.Resource -> {
                                val resource = entry.resource
                                val onClick = when (resource) {
                                    MoreResourceItem.SupportUs -> onClickSupport
                                    MoreResourceItem.Help -> {
                                        { uriHandler.openUri(Constants.URL_HELP) }
                                    }
                                }
                                SettingsHubRow(
                                    title = stringResource(resource.titleRes),
                                    onClick = onClick,
                                )
                            }
                        }
                    }
                }
                if (index < sections.lastIndex) {
                    item(key = "spacer_${group.section.name}") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp + LocalFloatingDockBottomPadding.current))
            }
        }
    }
}

internal data class DownloadQueueVisualStyle(
    val iconTint: Color,
)

internal fun resolveDownloadQueueVisualStyle(
    tone: DownloadQueueTone,
    onSurface: Color,
    emerald: Color,
    amber: Color,
): DownloadQueueVisualStyle {
    return when (tone) {
        DownloadQueueTone.Emerald -> DownloadQueueVisualStyle(iconTint = emerald)
        DownloadQueueTone.Amber -> DownloadQueueVisualStyle(iconTint = amber)
        DownloadQueueTone.Neutral -> DownloadQueueVisualStyle(iconTint = onSurface)
    }
}

@Composable
private fun DownloadQueueUtilityRow(
    downloadQueueState: DownloadQueueState,
    onClick: () -> Unit,
) {
    val presentation = resolveDownloadQueuePresentation(downloadQueueState)
    val style = resolveDownloadQueueVisualStyle(
        tone = presentation.tone,
        onSurface = MaterialTheme.colorScheme.subtle,
        emerald = MaterialTheme.colorScheme.emerald,
        amber = MaterialTheme.colorScheme.amber,
    )
    val countText = presentation.pillText
    val subtitle = if (downloadQueueState is DownloadQueueState.Stopped) {
        null
    } else {
        presentation.subtitle.asString()
    }
    SettingsHubRow(
        title = stringResource(MoreUtilityItem.DownloadQueue.titleRes),
        subtitle = subtitle,
        onClick = onClick,
        trailingContent = if (countText != null) {
            {
                Text(
                    text = countText,
                    color = style.iconTint,
                    style = MaterialTheme.typography.tabular.copy(
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    ),
                    maxLines = 1,
                )
            }
        } else {
            null
        },
    )
}
