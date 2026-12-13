package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.JumpStripPill
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourcePillStatus
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close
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

internal fun resolveJumpPillClickTarget(display: JumpPillDisplay): Long? {
    return if (display.selected) null else display.sourceId
}

@Composable
fun GlobalSearchJumpDock(
    jumpItems: List<JumpStripPill>,
    onSelectJumpItem: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (jumpItems.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = BentoCardDefaults.SurfaceColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
            shadowElevation = 8.dp,
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        onClick = {
                            onSelectJumpItem(resolveJumpPillClickTarget(display))
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun GlobalSearchPillSurface(
    selected: Boolean,
    onClick: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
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
            modifier = Modifier.padding(contentPadding),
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
    GlobalSearchPillSurface(
        selected = display.selected,
        onClick = onClick,
    ) { contentColor ->
        val countColor = when {
            display.isError && display.selected -> Color(0xFF8E3A30)
            display.isError -> MaterialTheme.colorScheme.crimson
            display.selected -> contentColor.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        Text(
            text = display.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(
                color = contentColor,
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
        if (display.selected) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Close,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}
