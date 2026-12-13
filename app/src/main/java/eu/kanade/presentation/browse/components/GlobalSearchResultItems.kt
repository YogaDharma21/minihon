package eu.kanade.presentation.browse.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceSearchEntry
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ArrowForward
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.roundedfilled.Error
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import tachiyomi.presentation.core.theme.surfaceInset
import java.util.Locale

private val BentoSectionShape = RoundedCornerShape(18.dp)
private val MonogramTileSize = 30.dp
private val MonogramTileShape = RoundedCornerShape(9.dp)
private val LangBadgeShape = RoundedCornerShape(4.dp)
private val ErrorCardFillColor = Color(0x24C99A90)
private val ErrorCardBorderColor = Color(0x52C99A90)
private val ErrorRetryPillFillColor = Color(0x33C99A90)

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

fun shouldShowViewAllAction(itemCount: Int, focusedSourceId: Long?): Boolean {
    return focusedSourceId == null && itemCount > GLOBAL_SEARCH_PREVIEW_CAP
}

fun resolveSourceHeaderActions(
    itemCount: Int,
    focusedSourceId: Long?,
    hasActiveFilters: Boolean,
): SourceHeaderActions {
    return SourceHeaderActions(
        showViewAll = shouldShowViewAllAction(itemCount = itemCount, focusedSourceId = focusedSourceId),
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
    focusedSourceId: Long?,
    activeFilterSourceIds: Set<Long> = emptySet(),
): EmptySourcesSummary? {
    if (onlyShowHasResults || focusedSourceId != null) {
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
    focusedSourceId: Long?,
    onClickSource: () -> Unit,
    onClickViewAll: () -> Unit,
    modifier: Modifier = Modifier,
    hasActiveFilters: Boolean = false,
    content: @Composable () -> Unit,
) {
    val actions = resolveSourceHeaderActions(
        itemCount = itemCount,
        focusedSourceId = focusedSourceId,
        hasActiveFilters = hasActiveFilters,
    )
    val countText = if (isLoading) {
        stringResource(MR.strings.global_search_searching)
    } else {
        pluralStringResource(MR.plurals.global_search_result_count, itemCount, itemCount)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = BentoSectionShape,
        color = BentoCardDefaults.SurfaceColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SourceHeaderIdentity(
                    title = title,
                    langCode = langCode,
                    countText = countText,
                    modifier = Modifier.weight(1f),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (actions.showFilterReopen) {
                        Surface(
                            onClick = onClickViewAll,
                            shape = BentoCardDefaults.PillShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(MR.strings.action_filter),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = if (actions.showViewAll) onClickViewAll else onClickSource,
                        shape = BentoCardDefaults.PillShape,
                        color = BentoCardDefaults.IconWellColor,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                    ) {
                        Text(
                            text = if (actions.showViewAll) {
                                stringResource(MR.strings.global_search_all_count, itemCount)
                            } else {
                                stringResource(MR.strings.browse)
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            content()
        }
    }
}

@Composable
internal fun SourceHeaderIdentity(
    title: String,
    langCode: String,
    countText: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier.size(MonogramTileSize),
            shape = MonogramTileShape,
            color = BentoCardDefaults.IconWellColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = formatSourceMonogram(title),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                if (langCode.isNotBlank()) {
                    Surface(
                        shape = LangBadgeShape,
                        color = MaterialTheme.colorScheme.surfaceInset,
                    ) {
                        Text(
                            text = langCode.uppercase(Locale.ROOT),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }

            Text(
                text = countText,
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}

@Composable
fun GlobalSearchLoadingResultItem() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .size(18.dp)
                .align(Alignment.Center),
            strokeWidth = 2.dp,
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
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = BentoSectionShape,
        color = ErrorCardFillColor,
        border = BorderStroke(1.dp, ErrorCardBorderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.Error,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.crimson,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(MR.strings.global_search_source_failed, sourceName),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                Text(
                    text = message?.takeIf { it.isNotBlank() } ?: stringResource(MR.strings.unknown_error),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.crimson,
                    ),
                )
            }
            Surface(
                onClick = onRetry,
                shape = BentoCardDefaults.PillShape,
                color = ErrorRetryPillFillColor,
                border = BorderStroke(1.dp, ErrorCardBorderColor),
            ) {
                Text(
                    text = stringResource(MR.strings.action_retry),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }
        }
    }
}

@Composable
fun GlobalSearchCollapsedEmptyCard(
    summary: EmptySourcesSummary,
    onClickSource: (Source) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = BentoSectionShape,
        color = BentoCardDefaults.SurfaceColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        .padding(end = 8.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFeatureSettings = "tnum",
                    ),
                )

                Surface(
                    onClick = { expanded = !expanded },
                    shape = BentoCardDefaults.PillShape,
                    color = BentoCardDefaults.IconWellColor,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                ) {
                    Text(
                        text = stringResource(
                            if (expanded) {
                                MR.strings.global_search_empty_sources_hide
                            } else {
                                MR.strings.global_search_empty_sources_list
                            },
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.borderHairline)
                    Spacer(modifier = Modifier.height(6.dp))
                    summary.sources.forEach { source ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onClickSource(source) }
                                .padding(horizontal = 4.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = source.name,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                            if (source.lang.isNotBlank()) {
                                Text(
                                    text = source.lang.uppercase(Locale.ROOT),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                            Icon(
                                imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
