package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.JumpStripPill
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourcePillStatus
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FilterList
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson

data class JumpPillDisplay(
    val label: String,
    val countLabel: String?,
    val isError: Boolean,
    val isLoading: Boolean,
    val selected: Boolean,
    val sourceId: Long,
)

fun formatJumpStripPill(pill: JumpStripPill): JumpPillDisplay {
    return when (pill) {
        is JumpStripPill.SourcePill -> {
            val (countLabel, isError, isLoading) = when (val status = pill.status) {
                SourcePillStatus.Loading -> Triple("...", false, true)
                SourcePillStatus.Error -> Triple("!", true, false)
                is SourcePillStatus.Success -> Triple(status.count.toString(), false, false)
            }
            JumpPillDisplay(
                label = pill.source.name,
                countLabel = countLabel,
                isError = isError,
                isLoading = isLoading,
                selected = pill.selected,
                sourceId = pill.source.id,
            )
        }
    }
}

@Composable
fun GlobalSearchToolbar(
    searchQuery: String?,
    progress: Int,
    total: Int,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    activeFilterCount: Int = 0,
    onOpenFilterSheet: () -> Unit = {},
    jumpItems: List<JumpStripPill> = emptyList(),
    onSelectJumpItem: (Long?) -> Unit = {},
) {
    Column {
        SearchToolbar(
            searchQuery = searchQuery,
            onChangeSearchQuery = onChangeSearchQuery,
            onSearch = onSearch,
            onClickCloseSearch = navigateUp,
            navigateUp = navigateUp,
            actions = {
                FilterToolbarButton(
                    activeFilterCount = activeFilterCount,
                    onClick = onOpenFilterSheet,
                )
            },
            scrollBehavior = scrollBehavior,
        )

        if (total > 0 && progress < total) {
            LinearProgressIndicator(
                progress = { progress / total.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .height(2.dp)
                    .clip(BentoCardDefaults.PillShape),
                trackColor = Color.Transparent,
            )
        }

        if (jumpItems.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(
                    items = jumpItems,
                    key = { pill ->
                        when (pill) {
                            is JumpStripPill.SourcePill -> "jump-${pill.source.id}"
                        }
                    },
                ) { pill ->
                    val display = formatJumpStripPill(pill)
                    JumpStripPillItem(
                        display = display,
                        onClick = { onSelectJumpItem(display.sourceId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterToolbarButton(
    activeFilterCount: Int,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Box(
            modifier = Modifier.size(36.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.FilterList,
                contentDescription = stringResource(MR.strings.action_filter),
                tint = if (activeFilterCount > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (activeFilterCount > 0) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(15.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeFilterCount.toString(),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchToolbarPillSurface(
    selected: Boolean,
    onClick: () -> Unit,
    horizontalPadding: Dp = 12.dp,
    content: @Composable RowScope.(contentColor: Color) -> Unit,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        BentoCardDefaults.IconWellColor
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        onClick = onClick,
        shape = BentoCardDefaults.PillShape,
        color = containerColor,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content(contentColor)
        }
    }
}

@Composable
private fun JumpStripPillItem(
    display: JumpPillDisplay,
    onClick: () -> Unit,
) {
    SearchToolbarPillSurface(
        selected = display.selected,
        onClick = onClick,
    ) { labelColor ->
        val countColor = when {
            display.isError && display.selected -> Color(0xFF8E3A30)
            display.isError -> MaterialTheme.colorScheme.crimson
            display.selected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        Text(
            text = display.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(
                color = labelColor,
                fontWeight = if (display.selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
        )
        if (display.countLabel != null) {
            Text(
                text = display.countLabel,
                maxLines = 1,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = countColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}
