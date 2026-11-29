package eu.kanade.domain.chapter.model

import eu.kanade.domain.manga.model.downloadedFilter
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.ui.manga.ChapterList
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.service.getChapterSort
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.applyFilter
import tachiyomi.source.local.isLocal

/**
 * Applies the view filters to the list of chapters obtained from the database.
 * @return an observable of the list of chapters filtered and sorted.
 */
fun List<Chapter>.applyFilters(
    manga: Manga,
    downloadedOnly: Boolean,
    downloadManager: DownloadManager,
): List<Chapter> {
    val isLocalManga = manga.isLocal()
    val unreadFilter = manga.unreadFilter
    val downloadedFilter = manga.downloadedFilter(downloadedOnly)
    val bookmarkedFilter = manga.bookmarkedFilter
    val storyReadChapterNumbers = storyReadChapterNumbers()

    return filter { chapter ->
        applyFilter(unreadFilter) { !chapter.isStoryRead(storyReadChapterNumbers) }
    }
        .filter { chapter -> applyFilter(bookmarkedFilter) { chapter.bookmark } }
        .filter { chapter ->
            applyFilter(downloadedFilter) {
                val downloaded = downloadManager.isChapterDownloaded(
                    chapter.name,
                    chapter.scanlator,
                    chapter.url,
                    manga.title,
                    manga.source,
                )
                downloaded || isLocalManga
            }
        }
        .sortedWith(getChapterSort(manga))
}

/**
 * Applies the view filters to the list of chapters obtained from the database.
 * @return an observable of the list of chapters filtered and sorted.
 */
fun List<ChapterList.Item>.applyFilters(manga: Manga, downloadedOnly: Boolean): Sequence<ChapterList.Item> {
    val isLocalManga = manga.isLocal()
    val unreadFilter = manga.unreadFilter
    val downloadedFilter = manga.downloadedFilter(downloadedOnly)
    val bookmarkedFilter = manga.bookmarkedFilter
    val storyReadChapterNumbers = filter { (it.isStoryRead || it.chapter.read) && it.chapter.chapterNumber > 0.0 }
        .mapTo(HashSet()) { it.chapter.chapterNumber }

    return asSequence()
        .map { item ->
            val storyRead = item.isStoryRead || item.chapter.isStoryRead(storyReadChapterNumbers)
            if (item.isStoryRead == storyRead) item else item.copy(isStoryRead = storyRead)
        }
        .filter { item -> applyFilter(unreadFilter) { !item.isStoryRead } }
        .filter { (chapter) -> applyFilter(bookmarkedFilter) { chapter.bookmark } }
        .filter { applyFilter(downloadedFilter) { it.isDownloaded || isLocalManga } }
        .sortedWith { (chapter1), (chapter2) -> getChapterSort(manga).invoke(chapter1, chapter2) }
}

internal fun List<Chapter>.storyReadChapterNumbers(): Set<Double> {
    return filter { it.read && it.chapterNumber > 0.0 }
        .mapTo(HashSet()) { it.chapterNumber }
}

internal fun Chapter.isStoryRead(storyReadChapterNumbers: Set<Double>): Boolean {
    return read || (chapterNumber > 0.0 && chapterNumber in storyReadChapterNumbers)
}
