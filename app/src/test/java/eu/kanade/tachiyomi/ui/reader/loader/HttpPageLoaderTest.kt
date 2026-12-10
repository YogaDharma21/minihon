package eu.kanade.tachiyomi.ui.reader.loader

import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mihon.data.cache.ChapterCache
import okhttp3.Response
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class HttpPageLoaderTest {

    @TempDir
    lateinit var tempDir: File

    private lateinit var appScope: CoroutineScope
    private lateinit var source: HttpSource
    private lateinit var chapterCache: ChapterCache
    private lateinit var chapter: ReaderChapter
    private lateinit var loader: HttpPageLoader
    private lateinit var imageFile: File

    @BeforeEach
    fun setUp() {
        appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        source = mockk(relaxed = true)
        chapterCache = mockk(relaxed = true)
        chapter = ReaderChapter(mockk(relaxed = true))
        imageFile = File(tempDir, "page.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        loader = HttpPageLoader(
            chapter = chapter,
            source = source,
            chapterCache = chapterCache,
            appScope = appScope,
            canLoadAhead = { true },
        )
    }

    @AfterEach
    fun tearDown() {
        loader.recycle()
        appScope.cancel()
    }

    private fun createPages(count: Int): List<ReaderPage> {
        return List(count) { index ->
            ReaderPage(index = index, imageUrl = "https://example.com/$index.jpg").also {
                it.chapter = chapter
            }
        }.also { pages ->
            chapter.state = ReaderChapter.State.Loaded(pages)
        }
    }

    @Test
    fun `ensurePageLoaded loads single queued page without cancelling concurrent sibling downloadJobs`() {
        runBlocking {
            val pages = createPages(10)
            val firstPage = pages.first()
            val siblingPage = pages.last()
            val siblingStarted = CompletableDeferred<Unit>()
            val releaseSibling = CompletableDeferred<Unit>()

            coEvery { chapterCache.getImageFile(any()) } returns null
            coEvery { chapterCache.putImage(any(), any(), any()) } returns imageFile
            coEvery { source.getImage(firstPage, any()) } returns mockk<Response>(relaxed = true)
            coEvery { source.getImage(siblingPage, any()) } coAnswers {
                siblingStarted.complete(Unit)
                releaseSibling.await()
                mockk<Response>(relaxed = true)
            }

            val siblingJob = async { loader.ensurePageLoaded(siblingPage) }
            withTimeout(5_000) { siblingStarted.await() }

            loader.ensurePageLoaded(firstPage)

            firstPage.status shouldBe Page.State.Ready
            siblingJob.isActive shouldBe true
            pages.subList(1, 9).forEach { it.status shouldBe Page.State.Queue }

            releaseSibling.complete(Unit)
            withTimeout(5_000) { siblingJob.await() }
            siblingPage.status shouldBe Page.State.Ready
        }
    }

    @Test
    fun `ensurePageLoaded resets and reloads when status is Ready but image is missing from chapterCache`() {
        runBlocking {
            val page = createPages(1).single()
            page.status = Page.State.Ready

            coEvery { chapterCache.isImageInCache("https://example.com/0.jpg") } returns false
            coEvery { chapterCache.getImageFile("https://example.com/0.jpg") } returns null
            coEvery { source.getImage(page, any()) } returns mockk<Response>(relaxed = true)
            coEvery { chapterCache.putImage("https://example.com/0.jpg", any(), any()) } returns imageFile

            loader.ensurePageLoaded(page)

            page.status shouldBe Page.State.Ready
            coVerify(exactly = 1) { source.getImage(page, any()) }
        }
    }

    @Test
    fun `ensurePageLoaded resets and reloads when status is Error`() {
        runBlocking {
            val page = createPages(1).single()
            page.status = Page.State.Error(RuntimeException("failed"))

            coEvery { chapterCache.getImageFile("https://example.com/0.jpg") } returns null
            coEvery { source.getImage(page, any()) } returns mockk<Response>(relaxed = true)
            coEvery { chapterCache.putImage("https://example.com/0.jpg", any(), any()) } returns imageFile

            loader.ensurePageLoaded(page)

            page.status shouldBe Page.State.Ready
            coVerify(exactly = 1) { source.getImage(page, any()) }
        }
    }

    @Test
    fun `ensurePageLoaded is a no-op when isRecycled is true`() {
        runBlocking {
            val page = createPages(1).single()
            loader.recycle()

            loader.ensurePageLoaded(page)

            page.status shouldBe Page.State.Queue
            coVerify(exactly = 0) { chapterCache.isImageInCache(any()) }
            coVerify(exactly = 0) { source.getImageUrl(any()) }
            coVerify(exactly = 0) { source.getImage(any(), any()) }
        }
    }
}
