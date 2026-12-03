package tachiyomi.data.chapter

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import tachiyomi.data.Database
import tachiyomi.data.DatabaseBindings
import tachiyomi.data.manga.MangaMapper
import tachiyomi.domain.chapter.model.ChapterSummary
import java.util.Properties
import kotlin.time.Instant

class LogicalChapterQueriesTest {

    private fun createInMemoryDriver(): SqlDriver {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        Database.Schema.synchronous().create(driver)
        return driver
    }

    private suspend fun insertManga(
        database: Database,
        sourceId: Long = 1L,
        url: String,
        title: String,
        favoriteAt: Instant? = Instant.fromEpochMilliseconds(1_700_000_000_000L),
    ): Long {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        return database.mangaQueries.insertNetworkManga(
            sourceId = sourceId,
            remoteUrl = url,
            remoteTitle = title,
            remoteAuthor = null,
            remoteArtist = null,
            remoteDescription = null,
            remoteGenre = null,
            remoteStatus = 0L,
            remoteCover = null,
            remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
            remoteMemo = JsonObject(emptyMap()),
            userFavoriteAt = favoriteAt,
            userReaderFlags = 0L,
            userChapterFlags = 0L,
            stateChapterLastUpdate = now,
            stateChapterNextUpdate = null,
            stateChapterFetchInterval = 0L,
            stateCoverLastModified = null,
            stateInitialized = true,
            updateTitle = true,
            updateCover = false,
            updateDetails = true,
            mapper = MangaMapper::mapManga,
        ).awaitAsOne().id
    }

    private suspend fun insertChapter(
        database: Database,
        mangaId: Long,
        url: String,
        chapterNumber: Double,
        scanlator: String? = null,
    ): Long {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000L)
        return database.chapterQueries.insertReturningId(
            mangaId = mangaId,
            remoteUrl = url,
            remoteName = "Ch $chapterNumber ($url)",
            remoteScanlator = scanlator,
            remoteChapterNumber = chapterNumber,
            remoteDateUpload = now,
            remoteOrder = 0L,
            remoteMemo = JsonObject(emptyMap()),
            userRead = false,
            userBookmark = false,
            userLastPageRead = 0,
            stateDateFetch = now,
        ).awaitAsOne()
    }

    @Test
    fun `getChapterSummaryByMangaId returns zero and null for zero chapters`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val repository = ChapterRepositoryImpl(database)
            val mangaId = insertManga(database, url = "/manga/empty", title = "Empty Manga")

            repository.getChapterSummaryByMangaId(mangaId) shouldBe ChapterSummary(
                chapterCount = 0L,
                latestChapterNumber = null,
            )
        }
    }

    @Test
    fun `getChapterSummaryByMangaId counts logical chapters across multiple sources`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val repository = ChapterRepositoryImpl(database)
            val mangaId = insertManga(database, url = "/manga/multi", title = "Multi Source")

            insertChapter(database, mangaId, url = "/ch1", chapterNumber = 1.0, scanlator = "Group A")
            repeat(5) { idx ->
                insertChapter(
                    database = database,
                    mangaId = mangaId,
                    url = "/ch2-src-$idx",
                    chapterNumber = 2.0,
                    scanlator = "Group $idx",
                )
            }

            repository.getChapterSummaryByMangaId(mangaId) shouldBe ChapterSummary(
                chapterCount = 2L,
                latestChapterNumber = 2.0,
            )
        }
    }

    @Test
    fun `getChapterSummaryByMangaId excludes excluded scanlators before counting`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val repository = ChapterRepositoryImpl(database)
            val mangaId = insertManga(database, url = "/manga/excluded", title = "Excluded Scanlator")

            insertChapter(database, mangaId, url = "/ch1-a", chapterNumber = 1.0, scanlator = "Group A")
            insertChapter(database, mangaId, url = "/ch2-a", chapterNumber = 2.0, scanlator = "Group A")
            insertChapter(database, mangaId, url = "/ch2-b", chapterNumber = 2.0, scanlator = "Group B")
            insertChapter(database, mangaId, url = "/ch3-b", chapterNumber = 3.0, scanlator = "Group B")

            database.excluded_scanlatorQueries.insert(mangaId, "Group B")

            repository.getChapterSummaryByMangaId(mangaId) shouldBe ChapterSummary(
                chapterCount = 2L,
                latestChapterNumber = 2.0,
            )
        }
    }

    @Test
    fun `getChapterSummaryByMangaId keeps non-positive chapter numbers separate per row`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val repository = ChapterRepositoryImpl(database)
            val mangaId = insertManga(database, url = "/manga/non-positive", title = "Non Positive")

            insertChapter(database, mangaId, url = "/neg-1", chapterNumber = -1.0)
            insertChapter(database, mangaId, url = "/neg-2", chapterNumber = -1.0)
            insertChapter(database, mangaId, url = "/zero-1", chapterNumber = 0.0)
            insertChapter(database, mangaId, url = "/zero-2", chapterNumber = 0.0)

            repository.getChapterSummaryByMangaId(mangaId) shouldBe ChapterSummary(
                chapterCount = 4L,
                latestChapterNumber = 0.0,
            )
        }
    }

    @Test
    fun `getDuplicateLibraryManga returns logical non-excluded chapter count per candidate`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val targetId = insertManga(
                database = database,
                sourceId = 1L,
                url = "/target",
                title = "Target Title",
                favoriteAt = null,
            )
            val dupMultiSourceId = insertManga(
                database = database,
                sourceId = 2L,
                url = "/dup-1",
                title = "Target Title",
            )
            val dupWithExcludedId = insertManga(
                database = database,
                sourceId = 3L,
                url = "/dup-2",
                title = "Target Title",
            )
            val dupEmptyId = insertManga(
                database = database,
                sourceId = 4L,
                url = "/dup-empty",
                title = "Target Title",
            )

            repeat(5) { idx ->
                insertChapter(
                    database = database,
                    mangaId = dupMultiSourceId,
                    url = "/dup1-ch2-$idx",
                    chapterNumber = 2.0,
                    scanlator = "Scanlator $idx",
                )
            }

            insertChapter(database, dupWithExcludedId, url = "/dup2-ch1", chapterNumber = 1.0, scanlator = "Keep")
            repeat(5) { idx ->
                insertChapter(
                    database = database,
                    mangaId = dupWithExcludedId,
                    url = "/dup2-ch2-$idx",
                    chapterNumber = 2.0,
                    scanlator = if (idx == 0) "Keep" else "Drop",
                )
            }
            insertChapter(database, dupWithExcludedId, url = "/dup2-ch3", chapterNumber = 3.0, scanlator = "Drop")
            database.excluded_scanlatorQueries.insert(dupWithExcludedId, "Drop")

            val duplicates = database.mangaQueries
                .getDuplicateLibraryManga(targetId, "Target Title", MangaMapper::mapMangaWithChapterCount)
                .awaitAsList()
                .associate { it.manga.id to it.chapterCount }

            duplicates.keys shouldHaveSize 3
            duplicates[dupMultiSourceId] shouldBe 1L
            duplicates[dupWithExcludedId] shouldBe 2L
            duplicates[dupEmptyId] shouldBe 0L
        }
    }

    @Test
    fun `getChapterSummaryByMangaId keeps null scanlator chapters when excluded scanlators exist`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val repository = ChapterRepositoryImpl(database)
            val mangaId = insertManga(database, url = "/manga/null-scanlator", title = "Null Scanlator")

            insertChapter(database, mangaId, url = "/ch1-null", chapterNumber = 1.0, scanlator = null)
            insertChapter(database, mangaId, url = "/ch2-excluded", chapterNumber = 2.0, scanlator = "Excluded")
            database.excluded_scanlatorQueries.insert(mangaId, "Excluded")

            repository.getChapterSummaryByMangaId(mangaId) shouldBe ChapterSummary(
                chapterCount = 1L,
                latestChapterNumber = 1.0,
            )
        }
    }

    @Test
    fun `getDuplicateLibraryManga matches via track_dupes with logical chapter count`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val targetId = insertManga(
                database = database,
                sourceId = 1L,
                url = "/target",
                title = "Target Title",
                favoriteAt = null,
            )
            val trackDupId = insertManga(
                database = database,
                sourceId = 2L,
                url = "/track-dup",
                title = "Unrelated Track Match",
            )
            val unrelatedId = insertManga(
                database = database,
                sourceId = 3L,
                url = "/unrelated",
                title = "Another Unrelated",
            )

            val now = Instant.fromEpochMilliseconds(1_700_000_000_000L)
            listOf(targetId, trackDupId).forEach { mangaId ->
                database.manga_trackQueries.upsert(
                    mangaId = mangaId,
                    trackerId = 1L,
                    remoteId = 42L,
                    remoteUrl = "https://tracker.example/42",
                    libraryId = null,
                    title = "Tracked Title",
                    lastChapterRead = 0.0,
                    totalChapters = 0L,
                    status = 0L,
                    score = 0.0,
                    startDate = now,
                    finishDate = null,
                    private = false,
                )
            }
            insertChapter(database, unrelatedId, url = "/unrelated-ch1", chapterNumber = 1.0, scanlator = "A")

            repeat(3) { idx ->
                insertChapter(
                    database = database,
                    mangaId = trackDupId,
                    url = "/track-dup-ch1-$idx",
                    chapterNumber = 1.0,
                    scanlator = "Group $idx",
                )
            }
            insertChapter(database, trackDupId, url = "/track-dup-ch2-drop", chapterNumber = 2.0, scanlator = "Drop")
            insertChapter(database, trackDupId, url = "/track-dup-ch3-null", chapterNumber = 3.0, scanlator = null)
            database.excluded_scanlatorQueries.insert(trackDupId, "Drop")

            val duplicates = database.mangaQueries
                .getDuplicateLibraryManga(targetId, "Target Title", MangaMapper::mapMangaWithChapterCount)
                .awaitAsList()
                .associate { it.manga.id to it.chapterCount }

            duplicates.keys shouldBe setOf(trackDupId)
            duplicates[trackDupId] shouldBe 2L
        }
    }
}
