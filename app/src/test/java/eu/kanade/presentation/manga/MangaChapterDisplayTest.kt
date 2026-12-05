package eu.kanade.presentation.manga

import eu.kanade.presentation.manga.components.formatChapterGroupHeaderTitle
import eu.kanade.presentation.manga.components.formatChapterGroupPartCount
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.manga.ChapterList
import eu.kanade.tachiyomi.ui.manga.insertEncapsulatedGroupHeaders
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.Chapter

class MangaChapterDisplayTest {

    private fun createChapterItem(
        id: Long,
        chapterNumber: Double,
        name: String = "Chapter $chapterNumber",
    ): ChapterList.Item {
        return ChapterList.Item(
            chapter = Chapter.create().copy(
                id = id,
                mangaId = 1L,
                name = name,
                chapterNumber = chapterNumber,
            ),
            downloadState = Download.State.NOT_DOWNLOADED,
        )
    }

    @Test
    fun `buildMangaChapterDisplayEntries returns empty list for empty input`() {
        buildMangaChapterDisplayEntries(emptyList()) shouldBe emptyList()
    }

    @Test
    fun `buildMangaChapterDisplayEntries encapsulates split chapters and preserves standalone rows`() {
        val ch21 = createChapterItem(id = 1L, chapterNumber = 21.0)
        val ch20Part2 = createChapterItem(id = 2L, chapterNumber = 20.2)
        val ch20Part1 = createChapterItem(id = 3L, chapterNumber = 20.1)
        val ch20 = createChapterItem(id = 4L, chapterNumber = 20.0)
        val missing = ChapterList.MissingCount(id = "18-20", count = 1)
        val ch18 = createChapterItem(id = 5L, chapterNumber = 18.0)

        val chapterList = listOf<ChapterList>(ch21, ch20Part2, ch20Part1, ch20, missing, ch18)
            .insertEncapsulatedGroupHeaders(sortDescending = true)

        val entries = buildMangaChapterDisplayEntries(chapterList)

        entries.size shouldBe 4

        val first = entries[0].shouldBeInstanceOf<MangaChapterDisplayEntry.Single>()
        (first.item as ChapterList.Item).id shouldBe 1L

        val splitGroup = entries[1].shouldBeInstanceOf<MangaChapterDisplayEntry.SplitGroup>()
        splitGroup.header.label shouldBe "Chapter 20"
        splitGroup.header.partCount shouldBe 3
        splitGroup.items.map { it.chapter.chapterNumber } shouldBe listOf(20.2, 20.1, 20.0)

        val missingEntry = entries[2].shouldBeInstanceOf<MangaChapterDisplayEntry.Single>()
        (missingEntry.item as ChapterList.MissingCount).count shouldBe 1

        val last = entries[3].shouldBeInstanceOf<MangaChapterDisplayEntry.Single>()
        (last.item as ChapterList.Item).id shouldBe 5L
    }

    @Test
    fun `buildMangaChapterDisplayEntries stops split group before non-positive and adjacent chapters`() {
        val header = ChapterList.GroupHeader(
            id = "group-5",
            baseNumber = 5.0,
            label = "Chapter 5",
            partCount = 2,
            isSplit = true,
        )
        val ch5Part1 = createChapterItem(id = 1L, chapterNumber = 5.1)
        val ch5 = createChapterItem(id = 2L, chapterNumber = 5.0)
        val ch4 = createChapterItem(id = 3L, chapterNumber = 4.0)
        val special = createChapterItem(id = 4L, chapterNumber = -1.0, name = "Omake")

        val entries = buildMangaChapterDisplayEntries(listOf(header, ch5Part1, ch5, ch4, special))

        entries.size shouldBe 3
        val group = entries[0].shouldBeInstanceOf<MangaChapterDisplayEntry.SplitGroup>()
        group.items.map { it.id } shouldBe listOf(1L, 2L)
        (entries[1].shouldBeInstanceOf<MangaChapterDisplayEntry.Single>().item as ChapterList.Item).id shouldBe 3L
        (entries[2].shouldBeInstanceOf<MangaChapterDisplayEntry.Single>().item as ChapterList.Item).id shouldBe 4L
    }

    @Test
    fun `buildMangaChapterDisplayEntries omits orphan group header with no matching items`() {
        val orphanHeader = ChapterList.GroupHeader(
            id = "group-9",
            baseNumber = 9.0,
            label = "Chapter 9",
            partCount = 2,
            isSplit = true,
        )
        val ch8 = createChapterItem(id = 1L, chapterNumber = 8.0)

        val entries = buildMangaChapterDisplayEntries(listOf(orphanHeader, ch8))

        entries.size shouldBe 1
        (entries[0].shouldBeInstanceOf<MangaChapterDisplayEntry.Single>().item as ChapterList.Item).id shouldBe 1L
    }

    @Test
    fun `streaming boundary keeps split group intact with all parts`() {
        val items = mutableListOf<ChapterList.Item>()
        for (num in 50 downTo 20) {
            if (num == 30) {
                items.add(createChapterItem(id = 303L, chapterNumber = 30.2))
                items.add(createChapterItem(id = 302L, chapterNumber = 30.1))
                items.add(createChapterItem(id = 301L, chapterNumber = 30.0))
            } else {
                items.add(createChapterItem(id = num.toLong(), chapterNumber = num.toDouble()))
            }
        }

        val chapterList = items.insertEncapsulatedGroupHeaders(sortDescending = true)
        val entries = buildMangaChapterDisplayEntries(chapterList)

        val streamed = takeStreamedChapterDisplayEntries(
            entries = entries,
            visibleCount = 21,
            initialBatch = 10,
        )

        streamed.size shouldBe 21
        val boundaryGroup = streamed.last().shouldBeInstanceOf<MangaChapterDisplayEntry.SplitGroup>()
        boundaryGroup.header.partCount shouldBe 3
        boundaryGroup.items.size shouldBe 3
        boundaryGroup.items.map { it.chapter.chapterNumber } shouldBe listOf(30.0, 30.2, 30.1)
    }

    @Test
    fun `display entry keys are distinct across single items, missing counts, and split groups`() {
        val chapterList = listOf<ChapterList>(
            createChapterItem(id = 10L, chapterNumber = 10.1),
            createChapterItem(id = 11L, chapterNumber = 10.0),
            ChapterList.MissingCount(id = "8-10", count = 1),
            createChapterItem(id = 12L, chapterNumber = 8.0),
        ).insertEncapsulatedGroupHeaders(sortDescending = true)

        val entries = buildMangaChapterDisplayEntries(chapterList)
        val keys = entries.map { it.key }

        keys.distinct().size shouldBe entries.size
        keys shouldBe listOf("group-10-10", "missing-count-8-10", "chapter-12")
    }

    @Test
    fun `split groups with same header id and different items have distinct keys`() {
        val header = ChapterList.GroupHeader(
            id = "group-20",
            baseNumber = 20.0,
            label = "Chapter 20",
            partCount = 2,
            isSplit = true,
        )
        val firstSplitGroup = MangaChapterDisplayEntry.SplitGroup(
            header = header,
            items = listOf(createChapterItem(id = 101L, chapterNumber = 20.2)),
        )
        val secondSplitGroup = MangaChapterDisplayEntry.SplitGroup(
            header = header,
            items = listOf(createChapterItem(id = 102L, chapterNumber = 20.1)),
        )

        firstSplitGroup.key shouldBe "group-20-101"
        secondSplitGroup.key shouldBe "group-20-102"
        (firstSplitGroup.key == secondSplitGroup.key) shouldBe false
    }

    @Test
    fun `group header formatters uppercase title and part count`() {
        formatChapterGroupHeaderTitle("Chapter 20") shouldBe "CHAPTER 20"
        formatChapterGroupPartCount(3) shouldBe "3 PARTS"
    }
}
