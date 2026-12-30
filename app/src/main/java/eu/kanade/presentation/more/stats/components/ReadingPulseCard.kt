package eu.kanade.presentation.more.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.presentation.util.toDurationString
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.steelBlue
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.DurationUnit
import kotlin.time.toDuration

private val HeatmapCellShape = RoundedCornerShape(3.dp)
private val IntensityAlphas = floatArrayOf(0f, 0.25f, 0.48f, 0.72f, 1.0f)

@OptIn(ExperimentalLayoutApi::class)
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

    val locale = LocalLocale.current.platformLocale
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }

    val tileAccent = MaterialTheme.colorScheme.steelBlue
    val surfaceInset = MaterialTheme.colorScheme.surfaceInset

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = totalDurationText,
            style = MaterialTheme.typography.tabular.copy(
                fontSize = 44.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 48.sp,
                letterSpacing = (-1.2).sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(14.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = pluralStringResource(
                    MR.plurals.stats_chapters_read_count,
                    data.chaptersRead,
                    data.chaptersRead,
                ),
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.subtle,
                maxLines = 1,
            )
            Text(
                text = pluralStringResource(
                    MR.plurals.stats_streak_days,
                    data.currentStreakDays,
                    data.currentStreakDays,
                ),
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.subtle,
                maxLines = 1,
            )
            Text(
                text = "$dailyAvgText daily",
                style = MaterialTheme.typography.tabular.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.subtle,
                maxLines = 1,
            )
        }

        if (data.heatmapDays.isNotEmpty()) {
            Spacer(modifier = Modifier.height(40.dp))

            val weeks = remember(data.heatmapDays) {
                data.heatmapDays.takeLast(HEATMAP_DAY_COUNT).chunked(DAYS_PER_WEEK)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    weeks.forEach { weekDays ->
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            weekDays.forEach { day ->
                                val isSelected = activeDay?.date == day.date
                                val dayDescription = heatmapDayDescription(
                                    day = day,
                                    dateFormatter = dateFormatter,
                                    none = none,
                                )
                                val cellColor = heatmapCellColor(
                                    intensityLevel = day.intensityLevel,
                                    accent = tileAccent,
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
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                                                    shape = HeatmapCellShape,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .semantics {
                                            selected = isSelected
                                            contentDescription = dayDescription
                                        }
                                        .clickable(role = Role.Button) {
                                            selectedDate = day.date
                                        },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                HeatmapDaySummaryLine(
                    day = activeDay,
                    dateFormatter = dateFormatter,
                    none = none,
                )
            }
        }
    }
}

@Composable
private fun HeatmapDaySummaryLine(
    day: StatsData.HeatmapDay?,
    dateFormatter: DateTimeFormatter,
    none: String,
) {
    val summaryText = if (day == null) {
        stringResource(MR.strings.stats_heatmap_tap_hint)
    } else {
        heatmapDayDescription(
            day = day,
            dateFormatter = dateFormatter,
            none = none,
        )
    }

    Text(
        text = summaryText,
        style = MaterialTheme.typography.tabular.copy(fontSize = 11.sp),
        color = MaterialTheme.colorScheme.subtle,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun heatmapDayDescription(
    day: StatsData.HeatmapDay,
    dateFormatter: DateTimeFormatter,
    none: String,
): String {
    val context = LocalContext.current
    val dateText = remember(day.date, dateFormatter) {
        day.date.format(dateFormatter)
    }
    return if (day.durationMs > 0L || day.chaptersRead > 0) {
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

private fun heatmapCellColor(
    intensityLevel: Int,
    accent: Color,
    emptyColor: Color,
): Color {
    if (intensityLevel <= 0) return emptyColor
    val alpha = IntensityAlphas[intensityLevel.coerceAtMost(IntensityAlphas.lastIndex)]
    return accent.copy(alpha = alpha)
}

private const val HEATMAP_DAY_COUNT = 84
private const val DAYS_PER_WEEK = 7
