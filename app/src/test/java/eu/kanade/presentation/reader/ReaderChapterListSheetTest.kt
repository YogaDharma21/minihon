package eu.kanade.presentation.reader

import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.Chapter

class ReaderChapterListSheetTest {

    private fun createChapter(
        id: Long,
        chapterNumber: Double,
        name: String = "Chapter $chapterNumber",
        scanlator: String? = "Scanlator $id",
        read: Boolean = false,
        bookmark: Boolean = false,
        lastPageRead: Int = 0,
    ): Chapter {
        return Chapter.create().copy(
            id = id,
            mangaId = 1L,
            read = read,
            bookmark = bookmark,
            lastPageRead = lastPageRead,
            name = name,
            chapterNumber = chapterNumber,
            scanlator = scanlator,
        )
    }

    private fun createReaderChapter(
        id: Long,
        chapterNumber: Double,
        name: String = "Chapter $chapterNumber",
        scanlator: String? = "Scanlator $id",
        read: Boolean = false,
        bookmark: Boolean = false,
        lastPageRead: Int = 0,
    ): ReaderChapter {
        return ReaderChapter(
            createChapter(
                id = id,
                chapterNumber = chapterNumber,
                name = name,
                scanlator = scanlator,
                read = read,
                bookmark = bookmark,
                lastPageRead = lastPageRead,
            ),
        )
    }

    // 1. groupReaderChapters grouping single chapters correctly

    @Test
    fun `empty list returns empty list`() {
        groupReaderChapters(emptyList()) shouldBe emptyList()
    }

    @Test
    fun `single chapter without duplicates or subchapters is grouped correctly`() {
        val ch1 = createReaderChapter(id = 1L, chapterNumber = 1.0)
        val result = groupReaderChapters(listOf(ch1))

        result.size shouldBe 1
        result[0].primary.chapter.id shouldBe 1L
        result[0].versions shouldBe emptyList()
        result[0].isSubChapter shouldBe false
        result[0].isFirstSubChapter shouldBe false
        result[0].isLastSubChapter shouldBe true
        result[0].hasParentAbove shouldBe false
        result[0].hasSubChaptersBelow shouldBe false
    }

    @Test
    fun `distinct integer chapters in descending order preserve order and default flags`() {
        val chapters = listOf(
            createReaderChapter(id = 3L, chapterNumber = 3.0),
            createReaderChapter(id = 2L, chapterNumber = 2.0),
            createReaderChapter(id = 1L, chapterNumber = 1.0),
        )

        val result = groupReaderChapters(chapters)

        result.size shouldBe 3
        result.map { it.primary.chapter.chapterNumber } shouldBe listOf(3.0, 2.0, 1.0)
        result.all { it.versions.isEmpty() } shouldBe true
        result.all { !it.isSubChapter && !it.hasParentAbove && !it.hasSubChaptersBelow } shouldBe true
    }

    @Test
    fun `distinct integer chapters in ascending order preserve order and default flags`() {
        val chapters = listOf(
            createReaderChapter(id = 1L, chapterNumber = 1.0),
            createReaderChapter(id = 2L, chapterNumber = 2.0),
            createReaderChapter(id = 3L, chapterNumber = 3.0),
        )

        val result = groupReaderChapters(chapters)

        result.size shouldBe 3
        result.map { it.primary.chapter.chapterNumber } shouldBe listOf(1.0, 2.0, 3.0)
        result.all { it.versions.isEmpty() } shouldBe true
        result.all { !it.isSubChapter && !it.hasParentAbove && !it.hasSubChaptersBelow } shouldBe true
    }

    // 2. groupReaderChapters grouping sub-chapters and tracking flags

    @Test
    fun `descending sub-chapters reorder parent above sub-chapters and set hierarchy flags`() {
        val chapters = listOf(
            createReaderChapter(id = 1L, chapterNumber = 11.0),
            createReaderChapter(id = 2L, chapterNumber = 10.2),
            createReaderChapter(id = 3L, chapterNumber = 10.1),
            createReaderChapter(id = 4L, chapterNumber = 10.0),
            createReaderChapter(id = 5L, chapterNumber = 9.0),
        )

        val result = groupReaderChapters(chapters)

        result.size shouldBe 5
        result.map { it.primary.chapter.chapterNumber } shouldBe listOf(11.0, 10.0, 10.2, 10.1, 9.0)

        // Chapter 11.0
        result[0].isSubChapter shouldBe false
        result[0].hasParentAbove shouldBe false
        result[0].hasSubChaptersBelow shouldBe false

        // Chapter 10.0 (parent placed above sub-chapters)
        result[1].isSubChapter shouldBe false
        result[1].hasParentAbove shouldBe false
        result[1].hasSubChaptersBelow shouldBe true

        // Chapter 10.2 (first sub-chapter under parent)
        result[2].isSubChapter shouldBe true
        result[2].isFirstSubChapter shouldBe false
        result[2].isLastSubChapter shouldBe false
        result[2].hasParentAbove shouldBe true
        result[2].hasSubChaptersBelow shouldBe false

        // Chapter 10.1 (last sub-chapter of group)
        result[3].isSubChapter shouldBe true
        result[3].isFirstSubChapter shouldBe false
        result[3].isLastSubChapter shouldBe true
        result[3].hasParentAbove shouldBe false
        result[3].hasSubChaptersBelow shouldBe false

        // Chapter 9.0
        result[4].isSubChapter shouldBe false
        result[4].hasParentAbove shouldBe false
        result[4].hasSubChaptersBelow shouldBe false
    }

    @Test
    fun `sub-chapters without parent chapter set isFirstSubChapter and isLastSubChapter with hasParentAbove false`() {
        val chapters = listOf(
            createReaderChapter(id = 1L, chapterNumber = 11.0),
            createReaderChapter(id = 2L, chapterNumber = 10.5),
            createReaderChapter(id = 3L, chapterNumber = 10.1),
            createReaderChapter(id = 4L, chapterNumber = 9.0),
        )

        val result = groupReaderChapters(chapters)

        result.size shouldBe 4
        result.map { it.primary.chapter.chapterNumber } shouldBe listOf(11.0, 10.5, 10.1, 9.0)

        // Chapter 10.5
        result[1].isSubChapter shouldBe true
        result[1].isFirstSubChapter shouldBe true
        result[1].isLastSubChapter shouldBe false
        result[1].hasParentAbove shouldBe false

        // Chapter 10.1
        result[2].isSubChapter shouldBe true
        result[2].isFirstSubChapter shouldBe false
        result[2].isLastSubChapter shouldBe true
        result[2].hasParentAbove shouldBe false
    }

    @Test
    fun `single standalone sub-chapter sets both isFirstSubChapter and isLastSubChapter`() {
        val chapters = listOf(
            createReaderChapter(id = 1L, chapterNumber = 12.0),
            createReaderChapter(id = 2L, chapterNumber = 10.5),
            createReaderChapter(id = 3L, chapterNumber = 9.0),
        )

        val result = groupReaderChapters(chapters)

        result.size shouldBe 3
        val sub = result[1]
        sub.primary.chapter.chapterNumber shouldBe 10.5
        sub.isSubChapter shouldBe true
        sub.isFirstSubChapter shouldBe true
        sub.isLastSubChapter shouldBe true
        sub.hasParentAbove shouldBe false
    }

    // 3. groupReaderChapters grouping identical chapter numbers into versions

    @Test
    fun `groups duplicates sharing same chapter number and orders versions with primary first`() {
        val ch10v1 = createReaderChapter(id = 101L, chapterNumber = 10.0, scanlator = "Scanlator A")
        val ch10v2 = createReaderChapter(id = 102L, chapterNumber = 10.0, scanlator = "Scanlator B")
        val ch9 = createReaderChapter(id = 103L, chapterNumber = 9.0)

        val result = groupReaderChapters(listOf(ch10v1, ch10v2, ch9))

        result.size shouldBe 2
        result[0].primary.chapter.id shouldBe 101L
        result[0].versions.size shouldBe 2
        result[0].versions[0].chapter.id shouldBe 101L
        result[0].versions[1].chapter.id shouldBe 102L

        result[1].primary.chapter.id shouldBe 103L
        result[1].versions shouldBe emptyList()
    }

    @Test
    fun `prefers read version over unread or in-progress versions as primary`() {
        val unread = createReaderChapter(id = 101L, chapterNumber = 10.0, read = false, lastPageRead = 0)
        val inProgress = createReaderChapter(id = 102L, chapterNumber = 10.0, read = false, lastPageRead = 15)
        val read = createReaderChapter(id = 103L, chapterNumber = 10.0, read = true, lastPageRead = 0)
        val ch9 = createReaderChapter(id = 104L, chapterNumber = 9.0)

        val result = groupReaderChapters(listOf(unread, inProgress, read, ch9))

        result.size shouldBe 2
        result[0].primary.chapter.id shouldBe 103L
        result[0].versions.map { it.chapter.id } shouldBe listOf(103L, 101L, 102L)
    }

    @Test
    fun `prefers in-progress version with lastPageRead over unread version when none read`() {
        val unread = createReaderChapter(id = 101L, chapterNumber = 10.0, read = false, lastPageRead = 0)
        val inProgress = createReaderChapter(id = 102L, chapterNumber = 10.0, read = false, lastPageRead = 5)

        val result = groupReaderChapters(listOf(unread, inProgress))

        result.size shouldBe 1
        result[0].primary.chapter.id shouldBe 102L
        result[0].versions.map { it.chapter.id } shouldBe listOf(102L, 101L)
    }

    @Test
    fun `chapters with non positive chapter numbers are not grouped into duplicate versions`() {
        val extra1 = createReaderChapter(id = 1L, chapterNumber = -1.0, name = "Special 1", read = true)
        val extra2 = createReaderChapter(id = 2L, chapterNumber = -1.0, name = "Special 2", read = false)

        val result = groupReaderChapters(listOf(extra1, extra2))

        result.size shouldBe 2
        result[0].versions shouldBe emptyList()
        result[1].versions shouldBe emptyList()
        result[0].isStoryRead shouldBe true
        result[1].isStoryRead shouldBe false
    }

    @Test
    fun `groupReaderChapters sets isStoryRead across mixed read and unread duplicate versions`() {
        val unreadMirror = createReaderChapter(id = 101L, chapterNumber = 10.0, scanlator = "Alpha", read = false)
        val readMirror = createReaderChapter(id = 102L, chapterNumber = 10.0, scanlator = "Hive", read = true)
        val allUnread = createReaderChapter(id = 103L, chapterNumber = 9.0, scanlator = "Asura", read = false)

        val result = groupReaderChapters(listOf(unreadMirror, readMirror, allUnread))

        result.size shouldBe 2
        result[0].primary.chapter.id shouldBe 102L
        result[0].isStoryRead shouldBe true
        result[1].isStoryRead shouldBe false
    }

    @Test
    fun `shouldDimReaderVersion dims story-read versions unless currently active`() {
        shouldDimReaderVersion(isStoryRead = true, isCurrent = false) shouldBe true
        shouldDimReaderVersion(isStoryRead = true, isCurrent = true) shouldBe false
        shouldDimReaderVersion(isStoryRead = false, isCurrent = false) shouldBe false
        shouldDimReaderVersion(isStoryRead = false, isCurrent = true) shouldBe false
    }

    // 4. insertReaderEncapsulatedGroupHeaders inserting group headers properly

    @Test
    fun `insertReaderEncapsulatedGroupHeaders returns empty list when input is empty`() {
        insertReaderEncapsulatedGroupHeaders(emptyList()) shouldBe emptyList()
    }

    @Test
    fun `groups without sub-chapters do not produce group headers`() {
        val groups = listOf(
            ReaderChapterGroup(primary = createReaderChapter(id = 1L, chapterNumber = 3.0)),
            ReaderChapterGroup(primary = createReaderChapter(id = 2L, chapterNumber = 2.0)),
        )

        val result = insertReaderEncapsulatedGroupHeaders(groups)

        result.size shouldBe 2
        result.all { it is ReaderChapterListItem.Chapter } shouldBe true
    }

    @Test
    fun `cluster containing sub-chapters inserts header with correct properties`() {
        val groups = listOf(
            ReaderChapterGroup(primary = createReaderChapter(id = 1L, chapterNumber = 10.0)),
            ReaderChapterGroup(primary = createReaderChapter(id = 2L, chapterNumber = 10.2)),
            ReaderChapterGroup(primary = createReaderChapter(id = 3L, chapterNumber = 10.1)),
            ReaderChapterGroup(primary = createReaderChapter(id = 4L, chapterNumber = 9.0)),
        )

        val result = insertReaderEncapsulatedGroupHeaders(groups)

        result.size shouldBe 5

        val header = result[0] as ReaderChapterListItem.Header
        header.id shouldBe "reader-group-10"
        header.baseNumber shouldBe 10.0
        header.label shouldBe "Chapter 10"
        header.partCount shouldBe 3
        header.isSplit shouldBe true

        (result[1] as ReaderChapterListItem.Chapter).group.primary.chapter.chapterNumber shouldBe 10.0
        (result[2] as ReaderChapterListItem.Chapter).group.primary.chapter.chapterNumber shouldBe 10.2
        (result[3] as ReaderChapterListItem.Chapter).group.primary.chapter.chapterNumber shouldBe 10.1
        (result[4] as ReaderChapterListItem.Chapter).group.primary.chapter.chapterNumber shouldBe 9.0
    }

    @Test
    fun `standalone sub-chapters without parent chapter insert header`() {
        val groups = listOf(
            ReaderChapterGroup(primary = createReaderChapter(id = 1L, chapterNumber = 5.5)),
            ReaderChapterGroup(primary = createReaderChapter(id = 2L, chapterNumber = 4.0)),
        )

        val result = insertReaderEncapsulatedGroupHeaders(groups)

        result.size shouldBe 3

        val header = result[0] as ReaderChapterListItem.Header
        header.id shouldBe "reader-group-5"
        header.baseNumber shouldBe 5.0
        header.partCount shouldBe 1
        header.isSplit shouldBe true

        (result[1] as ReaderChapterListItem.Chapter).group.primary.chapter.chapterNumber shouldBe 5.5
        (result[2] as ReaderChapterListItem.Chapter).group.primary.chapter.chapterNumber shouldBe 4.0
    }

    @Test
    fun `chapters with non positive chapter numbers do not insert headers`() {
        val groups = listOf(
            ReaderChapterGroup(primary = createReaderChapter(id = 1L, chapterNumber = -1.0, name = "Special")),
            ReaderChapterGroup(primary = createReaderChapter(id = 2L, chapterNumber = 0.0, name = "Prologue")),
        )

        val result = insertReaderEncapsulatedGroupHeaders(groups)

        result.size shouldBe 2
        result.all { it is ReaderChapterListItem.Chapter } shouldBe true
    }

    // 5. Thumbnail sample size and cache key helpers

    @Test
    fun `calculateThumbnailSampleSize returns 1 for non-positive dimensions`() {
        calculateThumbnailSampleSize(width = 0, height = 1000) shouldBe 1
        calculateThumbnailSampleSize(width = 1000, height = 0) shouldBe 1
        calculateThumbnailSampleSize(width = -100, height = -200) shouldBe 1
    }

    @Test
    fun `calculateThumbnailSampleSize computes power-of-2 sample sizes with width and height bounds`() {
        calculateThumbnailSampleSize(width = 200, height = 300) shouldBe 1
        calculateThumbnailSampleSize(width = 560, height = 1000) shouldBe 2
        calculateThumbnailSampleSize(width = 1080, height = 1500) shouldBe 4
        calculateThumbnailSampleSize(width = 800, height = 10000) shouldBe 4
        calculateThumbnailSampleSize(width = 1200, height = 12000) shouldBe 8
    }

    @Test
    fun `thumbnailCacheKey formats stable chapterId and page index without mutable imageUrl`() {
        val pageWithUrl = ReaderPage(index = 3, imageUrl = "https://example.com/p3.jpg")
        thumbnailCacheKey(chapterId = 42L, page = pageWithUrl) shouldBe "42:3"
        pageWithUrl.imageUrl = "https://cdn.example.com/resolved.jpg"
        thumbnailCacheKey(chapterId = 42L, page = pageWithUrl) shouldBe "42:3"

        val pageWithoutUrl = ReaderPage(index = 0, imageUrl = null)
        thumbnailCacheKey(chapterId = null, page = pageWithoutUrl) shouldBe "-1:0"
    }

    // 6. filterReaderChapters

    @Test
    fun `filterReaderChapters returns all chapters when query is blank`() {
        val chapters = listOf(
            createReaderChapter(id = 1L, chapterNumber = 1.0, name = "Chapter 1", scanlator = "Alpha"),
            createReaderChapter(id = 2L, chapterNumber = 2.0, name = "Chapter 2", scanlator = "Beta"),
        )

        filterReaderChapters(chapters, "") shouldBe chapters
        filterReaderChapters(chapters, "   ") shouldBe chapters
    }

    @Test
    fun `filterReaderChapters matches chapter name case-insensitively`() {
        val ch1 = createReaderChapter(id = 1L, chapterNumber = 1.0, name = "Prologue", scanlator = "Alpha")
        val ch2 = createReaderChapter(id = 2L, chapterNumber = 2.0, name = "Awakening", scanlator = "Beta")

        filterReaderChapters(listOf(ch1, ch2), "awak") shouldBe listOf(ch2)
    }

    @Test
    fun `filterReaderChapters matches scanlator case-insensitively`() {
        val ch1 = createReaderChapter(id = 1L, chapterNumber = 1.0, name = "Chapter 1", scanlator = "Asura Scans")
        val ch2 = createReaderChapter(id = 2L, chapterNumber = 2.0, name = "Chapter 2", scanlator = null)

        filterReaderChapters(listOf(ch1, ch2), "asura") shouldBe listOf(ch1)
    }

    @Test
    fun `filterReaderChapters returns empty list when nothing matches`() {
        val chapters = listOf(
            createReaderChapter(id = 1L, chapterNumber = 1.0, name = "Chapter 1", scanlator = "Alpha"),
            createReaderChapter(id = 2L, chapterNumber = 2.0, name = "Chapter 2", scanlator = null),
        )

        filterReaderChapters(chapters, "nonexistent") shouldBe emptyList()
    }

    @Test
    fun `filterReaderChapters with bookmarkedOnly filters to bookmarked chapters`() {
        val ch1 = createReaderChapter(id = 1L, chapterNumber = 1.0, name = "Chapter 1", bookmark = false)
        val ch2 = createReaderChapter(id = 2L, chapterNumber = 2.0, name = "Chapter 2", bookmark = true)
        val ch3 = createReaderChapter(id = 3L, chapterNumber = 3.0, name = "Chapter 3", bookmark = true)

        filterReaderChapters(listOf(ch1, ch2, ch3), query = "", bookmarkedOnly = true) shouldBe listOf(ch2, ch3)
    }

    @Test
    fun `filterReaderChapters with bookmarkedOnly and query applies both filters`() {
        val ch1 = createReaderChapter(
            id = 1L,
            chapterNumber = 1.0,
            name = "Awakening",
            scanlator = "Alpha",
            bookmark = true,
        )
        val ch2 = createReaderChapter(
            id = 2L,
            chapterNumber = 2.0,
            name = "Prologue",
            scanlator = "Beta",
            bookmark = true,
        )
        val ch3 = createReaderChapter(
            id = 3L,
            chapterNumber = 3.0,
            name = "Awakening 2",
            scanlator = "Gamma",
            bookmark = false,
        )

        filterReaderChapters(listOf(ch1, ch2, ch3), query = "awak", bookmarkedOnly = true) shouldBe listOf(ch1)
    }

    @Test
    fun `filterReaderChapters with bookmarkedOnly keeps bookmarked non-primary duplicate version`() {
        val primaryUnread = createReaderChapter(id = 101L, chapterNumber = 10.0, read = true, bookmark = false)
        val versionBookmarked = createReaderChapter(id = 102L, chapterNumber = 10.0, read = false, bookmark = true)
        val ch9 = createReaderChapter(id = 103L, chapterNumber = 9.0, bookmark = false)

        val filtered = filterReaderChapters(
            listOf(primaryUnread, versionBookmarked, ch9),
            query = "",
            bookmarkedOnly = true,
        )

        filtered shouldBe listOf(versionBookmarked)
        val grouped = groupReaderChapters(filtered)
        grouped.size shouldBe 1
        grouped[0].primary.chapter.id shouldBe 102L
    }

    @Test
    fun `countBookmarkedReaderChapters counts all bookmarked chapters`() {
        val chapters = listOf(
            createReaderChapter(id = 1L, chapterNumber = 1.0, bookmark = true),
            createReaderChapter(id = 2L, chapterNumber = 2.0, bookmark = false),
            createReaderChapter(id = 3L, chapterNumber = 2.0, bookmark = true),
        )

        countBookmarkedReaderChapters(chapters) shouldBe 2
    }

    // 7. buildReaderChapterDisplayEntries and findReaderChapterDisplayIndex

    @Test
    fun `buildReaderChapterDisplayEntries returns empty list for empty input`() {
        buildReaderChapterDisplayEntries(emptyList()) shouldBe emptyList()
    }

    @Test
    fun `buildReaderChapterDisplayEntries encapsulates split clusters into SplitGroup and keeps others Single`() {
        val groups = listOf(
            ReaderChapterGroup(primary = createReaderChapter(id = 1L, chapterNumber = 11.0)),
            ReaderChapterGroup(primary = createReaderChapter(id = 2L, chapterNumber = 10.0)),
            ReaderChapterGroup(primary = createReaderChapter(id = 3L, chapterNumber = 10.2)),
            ReaderChapterGroup(primary = createReaderChapter(id = 4L, chapterNumber = 10.1)),
            ReaderChapterGroup(primary = createReaderChapter(id = 5L, chapterNumber = 9.0)),
        )
        val listItems = insertReaderEncapsulatedGroupHeaders(groups)

        val entries = buildReaderChapterDisplayEntries(listItems)

        entries.size shouldBe 3
        val first = entries[0] as ReaderChapterDisplayEntry.Single
        first.group.primary.chapter.id shouldBe 1L

        val split = entries[1] as ReaderChapterDisplayEntry.SplitGroup
        split.header.id shouldBe "reader-group-10"
        split.items.map { it.primary.chapter.id } shouldBe listOf(2L, 3L, 4L)

        val last = entries[2] as ReaderChapterDisplayEntry.Single
        last.group.primary.chapter.id shouldBe 5L
    }

    @Test
    fun `findReaderChapterDisplayIndex locates Single, version, SplitGroup, and defaults to 0`() {
        val singlePrimary = createReaderChapter(id = 1L, chapterNumber = 11.0)
        val singleVersionPrimary = createReaderChapter(id = 2L, chapterNumber = 9.0, read = true)
        val singleVersionAlt = createReaderChapter(id = 3L, chapterNumber = 9.0, read = false)
        val splitParent = createReaderChapter(id = 4L, chapterNumber = 10.0)
        val splitPart = createReaderChapter(id = 5L, chapterNumber = 10.1)

        val groups = groupReaderChapters(
            listOf(singlePrimary, splitPart, splitParent, singleVersionPrimary, singleVersionAlt),
        )
        val entries = buildReaderChapterDisplayEntries(insertReaderEncapsulatedGroupHeaders(groups))

        entries.size shouldBe 3
        findReaderChapterDisplayIndex(entries, currentChapterId = 1L) shouldBe 0
        findReaderChapterDisplayIndex(entries, currentChapterId = 5L) shouldBe 1
        findReaderChapterDisplayIndex(entries, currentChapterId = 3L) shouldBe 2
        findReaderChapterDisplayIndex(entries, currentChapterId = 999L) shouldBe 0
        findReaderChapterDisplayIndex(entries, currentChapterId = null) shouldBe 0
    }
}
