package eu.kanade.tachiyomi.util.chapter

import eu.kanade.domain.chapter.model.applyFilters
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.ui.manga.ChapterList
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.service.isStoryRead
import tachiyomi.domain.chapter.service.storyReadChapterNumbers
import tachiyomi.domain.manga.model.Manga

/**
 * Gets next unread chapter with filters and sorting applied
 */
fun List<Chapter>.getNextUnread(
    manga: Manga,
    downloadedOnly: Boolean,
    downloadManager: DownloadManager,
): Chapter? {
    val storyReadChapterNumbers = storyReadChapterNumbers()
    val chapters = applyFilters(manga, downloadedOnly, downloadManager)
    val unread = if (manga.sortDescending()) {
        chapters.findLast { !it.isStoryRead(storyReadChapterNumbers) }
    } else {
        chapters.find { !it.isStoryRead(storyReadChapterNumbers) }
    }
    if (unread != null) return unread

    return if (manga.sortDescending()) {
        chapters.firstOrNull()
    } else {
        chapters.lastOrNull()
    }
}

/**
 * Gets next unread chapter with filters and sorting applied
 */
fun List<ChapterList.Item>.getNextUnread(manga: Manga, downloadedOnly: Boolean): Chapter? {
    val chapters = applyFilters(manga, downloadedOnly).toList()
    val unread = if (manga.sortDescending()) {
        chapters.findLast { !it.isStoryRead }
    } else {
        chapters.find { !it.isStoryRead }
    }?.chapter
    if (unread != null) return unread

    return if (manga.sortDescending()) {
        chapters.firstOrNull()?.chapter
    } else {
        chapters.lastOrNull()?.chapter
    }
}
