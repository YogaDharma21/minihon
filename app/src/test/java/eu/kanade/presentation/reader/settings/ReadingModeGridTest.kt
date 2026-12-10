package eu.kanade.presentation.reader.settings

import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReadingModeGridTest {

    @Test
    fun `reading mode entries include default first`() {
        ReadingMode.entries.first() shouldBe ReadingMode.DEFAULT
        ReadingMode.entries shouldContainExactly listOf(
            ReadingMode.DEFAULT,
            ReadingMode.LEFT_TO_RIGHT,
            ReadingMode.RIGHT_TO_LEFT,
            ReadingMode.VERTICAL,
            ReadingMode.WEBTOON,
            ReadingMode.CONTINUOUS_VERTICAL,
        )
    }

    @Test
    fun `reader orientation entries include default first`() {
        ReaderOrientation.entries.first() shouldBe ReaderOrientation.DEFAULT
        ReaderOrientation.entries shouldContainExactly listOf(
            ReaderOrientation.DEFAULT,
            ReaderOrientation.FREE,
            ReaderOrientation.PORTRAIT,
            ReaderOrientation.LANDSCAPE,
            ReaderOrientation.LOCKED_PORTRAIT,
            ReaderOrientation.LOCKED_LANDSCAPE,
            ReaderOrientation.REVERSE_PORTRAIT,
        )
    }

    @Test
    fun `chunking reading modes produces full 2-column rows`() {
        val rows = chunkReaderGridRows(ReadingMode.entries)

        rows.size shouldBe 3
        rows.all { it.size == 2 } shouldBe true
        rows[0] shouldContainExactly listOf(ReadingMode.DEFAULT, ReadingMode.LEFT_TO_RIGHT)
        rows[1] shouldContainExactly listOf(ReadingMode.RIGHT_TO_LEFT, ReadingMode.VERTICAL)
        rows[2] shouldContainExactly listOf(ReadingMode.WEBTOON, ReadingMode.CONTINUOUS_VERTICAL)
    }

    @Test
    fun `chunking reader orientations handles odd trailing item`() {
        val rows = chunkReaderGridRows(ReaderOrientation.entries)

        rows.size shouldBe 4
        rows.dropLast(1).all { it.size == 2 } shouldBe true
        rows.last() shouldContainExactly listOf(ReaderOrientation.REVERSE_PORTRAIT)
    }

    @Test
    fun `chunking empty list returns empty rows`() {
        chunkReaderGridRows(emptyList<ReadingMode>()) shouldBe emptyList()
    }
}
