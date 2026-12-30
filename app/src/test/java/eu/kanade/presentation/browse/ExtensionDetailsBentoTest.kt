package eu.kanade.presentation.browse

import androidx.preference.PreferenceScreen
import eu.kanade.domain.extension.interactor.ExtensionSourceItem
import eu.kanade.presentation.browse.components.BentoFilterChip
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.source.online.HttpSource
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import mihon.domain.extension.model.ContentWarning
import mihon.domain.extension.model.ExtensionStore
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Settings
import org.junit.jupiter.api.Test

class ExtensionDetailsBentoTest {

    private open class FakeHttpSource(
        override val id: Long,
        override val name: String,
        override val lang: String,
        override val baseUrl: String,
        private val homeUrl: String = baseUrl,
        override val supportsLatest: Boolean = true,
    ) : HttpSource() {
        override fun getHomeUrl(): String = homeUrl
    }

    private class FakeConfigurableHttpSource(
        id: Long,
        name: String,
        lang: String,
        baseUrl: String,
        homeUrl: String = baseUrl,
    ) : FakeHttpSource(id, name, lang, baseUrl, homeUrl), ConfigurableSource {
        override fun setupPreferenceScreen(screen: PreferenceScreen) = Unit
    }

    private class FakeThrowingHomeHttpSource(
        id: Long,
        name: String,
        lang: String,
        baseUrl: String,
    ) : FakeHttpSource(id, name, lang, baseUrl) {
        override fun getHomeUrl(): String = error("boom")
    }

    private class FakePlainSource(
        override val id: Long,
        override val name: String,
        override val lang: String,
        override val supportsLatest: Boolean = false,
    ) : Source {
        override suspend fun getPopularManga(page: Int): MangasPage = throw UnsupportedOperationException()
        override suspend fun getLatestUpdates(page: Int): MangasPage = throw UnsupportedOperationException()
        override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage =
            throw UnsupportedOperationException()

        override suspend fun getMangaUpdate(
            manga: SManga,
            chapters: List<SChapter>,
            fetchDetails: Boolean,
            fetchChapters: Boolean,
        ): SMangaUpdate = throw UnsupportedOperationException()

        override suspend fun getPageList(chapter: SChapter): List<Page> = throw UnsupportedOperationException()
    }

    @Test
    fun `extractCookieDomains strips www, deduplicates, and ignores blank or invalid urls`() {
        extractCookieDomains(emptyList()).shouldBeEmpty()

        extractCookieDomains(
            listOf(
                "",
                "   ",
                "not-a-url",
                "https://www.mangadex.org/titles",
                "https://mangadex.org",
                "https://api.mangadex.org:8443/manga",
                "http://www.example.com/",
            ),
        ) shouldContainExactly listOf(
            "mangadex.org",
            "api.mangadex.org",
            "example.com",
        )
    }

    @Test
    fun `formatCoverageCount formats enabled over total`() {
        formatCoverageCount(0, 0) shouldBe "0 / 0"
        formatCoverageCount(2, 5) shouldBe "2 / 5"
        formatCoverageCount(4, 4) shouldBe "4 / 4"
    }

    @Test
    fun `buildExtensionSourceFilterChips builds expected chips and omits zero optional chips`() {
        buildExtensionSourceFilterChips(
            totalCount = 6,
            enabledCount = 4,
            configurableCount = 2,
        ) shouldContainExactly listOf(
            BentoFilterChip(
                id = EXTENSION_SOURCE_FILTER_ALL,
                label = "All (6)",
                count = 6,
                leadingIcon = MaterialSymbols.Rounded.DoneAll,
            ),
            BentoFilterChip(
                id = EXTENSION_SOURCE_FILTER_ACTIVE,
                label = "Active (4)",
                count = 4,
                leadingIcon = MaterialSymbols.Rounded.Check,
            ),
            BentoFilterChip(
                id = EXTENSION_SOURCE_FILTER_SETTINGS,
                label = "Settings (2)",
                count = 2,
                leadingIcon = MaterialSymbols.Rounded.Settings,
            ),
        )

        buildExtensionSourceFilterChips(
            totalCount = 3,
            enabledCount = 0,
            configurableCount = 1,
        ) shouldContainExactly listOf(
            BentoFilterChip(
                id = EXTENSION_SOURCE_FILTER_ALL,
                label = "All (3)",
                count = 3,
                leadingIcon = MaterialSymbols.Rounded.DoneAll,
            ),
            BentoFilterChip(
                id = EXTENSION_SOURCE_FILTER_SETTINGS,
                label = "Settings (1)",
                count = 1,
                leadingIcon = MaterialSymbols.Rounded.Settings,
            ),
        )

        buildExtensionSourceFilterChips(
            totalCount = 0,
            enabledCount = 0,
            configurableCount = 0,
        ) shouldContainExactly listOf(
            BentoFilterChip(
                id = EXTENSION_SOURCE_FILTER_ALL,
                label = "All (0)",
                count = 0,
                leadingIcon = MaterialSymbols.Rounded.DoneAll,
            ),
        )
    }

    @Test
    fun `filterExtensionSources handles empty list and chip filters`() {
        filterExtensionSources(
            sources = emptyList(),
            filterId = EXTENSION_SOURCE_FILTER_ALL,
            query = "",
            labelProvider = { it.source.name },
        ).shouldBeEmpty()

        val s1 = ExtensionSourceItem(
            source = FakeConfigurableHttpSource(1L, "MangaDex", "en", "https://mangadex.org"),
            enabled = true,
            labelAsName = true,
        )
        val s2 = ExtensionSourceItem(
            source = FakeHttpSource(2L, "JumpPlus", "ja", "https://shonenjumpplus.com"),
            enabled = false,
            labelAsName = true,
        )
        val s3 = ExtensionSourceItem(
            source = FakePlainSource(3L, "LocalBridge", "all"),
            enabled = true,
            labelAsName = false,
        )
        val all = listOf(s1, s2, s3)

        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_ALL,
            "   ",
        ) { it.source.name } shouldContainExactly all
        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_ACTIVE,
            "",
        ) { it.source.name } shouldContainExactly listOf(s1, s3)
        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_SETTINGS,
            "",
        ) { it.source.name } shouldContainExactly listOf(s1)
        filterExtensionSources(all, "unknown", "") { it.source.name }.shouldBeEmpty()
    }

    @Test
    fun `filterExtensionSources matches name, label, lang, and host case-insensitively`() {
        val s1 = ExtensionSourceItem(
            source = FakeConfigurableHttpSource(
                id = 1L,
                name = "MangaDex",
                lang = "en",
                baseUrl = "https://api.mangadex.org",
                homeUrl = "https://www.mangadex.org",
            ),
            enabled = true,
            labelAsName = true,
        )
        val s2 = ExtensionSourceItem(
            source = FakeHttpSource(
                id = 2L,
                name = "JumpPlus",
                lang = "ja",
                baseUrl = "https://shonenjumpplus.com",
            ),
            enabled = false,
            labelAsName = false,
        )
        val s3 = ExtensionSourceItem(
            source = FakePlainSource(
                id = 3L,
                name = "OfflineArchive",
                lang = "es",
            ),
            enabled = true,
            labelAsName = true,
        )
        val all = listOf(s1, s2, s3)
        val labels: (ExtensionSourceItem) -> String = { item ->
            when {
                item.labelAsName -> item.source.name
                item.source.lang == "ja" -> "Japanese"
                else -> item.source.lang
            }
        }

        // Matches source.name
        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_ALL,
            "dex",
            labels,
        ) shouldContainExactly listOf(s1)
        // Matches source.lang
        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_ALL,
            "JA",
            labels,
        ) shouldContainExactly listOf(s2)
        // Matches labelProvider output
        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_ALL,
            "japanese",
            labels,
        ) shouldContainExactly listOf(s2)
        // Matches baseUrl host
        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_ALL,
            "api.mangadex.org",
            labels,
        ) shouldContainExactly listOf(s1)
        // Matches homeUrl host
        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_ALL,
            "mangadex.org",
            labels,
        ) shouldContainExactly listOf(s1)
        // Combines chip filter and query
        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_ACTIVE,
            "shonenjumpplus",
            labels,
        ).shouldBeEmpty()
        filterExtensionSources(
            all,
            EXTENSION_SOURCE_FILTER_ACTIVE,
            "archive",
            labels,
        ) shouldContainExactly listOf(s3)
        // Non-HttpSource non-matching query returns empty
        filterExtensionSources(
            listOf(s3),
            EXTENSION_SOURCE_FILTER_ALL,
            "example.com",
            labels,
        ).shouldBeEmpty()
    }

    @Test
    fun `filterExtensionSources falls back safely when getHomeUrl throws`() {
        val throwingSource = ExtensionSourceItem(
            source = FakeThrowingHomeHttpSource(
                id = 10L,
                name = "BrokenHome",
                lang = "en",
                baseUrl = "https://fallback.example.org",
            ),
            enabled = true,
            labelAsName = true,
        )

        filterExtensionSources(
            sources = listOf(throwingSource),
            filterId = EXTENSION_SOURCE_FILTER_ALL,
            query = "fallback.example.org",
            labelProvider = { it.source.name },
        ) shouldContainExactly listOf(throwingSource)

        filterExtensionSources(
            sources = listOf(throwingSource),
            filterId = EXTENSION_SOURCE_FILTER_ALL,
            query = "missing-host",
            labelProvider = { it.source.name },
        ).shouldBeEmpty()
    }

    @Test
    fun `resolveExtensionAdvisoryTone maps ContentWarning variants`() {
        resolveExtensionAdvisoryTone(ContentWarning.SAFE) shouldBe ExtensionAdvisoryTone.SAFE
        resolveExtensionAdvisoryTone(ContentWarning.MIXED) shouldBe ExtensionAdvisoryTone.MIXED
        resolveExtensionAdvisoryTone(ContentWarning.NSFW) shouldBe ExtensionAdvisoryTone.NSFW
    }

    @Test
    fun `resolveEffectiveSourceFilterId preserves selected id when present and falls back to all`() {
        val fullChips = buildExtensionSourceFilterChips(
            totalCount = 4,
            enabledCount = 2,
            configurableCount = 1,
        )
        resolveEffectiveSourceFilterId(
            fullChips,
            EXTENSION_SOURCE_FILTER_ACTIVE,
        ) shouldBe EXTENSION_SOURCE_FILTER_ACTIVE
        resolveEffectiveSourceFilterId(
            fullChips,
            EXTENSION_SOURCE_FILTER_SETTINGS,
        ) shouldBe EXTENSION_SOURCE_FILTER_SETTINGS

        val withoutActiveChips = buildExtensionSourceFilterChips(
            totalCount = 4,
            enabledCount = 0,
            configurableCount = 1,
        )
        resolveEffectiveSourceFilterId(
            withoutActiveChips,
            EXTENSION_SOURCE_FILTER_ACTIVE,
        ) shouldBe EXTENSION_SOURCE_FILTER_ALL
        resolveEffectiveSourceFilterId(
            withoutActiveChips,
            EXTENSION_SOURCE_FILTER_SETTINGS,
        ) shouldBe EXTENSION_SOURCE_FILTER_SETTINGS
    }

    @Test
    fun `buildExtensionDebugInfo formats loaded extensions with and without store and installed not-loaded`() {
        val store = ExtensionStore(
            indexUrl = "https://repo.example.org/index.min.json",
            name = "Example Repo",
            badgeLabel = "Example",
            signingKey = "abc123",
            contact = ExtensionStore.Contact(
                website = "https://repo.example.org",
                discord = null,
            ),
            isLegacy = false,
            extensionListUrl = null,
        )

        val loadedWithStore = Extension.Loaded(
            name = "MangaDex",
            pkgName = "eu.kanade.tachiyomi.extension.en.mangadex",
            versionName = "1.4.2",
            versionCode = 42L,
            libVersion = 1.4,
            lang = "en",
            contentWarning = ContentWarning.MIXED,
            isShared = true,
            signatures = listOf("sig1"),
            pkgFactory = null,
            sources = emptyList(),
            hasUpdate = true,
            isObsolete = true,
            store = store,
        )

        buildExtensionDebugInfo(loadedWithStore) shouldBe """
            Extension name: MangaDex (lang: en; package: eu.kanade.tachiyomi.extension.en.mangadex)
            Extension version: 1.4.2 (lib: 1.4; version code: 42)
            Content warning: MIXED

            Update available: true
            Orphaned: true
            Shared: true
            Repository: https://repo.example.org/index.min.json
        """.trimIndent()

        val loadedWithoutStore = loadedWithStore.copy(
            contentWarning = ContentWarning.NSFW,
            isShared = false,
            hasUpdate = false,
            isObsolete = false,
            store = null,
        )

        buildExtensionDebugInfo(loadedWithoutStore) shouldBe """
            Extension name: MangaDex (lang: en; package: eu.kanade.tachiyomi.extension.en.mangadex)
            Extension version: 1.4.2 (lib: 1.4; version code: 42)
            Content warning: NSFW

            Update available: false
            Orphaned: false
            Shared: false
        """.trimIndent() + "\n"

        val notLoaded = Extension.NotLoaded(
            name = "PrivateExt",
            pkgName = "eu.kanade.tachiyomi.extension.all.privateext",
            versionName = "1.0.0",
            versionCode = 1L,
            isShared = false,
            contentWarning = ContentWarning.SAFE,
            signatures = emptyList(),
            libVersion = 1.4,
            lang = "all",
            reason = Extension.NotLoaded.Reason.Filtered,
        )

        buildExtensionDebugInfo(notLoaded) shouldBe """
            Extension name: PrivateExt (lang: all; package: eu.kanade.tachiyomi.extension.all.privateext)
            Extension version: 1.0.0 (lib: 1.4; version code: 1)
            Content warning: SAFE
        """.trimIndent()
    }
}
