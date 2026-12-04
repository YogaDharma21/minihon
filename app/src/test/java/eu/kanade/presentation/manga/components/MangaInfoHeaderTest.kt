package eu.kanade.presentation.manga.components

import io.kotest.matchers.floats.shouldBeWithinPercentageOf
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA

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

    @Test
    fun `resolveActionButtonStyleTokens returns emerald mineral tint when active and enabled`() {
        val tokens = resolveActionButtonStyleTokens(isActive = true, isEnabled = true)
        tokens.containerRole shouldBe ActionButtonColorRole.EMERALD
        tokens.containerAlpha.shouldBeWithinPercentageOf(0.12f, 0.01)
        tokens.contentRole shouldBe ActionButtonColorRole.EMERALD
        tokens.contentAlpha shouldBe 1f
        tokens.borderRole shouldBe ActionButtonColorRole.EMERALD
        tokens.borderAlpha.shouldBeWithinPercentageOf(0.22f, 0.01)
    }

    @Test
    fun `resolveActionButtonStyleTokens returns neutral surface tokens when inactive and enabled`() {
        val tokens = resolveActionButtonStyleTokens(isActive = false, isEnabled = true)
        tokens.containerRole shouldBe ActionButtonColorRole.SURFACE_CONTAINER_HIGH
        tokens.containerAlpha shouldBe 1f
        tokens.contentRole shouldBe ActionButtonColorRole.ON_SURFACE
        tokens.contentAlpha shouldBe 1f
        tokens.borderRole shouldBe ActionButtonColorRole.BORDER_HAIRLINE
        tokens.borderAlpha shouldBe 1f
    }

    @Test
    fun `resolveActionButtonStyleTokens preserves muted alpha when inactive and disabled`() {
        val tokens = resolveActionButtonStyleTokens(isActive = false, isEnabled = false)
        tokens.containerRole shouldBe ActionButtonColorRole.SURFACE_CONTAINER_HIGH
        tokens.containerAlpha.shouldBeWithinPercentageOf(DISABLED_ALPHA, 0.01)
        tokens.contentRole shouldBe ActionButtonColorRole.ON_SURFACE
        tokens.contentAlpha.shouldBeWithinPercentageOf(DISABLED_ALPHA, 0.01)
        tokens.borderRole shouldBe ActionButtonColorRole.BORDER_HAIRLINE
        tokens.borderAlpha.shouldBeWithinPercentageOf(DISABLED_ALPHA, 0.01)
    }

    @Test
    fun `resolveActionButtonStyleTokens scales emerald tint by disabled alpha when active and disabled`() {
        val tokens = resolveActionButtonStyleTokens(isActive = true, isEnabled = false)
        tokens.containerRole shouldBe ActionButtonColorRole.EMERALD
        tokens.containerAlpha.shouldBeWithinPercentageOf(0.12f * DISABLED_ALPHA, 0.01)
        tokens.contentRole shouldBe ActionButtonColorRole.EMERALD
        tokens.contentAlpha.shouldBeWithinPercentageOf(DISABLED_ALPHA, 0.01)
        tokens.borderRole shouldBe ActionButtonColorRole.EMERALD
        tokens.borderAlpha.shouldBeWithinPercentageOf(0.22f * DISABLED_ALPHA, 0.01)
    }
}
