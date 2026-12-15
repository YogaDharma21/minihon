package eu.kanade.tachiyomi.data.notification

import eu.kanade.domain.chapter.interactor.SetReadStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.interactor.GetChapter
import tachiyomi.domain.chapter.model.Chapter

class NotificationReceiverTest {

    private lateinit var getChapter: GetChapter
    private lateinit var setReadStatus: SetReadStatus

    @BeforeEach
    fun beforeEach() {
        getChapter = mockk()
        setReadStatus = mockk(relaxed = true)
    }

    private fun createChapter(
        id: Long,
        mangaId: Long = 10L,
        url: String = "/ch-$id",
        chapterNumber: Double = id.toDouble(),
    ): Chapter {
        return Chapter.create().copy(
            id = id,
            mangaId = mangaId,
            url = url,
            chapterNumber = chapterNumber,
        )
    }

    @Test
    fun `resolves chapterUrls for mangaId and delegates matching chapters to SetReadStatus`() = runTest {
        val ch1 = createChapter(id = 1L, url = "/ch1", chapterNumber = 1.0)
        val ch2 = createChapter(id = 2L, url = "/ch2", chapterNumber = 2.0)

        coEvery { getChapter.await("/ch1", 10L) } returns ch1
        coEvery { getChapter.await("/ch2", 10L) } returns ch2

        markNotificationChaptersAsRead(
            chapterUrls = arrayOf("/ch1", "/ch2"),
            mangaId = 10L,
            getChapter = getChapter,
            setReadStatus = setReadStatus,
        )

        coVerify(exactly = 1) { getChapter.await("/ch1", 10L) }
        coVerify(exactly = 1) { getChapter.await("/ch2", 10L) }
        coVerify(exactly = 1) { setReadStatus.await(true, ch1, ch2) }
    }

    @Test
    fun `skips calling SetReadStatus when no chapters match chapterUrls`() = runTest {
        coEvery { getChapter.await("/missing", 10L) } returns null

        markNotificationChaptersAsRead(
            chapterUrls = arrayOf("/missing"),
            mangaId = 10L,
            getChapter = getChapter,
            setReadStatus = setReadStatus,
        )
        markNotificationChaptersAsRead(
            chapterUrls = emptyArray(),
            mangaId = 10L,
            getChapter = getChapter,
            setReadStatus = setReadStatus,
        )

        coVerify(exactly = 0) { setReadStatus.await(any(), *anyVararg()) }
    }

    @Test
    fun `deduplicates repeated URLs and multiple URLs resolving to same chapter`() = runTest {
        val ch1 = createChapter(id = 1L, url = "/ch1", chapterNumber = 1.0)
        val ch2 = createChapter(id = 2L, url = "/ch2", chapterNumber = 2.0)

        coEvery { getChapter.await("/ch1", 10L) } returns ch1
        coEvery { getChapter.await("/ch1-alias", 10L) } returns ch1
        coEvery { getChapter.await("/ch2", 10L) } returns ch2

        markNotificationChaptersAsRead(
            chapterUrls = arrayOf("/ch1", "/ch1", "/ch1-alias", "/ch2"),
            mangaId = 10L,
            getChapter = getChapter,
            setReadStatus = setReadStatus,
        )

        coVerify(exactly = 1) { getChapter.await("/ch1", 10L) }
        coVerify(exactly = 1) { getChapter.await("/ch1-alias", 10L) }
        coVerify(exactly = 1) { getChapter.await("/ch2", 10L) }
        coVerify(exactly = 1) { setReadStatus.await(true, ch1, ch2) }
    }

    @Test
    fun `passes resolved chapters when some URLs do not resolve`() = runTest {
        val ch2 = createChapter(id = 2L, url = "/ch2", chapterNumber = 2.0)

        coEvery { getChapter.await("/missing", 10L) } returns null
        coEvery { getChapter.await("/ch2", 10L) } returns ch2

        markNotificationChaptersAsRead(
            chapterUrls = arrayOf("/missing", "/ch2"),
            mangaId = 10L,
            getChapter = getChapter,
            setReadStatus = setReadStatus,
        )

        coVerify(exactly = 1) { setReadStatus.await(true, ch2) }
    }
}
