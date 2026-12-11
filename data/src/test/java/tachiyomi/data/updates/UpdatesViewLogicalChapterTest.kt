package tachiyomi.data.updates

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.data.Database
import tachiyomi.data.DatabaseBindings
import tachiyomi.data.manga.MangaMapper
import java.nio.file.Path
import java.util.Properties
import kotlin.time.Instant

class UpdatesViewLogicalChapterTest {

    private val favoriteAt = Instant.fromEpochMilliseconds(1_700_000_000_000L)
    private val fetchedAfter = Instant.fromEpochMilliseconds(1_700_000_100_000L)
    private val uploadAfter = Instant.fromEpochMilliseconds(1_700_000_050_000L)
    private val epochStart = Instant.fromEpochMilliseconds(0L)

    private fun createInMemoryDriver(): SqlDriver {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        Database.Schema.synchronous().create(driver)
        return driver
    }

    private suspend fun insertLibraryManga(
        database: Database,
        id: Long = 1L,
        url: String = "/manga/$id",
    ): Long {
        return database.mangaQueries.insertNetworkManga(
            sourceId = 1L,
            remoteUrl = url,
            remoteTitle = "Manga $id",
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
            stateChapterLastUpdate = favoriteAt,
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
        read: Boolean = false,
        bookmark: Boolean = false,
        lastPageRead: Int = 0,
        dateUpload: Instant? = uploadAfter,
        dateFetch: Instant = fetchedAfter,
    ): Long {
        return database.chapterQueries.insertReturningId(
            mangaId = mangaId,
            remoteUrl = url,
            remoteName = "Ch $chapterNumber ($url)",
            remoteScanlator = scanlator,
            remoteChapterNumber = chapterNumber,
            remoteDateUpload = dateUpload,
            remoteOrder = 0L,
            remoteMemo = JsonObject(emptyMap()),
            userRead = read,
            userBookmark = bookmark,
            userLastPageRead = lastPageRead,
            stateDateFetch = dateFetch,
        ).awaitAsOne()
    }

    @Test
    fun `read sibling scanlator marks unread update row read even when sibling predates favoriteAt`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val repository = UpdatesRepositoryImpl(database)
            val mangaId = insertLibraryManga(database)

            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-a",
                chapterNumber = 2.0,
                scanlator = "Group A",
                read = true,
                dateFetch = favoriteAt,
            )
            val updateId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-b",
                chapterNumber = 2.0,
                scanlator = "Group B",
                read = false,
                dateFetch = fetchedAfter,
            )

            val allUpdates = repository.subscribeAll(
                after = epochStart,
                limit = 50L,
                unread = null,
                started = null,
                bookmarked = null,
                hideExcludedScanlators = false,
                includedCategories = emptyList(),
                excludedCategories = emptyList(),
            ).first()

            allUpdates shouldHaveSize 1
            allUpdates[0].chapterId shouldBe updateId
            allUpdates[0].read shouldBe true
        }
    }

    @Test
    fun `non-positive chapter numbers remain independent per row`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val repository = UpdatesRepositoryImpl(database)
            val mangaId = insertLibraryManga(database)

            val zeroReadId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/zero-read",
                chapterNumber = 0.0,
                scanlator = "Group A",
                read = true,
            )
            val zeroUnreadId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/zero-unread",
                chapterNumber = 0.0,
                scanlator = "Group B",
                read = false,
            )
            val negReadId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/neg-read",
                chapterNumber = -1.0,
                scanlator = "Group A",
                read = true,
            )
            val negUnreadId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/neg-unread",
                chapterNumber = -1.0,
                scanlator = "Group B",
                read = false,
            )

            val byId = repository.subscribeAll(
                after = epochStart,
                limit = 50L,
                unread = null,
                started = null,
                bookmarked = null,
                hideExcludedScanlators = false,
                includedCategories = emptyList(),
                excludedCategories = emptyList(),
            ).first().associateBy { it.chapterId }

            byId.keys shouldBe setOf(zeroReadId, zeroUnreadId, negReadId, negUnreadId)
            byId.getValue(zeroReadId).read shouldBe true
            byId.getValue(zeroUnreadId).read shouldBe false
            byId.getValue(negReadId).read shouldBe true
            byId.getValue(negUnreadId).read shouldBe false
        }
    }

    @Test
    fun `excluded scanlator read sibling does not mark update read while null scanlator sibling does`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val repository = UpdatesRepositoryImpl(database)
            val mangaId = insertLibraryManga(database)

            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch1-excluded-read",
                chapterNumber = 1.0,
                scanlator = "Excluded",
                read = true,
                dateFetch = favoriteAt,
            )
            val ch1UpdateId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch1-keep",
                chapterNumber = 1.0,
                scanlator = "Keep",
                read = false,
                dateFetch = fetchedAfter,
            )

            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-null-read",
                chapterNumber = 2.0,
                scanlator = null,
                read = true,
                dateFetch = favoriteAt,
            )
            val ch2UpdateId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-keep",
                chapterNumber = 2.0,
                scanlator = "Keep",
                read = false,
                dateFetch = fetchedAfter,
            )

            database.excluded_scanlatorQueries.insert(mangaId, "Excluded")

            val byId = repository.subscribeAll(
                after = epochStart,
                limit = 50L,
                unread = null,
                started = null,
                bookmarked = null,
                hideExcludedScanlators = true,
                includedCategories = emptyList(),
                excludedCategories = emptyList(),
            ).first().associateBy { it.chapterId }

            byId.keys shouldBe setOf(ch1UpdateId, ch2UpdateId)
            byId.getValue(ch1UpdateId).read shouldBe false
            byId.getValue(ch2UpdateId).read shouldBe true
        }
    }

    @Test
    fun `filter and read-status queries reflect logical read state`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val repository = UpdatesRepositoryImpl(database)
            val mangaId = insertLibraryManga(database)

            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch1-a",
                chapterNumber = 1.0,
                scanlator = "Group A",
                read = true,
                dateFetch = favoriteAt,
            )
            val logicallyReadUpdateId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch1-b",
                chapterNumber = 1.0,
                scanlator = "Group B",
                read = false,
                lastPageRead = 4,
                dateFetch = fetchedAfter,
            )
            val excludedUpdateId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-excluded",
                chapterNumber = 2.0,
                scanlator = "Excluded",
                read = false,
                dateFetch = Instant.fromEpochMilliseconds(fetchedAfter.toEpochMilliseconds() + 1_000L),
            )
            val startedUnreadId = insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch3-started",
                chapterNumber = 3.0,
                scanlator = "Group A",
                read = false,
                lastPageRead = 3,
                dateFetch = Instant.fromEpochMilliseconds(fetchedAfter.toEpochMilliseconds() + 2_000L),
            )
            database.excluded_scanlatorQueries.insert(mangaId, "Excluded")

            val unreadOnly = repository.subscribeAll(
                after = epochStart,
                limit = 50L,
                unread = true,
                started = null,
                bookmarked = null,
                hideExcludedScanlators = true,
                includedCategories = emptyList(),
                excludedCategories = emptyList(),
            ).first()
            unreadOnly.map { it.chapterId } shouldBe listOf(startedUnreadId)

            val startedOnly = repository.subscribeAll(
                after = epochStart,
                limit = 50L,
                unread = null,
                started = true,
                bookmarked = null,
                hideExcludedScanlators = true,
                includedCategories = emptyList(),
                excludedCategories = emptyList(),
            ).first()
            startedOnly.map { it.chapterId } shouldBe listOf(startedUnreadId)

            val includingExcluded = repository.subscribeAll(
                after = epochStart,
                limit = 50L,
                unread = true,
                started = null,
                bookmarked = null,
                hideExcludedScanlators = false,
                includedCategories = emptyList(),
                excludedCategories = emptyList(),
            ).first()
            includingExcluded.map { it.chapterId } shouldBe listOf(startedUnreadId, excludedUpdateId)

            val readUpdates = repository.awaitWithRead(read = true, after = epochStart, limit = 50L)
            readUpdates.map { it.chapterId } shouldBe listOf(logicallyReadUpdateId)

            val unreadUpdates = repository.awaitWithRead(read = false, after = epochStart, limit = 50L)
            unreadUpdates.map { it.chapterId } shouldBe listOf(startedUnreadId, excludedUpdateId)
        }
    }

    @Test
    fun `migrating from version 21 to 22 updates updatesView and creates read sibling index`(
        @TempDir tempDir: Path,
    ) = runTest {
        val dbFile = tempDir.resolve("migration_21_to_22.db").toFile()
        val url = "jdbc:sqlite:${dbFile.absolutePath}"
        val properties = Properties().apply { put("foreign_keys", "true") }

        JdbcSqliteDriver(url = url, properties = properties).use { v21Driver ->
            Database.Schema.synchronous().create(v21Driver)
            v21Driver.execute(null, "DROP INDEX IF EXISTS chapter_manga_number_read_index", 0)
            v21Driver.execute(null, "DROP VIEW updatesView", 0)
            v21Driver.execute(
                null,
                """
                CREATE VIEW updatesView AS
                SELECT
                    manga.id AS mangaId,
                    manga.remote_title AS mangaTitle,
                    chapter.id AS chapterId,
                    chapter.remote_name AS chapterName,
                    chapter.remote_scanlator AS scanlator,
                    chapter.remote_url AS chapterUrl,
                    chapter.user_read AS read,
                    chapter.user_bookmark AS bookmark,
                    chapter.user_last_page_read AS lastPageRead,
                    manga.source_id AS sourceId,
                    manga.user_favorite_at IS NOT NULL AS favorite,
                    manga.remote_cover AS thumbnailUrl,
                    manga.state_cover_last_modified AS coverLastModified,
                    chapter.remote_date_upload AS dateUpload,
                    chapter.state_date_fetch AS dateFetch,
                    excluded_scanlator.scanlator AS excludedScanlator
                FROM manga JOIN chapter
                ON manga.id = chapter.manga_id
                LEFT JOIN excluded_scanlator
                ON manga.id = excluded_scanlator.manga_id
                AND chapter.remote_scanlator = excluded_scanlator.scanlator
                WHERE user_favorite_at IS NOT NULL
                AND state_date_fetch > user_favorite_at
                ORDER BY state_date_fetch DESC
                """.trimIndent(),
                0,
            )
            v21Driver.execute(null, "PRAGMA user_version = 21", 0)

            val v21Db = DatabaseBindings.providesDatabase(v21Driver)
            val mangaId = insertLibraryManga(v21Db)
            insertChapter(
                database = v21Db,
                mangaId = mangaId,
                url = "/ch5-a",
                chapterNumber = 5.0,
                scanlator = "A",
                read = true,
                dateFetch = favoriteAt,
            )
            insertChapter(
                database = v21Db,
                mangaId = mangaId,
                url = "/ch5-b",
                chapterNumber = 5.0,
                scanlator = "B",
                read = false,
                dateFetch = fetchedAfter,
            )

            val beforeMigration = v21Db.updatesViewQueries.getReadUpdates(epochStart, 50L).awaitAsList()
            beforeMigration.shouldBeEmpty()
        }

        JdbcSqliteDriver(url = url, properties = properties).use { v22Driver ->
            val currentVersion = v22Driver.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version",
                mapper = { cursor ->
                    cursor.next()
                    QueryResult.Value(cursor.getLong(0)!!)
                },
                parameters = 0,
            ).value
            currentVersion shouldBe 21L

            Database.Schema.version shouldBe 22L
            Database.Schema.synchronous().migrate(v22Driver, currentVersion, Database.Schema.version)
            v22Driver.execute(null, "PRAGMA user_version = ${Database.Schema.version}", 0)

            val indexExists = v22Driver.executeQuery(
                identifier = null,
                sql = """
                    SELECT count(*) FROM sqlite_master
                    WHERE type = 'index' AND name = 'chapter_manga_number_read_index'
                """.trimIndent(),
                mapper = { cursor ->
                    cursor.next()
                    QueryResult.Value(cursor.getLong(0) == 1L)
                },
                parameters = 0,
            ).value
            indexExists shouldBe true

            val v22Db = DatabaseBindings.providesDatabase(v22Driver)
            val afterMigration = v22Db.updatesViewQueries.getReadUpdates(epochStart, 50L).awaitAsList()
            afterMigration shouldHaveSize 1
            afterMigration[0].read shouldBe true
        }
    }
}
