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
        )
    }

    private fun SourceFetchResult.readBytes(): ByteArray = source.source().use { it.readByteArray() }

    @Test
    fun `ChapterPreviewKeyer produces deterministic key`() {
        val keyer = ChapterPreviewKeyer()
        val manga = createManga(id = 7L, source = 42L)
        val chapter = createChapter(id = 99L, url = "/manga/7/ch-99")
        val key = keyer.key(ChapterPreview(manga, chapter), createOptions())

        key shouldBe "chapter-preview:42:7:99:/manga/7/ch-99"
    }

    @Test
    fun `ChapterPreview equality ignores read state and chapterFlags while comparing source and ids`() {
        val baseManga = createManga(id = 7L, source = 42L)
        val baseChapter = createChapter(id = 99L, url = "/manga/7/ch-99")
        val updatedManga = baseManga.copy(
            chapterFlags = 123L,
            favoriteAt = kotlin.time.Instant.fromEpochMilliseconds(1000L),
        )
        val updatedChapter = baseChapter.copy(lastPageRead = 12, read = true, bookmark = true)

        val first = ChapterPreview(baseManga, baseChapter)
        val second = ChapterPreview(updatedManga, updatedChapter)
        val differentSource = ChapterPreview(baseManga.copy(source = 99L), baseChapter)

        first shouldBe second
        first.hashCode() shouldBe second.hashCode()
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
        every { reader.useEntries(any<Function1<Sequence<ArchiveEntry>, String?>>()) } answers {
            val block = firstArg<(Sequence<ArchiveEntry>) -> String?>()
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
}
