package eu.kanade.presentation.manga.components

import eu.kanade.presentation.components.LedgerCellState
import eu.kanade.presentation.components.resolveLedgerCellStates
import io.kotest.matchers.floats.shouldBeWithinPercentageOf
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import java.time.Duration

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
        splitLeadingMetadataLines(null) shouldBe MangaSynopsisSplit(body = null, leadingMetadata = null, year = null)
        splitLeadingMetadataLines("") shouldBe MangaSynopsisSplit(body = null, leadingMetadata = null, year = null)
        splitLeadingMetadataLines("   \n\t  ") shouldBe
            MangaSynopsisSplit(body = null, leadingMetadata = null, year = null)
    }

    @Test
    fun `splitLeadingMetadataLines preserves plain prose description unchanged`() {
        val prose = "Baek Yu-seol, a hopeless dropout with zero mana in a world of prodigies, " +
            "awakens a single impossible skill: Blink."
        val result = splitLeadingMetadataLines(prose)
        result.body shouldBe prose
        result.leadingMetadata shouldBe null
        result.year shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines extracts leading star rating and key-value line`() {
        val input = "★★★★★☆ 7.69 · Year: 2024 · Views: 4.7M\nBaek Yu-seol, a hopeless dropout with zero mana."
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Baek Yu-seol, a hopeless dropout with zero mana."
        result.leadingMetadata shouldBe "★★★★★☆ 7.69 · Views: 4.7M"
        result.year shouldBe "2024"
    }

    @Test
    fun `splitLeadingMetadataLines extracts multiple leading metadata lines and skips separator blanks`() {
        val input = "Score: 8.5\nStatus: Ongoing\n\nActual synopsis begins here."
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Actual synopsis begins here."
        result.leadingMetadata shouldBe "Score: 8.5\nStatus: Ongoing"
        result.year shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines extracts structured single-line metadata prefix before prose`() {
        val input = "★★★★★☆ 7.69 · Year: 2024 · Views: 4.7M | Baek Yu-seol, a hopeless dropout with zero mana."
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Baek Yu-seol, a hopeless dropout with zero mana."
        result.leadingMetadata shouldBe "★★★★★☆ 7.69 · Views: 4.7M"
        result.year shouldBe "2024"
    }

    @Test
    fun `splitLeadingMetadataLines falls back to original text when description is metadata only`() {
        val metadataOnly = "Score: 8.5\nStatus: Ongoing"
        val result = splitLeadingMetadataLines(metadataOnly)
        result.body shouldBe metadataOnly
        result.leadingMetadata shouldBe null
        result.year shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines does not strip prose lines with colons`() {
        val proseWithColon = "Prologue: The boy with zero mana entered the academy.\nHe survived every duel."
        val result = splitLeadingMetadataLines(proseWithColon)
        result.body shouldBe proseWithColon
        result.leadingMetadata shouldBe null
        result.year shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines strips markdown emphasis and trailing rule after metadata`() {
        val input = "**Year:** 2024 · **Views:** 4.7M\n---\nBaek Yu-seol entered the academy."
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Baek Yu-seol entered the academy."
        result.leadingMetadata shouldBe "Views: 4.7M"
        result.year shouldBe "2024"
    }

    @Test
    fun `splitLeadingMetadataLines drops leadingMetadata when only year precedes rule`() {
        val input = "**Year:** 2024\n***\nBaek Yu-seol entered the academy."
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Baek Yu-seol entered the academy."
        result.leadingMetadata shouldBe null
        result.year shouldBe "2024"
    }

    @Test
    fun `splitLeadingMetadataLines preserves horizontal rule without preceding metadata`() {
        val input = "---\nSynopsis"
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe input
        result.leadingMetadata shouldBe null
        result.year shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines falls back when metadata and horizontal rule have no body`() {
        val input = "**Year:** 2024 · **Views:** 4.7M\n---\n   "
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe input
        result.leadingMetadata shouldBe null
        result.year shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines extracts year from inline prefix with markdown bold`() {
        val input = "**Year:** 2024 · **Views:** 4.7M | Synopsis"
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Synopsis"
        result.leadingMetadata shouldBe "Views: 4.7M"
        result.year shouldBe "2024"
    }

    @Test
    fun `splitLeadingMetadataLines extracts standalone four-digit year on multi-token metadata line`() {
        val input = "★★★★★☆ 7.69 · 2024 · Views: 4.7M\n- - -\nSynopsis"
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Synopsis"
        result.leadingMetadata shouldBe "★★★★★☆ 7.69 · Views: 4.7M"
        result.year shouldBe "2024"
    }

    @Test
    fun `splitLeadingMetadataLines strips underscore and backtick wrappers while keeping intraword underscores`() {
        val input = "_Year:_ 2024 · `Source:` Manga_Dex\n___\nSynopsis"
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe "Synopsis"
        result.leadingMetadata shouldBe "Source: Manga_Dex"
        result.year shouldBe "2024"
    }

    @Test
    fun `splitLeadingMetadataLines handles long unclosed markdown lines promptly without backtracking`() {
        val inputs = listOf(
            "*word ".repeat(400) + "\nSynopsis",
            "_word ".repeat(400) + "\nSynopsis",
            "*word ".repeat(400) + "| Synopsis",
            "*word ".repeat(40) + "| Synopsis",
            "_word ".repeat(40) + "\nSynopsis",
        )
        assertTimeoutPreemptively(Duration.ofSeconds(1)) {
            for (input in inputs) {
                val result = splitLeadingMetadataLines(input)
                result.body shouldBe input
                result.leadingMetadata shouldBe null
                result.year shouldBe null
            }
        }
    }

    @Test
    fun `splitLeadingMetadataLines does not extract placeholder years into hero year`() {
        val naResult = splitLeadingMetadataLines("Year: N/A\nSynopsis")
        naResult.body shouldBe "Synopsis"
        naResult.leadingMetadata shouldBe "Year: N/A"
        naResult.year shouldBe null

        val unknownResult = splitLeadingMetadataLines("Year: Unknown · Views: 4.7M\nSynopsis")
        unknownResult.body shouldBe "Synopsis"
        unknownResult.leadingMetadata shouldBe "Year: Unknown · Views: 4.7M"
        unknownResult.year shouldBe null

        val dashResult = splitLeadingMetadataLines("Year: -\nSynopsis")
        dashResult.body shouldBe "Synopsis"
        dashResult.leadingMetadata shouldBe "Year: -"
        dashResult.year shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines leaves standalone single-token year untouched`() {
        val input = "2024\nSynopsis"
        val result = splitLeadingMetadataLines(input)
        result.body shouldBe input
        result.leadingMetadata shouldBe null
        result.year shouldBe null
    }

    @Test
    fun `splitLeadingMetadataLines extracts year with score slash full-width colon and triple asterisk`() {
        val scoreResult = splitLeadingMetadataLines("Score: 8.5 / 10 · Year: 2024\nSynopsis")
        scoreResult.body shouldBe "Synopsis"
        scoreResult.leadingMetadata shouldBe "Score: 8.5 / 10"
        scoreResult.year shouldBe "2024"

        val fullWidthResult = splitLeadingMetadataLines("Year：2024\nSynopsis")
        fullWidthResult.body shouldBe "Synopsis"
        fullWidthResult.leadingMetadata shouldBe null
        fullWidthResult.year shouldBe "2024"

        val tripleAsteriskResult = splitLeadingMetadataLines("***Year:*** 2024\nSynopsis")
        tripleAsteriskResult.body shouldBe "Synopsis"
        tripleAsteriskResult.leadingMetadata shouldBe null
        tripleAsteriskResult.year shouldBe "2024"
    }

    @Test
    fun `resolveLedgerCellStates returns all unread for zero fraction`() {
        resolveLedgerCellStates(0f) shouldBe List(10) { LedgerCellState.UNREAD }
    }

    @Test
    fun `resolveLedgerCellStates returns all read for complete fraction`() {
        resolveLedgerCellStates(1f) shouldBe List(10) { LedgerCellState.READ }
    }

    @Test
    fun `resolveLedgerCellStates marks exact decile without partial cell`() {
        resolveLedgerCellStates(0.3f) shouldBe
            List(3) { LedgerCellState.READ } + List(7) { LedgerCellState.UNREAD }
    }

    @Test
    fun `resolveLedgerCellStates marks partial decile between read and unread`() {
        resolveLedgerCellStates(18f / 48f) shouldBe
            List(3) { LedgerCellState.READ } + LedgerCellState.PARTIAL + List(6) { LedgerCellState.UNREAD }
    }

    @Test
    fun `resolveLedgerCellStates marks near complete fraction with trailing partial cell`() {
        resolveLedgerCellStates(47f / 48f) shouldBe
            List(9) { LedgerCellState.READ } + LedgerCellState.PARTIAL
    }

    @Test
    fun `resolveLedgerCellStates clamps out-of-range and NaN fractions safely`() {
        resolveLedgerCellStates(-0.2f) shouldBe List(10) { LedgerCellState.UNREAD }
        resolveLedgerCellStates(1.5f) shouldBe List(10) { LedgerCellState.READ }
        resolveLedgerCellStates(Float.NaN) shouldBe List(10) { LedgerCellState.UNREAD }
    }
}
