package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.presentation.util.toDurationString
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Schedule
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.DurationUnit
import kotlin.time.toDuration

private val HeatmapCellShape = RoundedCornerShape(2.dp)
private val HeatmapInsetShape = RoundedCornerShape(12.dp)
private val IntensityAlphas = floatArrayOf(0f, 0.22f, 0.45f, 0.72f, 1.0f)

@Composable
internal fun ReadingPulseCard(
    data: StatsData.ReadingPulse,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val none = stringResource(MR.strings.none)

    val totalDurationText = remember(data.totalReadDurationMs, none) {
        data.totalReadDurationMs
            .toDuration(DurationUnit.MILLISECONDS)
            .toDurationString(context, fallback = none)
    }
    val dailyAvgText = remember(data.dailyAvgDurationMs, none) {
        data.dailyAvgDurationMs
            .toDuration(DurationUnit.MILLISECONDS)
            .toDurationString(context, fallback = none)
    }

    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    val activeDay = remember(data.heatmapDays, selectedDate) {
        data.heatmapDays.firstOrNull { it.date == selectedDate }
            ?: data.heatmapDays.lastOrNull { it.durationMs > 0L || it.chaptersRead > 0 }
            ?: data.heatmapDays.lastOrNull()
    }

    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }

    val emerald = MaterialTheme.colorScheme.emerald
    val surfaceInset = MaterialTheme.colorScheme.surfaceInset

    StatsMatteCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
    ) {
        StatsSectionHeader(
            title = stringResource(MR.strings.label_read_duration),
            icon = MaterialSymbols.Rounded.Schedule,
            iconTint = emerald,
            trailingContent = {
                StreakPill(
                    streakDays = data.currentStreakDays,
                    accentColor = emerald,
                )
            },
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = totalDurationText,
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(MR.strings.stats_daily_avg),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = dailyAvgText,
                    style = MaterialTheme.typography.tabular.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }

        if (data.heatmapDays.isNotEmpty()) {
            Spacer(modifier = Modifier.height(18.dp))

            val weeks = remember(data.heatmapDays) {
                data.heatmapDays.takeLast(HEATMAP_DAY_COUNT).chunked(DAYS_PER_WEEK)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                weeks.forEach { weekDays ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        weekDays.forEach { day ->
                            val isSelected = activeDay?.date == day.date
                            val cellColor = heatmapCellColor(
                                intensityLevel = day.intensityLevel,
                                emerald = emerald,
                                emptyColor = surfaceInset,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(HeatmapCellShape)
                                    .background(cellColor)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                shape = HeatmapCellShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .semantics { selected = isSelected }
                                    .clickable(role = Role.Button) {
                                        selectedDate = day.date
                                    },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(MR.strings.stats_heatmap_last_12_weeks),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = stringResource(MR.strings.stats_heatmap_less),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IntensityAlphas.indices.forEach { level ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(HeatmapCellShape)
                                .background(
                                    heatmapCellColor(
                                        intensityLevel = level,
                                        emerald = emerald,
                                        emptyColor = surfaceInset,
                                    ),
                                ),
                        )
                    }
                    Text(
                        text = stringResource(MR.strings.stats_heatmap_more),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HeatmapDaySummaryRow(
                day = activeDay,
                dateFormatter = dateFormatter,
                none = none,
            )
        }
    }
}

@Composable
private fun StreakPill(
    streakDays: Int,
    accentColor: Color,
) {
    val streakLabel = stringResource(MR.strings.stats_streak)
    val streakValue = pluralStringResource(MR.plurals.stats_streak_days, streakDays, streakDays)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = streakLabel,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor.copy(alpha = 0.85f),
            maxLines = 1,
        )
        Text(
            text = streakValue,
            style = MaterialTheme.typography.tabular.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = accentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun HeatmapDaySummaryRow(
    day: StatsData.HeatmapDay?,
    dateFormatter: DateTimeFormatter,
    none: String,
) {
    val context = LocalContext.current
    val summaryText = if (day == null) {
        stringResource(MR.strings.stats_heatmap_tap_hint)
    } else {
        val dateText = remember(day.date, dateFormatter) {
            day.date.format(dateFormatter)
        }
        if (day.durationMs > 0L || day.chaptersRead > 0) {
            val durationText = remember(day.durationMs, none) {
                day.durationMs
                    .toDuration(DurationUnit.MILLISECONDS)
                    .toDurationString(context, fallback = none)
            }
            val chaptersText = pluralStringResource(
                MR.plurals.stats_chapters_read_count,
                day.chaptersRead,
                day.chaptersRead,
            )
            stringResource(MR.strings.stats_heatmap_day_readout, dateText, durationText, chaptersText)
        } else {
            stringResource(MR.strings.stats_heatmap_day_empty, dateText)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HeatmapInsetShape)
            .background(MaterialTheme.colorScheme.surfaceInset)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = summaryText,
            style = MaterialTheme.typography.tabular.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun heatmapCellColor(
    intensityLevel: Int,
    emerald: Color,
    emptyColor: Color,
): Color {
    if (intensityLevel <= 0) return emptyColor
    val alpha = IntensityAlphas[intensityLevel.coerceAtMost(IntensityAlphas.lastIndex)]
    return emerald.copy(alpha = alpha)
}

private const val HEATMAP_DAY_COUNT = 84
private const val DAYS_PER_WEEK = 7
