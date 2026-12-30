package eu.kanade.tachiyomi.data.coil

import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.disk.DiskCache
import coil3.fetch.SourceFetchResult
import coil3.request.CachePolicy
import coil3.request.Options
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.data.download.DownloadProvider
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.slot
import io.mockk.spyk
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import mihon.core.archive.ArchiveEntry
import mihon.core.archive.ArchiveReader
import mihon.core.archive.EpubReader
import mihon.data.cache.ChapterCache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.core.common.util.system.ImageUtil
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.StubSource
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.source.local.LocalSource
import tachiyomi.source.local.io.Format
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.atomic.AtomicInteger

class ChapterPreviewFetcherTest {

    @TempDir
    lateinit var tempDir: File

    private lateinit var diskCache: DiskCache
    private lateinit var chapterCache: ChapterCache
    private lateinit var downloadProvider: DownloadProvider
    private lateinit var sourceManager: SourceManager
    private lateinit var imageLoader: ImageLoader

    @BeforeEach
    fun setUp() {
        mockkObject(ImageUtil)
        every { ImageUtil.findImageType(any<InputStream>()) } returns null

        diskCache = DiskCache.Builder()
            .directory(File(tempDir, "coil_disk_cache").toOkioPath())
            .maxSizeBytes(10L * 1024L * 1024L)
            .build()

        chapterCache = mockk(relaxed = true) {
            coEvery { getPageList(any()) } returns null
            coEvery { getImageFile(any()) } returns null
        }
        downloadProvider = mockk(relaxed = true) {
            coEvery { findChapterDir(any(), any(), any(), any(), any()) } returns null
        }
        sourceManager = mockk(relaxed = true)

        val components = ComponentRegistry.Builder()
            .add(ChapterPreviewKeyer())
            .build()
        imageLoader = mockk(relaxed = true) {
            every { this@mockk.diskCache } returns this@ChapterPreviewFetcherTest.diskCache
            every { this@mockk.components } returns components
        }
    }

    @AfterEach
    fun tearDown() {
        diskCache.shutdown()
        unmockkObject(ImageUtil)
    }

    private fun createManga(id: Long = 10L, source: Long = 42L): Manga = Manga.create().copy(
        id = id,
        source = source,
        title = "Test Manga",
    )

    private fun createChapter(id: Long = 20L, url: String = "/ch/20"): Chapter = Chapter.create().copy(
        id = id,
        mangaId = 10L,
        name = "Chapter 20",
        url = url,
        scanlator = "Scan",
    )

    private fun createOptions(
        diskRead: CachePolicy = CachePolicy.ENABLED,
        networkRead: CachePolicy = CachePolicy.ENABLED,
    ): Options = Options(
        context = mockk(relaxed = true),
        diskCachePolicy = diskRead,
        networkCachePolicy = networkRead,
    )

    private fun createFetcher(
        manga: Manga = createManga(),
        chapter: Chapter = createChapter(),
        options: Options = createOptions(),
        openArchiveReader: (UniFile) -> ArchiveReader = { error("Unused") },
        openEpubReader: (UniFile) -> EpubReader = { error("Unused") },
        inspectPreviewPixels: (ByteArray) -> SampledPreviewPixels? = ::decodeSampledPreviewPixels,
        dedupeStore: PreviewDedupeStore = PreviewDedupeStore(),
    ): ChapterPreviewFetcher {
        val data = ChapterPreview(manga, chapter)
        val key = imageLoader.components.key(data, options)!!
        return ChapterPreviewFetcher(
            manga = manga,
            chapter = chapter,
            options = options,
            diskCacheKeyLazy = lazyOf(key),
            chapterCache = chapterCache,
            downloadProvider = downloadProvider,
            sourceManager = sourceManager,
            imageLoader = imageLoader,
            openArchiveReader = openArchiveReader,
            openEpubReader = openEpubReader,
            inspectPreviewPixels = inspectPreviewPixels,
            dedupeStore = dedupeStore,
        )
    }

    private fun solidSample(color: Int = 0xFFFFFFFF.toInt(), width: Int = 64, height: Int = 64): SampledPreviewPixels {
        return SampledPreviewPixels(IntArray(width * height) { color }, width, height)
    }

    private fun gradientSample(leftToRight: Boolean = true, width: Int = 64, height: Int = 64): SampledPreviewPixels {
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val base = if (leftToRight) (width - 1 - x) * 255 / (width - 1) else x * 255 / (width - 1)
                val stripe = if ((x / 4 + y / 4) % 2 == 0) 0 else 40
                val v = (base - stripe).coerceIn(0, 255)
                pixels[y * width + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
        }
        return SampledPreviewPixels(pixels, width, height)
    }

    private fun detailedSample(variant: Int = 0, width: Int = 64, height: Int = 64): SampledPreviewPixels {
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val dark = when (variant) {
                    0 -> ((x / 4) + (y / 4)) % 2 == 0
                    else -> ((x / 8) xor (y / 4)) % 2 == 0
                }
                val v = if (dark) 30 else 235
                pixels[y * width + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
        }
        return SampledPreviewPixels(pixels, width, height)
    }

    private fun SourceFetchResult.readBytes(): ByteArray = source.source().use { it.readByteArray() }

    @Test
    fun `ChapterPreviewKeyer produces deterministic v2 key with resume cue`() {
        val keyer = ChapterPreviewKeyer()
        val manga = createManga(id = 7L, source = 42L)
        val unread = createChapter(id = 99L, url = "/manga/7/ch-99")
        val resumed = unread.copy(lastPageRead = 4, read = false)
        val readFinished = unread.copy(lastPageRead = 12, read = true)

        keyer.key(ChapterPreview(manga, unread), createOptions()) shouldBe
            "chapter-preview:v2:42:7:99:/manga/7/ch-99:p0"
        keyer.key(ChapterPreview(manga, resumed), createOptions()) shouldBe
            "chapter-preview:v2:42:7:99:/manga/7/ch-99:p4"
        keyer.key(ChapterPreview(manga, readFinished), createOptions()) shouldBe
            "chapter-preview:v2:42:7:99:/manga/7/ch-99:p0"
    }

    @Test
    fun `ChapterPreview equality ignores read=true lastPageRead while distinguishing unread progress`() {
        val baseManga = createManga(id = 7L, source = 42L)
        val baseChapter = createChapter(id = 99L, url = "/manga/7/ch-99")
        val updatedManga = baseManga.copy(
            chapterFlags = 123L,
            favoriteAt = kotlin.time.Instant.fromEpochMilliseconds(1000L),
        )
        val updatedChapter = baseChapter.copy(lastPageRead = 12, read = true, bookmark = true)
        val unreadResumed = baseChapter.copy(lastPageRead = 4, read = false)
        val unreadResumedSame = baseChapter.copy(lastPageRead = 4, read = false, bookmark = true)
        val unreadResumedOther = baseChapter.copy(lastPageRead = 7, read = false)

        val first = ChapterPreview(baseManga, baseChapter)
        val second = ChapterPreview(updatedManga, updatedChapter)
        val third = ChapterPreview(baseManga, unreadResumed)
        val thirdSame = ChapterPreview(updatedManga, unreadResumedSame)
        val fourth = ChapterPreview(baseManga, unreadResumedOther)
        val differentSource = ChapterPreview(baseManga.copy(source = 99L), baseChapter)

        first shouldBe second
        first.hashCode() shouldBe second.hashCode()
        (first == third) shouldBe false
        third shouldBe thirdSame
        third.hashCode() shouldBe thirdSame.hashCode()
        (third == fourth) shouldBe false
        (first == differentSource) shouldBe false
    }

    @Test
    fun `returns Coil DiskCache hit without touching caches or source`() = runTest {
        val manga = createManga()
        val chapter = createChapter()
        val options = createOptions()
        val cacheKey = ChapterPreviewKeyer().key(ChapterPreview(manga, chapter), options)
        val expectedBytes = "cached-preview".toByteArray()

        val editor = diskCache.openEditor(cacheKey)!!
        diskCache.fileSystem.write(editor.data) { write(expectedBytes) }
        editor.commit()

        val result = createFetcher(manga, chapter, options).fetch()
            .shouldBeInstanceOf<SourceFetchResult>()

        result.dataSource shouldBe DataSource.DISK
        result.readBytes() shouldBe expectedBytes
        coVerify(exactly = 0) { sourceManager.getOrStub(any()) }
        coVerify(exactly = 0) { chapterCache.getPageList(any()) }
    }

    @Test
    fun `returns ChapterCache hit when downloaded chapter is absent`() = runTest {
        val manga = createManga()
        val chapter = createChapter()
        val source = mockk<HttpSource>(relaxed = true)
        coEvery { sourceManager.getOrStub(manga.source) } returns source

        val cachedBytes = "chapter-cache-page-0".toByteArray()
        val cachedFile = File(tempDir, "cached_page.jpg").apply { writeBytes(cachedBytes) }
        coEvery { chapterCache.getPageList(chapter) } returns listOf(
            Page(0, url = "/p/0", imageUrl = "https://example.com/0.jpg"),
        )
        coEvery { chapterCache.getImageFile("https://example.com/0.jpg") } returns cachedFile

        val result = createFetcher(manga, chapter).fetch()
            .shouldBeInstanceOf<SourceFetchResult>()

        result.dataSource shouldBe DataSource.DISK
        result.readBytes() shouldBe cachedBytes
        coVerify(exactly = 0) { source.getPageList(any()) }
    }

    @Test
    fun `returns first natural-sorted image from downloaded directory`() = runTest {
        val manga = createManga()
        val chapter = createChapter()
        val source = mockk<HttpSource>(relaxed = true)
        coEvery { sourceManager.getOrStub(manga.source) } returns source

        val nonImage = mockk<UniFile> {
            every { isDirectory } returns false
            every { name } returns "000_info.txt"
            every { openInputStream() } returns ByteArrayInputStream("txt".toByteArray())
        }
        val page10 = mockk<UniFile> {
            every { isDirectory } returns false
            every { name } returns "10.jpg"
            every { openInputStream() } returns ByteArrayInputStream("page10".toByteArray())
        }
        val page2 = mockk<UniFile> {
            every { isDirectory } returns false
            every { name } returns "2.png"
            every { openInputStream() } returns ByteArrayInputStream("page2".toByteArray())
        }
        val chapterDir = mockk<UniFile> {
            every { isFile } returns false
            every { listFiles() } returns arrayOf(page10, nonImage, page2)
        }
        coEvery {
            downloadProvider.findChapterDir(chapter.name, chapter.scanlator, chapter.url, manga.title, source)
        } returns chapterDir

        val result = createFetcher(manga, chapter).fetch()
            .shouldBeInstanceOf<SourceFetchResult>()

        result.dataSource shouldBe DataSource.DISK
        result.readBytes() shouldBe "page2".toByteArray()
    }

    @Test
    fun `returns first natural-sorted image from downloaded archive`() = runTest {
        val manga = createManga()
        val chapter = createChapter()
        val source = mockk<HttpSource>(relaxed = true)
        coEvery { sourceManager.getOrStub(manga.source) } returns source

        val archiveFile = mockk<UniFile> {
            every { isFile } returns true
        }
        coEvery {
            downloadProvider.findChapterDir(chapter.name, chapter.scanlator, chapter.url, manga.title, source)
        } returns archiveFile

        val reader = mockk<ArchiveReader>(relaxed = true)
        every { reader.useEntries(any<Function1<Sequence<ArchiveEntry>, List<String>>>()) } answers {
            val block = firstArg<(Sequence<ArchiveEntry>) -> List<String>>()
            block(
                sequenceOf(
                    ArchiveEntry("10.jpg", isFile = true),
                    ArchiveEntry("1.txt", isFile = true),
                    ArchiveEntry("2.webp", isFile = true),
                ),
            )
        }
        every { reader.getInputStream("1.txt") } returns ByteArrayInputStream("txt".toByteArray())
        every { reader.getInputStream("2.webp") } returns ByteArrayInputStream("archive-page-2".toByteArray())

        val result = createFetcher(
            manga = manga,
            chapter = chapter,
            openArchiveReader = { reader },
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()

        result.dataSource shouldBe DataSource.DISK
        result.readBytes() shouldBe "archive-page-2".toByteArray()
        verify(exactly = 1) { reader.close() }
    }

    @Test
    fun `returns first image from local manga format`() = runTest {
        val localManga = createManga(source = LocalSource.ID)
        val chapter = createChapter()
        val epubFile = mockk<UniFile>()
        val localSource = mockk<LocalSource> {
            every { getFormat(any()) } returns Format.Epub(epubFile)
        }
        coEvery { sourceManager.getOrStub(LocalSource.ID) } returns localSource

        val epubReader = mockk<EpubReader>(relaxed = true) {
            every { getImagesFromPages() } returns listOf("OEBPS/images/cover.jpg", "OEBPS/images/p1.jpg")
            every { getInputStream("OEBPS/images/cover.jpg") } returns ByteArrayInputStream("epub-cover".toByteArray())
        }

        val result = createFetcher(
            manga = localManga,
            chapter = chapter,
            openEpubReader = { epubReader },
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()

        result.dataSource shouldBe DataSource.DISK
        result.readBytes() shouldBe "epub-cover".toByteArray()
        verify(exactly = 1) { epubReader.close() }
    }

    @Test
    fun `fetches from HttpSource, resolves imageUrl, caches page list and disk cache, and bounds concurrency to 2`() =
        runTest {
            val activeCount = AtomicInteger(0)
            val maxConcurrent = AtomicInteger(0)
            val imageBytes = "online-page-0".toByteArray()

            val httpSource = mockk<HttpSource>(relaxed = true) {
                coEvery { getPageList(any()) } answers {
                    listOf(Page(0, url = "/page/0", imageUrl = null))
                }
                coEvery { getImageUrl(any()) } returns "https://example.com/page0.jpg"
                coEvery { getImage(any(), any()) } coAnswers {
                    val active = activeCount.incrementAndGet()
                    maxConcurrent.updateAndGet { maxOf(it, active) }
                    delay(40)
                    activeCount.decrementAndGet()
                    Response.Builder()
                        .request(Request.Builder().url("https://example.com/page0.jpg").build())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(imageBytes.toResponseBody("image/jpeg".toMediaType()))
                        .build()
                }
            }
            coEvery { sourceManager.getOrStub(42L) } returns httpSource

            val manga = createManga(source = 42L)
            val chapters = (1L..5L).map { createChapter(id = it, url = "/ch/$it") }

            val results = chapters.map { ch ->
                async { createFetcher(manga, ch).fetch().shouldBeInstanceOf<SourceFetchResult>() }
            }.awaitAll()

            results.forEach { result ->
                result.dataSource shouldBe DataSource.NETWORK
                result.readBytes() shouldBe imageBytes
            }
            maxConcurrent.get() shouldBeLessThanOrEqual 2
            coVerify(exactly = 5) { chapterCache.putPageList(any(), any()) }

            // Subsequent fetch hits Coil DiskCache instead of network
            val cachedResult = createFetcher(manga, chapters.first()).fetch()
                .shouldBeInstanceOf<SourceFetchResult>()
            cachedResult.dataSource shouldBe DataSource.DISK
            cachedResult.readBytes() shouldBe imageBytes
            coVerify(exactly = 5) { httpSource.getImage(any(), any()) }
        }

    @Test
    fun `rethrows CancellationException from HttpSource`() = runTest {
        val manga = createManga()
        val chapter = createChapter()
        val httpSource = mockk<HttpSource>(relaxed = true) {
            coEvery { getPageList(any()) } throws CancellationException("cancelled")
        }
        coEvery { sourceManager.getOrStub(manga.source) } returns httpSource

        shouldThrow<CancellationException> {
            createFetcher(manga, chapter).fetch()
        }
    }

    @Test
    fun `fails cleanly when offline or source is StubSource`() = runTest {
        val manga = createManga()
        val chapter = createChapter()
        val httpSource = mockk<HttpSource>(relaxed = true)
        coEvery { sourceManager.getOrStub(manga.source) } returns httpSource

        shouldThrow<IllegalStateException> {
            createFetcher(
                manga = manga,
                chapter = chapter,
                options = createOptions(networkRead = CachePolicy.DISABLED),
            ).fetch()
        }

        coEvery { sourceManager.getOrStub(manga.source) } returns StubSource(manga.source, "en", "Stub")
        shouldThrow<IllegalStateException> {
            createFetcher(manga, chapter, createOptions()).fetch()
        }
    }

    @Test
    fun `throws IOException and closes responseBody when commitAndOpenSnapshot returns null`() = runTest {
        val manga = createManga()
        val chapter = createChapter()
        val responseBody = spyk("online-page-0".toResponseBody("image/jpeg".toMediaType()))
        val httpSource = mockk<HttpSource>(relaxed = true) {
            coEvery { getPageList(any()) } returns
                listOf(Page(0, url = "/page/0", imageUrl = "https://example.com/0.jpg"))
            coEvery { getImage(any(), any()) } returns Response.Builder()
                .request(Request.Builder().url("https://example.com/0.jpg").build())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(responseBody)
                .build()
        }
        coEvery { sourceManager.getOrStub(manga.source) } returns httpSource

        val editorDataPath = File(tempDir, "editor_data").toOkioPath()
        val editor = mockk<DiskCache.Editor>(relaxed = true) {
            every { data } returns editorDataPath
            every { commitAndOpenSnapshot() } returns null
        }
        val failingDiskCache = mockk<DiskCache>(relaxed = true) {
            every { fileSystem } returns FileSystem.SYSTEM
            every { openSnapshot(any()) } returns null
            every { openEditor(any()) } returns editor
        }
        every { imageLoader.diskCache } returns failingDiskCache

        val thrown = shouldThrow<IOException> {
            createFetcher(manga, chapter).fetch()
        }

        thrown.message shouldBe "Failed to commit chapter preview to disk cache"
        verify(atLeast = 1) { responseBody.close() }
    }

    @Test
    fun `putPageList stores resolved imageUrl after getImageUrl`() = runTest {
        val manga = createManga()
        val chapter = createChapter()
        val imageBytes = "online-page-0".toByteArray()
        val resolvedUrl = "https://example.com/resolved-page0.jpg"
        val httpSource = mockk<HttpSource>(relaxed = true) {
            coEvery { getPageList(any()) } returns listOf(Page(0, url = "/page/0", imageUrl = null))
            coEvery { getImageUrl(any()) } returns resolvedUrl
            coEvery { getImage(any(), any()) } returns Response.Builder()
                .request(Request.Builder().url(resolvedUrl).build())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(imageBytes.toResponseBody("image/jpeg".toMediaType()))
                .build()
        }
        coEvery { sourceManager.getOrStub(manga.source) } returns httpSource

        val cachedPagesSlot = slot<List<Page>>()
        coEvery { chapterCache.putPageList(chapter, capture(cachedPagesSlot)) } returns Unit

        val result = createFetcher(manga, chapter).fetch().shouldBeInstanceOf<SourceFetchResult>()
        result.readBytes() shouldBe imageBytes

        cachedPagesSlot.captured.single().imageUrl shouldBe resolvedUrl
    }

    @Test
    fun `isBannerCandidateName flags promo and credit tokens without blocking cover`() {
        listOf(
            "00_credits.jpg",
            "credit_page.png",
            "001-RECRUITMENT.webp",
            "https://cdn.example.com/join-discord.png",
            "promo_banner.jpg",
            "banner.png",
            "patreon_supporters.jpg",
            "ko-fi.png",
            "kofi_support.jpg",
            "scanlator_page.png",
            "qr.png",
            "00_qr_code.jpg",
            "notice.webp",
            "title_card.jpg",
            "titlecard.png",
        ).forEach { name ->
            isBannerCandidateName(name) shouldBe true
        }

        listOf(
            null,
            "",
            "cover.jpg",
            "OEBPS/images/cover.jpg",
            "001.jpg",
            "page_04_square.png",
        ).forEach { name ->
            isBannerCandidateName(name) shouldBe false
        }
    }

    @Test
    fun `isBannerCandidateName inspects only leaf segment ignoring domain and parent paths`() {
        isBannerCandidateName("https://scanlat.example.com/banner-of-stars/ch1/001.jpg") shouldBe false
        isBannerCandidateName("https://discord.example.com/recruit-notice/001.jpg?ref=promo#banner") shouldBe false
        isBannerCandidateName("https://scanlat.example.com/") shouldBe false
        isBannerCandidateName("https://cdn.example.com/ch1/00_credits.jpg?w=800#top") shouldBe true
        isBannerCandidateName("https://cdn.example.com/join-discord.png?v=1") shouldBe true
        isBannerCandidateName("/credits") shouldBe true
    }

    @Test
    fun `selectInitialPreviewIndex skips front splash pages and honors resumePageIndex`() {
        selectInitialPreviewIndex(pageCount = 0, resumePageIndex = 0) shouldBe 0
        selectInitialPreviewIndex(pageCount = 0, resumePageIndex = 3) shouldBe 0
        selectInitialPreviewIndex(pageCount = 1, resumePageIndex = 0) shouldBe 0
        selectInitialPreviewIndex(pageCount = 2, resumePageIndex = 0) shouldBe 0
        selectInitialPreviewIndex(pageCount = 3, resumePageIndex = 0) shouldBe 1
        selectInitialPreviewIndex(pageCount = 5, resumePageIndex = 0) shouldBe 1
        selectInitialPreviewIndex(pageCount = 6, resumePageIndex = 0) shouldBe 2
        selectInitialPreviewIndex(pageCount = 12, resumePageIndex = 0) shouldBe 3
        selectInitialPreviewIndex(pageCount = 30, resumePageIndex = 0) shouldBe 4

        selectInitialPreviewIndex(pageCount = 10, resumePageIndex = 6) shouldBe 6
        selectInitialPreviewIndex(pageCount = 10, resumePageIndex = 25) shouldBe 9
    }

    @Test
    fun `computeDHash, hammingDistance, computeDetailScore, and PreviewDedupeStore behave accurately`() {
        val leftBright = gradientSample(leftToRight = true)
        val rightBright = gradientSample(leftToRight = false)
        val hashA = computeDHash(leftBright)
        val hashB = computeDHash(rightBright)

        hammingDistance(hashA, hashA) shouldBe 0
        hammingDistance(hashA, hashB) shouldBeGreaterThan 32

        computeDetailScore(solidSample()) shouldBe 0f
        computeDetailScore(detailedSample()) shouldBeGreaterThanOrEqual 0.025f

        val bubblePixels = IntArray(64 * 64) { 0xFFFFFFFF.toInt() }
        for (i in 24..40) {
            bubblePixels[24 * 64 + i] = 0xFF000000.toInt()
            bubblePixels[40 * 64 + i] = 0xFF000000.toInt()
            bubblePixels[i * 64 + 24] = 0xFF000000.toInt()
            bubblePixels[i * 64 + 40] = 0xFF000000.toInt()
        }
        computeDetailScore(SampledPreviewPixels(bubblePixels, 64, 64)) shouldBeLessThan 0.025f

        decodeSampledPreviewPixels(ByteArray(0)) shouldBe null
        decodeSampledPreviewPixels("not-an-image".toByteArray()) shouldBe null

        val store = PreviewDedupeStore(maxManga = 2, maxPerManga = 2)
        store.record(sourceId = 1L, mangaId = 10L, chapterId = 100L, hash = hashA)
        store.isNearDuplicate(sourceId = 1L, mangaId = 10L, chapterId = 100L, hash = hashA) shouldBe false
        store.isNearDuplicate(sourceId = 1L, mangaId = 10L, chapterId = 101L, hash = hashA) shouldBe true
        store.isNearDuplicate(sourceId = 1L, mangaId = 10L, chapterId = 101L, hash = hashB) shouldBe false

        // Per-manga ring evicts chapter 100 after recording 102 and 103
        store.record(sourceId = 1L, mangaId = 10L, chapterId = 102L, hash = hashB)
        store.record(sourceId = 1L, mangaId = 10L, chapterId = 103L, hash = hashB)
        store.isNearDuplicate(sourceId = 1L, mangaId = 10L, chapterId = 104L, hash = hashA) shouldBe false

        // Outer LRU evicts least recently used manga
        store.record(sourceId = 1L, mangaId = 20L, chapterId = 200L, hash = hashA)
        store.isNearDuplicate(sourceId = 1L, mangaId = 10L, chapterId = 104L, hash = hashB) shouldBe true
        store.record(sourceId = 1L, mangaId = 30L, chapterId = 300L, hash = hashA)
        store.isNearDuplicate(sourceId = 1L, mangaId = 20L, chapterId = 201L, hash = hashA) shouldBe false
        store.isNearDuplicate(sourceId = 1L, mangaId = 10L, chapterId = 104L, hash = hashB) shouldBe true
    }

    @Test
    fun `skips banner filenames and hops once on low detail or duplicate sibling hash in directory`() = runTest {
        val manga = createManga()
        val ch1 = createChapter(id = 1L, url = "/ch/1")
        val ch2 = createChapter(id = 2L, url = "/ch/2")
        val source = mockk<HttpSource>(relaxed = true)
        coEvery { sourceManager.getOrStub(manga.source) } returns source

        val sharedSample = gradientSample(leftToRight = true)
        val distinctSample = detailedSample(variant = 0)
        val lowDetailSample = solidSample()

        fun fileMock(name: String, content: String): UniFile = mockk {
            every { isDirectory } returns false
            every { this@mockk.name } returns name
            every { openInputStream() } answers { ByteArrayInputStream(content.toByteArray()) }
        }

        // 2 banner files + 6 real pages -> filtered size = 6 -> initialIndex = 2 ("p3.jpg")
        val dir1 = mockk<UniFile> {
            every { isFile } returns false
            every { listFiles() } returns arrayOf(
                fileMock("00_credits.jpg", "banner0"),
                fileMock("01_discord.png", "banner1"),
                fileMock("p1.jpg", "p1"),
                fileMock("p2.jpg", "p2"),
                fileMock("p3.jpg", "flat-p3"),
                fileMock("p4.jpg", "detail-p4"),
                fileMock("p5.jpg", "p5"),
                fileMock("p6.jpg", "p6"),
            )
        }
        val dir2 = mockk<UniFile> {
            every { isFile } returns false
            every { listFiles() } returns arrayOf(
                fileMock("p1.jpg", "c2-p1"),
                fileMock("p2.jpg", "c2-p2"),
                fileMock("p3.jpg", "dup-p3"),
                fileMock("p4.jpg", "detail-c2-p4"),
                fileMock("p5.jpg", "c2-p5"),
                fileMock("p6.jpg", "c2-p6"),
            )
        }
        coEvery {
            downloadProvider.findChapterDir(ch1.name, ch1.scanlator, ch1.url, manga.title, source)
        } returns dir1
        coEvery {
            downloadProvider.findChapterDir(ch2.name, ch2.scanlator, ch2.url, manga.title, source)
        } returns dir2

        val store = PreviewDedupeStore()
        val inspector: (ByteArray) -> SampledPreviewPixels? = { bytes ->
            when (bytes.decodeToString()) {
                "flat-p3" -> lowDetailSample
                "detail-p4" -> sharedSample
                "dup-p3" -> sharedSample
                "detail-c2-p4" -> distinctSample
                else -> distinctSample
            }
        }

        val res1 = createFetcher(
            manga = manga,
            chapter = ch1,
            inspectPreviewPixels = inspector,
            dedupeStore = store,
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()
        res1.readBytes() shouldBe "detail-p4".toByteArray()

        // Chapter 2 hits ch1's recorded sharedSample hash at p3 and hops once to p4
        val res2 = createFetcher(
            manga = manga,
            chapter = ch2,
            inspectPreviewPixels = inspector,
            dedupeStore = store,
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()
        res2.readBytes() shouldBe "detail-c2-p4".toByteArray()
    }

    @Test
    fun `directory and HttpSource honor resumePageIndex without banner shift or hopping`() = runTest {
        val manga = createManga()
        val resumedChapter = createChapter(id = 55L, url = "/ch/55").copy(lastPageRead = 2, read = false)
        val httpSource = mockk<HttpSource>(relaxed = true) {
            coEvery { getPageList(any()) } returns listOf(
                Page(0, url = "/credits", imageUrl = "https://example.com/00_credits.jpg"),
                Page(1, url = "/p/1", imageUrl = "https://example.com/1.jpg"),
                Page(2, url = "/p/2", imageUrl = "https://example.com/2.jpg"),
                Page(3, url = "/p/3", imageUrl = "https://example.com/3.jpg"),
            )
            coEvery { getImage(match { it.index == 2 }, any()) } returns Response.Builder()
                .request(Request.Builder().url("https://example.com/2.jpg").build())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("resumed-page-2".toResponseBody("image/jpeg".toMediaType()))
                .build()
        }
        coEvery { sourceManager.getOrStub(manga.source) } returns httpSource

        val store = PreviewDedupeStore()
        val result = createFetcher(
            manga = manga,
            chapter = resumedChapter,
            inspectPreviewPixels = { solidSample() },
            dedupeStore = store,
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()

        result.readBytes() shouldBe "resumed-page-2".toByteArray()
        coVerify(exactly = 1) { httpSource.getImage(match { it.index == 2 }, any()) }
        coVerify(exactly = 0) { httpSource.getImage(match { it.index == 3 }, any()) }
    }

    @Test
    fun `HttpSource skips banner pages, hops at most once on low detail, and falls back when hop fails`() = runTest {
        val manga = createManga()
        val ch1 = createChapter(id = 70L, url = "/ch/70")
        val ch2 = createChapter(id = 71L, url = "/ch/71")

        fun responseFor(url: String, body: String): Response = Response.Builder()
            .request(Request.Builder().url(url).build())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody("image/jpeg".toMediaType()))
            .build()

        val httpSource = mockk<HttpSource>(relaxed = true) {
            coEvery { getPageList(any()) } returns listOf(
                Page(0, url = "/promo", imageUrl = "https://example.com/promo.jpg"),
                Page(1, url = "/p/1", imageUrl = "https://example.com/1.jpg"),
                Page(2, url = "/p/2", imageUrl = "https://example.com/2.jpg"),
                Page(3, url = "/p/3", imageUrl = "https://example.com/3.jpg"),
            )
            coEvery { getImage(match { it.index == 2 }, any()) } answers {
                responseFor("https://example.com/2.jpg", "low-detail-2")
            }
            coEvery { getImage(match { it.index == 3 }, any()) } answers {
                responseFor("https://example.com/3.jpg", "also-low-detail-3")
            } andThenThrows IOException("boom")
        }
        coEvery { sourceManager.getOrStub(manga.source) } returns httpSource

        // Remaining after filtering promo.jpg: [1, 2, 3] -> initialIndex = 1 (Page 2), hops once to Page 3
        val result1 = createFetcher(
            manga = manga,
            chapter = ch1,
            inspectPreviewPixels = { solidSample() },
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()
        result1.readBytes() shouldBe "also-low-detail-3".toByteArray()

        // Second chapter: Page 3 throws during hop -> falls back to Page 2
        val result2 = createFetcher(
            manga = manga,
            chapter = ch2,
            inspectPreviewPixels = { solidSample() },
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()
        result2.readBytes() shouldBe "low-detail-2".toByteArray()
    }

    @Test
    fun `offline ChapterCache falls back to any cached page when selected candidate is absent`() = runTest {
        val manga = createManga()
        val chapter = createChapter(id = 80L, url = "/ch/80")
        val source = mockk<HttpSource>(relaxed = true)
        coEvery { sourceManager.getOrStub(manga.source) } returns source

        val cachedBytes = "cached-page-0".toByteArray()
        val cachedFile = File(tempDir, "offline_cached_0.jpg").apply { writeBytes(cachedBytes) }
        coEvery { chapterCache.getPageList(chapter) } returns listOf(
            Page(0, url = "/p/0", imageUrl = "https://example.com/0.jpg"),
            Page(1, url = "/p/1", imageUrl = "https://example.com/1.jpg"),
            Page(2, url = "/p/2", imageUrl = "https://example.com/2.jpg"),
        )
        coEvery { chapterCache.getImageFile("https://example.com/0.jpg") } returns cachedFile
        coEvery { chapterCache.getImageFile("https://example.com/1.jpg") } returns null

        // Page 1 is selected for 3 pages offline, missing from cache -> falls back to cached Page 0
        val result = createFetcher(
            manga = manga,
            chapter = chapter,
            options = createOptions(networkRead = CachePolicy.DISABLED),
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()

        result.dataSource shouldBe DataSource.DISK
        result.readBytes() shouldBe cachedBytes
    }

    @Test
    fun `archive and local EPUB apply banner filtering and 1-hop fallback`() = runTest {
        val manga = createManga()
        val archiveChapter = createChapter(id = 90L, url = "/ch/90")
        val source = mockk<HttpSource>(relaxed = true)
        coEvery { sourceManager.getOrStub(manga.source) } returns source

        val archiveFile = mockk<UniFile> { every { isFile } returns true }
        coEvery {
            downloadProvider.findChapterDir(
                archiveChapter.name,
                archiveChapter.scanlator,
                archiveChapter.url,
                manga.title,
                source,
            )
        } returns archiveFile

        val reader = mockk<ArchiveReader>(relaxed = true)
        every { reader.useEntries(any<Function1<Sequence<ArchiveEntry>, List<String>>>()) } answers {
            val block = firstArg<(Sequence<ArchiveEntry>) -> List<String>>()
            block(
                sequenceOf(
                    ArchiveEntry("00_banner.jpg", isFile = true),
                    ArchiveEntry("01.jpg", isFile = true),
                    ArchiveEntry("02.jpg", isFile = true),
                    ArchiveEntry("03.jpg", isFile = true),
                ),
            )
        }
        every { reader.getInputStream("02.jpg") } returns ByteArrayInputStream("archive-flat-2".toByteArray())
        every { reader.getInputStream("03.jpg") } returns ByteArrayInputStream("archive-good-3".toByteArray())

        val inspector: (ByteArray) -> SampledPreviewPixels? = { bytes ->
            when (bytes.decodeToString()) {
                "archive-flat-2", "epub-flat-1" -> solidSample()
                else -> detailedSample()
            }
        }

        val archiveResult = createFetcher(
            manga = manga,
            chapter = archiveChapter,
            openArchiveReader = { reader },
            inspectPreviewPixels = inspector,
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()
        archiveResult.readBytes() shouldBe "archive-good-3".toByteArray()

        val localManga = createManga(source = LocalSource.ID)
        val epubChapter = createChapter(id = 91L, url = "/ch/91")
        val epubFile = mockk<UniFile>()
        val localSource = mockk<LocalSource> {
            every { getFormat(any()) } returns Format.Epub(epubFile)
        }
        coEvery { sourceManager.getOrStub(LocalSource.ID) } returns localSource

        val epubReader = mockk<EpubReader>(relaxed = true) {
            every { getImagesFromPages() } returns listOf(
                "OEBPS/images/00_credits.jpg",
                "OEBPS/images/cover.jpg",
                "OEBPS/images/p1.jpg",
                "OEBPS/images/p2.jpg",
            )
            every { getInputStream("OEBPS/images/p1.jpg") } returns ByteArrayInputStream("epub-flat-1".toByteArray())
            every { getInputStream("OEBPS/images/p2.jpg") } returns ByteArrayInputStream("epub-good-2".toByteArray())
        }

        val epubResult = createFetcher(
            manga = localManga,
            chapter = epubChapter,
            openEpubReader = { epubReader },
            inspectPreviewPixels = inspector,
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()
        epubResult.readBytes() shouldBe "epub-good-2".toByteArray()
    }

    @Test
    fun `fetchFromArchive matches uppercase JPG entries without probing streams via ImageUtil`() = runTest {
        val manga = createManga()
        val chapter = createChapter(id = 92L, url = "/ch/92")
        val source = mockk<HttpSource>(relaxed = true)
        coEvery { sourceManager.getOrStub(manga.source) } returns source

        val archiveFile = mockk<UniFile> { every { isFile } returns true }
        coEvery {
            downloadProvider.findChapterDir(
                chapter.name,
                chapter.scanlator,
                chapter.url,
                manga.title,
                source,
            )
        } returns archiveFile

        val reader = mockk<ArchiveReader>(relaxed = true)
        every { reader.useEntries(any<Function1<Sequence<ArchiveEntry>, List<String>>>()) } answers {
            val block = firstArg<(Sequence<ArchiveEntry>) -> List<String>>()
            block(
                sequenceOf(
                    ArchiveEntry("04.JPEG", isFile = true),
                    ArchiveEntry("01.JPG", isFile = true),
                    ArchiveEntry("02.JPG", isFile = true),
                    ArchiveEntry("03.JPG", isFile = true),
                ),
            )
        }
        every { reader.getInputStream("02.JPG") } returns ByteArrayInputStream("upper-jpg-2".toByteArray())

        val result = createFetcher(
            manga = manga,
            chapter = chapter,
            openArchiveReader = { reader },
            inspectPreviewPixels = { detailedSample() },
        ).fetch().shouldBeInstanceOf<SourceFetchResult>()

        result.dataSource shouldBe DataSource.DISK
        result.readBytes() shouldBe "upper-jpg-2".toByteArray()
        verify(exactly = 0) { reader.getInputStream("01.JPG") }
        verify(exactly = 1) { reader.getInputStream("02.JPG") }
        verify(exactly = 0) { reader.getInputStream("03.JPG") }
        verify(exactly = 0) { reader.getInputStream("04.JPEG") }
        verify(exactly = 0) { ImageUtil.isImage(any(), any()) }
        verify(exactly = 0) { ImageUtil.findImageType(any<InputStream>()) }
    }
}
