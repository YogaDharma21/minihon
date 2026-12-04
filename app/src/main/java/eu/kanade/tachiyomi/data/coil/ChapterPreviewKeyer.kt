package eu.kanade.tachiyomi.data.coil

import androidx.compose.runtime.Immutable
import coil3.key.Keyer
import coil3.request.Options
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.manga.model.Manga

@Immutable
data class ChapterPreview(
    val manga: Manga,
    val chapter: Chapter,
)

class ChapterPreviewKeyer : Keyer<ChapterPreview> {
    override fun key(data: ChapterPreview, options: Options): String {
        return "chapter-preview:${data.manga.id}:${data.chapter.id}:${data.chapter.url}"
    }
}
