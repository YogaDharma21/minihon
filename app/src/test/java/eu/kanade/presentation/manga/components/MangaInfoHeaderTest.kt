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

    @Test
    fun `splitLeadingMetadataLines returns null fields for null or blank input`() {
        splitLeadingMetadataLines(null) shouldBe MangaSynopsisSplit(body = null, leadingMetadata = null)
        splitLeadingMetadataLines("") shouldBe MangaSynopsisSplit(body = null, leadingMetadata = null)
        splitLeadingMetadataLines("   \n\t  ") shouldBe MangaSynopsisSplit(body = null, leadingMetadata = null)
    }

    @Test
    fun `splitLeadingMetadataLines preserves plain prose description unchanged`() {
        val prose = "Baek Yu-seol, a hopeless dropout with zero mana in a world of prodigies, " +
            "awakens a single impossible skill: Blink."
        val result = splitLeadingMetadataLines(prose)
        result.body shouldBe prose
        result.leadingMetadata shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines extracts leading star rating and key-value line`() {
        val input = "★★★★★☆ 7.69 · Year: 2024 · Views: 4.7M\nBaek Yu-seol, a hopeless dropout with zero mana."
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Baek Yu-seol, a hopeless dropout with zero mana."
        result.leadingMetadata shouldBe "★★★★★☆ 7.69 · Year: 2024 · Views: 4.7M"
    }

    @Test
    fun `splitLeadingMetadataLines extracts multiple leading metadata lines and skips separator blanks`() {
        val input = "Score: 8.5\nStatus: Ongoing\n\nActual synopsis begins here."
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Actual synopsis begins here."
        result.leadingMetadata shouldBe "Score: 8.5\nStatus: Ongoing"
    }

    @Test
    fun `splitLeadingMetadataLines extracts structured single-line metadata prefix before prose`() {
        val input = "★★★★★☆ 7.69 · Year: 2024 · Views: 4.7M | Baek Yu-seol, a hopeless dropout with zero mana."
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Baek Yu-seol, a hopeless dropout with zero mana."
        result.leadingMetadata shouldBe "★★★★★☆ 7.69 · Year: 2024 · Views: 4.7M"
    }

    @Test
    fun `splitLeadingMetadataLines falls back to original text when description is metadata only`() {
        val metadataOnly = "Score: 8.5\nStatus: Ongoing"
        val result = splitLeadingMetadataLines(metadataOnly)
        result.body shouldBe metadataOnly
        result.leadingMetadata shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines does not strip prose lines with colons`() {
        val proseWithColon = "Prologue: The boy with zero mana entered the academy.\nHe survived every duel."
        val result = splitLeadingMetadataLines(proseWithColon)
        result.body shouldBe proseWithColon
        result.leadingMetadata shouldBe null
    }
}
