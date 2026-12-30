package tachiyomi.domain.chapter.service

import tachiyomi.domain.chapter.model.Chapter

fun List<Chapter>.storyReadChapterNumbers(): Set<Double> {
    val numbers = HashSet<Double>()
    for (chapter in this) {
        if (chapter.read && chapter.chapterNumber > 0.0) {
            numbers.add(chapter.chapterNumber)
        }
    }
    return numbers
}

fun Chapter.isStoryRead(storyReadChapterNumbers: Set<Double>): Boolean {
    return read || (chapterNumber > 0.0 && chapterNumber in storyReadChapterNumbers)
}
