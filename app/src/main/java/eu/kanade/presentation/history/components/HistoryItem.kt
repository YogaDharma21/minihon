package eu.kanade.presentation.history.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.presentation.util.rememberResourceBitmapPainter
import eu.kanade.presentation.util.toDurationString
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.lang.toTimestampString
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.Favorite
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.emerald
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.util.selectedBackground
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
fun HistoryItem(
    history: HistoryWithRelations,
    timeFormatter: DateTimeFormatter,
    onClickCover: () -> Unit,
    onClickResume: () -> Unit,
    onClickDelete: () -> Unit,
    onClickFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    readProgress: Float? = null,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val readAt = remember(timeFormatter, history.readAt) {
        history.readAt?.toTimestampString(timeFormatter) ?: ""
    }
    val chapterLabel = remember(history.chapterNumber, history.chapterName) {
        formatHistoryChapterLabel(history.chapterNumber, history.chapterName)
    }
    val hasProgress = readProgress != null && readProgress > 0f
    val pageLabel = if (history.lastPageRead > 0) {
        stringResource(MR.strings.chapter_progress, history.lastPageRead + 1)
    } else {
        null
    }
    val durationLabel = remember(context, history.readDuration) {
        if (history.readDuration > 0L) {
            history.readDuration
                .toDuration(DurationUnit.MILLISECONDS)
                .toDurationString(context, fallback = "")
                .takeIf { it.isNotBlank() }
        } else {
            null
        }
    }
    val distinctChapterName = remember(history.chapterNumber, history.chapterName) {
        val trimmed = history.chapterName.trim()
        if (trimmed.isEmpty() || history.chapterNumber <= -1) {
            null
        } else {
            val formatted = formatChapterNumber(history.chapterNumber)
            val isGeneric = trimmed.equals("Ch. $formatted", ignoreCase = true) ||
                trimmed.equals("Chapter $formatted", ignoreCase = true)
            trimmed.takeUnless { isGeneric }
        }
    }
    val fallbackLabel = if (history.coverData.isMangaFavorite) {
        stringResource(MR.strings.in_library)
    } else {
        null
    }
    val contextText = remember(pageLabel, durationLabel, distinctChapterName, fallbackLabel) {
        buildHistoryContextText(
            pageLabel = pageLabel,
            durationLabel = durationLabel,
            distinctChapterName = distinctChapterName,
            fallbackLabel = fallbackLabel,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 136.dp)
            .selectedBackground(selected)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onClickResume,
                        onLongClick = {
                            onLongClick()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                    )
                } else {
                    Modifier.clickable(onClick = onClickResume)
                },
            ),
        verticalAlignment = Alignment.Top,
    ) {
        HistoryShowcaseCover(
            coverData = history.coverData,
            onClick = onClickCover,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 136.dp)
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = history.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp,
                    ),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (readAt.isNotBlank()) {
                        Text(
                            text = readAt,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.subtle,
                            maxLines = 1,
                            modifier = Modifier.padding(end = 2.dp),
                        )
                    }

                    if (!history.coverData.isMangaFavorite) {
                        IconButton(
                            onClick = onClickFavorite,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Favorite,
                                contentDescription = stringResource(MR.strings.add_to_library),
                                tint = MaterialTheme.colorScheme.subtle,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = onClickDelete,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Delete,
                            contentDescription = stringResource(MR.strings.action_delete),
                            tint = MaterialTheme.colorScheme.subtle,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (chapterLabel.isNotBlank() || hasProgress || contextText.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceInset,
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val hasPrimaryRow = chapterLabel.isNotBlank() || hasProgress
                        if (hasPrimaryRow) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (chapterLabel.isNotBlank()) {
                                        Text(
                                            text = chapterLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                    if (hasProgress) {
                                        Text(
                                            text = "${(readProgress.coerceIn(0f, 1f) * 100).toInt()}%",
                                            maxLines = 1,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = MaterialTheme.colorScheme.emerald,
                                        )
                                    }
                                }

                                if (hasProgress) {
                                    val clampedProgress = readProgress.coerceIn(0f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(9999.dp))
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(clampedProgress)
                                                .clip(RoundedCornerShape(9999.dp))
                                                .background(MaterialTheme.colorScheme.emerald),
                                        )
                                    }
                                }
                            }
                        }

                        if (contextText.isNotBlank()) {
                            if (hasPrimaryRow) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.borderHairline,
                                    thickness = 0.5.dp,
                                )
                            }
                            Text(
                                text = contextText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.subtle,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun formatHistoryChapterLabel(chapterNumber: Double, chapterName: String): String {
    return if (chapterNumber > -1) {
        "Chapter ${formatChapterNumber(chapterNumber)}"
    } else {
        chapterName
    }
}

internal fun buildHistoryContextText(
    pageLabel: String?,
    durationLabel: String?,
    distinctChapterName: String?,
    fallbackLabel: String?,
): String {
    val metrics = listOfNotNull(
        pageLabel?.takeIf { it.isNotBlank() },
        durationLabel?.takeIf { it.isNotBlank() },
    )
    if (metrics.isNotEmpty()) {
        return metrics.joinToString(" · ")
    }
    return distinctChapterName?.takeIf { it.isNotBlank() }
        ?: fallbackLabel?.takeIf { it.isNotBlank() }
        ?: ""
}

@Composable
private fun HistoryShowcaseCover(
    coverData: tachiyomi.domain.manga.model.MangaCover,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = 96.dp, height = 136.dp)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        AsyncImage(
            model = coverData,
            placeholder = ColorPainter(Color(0x1F888888)),
            error = rememberResourceBitmapPainter(id = R.drawable.cover_error),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@PreviewLightDark
@Composable
private fun HistoryItemPreviews(
    @PreviewParameter(HistoryWithRelationsProvider::class)
    historyWithRelations: HistoryWithRelations,
) {
    TachiyomiPreviewTheme {
        Surface {
            HistoryItem(
                history = historyWithRelations,
                timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT),
                onClickCover = {},
                onClickResume = {},
                onClickDelete = {},
                onClickFavorite = {},
                readProgress = 0.72f,
            )
        }
    }
}
