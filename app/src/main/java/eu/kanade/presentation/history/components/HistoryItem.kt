package eu.kanade.presentation.history.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.components.DropdownMenuItem
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.presentation.util.rememberResourceBitmapPainter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.lang.toTimestampString
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.MoreVert
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.subtle
import tachiyomi.presentation.core.theme.surfaceInset
import tachiyomi.presentation.core.util.selectedBackground
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val HistoryCoverShape = RoundedCornerShape(6.dp)
private val HistoryCoverWidth = 40.dp
private val HistoryCoverHeight = 60.dp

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
    @Suppress("UNUSED_PARAMETER")
    readProgress: Float? = null,
) {
    val haptic = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }

    val readAt = remember(timeFormatter, history.readAt) {
        history.readAt?.toTimestampString(timeFormatter) ?: ""
    }
    val chapterSubtitle = remember(history.chapterNumber, history.chapterName) {
        val baseLabel = if (history.chapterNumber > -1) {
            "Ch. ${formatChapterNumber(history.chapterNumber)}"
        } else {
            history.chapterName.trim()
        }
        val trimmedName = history.chapterName.trim()
        if (history.chapterNumber > -1 && trimmedName.isNotEmpty()) {
            val formatted = formatChapterNumber(history.chapterNumber)
            val isGeneric = trimmedName.equals("Ch. $formatted", ignoreCase = true) ||
                trimmedName.equals("Chapter $formatted", ignoreCase = true)
            if (isGeneric) baseLabel else "$baseLabel $trimmedName"
        } else {
            baseLabel
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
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
            )
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val placeholderColor = MaterialTheme.colorScheme.surfaceInset
        val placeholderPainter = remember(placeholderColor) { ColorPainter(placeholderColor) }
        AsyncImage(
            model = history.coverData,
            placeholder = placeholderPainter,
            error = rememberResourceBitmapPainter(id = R.drawable.cover_error),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = HistoryCoverWidth, height = HistoryCoverHeight)
                .clip(HistoryCoverShape)
                .clickable(
                    role = Role.Button,
                    onClick = onClickCover,
                ),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = history.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
            if (chapterSubtitle.isNotBlank()) {
                Text(
                    text = chapterSubtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                        color = MaterialTheme.colorScheme.subtle,
                    ),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (readAt.isNotBlank()) {
                Text(
                    text = readAt,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.subtle,
                    maxLines = 1,
                )
            }

            Box {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.MoreVert,
                            contentDescription = stringResource(MR.strings.label_more),
                            tint = MaterialTheme.colorScheme.subtle.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    if (!history.coverData.isMangaFavorite) {
                        DropdownMenuItem(
                            text = { Text(stringResource(MR.strings.add_to_library)) },
                            onClick = {
                                showMenu = false
                                onClickFavorite()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(MR.strings.action_delete)) },
                        isDestructive = true,
                        onClick = {
                            showMenu = false
                            onClickDelete()
                        },
                    )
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
