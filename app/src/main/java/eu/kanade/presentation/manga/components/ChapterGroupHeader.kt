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
import androidx.compose.ui.unit.sp
import tachiyomi.presentation.core.theme.subtle

@Composable
fun ChapterGroupHeader(
    title: String,
    modifier: Modifier = Modifier,
    partCount: Int? = null,
) {
    val labelStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = labelStyle,
            color = MaterialTheme.colorScheme.subtle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (partCount != null) {
            Text(
                text = "$partCount parts",
                style = labelStyle,
                color = MaterialTheme.colorScheme.subtle,
                maxLines = 1,
            )
        }
    }
}

internal fun formatChapterGroupHeaderTitle(title: String): String = title.uppercase()

internal fun formatChapterGroupPartCount(partCount: Int): String = "$partCount parts".uppercase()
