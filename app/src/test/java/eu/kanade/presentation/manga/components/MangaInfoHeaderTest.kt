package eu.kanade.presentation.manga.components

import io.kotest.matchers.floats.shouldBeWithinPercentageOf
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class MangaInfoHeaderTest {

    @Test
    fun `computeChapterProgress handles zero total chapters`() {
        val progress = computeChapterProgress(total = 0, unread = 0)
        progress.total shouldBe 0
        progress.read shouldBe 0
        progress.unread shouldBe 0
        progress.fraction shouldBe 0f
        progress.showProgressBar shouldBe false
        progress.showUnreadRemaining shouldBe false
    }

    @Test
    fun `computeChapterProgress handles zero read chapters`() {
        val progress = computeChapterProgress(total = 106, unread = 106)
        progress.total shouldBe 106
        progress.read shouldBe 0
        progress.unread shouldBe 106
        progress.fraction shouldBe 0f
        progress.showProgressBar shouldBe false
        progress.showUnreadRemaining shouldBe false
    }

    @Test
    fun `computeChapterProgress handles partial read progress`() {
        val progress = computeChapterProgress(total = 106, unread = 64)
        progress.total shouldBe 106
        progress.read shouldBe 42
        progress.unread shouldBe 64
        progress.fraction.shouldBeWithinPercentageOf(42f / 106f, 0.01)
        progress.showProgressBar shouldBe true
        progress.showUnreadRemaining shouldBe true
    }

    @Test
    fun `computeChapterProgress handles completed manga when unread is zero`() {
        val progress = computeChapterProgress(total = 327, unread = 0)
        progress.total shouldBe 327
        progress.read shouldBe 327
        progress.unread shouldBe 0
        progress.fraction shouldBe 1f
        progress.showProgressBar shouldBe true
        progress.showUnreadRemaining shouldBe false
    }

    @Test
    fun `computeChapterProgress clamps unread greater than total safely`() {
        val progress = computeChapterProgress(total = 10, unread = 25)
        progress.total shouldBe 10
        progress.read shouldBe 0
        progress.unread shouldBe 10
        progress.fraction shouldBe 0f
        progress.showProgressBar shouldBe false
        progress.showUnreadRemaining shouldBe false
    }

    @Test
    fun `computeChapterProgress clamps negative counts safely`() {
        val progress = computeChapterProgress(total = -5, unread = -3)
        progress.total shouldBe 0
        progress.read shouldBe 0
        progress.unread shouldBe 0
        progress.fraction shouldBe 0f
        progress.showProgressBar shouldBe false
        progress.showUnreadRemaining shouldBe false
    }
}
