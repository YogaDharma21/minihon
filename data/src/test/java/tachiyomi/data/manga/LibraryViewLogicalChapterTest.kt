package tachiyomi.data.manga

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tachiyomi.data.Database
import tachiyomi.data.DatabaseBindings
import java.nio.file.Path
import java.util.Properties
import kotlin.time.Instant

class LibraryViewLogicalChapterTest {

    private fun createInMemoryDriver(): SqlDriver {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        Database.Schema.synchronous().create(driver)
        return driver
    }

    private suspend fun insertLibraryManga(database: Database, id: Long = 1L, url: String = "/manga/$id"): Long {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000L)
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
            userFavoriteAt = now,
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
        read: Boolean = false,
        bookmark: Boolean = false,
        dateUpload: Instant? = Instant.fromEpochMilliseconds(1_700_000_000_000L),
        dateFetch: Instant = Instant.fromEpochMilliseconds(1_700_000_000_000L),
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
            userLastPageRead = 0,
            stateDateFetch = dateFetch,
        ).awaitAsOne()
    }

    @Test
    fun `five sources on chapter 2 count as one logical chapter`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val mangaId = insertLibraryManga(database)

            repeat(5) { idx ->
                insertChapter(
                    database = database,
                    mangaId = mangaId,
                    url = "/ch2-src-$idx",
                    chapterNumber = 2.0,
                    scanlator = "Scanlator $idx",
                )
            }

            val rows = database.libraryViewQueries.library(MangaMapper::mapLibraryManga).awaitAsList()
            rows shouldHaveSize 1
            rows[0].totalChapters shouldBe 1L
            rows[0].readCount shouldBe 0L
            rows[0].unreadCount shouldBe 1L
        }
    }

    @Test
    fun `reading one source of chapter 2 keeps logical chapter read after adding unread source`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val mangaId = insertLibraryManga(database)

            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-a",
                chapterNumber = 2.0,
                scanlator = "Group A",
                read = true,
            )

            val beforeSecondInsert = database.libraryViewQueries.library(MangaMapper::mapLibraryManga).awaitAsList()
            beforeSecondInsert shouldHaveSize 1
            beforeSecondInsert[0].totalChapters shouldBe 1L
            beforeSecondInsert[0].readCount shouldBe 1L
            beforeSecondInsert[0].unreadCount shouldBe 0L

            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-b",
                chapterNumber = 2.0,
                scanlator = "Group B",
                read = false,
            )

            val afterSecondInsert = database.libraryViewQueries.library(MangaMapper::mapLibraryManga).awaitAsList()
            afterSecondInsert shouldHaveSize 1
            afterSecondInsert[0].totalChapters shouldBe 1L
            afterSecondInsert[0].readCount shouldBe 1L
            afterSecondInsert[0].unreadCount shouldBe 0L
        }
    }

    @Test
    fun `excluded scanlators are filtered before logical grouping`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val mangaId = insertLibraryManga(database)

            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-read",
                chapterNumber = 2.0,
                scanlator = "Group A",
                read = true,
            )
            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-unread",
                chapterNumber = 2.0,
                scanlator = "Group B",
                read = false,
            )

            database.excluded_scanlatorQueries.insert(mangaId, "Group A")
            val excludingRead = database.libraryViewQueries.library(MangaMapper::mapLibraryManga).awaitAsList()
            excludingRead shouldHaveSize 1
            excludingRead[0].totalChapters shouldBe 1L
            excludingRead[0].readCount shouldBe 0L
            excludingRead[0].unreadCount shouldBe 1L

            database.excluded_scanlatorQueries.remove(mangaId, listOf("Group A"))
            database.excluded_scanlatorQueries.insert(mangaId, "Group B")
            val excludingUnread = database.libraryViewQueries.library(MangaMapper::mapLibraryManga).awaitAsList()
            excludingUnread shouldHaveSize 1
            excludingUnread[0].totalChapters shouldBe 1L
            excludingUnread[0].readCount shouldBe 1L
            excludingUnread[0].unreadCount shouldBe 0L
        }
    }

    @Test
    fun `non-positive chapter numbers remain separate per row`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val mangaId = insertLibraryManga(database)

            insertChapter(database, mangaId, url = "/neg-1", chapterNumber = -1.0)
            insertChapter(database, mangaId, url = "/neg-2", chapterNumber = -1.0)
            insertChapter(database, mangaId, url = "/zero-1", chapterNumber = 0.0)
            insertChapter(database, mangaId, url = "/zero-2", chapterNumber = 0.0)

            val rows = database.libraryViewQueries.library(MangaMapper::mapLibraryManga).awaitAsList()
            rows shouldHaveSize 1
            rows[0].totalChapters shouldBe 4L
            rows[0].unreadCount shouldBe 4L
        }
    }

    @Test
    fun `null scanlator chapters are not dropped when manga has excluded scanlators`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val mangaId = insertLibraryManga(database)

            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch1-null",
                chapterNumber = 1.0,
                scanlator = null,
                read = true,
                bookmark = true,
            )
            insertChapter(
                database = database,
                mangaId = mangaId,
                url = "/ch2-excluded",
                chapterNumber = 2.0,
                scanlator = "Excluded",
                read = false,
            )
            database.excluded_scanlatorQueries.insert(mangaId, "Excluded")

            val rows = database.libraryViewQueries.library(MangaMapper::mapLibraryManga).awaitAsList()
            rows shouldHaveSize 1
            rows[0].totalChapters shouldBe 1L
            rows[0].readCount shouldBe 1L
            rows[0].unreadCount shouldBe 0L
            rows[0].bookmarkCount shouldBe 1L
        }
    }

    @Test
    fun `zero-chapter and all-excluded favorite manga return zero counts in libraryView`() = runTest {
        createInMemoryDriver().use { driver ->
            val database = DatabaseBindings.providesDatabase(driver)
            val emptyMangaId = insertLibraryManga(database, id = 1L, url = "/manga/empty")
            val allExcludedMangaId = insertLibraryManga(database, id = 2L, url = "/manga/all-excluded")

            insertChapter(
                database = database,
                mangaId = allExcludedMangaId,
                url = "/ch1-excluded",
                chapterNumber = 1.0,
                scanlator = "Excluded",
                read = true,
                bookmark = true,
            )
            database.excluded_scanlatorQueries.insert(allExcludedMangaId, "Excluded")

            val byId = database.libraryViewQueries.library(MangaMapper::mapLibraryManga)
                .awaitAsList()
                .associateBy { it.manga.id }

            byId.keys shouldBe setOf(emptyMangaId, allExcludedMangaId)
            listOf(emptyMangaId, allExcludedMangaId).forEach { id ->
                val row = byId.getValue(id)
                row.totalChapters shouldBe 0L
                row.readCount shouldBe 0L
                row.unreadCount shouldBe 0L
                row.bookmarkCount shouldBe 0L
            }
        }
    }

    @Test
    fun `migrating from version 20 to 21 updates libraryView`(@TempDir tempDir: Path) = runTest {
        val dbFile = tempDir.resolve("migration_20_to_21.db").toFile()
        val url = "jdbc:sqlite:${dbFile.absolutePath}"
        val properties = Properties().apply { put("foreign_keys", "true") }

        JdbcSqliteDriver(url = url, properties = properties).use { v20Driver ->
            Database.Schema.synchronous().create(v20Driver)
            v20Driver.execute(null, "DROP VIEW libraryView", 0)
            v20Driver.execute(
                null,
                """
                CREATE VIEW libraryView AS
                SELECT
                    M.*,
                    coalesce(C.total, 0) AS totalCount,
                    coalesce(C.readCount, 0) AS readCount,
                    C.latestUpload AS latestUpload,
                    C.fetchedAt AS chapterFetchedAt,
                    CASE WHEN EXISTS (SELECT 0 FROM excluded_scanlator WHERE excluded_scanlator.manga_id = M.id)
                    THEN (
                        SELECT max(history.read_at)
                        FROM history
                        JOIN chapter
                        ON chapter.id = history.chapter_id
                        WHERE history.manga_id = M.id
                        AND NOT EXISTS (
                            SELECT 0 FROM excluded_scanlator
                            WHERE excluded_scanlator.manga_id = M.id
                            AND excluded_scanlator.scanlator = chapter.remote_scanlator
                        )
                    )
                    ELSE (SELECT max(history.read_at) FROM history WHERE history.manga_id = M.id)
                    END AS lastRead,
                    coalesce(C.bookmarkCount, 0) AS bookmarkCount,
                    coalesce(MC.categories, '0') AS categories
                FROM manga M
                LEFT JOIN (
                    SELECT
                        chapter.manga_id,
                        count(*) AS total,
                        sum(user_read) AS readCount,
                        max(chapter.remote_date_upload) AS latestUpload,
                        max(chapter.state_date_fetch) AS fetchedAt,
                        sum(chapter.user_bookmark) AS bookmarkCount
                    FROM chapter
                    LEFT JOIN excluded_scanlator
                    ON chapter.manga_id = excluded_scanlator.manga_id
                    AND chapter.remote_scanlator = excluded_scanlator.scanlator
                    WHERE excluded_scanlator.scanlator IS NULL
                    AND chapter.manga_id IN (SELECT id FROM manga WHERE user_favorite_at IS NOT NULL)
                    GROUP BY chapter.manga_id
                ) AS C
                ON M.id = C.manga_id
                LEFT JOIN (
                    SELECT manga_id, group_concat(category_id) AS categories
                    FROM manga_category
                    WHERE manga_id IN (SELECT id FROM manga WHERE user_favorite_at IS NOT NULL)
                    GROUP BY manga_id
                ) AS MC
                ON MC.manga_id = M.id
                WHERE M.user_favorite_at IS NOT NULL
                """.trimIndent(),
                0,
            )
            v20Driver.execute(null, "PRAGMA user_version = 20", 0)

            val v20Db = DatabaseBindings.providesDatabase(v20Driver)
            val mangaId = insertLibraryManga(v20Db)
            insertChapter(v20Db, mangaId, url = "/ch5-a", chapterNumber = 5.0, scanlator = "A", read = true)
            insertChapter(v20Db, mangaId, url = "/ch5-b", chapterNumber = 5.0, scanlator = "B", read = false)

            val beforeMigration = v20Db.libraryViewQueries.library(MangaMapper::mapLibraryManga).awaitAsList()
            beforeMigration shouldHaveSize 1
            beforeMigration[0].totalChapters shouldBe 2L
            beforeMigration[0].readCount shouldBe 1L
        }

        JdbcSqliteDriver(url = url, properties = properties).use { v21Driver ->
            val currentVersion = v21Driver.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version",
                mapper = { cursor ->
                    cursor.next()
                    QueryResult.Value(cursor.getLong(0)!!)
                },
                parameters = 0,
            ).value
            currentVersion shouldBe 20L

            Database.Schema.version shouldBe 21L
            Database.Schema.synchronous().migrate(v21Driver, currentVersion, Database.Schema.version)
            v21Driver.execute(null, "PRAGMA user_version = ${Database.Schema.version}", 0)

            val v21Db = DatabaseBindings.providesDatabase(v21Driver)
            val afterMigration = v21Db.libraryViewQueries.library(MangaMapper::mapLibraryManga).awaitAsList()
            afterMigration shouldHaveSize 1
            afterMigration[0].totalChapters shouldBe 1L
            afterMigration[0].readCount shouldBe 1L
            afterMigration[0].unreadCount shouldBe 0L
        }
    }
}
