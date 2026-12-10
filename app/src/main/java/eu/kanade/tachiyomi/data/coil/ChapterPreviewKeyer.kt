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
    internal val resumePageIndex: Int
        get() = chapter.previewResumePageIndex

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ChapterPreview) return false
        return manga.id == other.manga.id &&
            manga.source == other.manga.source &&
            chapter.id == other.chapter.id &&
            chapter.url == other.chapter.url &&
            resumePageIndex == other.resumePageIndex
    }

    override fun hashCode(): Int {
        var result = manga.id.hashCode()
        result = 31 * result + manga.source.hashCode()
        result = 31 * result + chapter.id.hashCode()
        result = 31 * result + chapter.url.hashCode()
        result = 31 * result + resumePageIndex
        return result
    }
}

internal val Chapter.previewResumePageIndex: Int
    get() = if (!read && lastPageRead > 0) lastPageRead else 0

class ChapterPreviewKeyer : Keyer<ChapterPreview> {
    override fun key(data: ChapterPreview, options: Options): String {
        return "chapter-preview:v2:" +
            "${data.manga.source}:${data.manga.id}:${data.chapter.id}:${data.chapter.url}:p${data.resumePageIndex}"
    }
}
