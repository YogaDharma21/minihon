package eu.kanade.presentation.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.ScrollChromeScaffold
import eu.kanade.presentation.more.settings.MatteGroupedCard
import eu.kanade.presentation.more.settings.MoreHubEntry
import eu.kanade.presentation.more.settings.MoreResourceItem
import eu.kanade.presentation.more.settings.SettingsHubRow
import eu.kanade.presentation.more.settings.SettingsMainDestination
import eu.kanade.presentation.more.settings.partitionMoreHubSections
import eu.kanade.presentation.more.settings.subtitleText
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import eu.kanade.presentation.more.settings.widget.SettingsIconBadge
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.QueryStats
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.core.common.Constants
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ObserveScrollChromeBoundary
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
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
        ObserveScrollChromeBoundary(state = listState)

        ScrollbarLazyColumn(
            state = listState,
            contentPadding = contentPadding,
        ) {
            item(key = "utility_strip") {
                UtilityActionStrip(
                    downloadQueueState = downloadQueueStateProvider(),
                    onClickDownloadQueue = onClickDownloadQueue,
                    onClickCategories = onClickCategories,
                    onClickStats = onClickStats,
                )
            }

            sections.fastForEachIndexed { index, group ->
                item(key = "header_${group.section.name}") {
                    PreferenceGroupHeader(title = stringResource(group.section.titleRes))
                }
                item(key = "card_${group.section.name}") {
                    MatteGroupedCard(items = group.items) { entry ->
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
                                SettingsHubRow(
                                    title = stringResource(destination.titleRes),
                                    subtitle = destination.subtitleText(),
                                    icon = destination.icon,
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
                                    subtitle = null,
                                    icon = resource.icon,
                                    onClick = onClick,
                                )
                            }
                        }
                    }
                }
                if (index < sections.lastIndex) {
                    item(key = "spacer_${group.section.name}") {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun UtilityActionStrip(
    downloadQueueState: DownloadQueueState,
    onClickDownloadQueue: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
) {
    val queueMetricText = when (downloadQueueState) {
        DownloadQueueState.Stopped -> "0"
        is DownloadQueueState.Paused -> downloadQueueState.pending.takeIf { it > 0 }?.toString()
        is DownloadQueueState.Downloading -> downloadQueueState.pending.toString()
    }
    val queueMetricColor = when (downloadQueueState) {
        DownloadQueueState.Stopped -> MaterialTheme.colorScheme.subtle
        is DownloadQueueState.Paused -> MaterialTheme.colorScheme.onSurfaceVariant
        is DownloadQueueState.Downloading -> MaterialTheme.colorScheme.onSurface
    }
    val queueStatusText = when (downloadQueueState) {
        DownloadQueueState.Stopped -> null
        is DownloadQueueState.Paused -> stringResource(MR.strings.paused)
        is DownloadQueueState.Downloading -> {
            val pending = downloadQueueState.pending
            pluralStringResource(MR.plurals.download_queue_summary, count = pending, pending)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        UtilityActionCard(
            title = stringResource(MR.strings.label_download_queue),
            icon = MaterialSymbols.Rounded.Download,
            onClick = onClickDownloadQueue,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            metricText = queueMetricText,
            metricColor = queueMetricColor,
            statusText = queueStatusText,
        )
        UtilityActionCard(
            title = stringResource(MR.strings.categories),
            icon = MaterialSymbols.AutoMirroredRounded.Label,
            onClick = onClickCategories,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        UtilityActionCard(
            title = stringResource(MR.strings.label_stats),
            icon = MaterialSymbols.Rounded.QueryStats,
            onClick = onClickStats,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
}

@Composable
private fun UtilityActionCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    metricText: String? = null,
    metricColor: Color = MaterialTheme.colorScheme.onSurface,
    statusText: String? = null,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsIconBadge(icon = icon)
                if (metricText != null) {
                    Text(
                        text = metricText,
                        style = MaterialTheme.typography.tabular.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = metricColor,
                        maxLines = 1,
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (statusText != null) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.tabular.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
