package eu.kanade.presentation.manga.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import tachiyomi.presentation.core.theme.steelBlue

@Composable
fun ChapterGroupHeader(
    title: String,
    modifier: Modifier = Modifier,
    partCount: Int? = null,
    tag: String? = null,
    isSplit: Boolean = true,
) {
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
        letterSpacing = 0.12.em,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = formatChapterGroupHeaderTitle(title),
            style = labelStyle,
            color = MaterialTheme.colorScheme.steelBlue,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (partCount != null) {
            Text(
                text = formatChapterGroupPartCount(partCount),
                style = labelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

internal fun formatChapterGroupHeaderTitle(title: String): String = title.uppercase()

internal fun formatChapterGroupPartCount(partCount: Int): String = "$partCount parts".uppercase()
