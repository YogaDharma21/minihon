package eu.kanade.presentation.manga.components

import eu.kanade.tachiyomi.data.coil.VerticalFocalWindowTransformation
import eu.kanade.tachiyomi.data.coil.computeWindowHeight
import eu.kanade.tachiyomi.data.coil.selectFocalWindowTop
import eu.kanade.tachiyomi.data.coil.shouldApplyFocalCrop
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.manga.ChapterList
import io.kotest.matchers.floats.shouldBeBetween
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class MangaChapterListItemTest {

    @Test
    fun `computeChapterPreviewProgress returns 0 when read or not started`() {
        computeChapterPreviewProgress(read = true, lastPageRead = 5, totalPages = 10) shouldBe 0f
        computeChapterPreviewProgress(read = true, lastPageRead = 5, totalPages = 0) shouldBe 0f
        computeChapterPreviewProgress(read = false, lastPageRead = 0, totalPages = 10) shouldBe 0f
        computeChapterPreviewProgress(read = false, lastPageRead = -1, totalPages = 0) shouldBe 0f
    }

    @Test
    fun `computeChapterPreviewProgress uses totalPages when positive`() {
        computeChapterPreviewProgress(read = false, lastPageRead = 4, totalPages = 20) shouldBe 0.25f
        computeChapterPreviewProgress(read = false, lastPageRead = 19, totalPages = 20) shouldBe 1f
        computeChapterPreviewProgress(read = false, lastPageRead = 25, totalPages = 20) shouldBe 1f
    }

    @Test
    fun `computeChapterPreviewProgress clamps fallback between 0_15 and 0_92 when totalPages unknown`() {
        computeChapterPreviewProgress(read = false, lastPageRead = 1, totalPages = 0) shouldBe 0.15f
        computeChapterPreviewProgress(read = false, lastPageRead = 5, totalPages = 0)
            .shouldBeBetween(0.15f, 0.92f, 0.0001f)
        computeChapterPreviewProgress(read = false, lastPageRead = 100, totalPages = 0) shouldBe 0.92f
    }

    @Test
    fun `resolveChapterThumbnailDotState distinguishes unread, in-progress, and read`() {
        resolveChapterThumbnailDotState(read = false, lastPageRead = 0) shouldBe ChapterThumbnailDotState.UNREAD
        resolveChapterThumbnailDotState(read = false, lastPageRead = 3) shouldBe ChapterThumbnailDotState.IN_PROGRESS
        resolveChapterThumbnailDotState(read = true, lastPageRead = 0) shouldBe ChapterThumbnailDotState.HIDDEN
        resolveChapterThumbnailDotState(read = true, lastPageRead = 5) shouldBe ChapterThumbnailDotState.HIDDEN
    }

    @Test
    fun `formatChapterPageProgress formats p_N only when unread and started`() {
        formatChapterPageProgress(read = false, lastPageRead = 0) shouldBe null
        formatChapterPageProgress(read = false, lastPageRead = 4) shouldBe "p.5"
        formatChapterPageProgress(read = true, lastPageRead = 4) shouldBe null
    }

    @Test
    fun `formatScanlatorSummaryPill appends plus extra count for multi-version chapters`() {
        formatScanlatorSummaryPill("QI", versionCount = 4, fallbackScanlator = "Unknown") shouldBe "QI +3"
        formatScanlatorSummaryPill("Asura", versionCount = 2, fallbackScanlator = "Unknown") shouldBe "Asura +1"
        formatScanlatorSummaryPill("Solo", versionCount = 1, fallbackScanlator = "Unknown") shouldBe "Solo"
        formatScanlatorSummaryPill(null, versionCount = 3, fallbackScanlator = "Unknown") shouldBe "Unknown +2"
        formatScanlatorSummaryPill("  ", versionCount = 2, fallbackScanlator = "Unknown") shouldBe "Unknown +1"
    }

    @Test
    fun `formatVersionAge formats compact ages and omits unset dates`() {
        val now = Instant.fromEpochSeconds(1_700_000_000L)

        formatVersionAge(null, now = now) shouldBe ""
        formatVersionAge(Instant.fromEpochMilliseconds(0L), now = now) shouldBe ""
        formatVersionAge(now - 20.seconds, now = now) shouldBe "now"
        formatVersionAge(now - 15.minutes, now = now) shouldBe "15m"
        formatVersionAge(now - 4.hours, now = now) shouldBe "4h"
        formatVersionAge(now - 3.days, now = now) shouldBe "3d"
        formatVersionAge(now - 14.days, now = now) shouldBe "2w"
        formatVersionAge(now - 60.days, now = now) shouldBe "2mo"
        formatVersionAge(now - 400.days, now = now) shouldBe "1y"
    }

    @Test
    fun `versionTitleAlpha dims story-read versions even when chapter read is false`() {
        val storyUnread = ChapterList.Item(
            chapter = Chapter.create().copy(id = 1L, read = false),
            downloadState = Download.State.NOT_DOWNLOADED,
            isStoryRead = false,
        )
        versionTitleAlpha(storyUnread) shouldBe 1f

        val storyReadMirror = ChapterList.Item(
            chapter = Chapter.create().copy(id = 2L, read = false),
            downloadState = Download.State.NOT_DOWNLOADED,
            isStoryRead = true,
        )
        versionTitleAlpha(storyReadMirror) shouldBe DISABLED_ALPHA
    }

    @Test
    fun `computeWindowHeight computes portrait window height and clamps safely`() {
        val portraitAspect = 76f / 108f

        computeWindowHeight(srcWidth = 800, srcHeight = 2400, targetAspect = portraitAspect) shouldBe 1137
        computeWindowHeight(srcWidth = 800, srcHeight = 1000, targetAspect = portraitAspect) shouldBe 1000
        computeWindowHeight(srcWidth = 0, srcHeight = 500, targetAspect = portraitAspect) shouldBe 500
        computeWindowHeight(srcWidth = 800, srcHeight = 0, targetAspect = portraitAspect) shouldBe 1
        computeWindowHeight(srcWidth = 800, srcHeight = 500, targetAspect = 0f) shouldBe 500
        computeWindowHeight(srcWidth = 800, srcHeight = 500, targetAspect = Float.NaN) shouldBe 500
    }

    @Test
    fun `shouldApplyFocalCrop targets tall webtoon strips and skips standard pages`() {
        val portraitAspect = 76f / 108f

        shouldApplyFocalCrop(srcWidth = 1000, srcHeight = 1850, targetAspect = portraitAspect) shouldBe true
        shouldApplyFocalCrop(srcWidth = 800, srcHeight = 2400, targetAspect = portraitAspect) shouldBe true

        shouldApplyFocalCrop(srcWidth = 800, srcHeight = 1200, targetAspect = portraitAspect) shouldBe false
        shouldApplyFocalCrop(srcWidth = 1000, srcHeight = 1840, targetAspect = portraitAspect) shouldBe false
        shouldApplyFocalCrop(srcWidth = 1200, srcHeight = 800, targetAspect = portraitAspect) shouldBe false
        shouldApplyFocalCrop(srcWidth = 1000, srcHeight = 1850, targetAspect = 0.4f) shouldBe false
        shouldApplyFocalCrop(srcWidth = 0, srcHeight = 2000, targetAspect = portraitAspect) shouldBe false
    }

    @Test
    fun `selectFocalWindowTop guards invalid inputs`() {
        val pixels = IntArray(4 * 4) { 0xFFFFFFFF.toInt() }

        selectFocalWindowTop(pixels, gridW = 1, gridH = 4, srcHeight = 1000, windowHeight = 400) shouldBe 0
        selectFocalWindowTop(pixels, gridW = 4, gridH = 1, srcHeight = 1000, windowHeight = 400) shouldBe 0
        selectFocalWindowTop(IntArray(4), gridW = 4, gridH = 4, srcHeight = 1000, windowHeight = 400) shouldBe 0
        selectFocalWindowTop(pixels, gridW = 4, gridH = 4, srcHeight = 1000, windowHeight = 1000) shouldBe 0
        selectFocalWindowTop(pixels, gridW = 4, gridH = 4, srcHeight = 0, windowHeight = 400) shouldBe 0
        selectFocalWindowTop(pixels, gridW = 4, gridH = 4, srcHeight = 1000, windowHeight = 0) shouldBe 0
    }

    @Test
    fun `selectFocalWindowTop picks dense contrast band over blank sky and low-contrast noise`() {
        val gridW = 12
        val gridH = 48
        val pixels = IntArray(gridW * gridH) { index ->
            val x = index % gridW
            val y = index / gridW
            when {
                y < 30 -> if ((x + y) % 2 == 0) 0xFFE0E0E0.toInt() else 0xFFE6E6E6.toInt()
                y < 42 -> if ((x + y) % 2 == 0) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
                else -> 0xFFFFFFFF.toInt()
            }
        }

        val cropTop = selectFocalWindowTop(
            pixels = pixels,
            gridW = gridW,
            gridH = gridH,
            srcHeight = 2400,
            windowHeight = 600,
        )
        cropTop shouldBe 1500
    }

    @Test
    fun `selectFocalWindowTop clamps crop offset to srcHeight minus windowHeight`() {
        val gridW = 24
        val gridH = 96
        val srcHeight = 3000
        val windowHeight = 1137
        val pixels = IntArray(gridW * gridH) { index ->
            val x = index % gridW
            val y = index / gridW
            if (y >= 60 && (x + y) % 2 == 0) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }

        val cropTop = selectFocalWindowTop(
            pixels = pixels,
            gridW = gridW,
            gridH = gridH,
            srcHeight = srcHeight,
            windowHeight = windowHeight,
        )
        cropTop shouldBe (srcHeight - windowHeight)
    }

    @Test
    fun `selectFocalWindowTop breaks exact energy ties toward upper third`() {
        val gridW = 8
        val gridH = 24
        val pixels = IntArray(gridW * gridH) { index ->
            val x = index % gridW
            val y = index / gridW
            val inBand = y in 1..4 || y in 7..10
            if (inBand && x % 2 == 0) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }

        val cropTop = selectFocalWindowTop(
            pixels = pixels,
            gridW = gridW,
            gridH = gridH,
            srcHeight = 2400,
            windowHeight = 400,
        )
        cropTop shouldBe 700
    }

    @Test
    fun `VerticalFocalWindowTransformation exposes stable cacheKey, equals, and hashCode`() {
        val first = VerticalFocalWindowTransformation()
        val second = VerticalFocalWindowTransformation()
        val nullRef: Any? = null

        first.cacheKey shouldBe "eu.kanade.tachiyomi.data.coil.VerticalFocalWindowTransformation:v1"
        first shouldBe second
        first.hashCode() shouldBe second.hashCode()
        (first == Any()) shouldBe false
        (first == nullRef) shouldBe false
    }
}
