package eu.kanade.tachiyomi.ui.reader

import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter

/**
 * Resolves the logical previous and next chapters around [currentChapter] in [chapters],
 * collapsing recognized duplicate chapter numbers into single logical slots so navigation
 * advances across chapters rather than between alternate translations.
 */
internal fun resolveAdjacentReaderChapters(
    chapters: List<ReaderChapter>,
    currentChapter: ReaderChapter,
): Pair<ReaderChapter?, ReaderChapter?> {
    if (chapters.isEmpty()) return null to null

    val slots = ArrayList<List<ReaderChapter>>(chapters.size)
    val slotByNumber = HashMap<Double, MutableList<ReaderChapter>>()

    for (item in chapters) {
        if (item.chapter.isRecognizedNumber) {
            val rawNumber = item.chapter.chapterNumber
            val number = if (rawNumber == 0.0) 0.0 else rawNumber
            val existing = slotByNumber[number]
            if (existing != null) {
                existing.add(item)
            } else {
                val newSlot = mutableListOf(item)
                slotByNumber[number] = newSlot
                slots.add(newSlot)
            }
        } else {
            slots.add(listOf(item))
        }
    }

    val currentId = currentChapter.chapter.id
    val slotIndex = slots.indexOfFirst { slot ->
        slot.any { it.chapter.id == currentId }
    }
    if (slotIndex == -1) return null to null

    val currentScanlator = currentChapter.chapter.scanlator
    val prevChapter = slots.getOrNull(slotIndex - 1)?.let {
        selectPreferredChapterVersion(it, currentScanlator)
    }
    val nextChapter = slots.getOrNull(slotIndex + 1)?.let {
        selectPreferredChapterVersion(it, currentScanlator)
    }
    return prevChapter to nextChapter
}

internal fun selectPreferredChapterVersion(
    candidates: List<ReaderChapter>,
    currentScanlator: String? = null,
): ReaderChapter? {
    return candidates.maxByOrNull { candidate ->
        val chapter = candidate.chapter
        var score = 0
        if (chapter.read) {
            score += 4
        } else if (chapter.lastPageRead > 0) {
            score += 2
        }
        if (!currentScanlator.isNullOrBlank() && chapter.scanlator == currentScanlator) {
            score += 1
        }
        score
    }
}
