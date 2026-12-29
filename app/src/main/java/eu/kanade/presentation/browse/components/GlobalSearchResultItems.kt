package eu.kanade.presentation.browse.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceSearchEntry
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.subtle
import java.util.Locale

data class EmptySourcesSummary(
    val sources: List<Source>,
) {
    val count: Int
        get() = sources.size
}

data class EmptySourcesDisplayPartition(
    val activeFiltered: List<SourceSearchEntry>,
    val collapsible: List<SourceSearchEntry>,
)

data class SourceHeaderActions(
    val showViewAll: Boolean,
    val showFilterReopen: Boolean,
)

fun formatSourceMonogram(name: String): String {
    val cleanName = name.removePrefix("▶ ").trim()
    val words = cleanName.split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return "?"
    if (words.size >= 2) {
        return "${words[0].first()}${words[1].first()}".uppercase(Locale.ROOT)
    }
    return words[0].take(2).uppercase(Locale.ROOT)
}

fun shouldShowViewAllAction(itemCount: Int): Boolean {
    return itemCount > GLOBAL_SEARCH_PREVIEW_CAP
}

fun resolveSourceHeaderActions(
    itemCount: Int,
    hasActiveFilters: Boolean,
): SourceHeaderActions {
    return SourceHeaderActions(
        showViewAll = shouldShowViewAllAction(itemCount = itemCount),
        showFilterReopen = hasActiveFilters,
    )
}

fun partitionEmptySourcesForDisplay(
    emptyEntries: List<SourceSearchEntry>,
    activeFilterSourceIds: Set<Long>,
): EmptySourcesDisplayPartition {
    val (activeFiltered, collapsible) = emptyEntries.partition { it.source.id in activeFilterSourceIds }
    return EmptySourcesDisplayPartition(
        activeFiltered = activeFiltered,
        collapsible = collapsible,
    )
}

fun buildEmptySourcesSummary(
    emptyEntries: List<SourceSearchEntry>,
    onlyShowHasResults: Boolean,
    activeFilterSourceIds: Set<Long> = emptySet(),
): EmptySourcesSummary? {
    if (onlyShowHasResults) {
        return null
    }
    val collapsible = partitionEmptySourcesForDisplay(
        emptyEntries = emptyEntries,
        activeFilterSourceIds = activeFilterSourceIds,
    ).collapsible
    if (collapsible.isEmpty()) {
        return null
    }
    return EmptySourcesSummary(sources = collapsible.map { it.source })
}

@Composable
fun GlobalSearchResultItem(
    title: String,
    langCode: String,
    isLoading: Boolean,
    itemCount: Int,
    onClickSource: () -> Unit,
    onClickViewAll: () -> Unit,
    modifier: Modifier = Modifier,
    hasActiveFilters: Boolean = false,
    content: @Composable () -> Unit,
) {
    val actions = resolveSourceHeaderActions(
        itemCount = itemCount,
        hasActiveFilters = hasActiveFilters,
    )
    val countText = if (isLoading) {
        stringResource(MR.strings.global_search_searching)
    } else {
        pluralStringResource(MR.plurals.global_search_result_count, itemCount, itemCount)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SourceHeaderIdentity(
                title = title,
                langCode = langCode,
                countText = countText,
                modifier = Modifier.weight(1f),
                onClick = onClickSource,
            )

            if (actions.showFilterReopen) {
                Text(
                    text = stringResource(MR.strings.action_filter),
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onClickViewAll)
                        .padding(vertical = 2.dp),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        textDecoration = TextDecoration.Underline,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }

            if (actions.showViewAll) {
                Text(
                    text = stringResource(MR.strings.global_search_view_all_count, itemCount),
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onClickViewAll)
                        .padding(vertical = 2.dp),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                        textDecoration = TextDecoration.Underline,
                        color = MaterialTheme.colorScheme.subtle,
                    ),
                )
            }
        }

        content()
    }
}

@Composable
internal fun SourceHeaderIdentity(
    title: String,
    langCode: String,
    countText: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier.then(clickModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.subtle,
            ),
        )
        if (langCode.isNotBlank()) {
            Text(
                text = langCode.uppercase(Locale.ROOT),
                maxLines = 1,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.subtle.copy(alpha = 0.72f),
                ),
            )
        }
        Text(
            text = countText,
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.subtle.copy(alpha = 0.72f),
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@Composable
fun GlobalSearchLoadingResultItem() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .size(16.dp)
                .align(Alignment.Center),
            strokeWidth = 1.5.dp,
        )
    }
}

@Composable
fun GlobalSearchErrorCard(
    sourceName: String,
    message: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = sourceName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.subtle,
                    ),
                )
                Text(
                    text = message?.takeIf { it.isNotBlank() } ?: stringResource(MR.strings.unknown_error),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.crimson,
                    ),
                )
            }
            Text(
                text = stringResource(MR.strings.action_retry),
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onRetry)
                    .padding(vertical = 4.dp),
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    textDecoration = TextDecoration.Underline,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.borderHairline,
        )
    }
}

@Composable
fun GlobalSearchCollapsedEmptyCard(
    summary: EmptySourcesSummary,
    onClickSource: (Source) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = pluralStringResource(
                    MR.plurals.global_search_empty_sources_summary,
                    summary.count,
                    summary.count,
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.subtle,
                    fontFeatureSettings = "tnum",
                ),
            )

            Text(
                text = stringResource(
                    if (expanded) {
                        MR.strings.global_search_empty_sources_hide
                    } else {
                        MR.strings.global_search_empty_sources_list
                    },
                ),
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = { expanded = !expanded })
                    .padding(vertical = 2.dp),
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    textDecoration = TextDecoration.Underline,
                    color = MaterialTheme.colorScheme.subtle,
                ),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.borderHairline,
                )
                summary.sources.forEach { source ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onClickSource(source) }
                            .padding(horizontal = 20.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = source.name,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                        if (source.lang.isNotBlank()) {
                            Text(
                                text = source.lang.uppercase(Locale.ROOT),
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.subtle,
                                ),
                            )
                        }
                    }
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
