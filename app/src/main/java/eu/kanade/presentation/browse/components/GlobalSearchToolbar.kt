package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.JumpStripPill
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourcePillStatus
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.roundedfilled.VisibilityOff
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.crimson
import java.util.Locale

private const val JUMP_PILL_ALL_LABEL = "All"

data class JumpPillDisplay(
    val label: String,
    val countLabel: String?,
    val isError: Boolean,
    val isLoading: Boolean,
    val selected: Boolean,
    val sourceId: Long?,
)

fun formatJumpStripPill(pill: JumpStripPill): JumpPillDisplay {
    return when (pill) {
        is JumpStripPill.All -> JumpPillDisplay(
            label = JUMP_PILL_ALL_LABEL,
            countLabel = null,
            isError = false,
            isLoading = false,
            selected = pill.selected,
            sourceId = null,
        )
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

fun formatLanguageFilterCode(selectedLang: String?): String {
    return selectedLang?.trim()?.takeIf { it.isNotEmpty() }?.uppercase(Locale.ROOT) ?: "ALL"
}

@Composable
fun GlobalSearchToolbar(
    searchQuery: String?,
    progress: Int,
    total: Int,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onlyShowHasResults: Boolean,
    onToggleResults: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    selectedLang: String? = null,
    onCycleLanguage: () -> Unit = {},
    hideInLibrary: Boolean = false,
    onToggleHideInLibrary: () -> Unit = {},
    jumpItems: List<JumpStripPill> = emptyList(),
    onSelectJumpItem: (Long?) -> Unit = {},
) {
    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        Box {
            SearchToolbar(
                searchQuery = searchQuery,
                onChangeSearchQuery = onChangeSearchQuery,
                onSearch = onSearch,
                onClickCloseSearch = navigateUp,
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
            if (total > 0 && progress < total) {
                LinearProgressIndicator(
                    progress = { progress / total.toFloat() },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolbarFilterPill(
                label = stringResource(MR.strings.has_results),
                selected = onlyShowHasResults,
                leadingIcon = MaterialSymbols.Rounded.FilterList,
                onClick = onToggleResults,
            )

            ToolbarFilterPill(
                label = stringResource(MR.strings.global_search_lang_filter, formatLanguageFilterCode(selectedLang)),
                selected = selectedLang != null,
                leadingIcon = MaterialSymbols.Rounded.Public,
                onClick = onCycleLanguage,
            )

            ToolbarFilterPill(
                label = stringResource(MR.strings.hide_in_library),
                selected = hideInLibrary,
                leadingIcon = MaterialSymbols.RoundedFilled.VisibilityOff,
                onClick = onToggleHideInLibrary,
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
                            is JumpStripPill.All -> "jump-all"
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

        HorizontalDivider(color = MaterialTheme.colorScheme.borderHairline)
    }
}

@Composable
private fun ToolbarFilterPill(
    label: String,
    selected: Boolean,
    leadingIcon: ImageVector,
    onClick: () -> Unit,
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
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = leadingIcon,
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
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}

@Composable
private fun JumpStripPillItem(
    display: JumpPillDisplay,
    onClick: () -> Unit,
) {
    val containerColor = if (display.selected) {
        MaterialTheme.colorScheme.primary
    } else {
        BentoCardDefaults.IconWellColor
    }
    val labelColor = if (display.selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val countColor = when {
        display.isError && display.selected -> Color(0xFF8E3A30)
        display.isError -> MaterialTheme.colorScheme.crimson
        display.selected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
        else -> Color(0xFF9CA3AF)
    }

    Surface(
        onClick = onClick,
        shape = BentoCardDefaults.PillShape,
        color = containerColor,
        border = if (display.selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (display.sourceId == null) stringResource(MR.strings.all) else display.label,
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
}
