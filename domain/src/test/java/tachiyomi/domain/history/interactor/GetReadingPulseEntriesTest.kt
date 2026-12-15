package tachiyomi.domain.history.interactor

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.history.model.ReadingPulseEntry
import tachiyomi.domain.history.repository.HistoryRepository
import tachiyomi.domain.manga.model.MangaCover
import kotlin.time.Instant

class GetReadingPulseEntriesTest {

    private lateinit var historyRepository: HistoryRepository
    private lateinit var getReadingPulseEntries: GetReadingPulseEntries

    @BeforeEach
    fun beforeEach() {
        historyRepository = mockk()
        getReadingPulseEntries = GetReadingPulseEntries(
            repository = historyRepository,
        )
    }

    @Test
    fun `await returns reading pulse entries from repository`() = runTest {
        val entries = listOf(
            ReadingPulseEntry(
                mangaId = 1L,
                title = "Manga One",
                readAt = Instant.fromEpochMilliseconds(1_700_000_000_000L),
                readDuration = 120_000L,
                coverData = MangaCover(
                    mangaId = 1L,
                    sourceId = 10L,
                    isMangaFavorite = true,
                    url = "https://example.com/1.jpg",
                    lastModified = Instant.fromEpochMilliseconds(1_699_000_000_000L),
                ),
            ),
            ReadingPulseEntry(
                mangaId = 2L,
                title = "Manga Two",
                readAt = null,
                readDuration = 60_000L,
                coverData = MangaCover(
                    mangaId = 2L,
                    sourceId = 20L,
                    isMangaFavorite = false,
                    url = null,
                    lastModified = null,
                ),
            ),
        )
        coEvery { historyRepository.getReadingPulseEntries() } returns entries

        val result = getReadingPulseEntries.await()

        result shouldBe entries
        coVerify(exactly = 1) { historyRepository.getReadingPulseEntries() }
    }

    @Test
    fun `await returns empty list when repository has no entries`() = runTest {
        coEvery { historyRepository.getReadingPulseEntries() } returns emptyList()

        val result = getReadingPulseEntries.await()

        result shouldBe emptyList()
        coVerify(exactly = 1) { historyRepository.getReadingPulseEntries() }
    }
}
