package eu.kanade.tachiyomi.ui.reader

import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.Chapter

class ReaderChapterNavigationTest {

    private fun readerChapter(
        id: Long,
        chapterNumber: Double,
        scanlator: String? = "Scanlator $id",
        read: Boolean = false,
        lastPageRead: Int = 0,
    ): ReaderChapter {
        return ReaderChapter(
            Chapter.create().copy(
                id = id,
                mangaId = 1L,
                name = "Chapter $chapterNumber",
                chapterNumber = chapterNumber,
                scanlator = scanlator,
                read = read,
                lastPageRead = lastPageRead,
            ),
        )
    }

    @Test
    fun `skips duplicate translators on prev and next from any version in slot`() {
        val ch133 = readerChapter(id = 1L, chapterNumber = 133.0, scanlator = "Group A")
        val ch134a = readerChapter(id = 2L, chapterNumber = 134.0, scanlator = "Group A")
        val ch134b = readerChapter(id = 3L, chapterNumber = 134.0, scanlator = "Group B")
        val ch134c = readerChapter(id = 4L, chapterNumber = 134.0, scanlator = "Group C")
        val ch135a = readerChapter(id = 5L, chapterNumber = 135.0, scanlator = "Group X")
        val ch135b = readerChapter(id = 6L, chapterNumber = 135.0, scanlator = "Group Y")
        val chapters = listOf(ch133, ch134a, ch134b, ch134c, ch135a, ch135b)

        for (current in listOf(ch134a, ch134b, ch134c)) {
            val (prev, next) = resolveAdjacentReaderChapters(chapters, current)
            prev?.chapter?.id shouldBe ch133.chapter.id
            next?.chapter?.id shouldBe ch135a.chapter.id
        }
    }

    @Test
    fun `interleaved non-adjacent duplicates collapse into slot at first occurrence`() {
        val ch10a = readerChapter(id = 1L, chapterNumber = 10.0, scanlator = "Alpha")
        val ch11a = readerChapter(id = 2L, chapterNumber = 11.0, scanlator = "Alpha")
        val ch10b = readerChapter(id = 3L, chapterNumber = 10.0, scanlator = "Beta")
        val ch12a = readerChapter(id = 4L, chapterNumber = 12.0, scanlator = "Alpha")
        val ch11b = readerChapter(id = 5L, chapterNumber = 11.0, scanlator = "Beta")
        val chapters = listOf(ch10a, ch11a, ch10b, ch12a, ch11b)

        val (prevFrom11b, nextFrom11b) = resolveAdjacentReaderChapters(chapters, ch11b)
        prevFrom11b?.chapter?.id shouldBe ch10b.chapter.id
        nextFrom11b?.chapter?.id shouldBe ch12a.chapter.id

        val (prevFrom12a, nextFrom12a) = resolveAdjacentReaderChapters(chapters, ch12a)
        prevFrom12a?.chapter?.id shouldBe ch11a.chapter.id
        nextFrom12a shouldBe null
    }

    @Test
    fun `subchapters remain distinct from integer chapters`() {
        val ch134 = readerChapter(id = 1L, chapterNumber = 134.0)
        val ch134Half = readerChapter(id = 2L, chapterNumber = 134.5)
        val ch135 = readerChapter(id = 3L, chapterNumber = 135.0)
        val chapters = listOf(ch134, ch134Half, ch135)

        val (prev134Half, next134Half) = resolveAdjacentReaderChapters(chapters, ch134Half)
        prev134Half?.chapter?.id shouldBe ch134.chapter.id
        next134Half?.chapter?.id shouldBe ch135.chapter.id

        val (prev134, next134) = resolveAdjacentReaderChapters(chapters, ch134)
        prev134 shouldBe null
        next134?.chapter?.id shouldBe ch134Half.chapter.id
    }

    @Test
    fun `unrecognized chapter numbers remain distinct single-item slots`() {
        val extra1 = readerChapter(id = 1L, chapterNumber = -1.0, scanlator = "Same")
        val extra2 = readerChapter(id = 2L, chapterNumber = -1.0, scanlator = "Same")
        val extra3 = readerChapter(id = 3L, chapterNumber = -1.0, scanlator = "Same")
        val chapters = listOf(extra1, extra2, extra3)

        val (prev, next) = resolveAdjacentReaderChapters(chapters, extra2)
        prev?.chapter?.id shouldBe extra1.chapter.id
        next?.chapter?.id shouldBe extra3.chapter.id
    }

    @Test
    fun `version selection prioritizes read then in-progress then matching scanlator then first`() {
        val current = readerChapter(id = 1L, chapterNumber = 1.0, scanlator = "Preferred")

        val unreadOther = readerChapter(
            id = 2L,
            chapterNumber = 2.0,
            scanlator = "Other",
            read = false,
            lastPageRead = 0,
        )
        val unreadMatching = readerChapter(
            id = 3L,
            chapterNumber = 2.0,
            scanlator = "Preferred",
            read = false,
            lastPageRead = 0,
        )
        val inProgressOther = readerChapter(
            id = 4L,
            chapterNumber = 2.0,
            scanlator = "Other",
            read = false,
            lastPageRead = 5,
        )
        val readOther = readerChapter(
            id = 5L,
            chapterNumber = 2.0,
            scanlator = "Other",
            read = true,
            lastPageRead = 0,
        )

        resolveAdjacentReaderChapters(
            listOf(current, unreadOther, unreadMatching, inProgressOther, readOther),
            current,
        ).second?.chapter?.id shouldBe readOther.chapter.id

        resolveAdjacentReaderChapters(
            listOf(current, unreadOther, unreadMatching, inProgressOther),
            current,
        ).second?.chapter?.id shouldBe inProgressOther.chapter.id

        resolveAdjacentReaderChapters(
            listOf(current, unreadOther, unreadMatching),
            current,
        ).second?.chapter?.id shouldBe unreadMatching.chapter.id

        val secondUnreadOther = readerChapter(id = 6L, chapterNumber = 2.0, scanlator = "Third")
        resolveAdjacentReaderChapters(
            listOf(current, unreadOther, secondUnreadOther),
            current,
        ).second?.chapter?.id shouldBe unreadOther.chapter.id
    }

    @Test
    fun `blank or null scanlator does not match candidates on scanlator tiebreaker`() {
        val currentNull = readerChapter(id = 1L, chapterNumber = 1.0, scanlator = null)
        val currentBlank = readerChapter(id = 2L, chapterNumber = 1.0, scanlator = "   ")
        val cand1 = readerChapter(id = 3L, chapterNumber = 2.0, scanlator = "Group A")
        val candNull = readerChapter(id = 4L, chapterNumber = 2.0, scanlator = null)
        val candBlank = readerChapter(id = 5L, chapterNumber = 2.0, scanlator = "   ")

        resolveAdjacentReaderChapters(
            listOf(currentNull, cand1, candNull),
            currentNull,
        ).second?.chapter?.id shouldBe cand1.chapter.id

        resolveAdjacentReaderChapters(
            listOf(currentBlank, cand1, candBlank),
            currentBlank,
        ).second?.chapter?.id shouldBe cand1.chapter.id
    }

    @Test
    fun `boundary cases for first last missing and chapter zero duplicates`() {
        val ch0a = readerChapter(id = 1L, chapterNumber = 0.0, scanlator = "Group A")
        val ch0b = readerChapter(id = 2L, chapterNumber = 0.0, scanlator = "Group B")
        val ch1 = readerChapter(id = 3L, chapterNumber = 1.0, scanlator = "Group B")
        val missing = readerChapter(id = 99L, chapterNumber = 5.0)
        val chapters = listOf(ch0a, ch0b, ch1)

        val (prevFirst, nextFirst) = resolveAdjacentReaderChapters(chapters, ch0b)
        prevFirst shouldBe null
        nextFirst?.chapter?.id shouldBe ch1.chapter.id

        val (prevLast, nextLast) = resolveAdjacentReaderChapters(chapters, ch1)
        prevLast?.chapter?.id shouldBe ch0b.chapter.id
        nextLast shouldBe null

        resolveAdjacentReaderChapters(chapters, missing) shouldBe (null to null)
        resolveAdjacentReaderChapters(emptyList(), ch0a) shouldBe (null to null)
    }

    @Test
    fun `selectPreferredChapterVersion applies read, in-progress, and optional scanlator priority`() {
        val unread = readerChapter(id = 1L, chapterNumber = 2.0, scanlator = "Group A")
        val unreadMatch = readerChapter(id = 2L, chapterNumber = 2.0, scanlator = "Preferred")
        val inProgress = readerChapter(id = 3L, chapterNumber = 2.0, scanlator = "Group B", lastPageRead = 4)
        val read = readerChapter(id = 4L, chapterNumber = 2.0, scanlator = "Group C", read = true)

        selectPreferredChapterVersion(listOf(unread, unreadMatch))?.chapter?.id shouldBe unread.chapter.id
        selectPreferredChapterVersion(
            listOf(unread, unreadMatch),
            currentScanlator = "Preferred",
        )?.chapter?.id shouldBe unreadMatch.chapter.id
        selectPreferredChapterVersion(
            listOf(unread, unreadMatch, inProgress),
            currentScanlator = "Preferred",
        )?.chapter?.id shouldBe inProgress.chapter.id
        selectPreferredChapterVersion(
            listOf(unread, unreadMatch, inProgress, read),
            currentScanlator = "Preferred",
        )?.chapter?.id shouldBe read.chapter.id
        selectPreferredChapterVersion(emptyList()) shouldBe null
    }
}
