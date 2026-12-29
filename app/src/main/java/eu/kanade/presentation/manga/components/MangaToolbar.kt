package eu.kanade.presentation.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.DownloadDropdownMenu
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.UpIcon
import eu.kanade.presentation.manga.DownloadAction
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.EditNote
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.FlipToBack
import mihon.icons.materialsymbols.rounded.Refresh
import mihon.icons.materialsymbols.rounded.Search
import mihon.icons.materialsymbols.rounded.SelectAll
import mihon.icons.materialsymbols.rounded.Share
import mihon.icons.materialsymbols.rounded.SwapCalls
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.active
import tachiyomi.presentation.core.theme.borderHairline

@Composable
fun MangaToolbar(
    title: String,
    hasFilters: Boolean,
    navigateUp: () -> Unit,
    onClickFilter: () -> Unit,
    onClickShare: (() -> Unit)?,
    onClickDownload: ((DownloadAction) -> Unit)?,
    onClickEditCategory: (() -> Unit)?,
    onClickRefresh: () -> Unit,
    onClickMigrate: (() -> Unit)?,
    onClickEditNotes: () -> Unit,

    // For action mode
    actionModeCounter: Int,
    onCancelActionMode: () -> Unit,
    onSelectAll: () -> Unit,
    onInvertSelection: () -> Unit,

    titleAlphaProvider: () -> Float,
    modifier: Modifier = Modifier,
    searchQuery: String? = null,
    onSearchQueryChange: ((String?) -> Unit)? = null,
) {
    val isActionMode = actionModeCounter > 0

    if (!isActionMode && searchQuery != null) {
        SearchToolbar(
            searchQuery = searchQuery,
            onChangeSearchQuery = { onSearchQueryChange?.invoke(it) },
            onClickCloseSearch = { onSearchQueryChange?.invoke(null) },
            placeholderText = stringResource(MR.strings.action_search),
            navigateUp = { onSearchQueryChange?.invoke(null) },
            modifier = modifier,
        )
        return
    }

    val scrolledAlpha = titleAlphaProvider()
    val showDivider = isActionMode || scrolledAlpha > 0.01f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isActionMode) {
                    IconButton(onClick = onCancelActionMode) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Close,
                            contentDescription = stringResource(MR.strings.action_cancel),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = actionModeCounter.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                } else {
                    IconButton(onClick = navigateUp) {
                        UpIcon()
                    }
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer { alpha = scrolledAlpha }
                            .basicMarquee()
                            .padding(end = 8.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                var downloadExpanded by remember { mutableStateOf(false) }
                if (onClickDownload != null) {
                    val onDismissRequest = { downloadExpanded = false }
                    DownloadDropdownMenu(
                        expanded = downloadExpanded,
                        onDismissRequest = onDismissRequest,
                        onDownloadClicked = onClickDownload,
                    )
                }

                val filterTint = if (hasFilters) MaterialTheme.colorScheme.active else LocalContentColor.current
                AppBarActions(
                    actions = buildList {
                        if (isActionMode) {
                            add(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_select_all),
                                    icon = MaterialSymbols.Rounded.SelectAll,
                                    onClick = onSelectAll,
                                ),
                            )
                            add(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_select_inverse),
                                    icon = MaterialSymbols.Rounded.FlipToBack,
                                    onClick = onInvertSelection,
                                ),
                            )
                            return@buildList
                        }
                        if (onClickDownload != null) {
                            add(
                                AppBar.Action(
                                    title = stringResource(MR.strings.manga_download),
                                    icon = MaterialSymbols.Rounded.Download,
                                    onClick = { downloadExpanded = !downloadExpanded },
                                ),
                            )
                        }
                        if (onSearchQueryChange != null) {
                            add(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_search),
                                    icon = MaterialSymbols.Rounded.Search,
                                    onClick = { onSearchQueryChange("") },
                                ),
                            )
                        }
                        add(
                            AppBar.Action(
                                title = stringResource(MR.strings.action_filter),
                                icon = MaterialSymbols.Rounded.FilterList,
                                iconTint = filterTint,
                                onClick = onClickFilter,
                            ),
                        )
                        add(
                            AppBar.OverflowAction(
                                title = stringResource(MR.strings.action_webview_refresh),
                                icon = MaterialSymbols.Rounded.Refresh,
                                onClick = onClickRefresh,
                                group = 0,
                            ),
                        )
                        if (onClickEditCategory != null) {
                            add(
                                AppBar.OverflowAction(
                                    title = stringResource(MR.strings.action_edit_categories),
                                    icon = MaterialSymbols.AutoMirroredRounded.Label,
                                    onClick = onClickEditCategory,
                                    group = 0,
                                ),
                            )
                        }
                        if (onClickMigrate != null) {
                            add(
                                AppBar.OverflowAction(
                                    title = stringResource(MR.strings.action_migrate),
                                    icon = MaterialSymbols.Rounded.SwapCalls,
                                    onClick = onClickMigrate,
                                    group = 0,
                                ),
                            )
                        }
                        if (onClickShare != null) {
                            add(
                                AppBar.OverflowAction(
                                    title = stringResource(MR.strings.action_share),
                                    icon = MaterialSymbols.Rounded.Share,
                                    onClick = onClickShare,
                                    group = 1,
                                ),
                            )
                        }
                        add(
                            AppBar.OverflowAction(
                                title = stringResource(MR.strings.action_notes),
                                icon = MaterialSymbols.Rounded.EditNote,
                                onClick = onClickEditNotes,
                                group = 1,
                            ),
                        )
                    },
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.borderHairline,
            )
        }
    }
}
