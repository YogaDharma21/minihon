package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.theme.tabular

@Composable
internal fun StatsSectionDivider(
    modifier: Modifier = Modifier,
) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.borderHairline,
    )
}

@Composable
internal fun StatsSectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.subtle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.subtle,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun StatsKeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    valueColor: Color = MaterialTheme.colorScheme.subtle,
    showDivider: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = valueColor,
                maxLines = 1,
            )
        }
        if (showDivider) {
            StatsSectionDivider()
        }
    }
}

@Composable
internal fun StatsLabeledBarRow(
    label: String,
    value: String,
    progress: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.subtle,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        StatsProportionBar(
            progress = progress,
            fillColor = barColor,
            height = 2.dp,
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (showDivider) {
            StatsSectionDivider()
        }
    }
}

@Composable
internal fun StatsProportionBar(
    progress: Float,
    fillColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceInset,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(trackColor),
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .background(fillColor),
            )
        }
    }
}

internal data class StatsBarSegment(
    val value: Float,
    val color: Color,
)

@Composable
internal fun StatsSegmentedBar(
    segments: List<StatsBarSegment>,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceInset,
) {
    val activeSegments = segments.filter { it.value > 0f }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(trackColor),
    ) {
        if (activeSegments.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxSize()) {
                activeSegments.forEach { segment ->
                    Box(
                        modifier = Modifier
                            .weight(segment.value)
                            .fillMaxHeight()
                            .background(segment.color),
                    )
                }
            }
        }
    }
}
