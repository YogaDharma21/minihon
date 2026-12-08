package eu.kanade.presentation.browse

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.source.interactor.SetMigrateSorting
import eu.kanade.presentation.browse.components.BentoCardActionContainer
import eu.kanade.presentation.browse.components.LedgerBadgePill
import eu.kanade.presentation.browse.components.LedgerCardRow
import eu.kanade.presentation.browse.components.LedgerEmptyCard
import eu.kanade.presentation.browse.components.LedgerIconWell
import eu.kanade.presentation.browse.components.LedgerSearchPill
import eu.kanade.presentation.browse.components.LedgerSectionHeader
import eu.kanade.presentation.browse.components.LedgerStatusBar
import eu.kanade.presentation.browse.components.LedgerTone
import eu.kanade.presentation.browse.components.SourceIcon
import eu.kanade.presentation.browse.components.rememberMatteLedgerPalette
import eu.kanade.tachiyomi.ui.browse.migration.sources.MigrateSourceViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.util.system.copyToClipboard
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowDownward
import mihon.icons.materialsymbols.rounded.ArrowUpward
import mihon.icons.materialsymbols.rounded.ContentCopy
import mihon.icons.materialsymbols.rounded.Numbers
import mihon.icons.materialsymbols.rounded.SortByAlpha
import tachiyomi.domain.source.model.Source
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.plus

@Composable
fun MigrateSourceScreen(
    state: MigrateSourceViewModel.State,
    contentPadding: PaddingValues,
    onClickItem: (Source) -> Unit,
    onToggleSortingDirection: () -> Unit,
    onToggleSortingMode: () -> Unit,
) {
    val context = LocalContext.current
    when {
        state.isLoading -> LoadingScreen(Modifier.padding(contentPadding))
        state.isEmpty -> EmptyScreen(
            stringRes = MR.strings.information_empty_library,
            modifier = Modifier.padding(contentPadding),
        )
        else ->
            MigrateSourceList(
                list = state.items,
                contentPadding = contentPadding,
                onClickItem = onClickItem,
                onLongClickItem = { source ->
                    val sourceId = source.id.toString()
                    context.copyToClipboard(sourceId, sourceId)
                },
                sortingMode = state.sortingMode,
                onToggleSortingMode = onToggleSortingMode,
                sortingDirection = state.sortingDirection,
                onToggleSortingDirection = onToggleSortingDirection,
            )
    }
}

@Composable
private fun MigrateSourceList(
    list: List<Pair<Source, Long>>,
    contentPadding: PaddingValues,
    onClickItem: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
    sortingMode: SetMigrateSorting.Mode,
    onToggleSortingMode: () -> Unit,
    sortingDirection: SetMigrateSorting.Direction,
    onToggleSortingDirection: () -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val languageDisplayNames = remember(list, context) {
        list.asSequence()
            .map { (source, _) -> source.lang }
            .filter { it.isNotBlank() }
            .distinct()
            .associateWith { lang -> LocaleHelper.getSourceDisplayName(lang, context) }
    }
    val filteredItems = remember(list, searchQuery, languageDisplayNames) {
        filterMigrateSources(
            items = list,
            query = searchQuery,
            languageNameProvider = { lang -> languageDisplayNames[lang].orEmpty() },
        )
    }
    val totalTitles = remember(filteredItems) {
        countMigrateTitles(filteredItems)
    }

    ScrollbarLazyColumn(
        state = listState,
        contentPadding = contentPadding + PaddingValues(top = 4.dp, bottom = 24.dp),
    ) {
        item(
            key = "migrate-search",
            contentType = "search",
        ) {
            LedgerSearchPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(MR.strings.migrate_search_hint),
                modifier = Modifier
                    .animateItem()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            )
        }

        item(
            key = "migrate-sort-rail",
            contentType = "sort-rail",
        ) {
            MigrateSortRail(
                sortingMode = sortingMode,
                sortingDirection = sortingDirection,
                onToggleSortingMode = onToggleSortingMode,
                onToggleSortingDirection = onToggleSortingDirection,
                modifier = Modifier
                    .animateItem()
                    .padding(bottom = 12.dp),
            )
        }

        item(
            key = "migrate-header",
            contentType = "section-header",
        ) {
            LedgerSectionHeader(
                title = stringResource(MR.strings.migrate_select_source_count),
                count = filteredItems.size,
                trailingMeta = pluralStringResource(
                    MR.plurals.migrate_titles_count,
                    totalTitles.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    totalTitles,
                ),
                modifier = Modifier
                    .animateItem()
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
        }

        if (filteredItems.isEmpty()) {
            item(
                key = "migrate-empty-filter",
                contentType = "empty-card",
            ) {
                LedgerEmptyCard(
                    message = stringResource(MR.strings.migrate_filter_no_matches),
                    actionLabel = stringResource(MR.strings.action_clear_filters),
                    onAction = { searchQuery = "" },
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 16.dp),
                )
            }
            return@ScrollbarLazyColumn
        }

        itemsIndexed(
            items = filteredItems,
            key = { _, (source, _) -> "migrate-${source.id}" },
            contentType = { _, _ -> "migrate-source-row" },
        ) { index, (source, count) ->
            LedgerCardRow(
                index = index,
                lastIndex = filteredItems.lastIndex,
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = 16.dp),
            ) {
                MigrateSourceRow(
                    source = source,
                    count = count,
                    languageDisplayName = languageDisplayNames[source.lang],
                    onClickItem = { onClickItem(source) },
                    onLongClickItem = { onLongClickItem(source) },
                )
            }
        }
    }
}

@Composable
private fun MigrateSortRail(
    sortingMode: SetMigrateSorting.Mode,
    sortingDirection: SetMigrateSorting.Direction,
    onToggleSortingMode: () -> Unit,
    onToggleSortingDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "sort-name") {
            MigrateSortChip(
                label = stringResource(MR.strings.migrate_sort_name),
                icon = MaterialSymbols.Rounded.SortByAlpha,
                selected = sortingMode == SetMigrateSorting.Mode.ALPHABETICAL,
                onClick = {
                    if (sortingMode != SetMigrateSorting.Mode.ALPHABETICAL) {
                        onToggleSortingMode()
                    }
                },
            )
        }
        item(key = "sort-count") {
            MigrateSortChip(
                label = stringResource(MR.strings.migrate_sort_count),
                icon = MaterialSymbols.Rounded.Numbers,
                selected = sortingMode == SetMigrateSorting.Mode.TOTAL,
                onClick = {
                    if (sortingMode != SetMigrateSorting.Mode.TOTAL) {
                        onToggleSortingMode()
                    }
                },
            )
        }
        item(key = "sort-direction") {
            val isAscending = sortingDirection == SetMigrateSorting.Direction.ASCENDING
            MigrateSortChip(
                label = stringResource(if (isAscending) MR.strings.action_asc else MR.strings.action_desc),
                icon = if (isAscending) {
                    MaterialSymbols.Rounded.ArrowUpward
                } else {
                    MaterialSymbols.Rounded.ArrowDownward
                },
                selected = false,
                onClick = onToggleSortingDirection,
            )
        }
    }
}

@Composable
private fun MigrateSortChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = rememberMatteLedgerPalette()
    val contentColor = if (selected) palette.onPrimary else palette.muted
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) palette.primary else palette.surfaceInset,
        border = if (selected) null else BorderStroke(1.dp, palette.hairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = contentColor,
            )
            Text(
                text = label,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = contentColor,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
            )
        }
    }
}

@Composable
private fun MigrateSourceRow(
    source: Source,
    count: Long,
    languageDisplayName: String?,
    onClickItem: () -> Unit,
    onLongClickItem: () -> Unit,
) {
    val palette = rememberMatteLedgerPalette()
    val copyDescription = stringResource(MR.strings.action_copy_to_clipboard)
    val shortId = remember(source.id) { formatMigrateSourceShortId(source.id) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .combinedClickable(
                onClick = onClickItem,
                onLongClick = onLongClickItem,
            )
            .padding(start = 13.dp, end = 7.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LedgerStatusBar(
            tone = if (source.isStub) LedgerTone.Crimson else LedgerTone.Emerald,
        )

        LedgerIconWell(
            size = 40.dp,
            cornerRadius = 11.dp,
        ) {
            SourceIcon(
                source = source,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp)),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = source.name.ifBlank { source.id.toString() },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = palette.foreground,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!languageDisplayName.isNullOrBlank()) {
                    Text(
                        text = languageDisplayName,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = palette.muted,
                            fontSize = 11.5.sp,
                        ),
                    )
                }
                if (source.isStub) {
                    LedgerBadgePill(
                        text = stringResource(MR.strings.not_installed),
                        tone = LedgerTone.Crimson,
                    )
                } else {
                    val idText = if (!languageDisplayName.isNullOrBlank()) "· $shortId" else shortId
                    Text(
                        text = idText,
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = palette.muted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
        }

        LedgerBadgePill(
            text = count.toString(),
            tone = if (source.isStub) LedgerTone.Crimson else LedgerTone.Neutral,
        )

        // Expand the 28.dp visual button to a 40.dp touch target while exposing one button node to TalkBack.
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClick = onLongClickItem,
                )
                .semantics {
                    contentDescription = copyDescription
                },
            contentAlignment = Alignment.Center,
        ) {
            BentoCardActionContainer(
                color = palette.surfaceInset,
                border = BorderStroke(1.dp, palette.hairline),
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = palette.foreground,
                )
            }
        }
    }
}
