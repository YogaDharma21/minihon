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
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ChapterPreview) return false
        return manga.id == other.manga.id &&
            manga.source == other.manga.source &&
            chapter.id == other.chapter.id &&
            chapter.url == other.chapter.url
    }

    override fun hashCode(): Int {
        var result = manga.id.hashCode()
        result = 31 * result + manga.source.hashCode()
        result = 31 * result + chapter.id.hashCode()
        result = 31 * result + chapter.url.hashCode()
        return result
    }
}

class ChapterPreviewKeyer : Keyer<ChapterPreview> {
    override fun key(data: ChapterPreview, options: Options): String {
        return "chapter-preview:${data.manga.source}:${data.manga.id}:${data.chapter.id}:${data.chapter.url}"
    }
}
