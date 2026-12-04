package eu.kanade.presentation.manga.components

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
        resolveChapterThumbnailDotState(read = false, lastPageRead = 0, readProgress = "p.2") shouldBe
            ChapterThumbnailDotState.IN_PROGRESS
        resolveChapterThumbnailDotState(read = true, lastPageRead = 0) shouldBe ChapterThumbnailDotState.HIDDEN
        resolveChapterThumbnailDotState(read = true, lastPageRead = 5, readProgress = "p.6") shouldBe
            ChapterThumbnailDotState.HIDDEN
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
}
