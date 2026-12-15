package eu.kanade.presentation.browse

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.source.model.Source

class SourcesFilterHelpersTest {

    private fun createSource(
        id: Long,
        lang: String,
        name: String,
    ): Source = Source(
        id = id,
        lang = lang,
        name = name,
        supportsLatest = true,
        isStub = false,
    )

    private fun languageLabel(lang: String): String = when (lang) {
        "all" -> "Multi"
        "en" -> "English"
        "es" -> "Español"
        "es-419" -> "Español (Latinoamérica)"
        "ja" -> "日本語"
        else -> lang
    }

    @Test
    fun `countVisibleSources counts only enabled sources inside enabled languages`() {
        val en1 = createSource(1L, "en", "Atsumaru")
        val en2 = createSource(2L, "en", "MangaFire")
        val en3 = createSource(3L, "en", "ComicK")
        val es1 = createSource(4L, "es", "TuMangaOnline")
        val ja1 = createSource(5L, "ja", "Rawkuma")

        val items = linkedMapOf(
            "en" to listOf(en1, en2, en3),
            "es" to listOf(es1),
            "ja" to listOf(ja1),
        )

        countVisibleSources(
            items = items,
            enabledLanguages = setOf("en"),
            disabledSources = setOf("3", "5"),
        ) shouldBe 2

        countVisibleSources(
            items = items,
            enabledLanguages = setOf("en", "es"),
            disabledSources = emptySet(),
        ) shouldBe 4

        countVisibleSources(
            items = items,
            enabledLanguages = emptySet(),
            disabledSources = emptySet(),
        ) shouldBe 0

        countVisibleSources(
            items = emptyMap(),
            enabledLanguages = setOf("en"),
            disabledSources = emptySet(),
        ) shouldBe 0
    }

    @Test
    fun `buildSourcesFilterResult partitions active and inactive groups and computes counts`() {
        val en1 = createSource(1L, "en", "Atsumaru")
        val en2 = createSource(2L, "en", "MangaFire")
        val en3 = createSource(3L, "en", "ComicK")
        val all1 = createSource(4L, "all", "MangaDex")
        val es1 = createSource(5L, "es", "TuMangaOnline")
        val ja1 = createSource(6L, "ja", "Rawkuma")

        val items = linkedMapOf(
            "en" to listOf(en1, en2, en3),
            "all" to listOf(all1),
            "es" to listOf(es1),
            "ja" to listOf(ja1),
        )

        val result = buildSourcesFilterResult(
            items = items,
            enabledLanguages = setOf("en", "fr"),
            disabledSources = setOf("3"),
            selectedChip = SourcesFilterChip.All,
            query = "",
            languageNameProvider = ::languageLabel,
        )

        result.visibleSourcesCount shouldBe 2
        result.totalLanguagesCount shouldBe 4
        result.enabledLanguagesCount shouldBe 1
        result.disabledLanguagesCount shouldBe 3
        result.isEmpty shouldBe false

        result.activeGroups.map { it.language } shouldContainExactly listOf("en")
        result.activeGroups.single().let { enGroup ->
            enGroup.displayName shouldBe "English"
            enGroup.enabledSourceCount shouldBe 2
            enGroup.totalSourceCount shouldBe 3
            enGroup.allSources shouldContainExactly listOf(en1, en2, en3)
            enGroup.visibleSources shouldContainExactly listOf(en1, en2, en3)
        }
        result.inactiveGroups.map { it.language } shouldContainExactly listOf("all", "es", "ja")
    }

    @Test
    fun `buildSourcesFilterResult filters cleanly by chip selection`() {
        val en1 = createSource(1L, "en", "Atsumaru")
        val es1 = createSource(2L, "es", "TuMangaOnline")
        val items = linkedMapOf(
            "en" to listOf(en1),
            "es" to listOf(es1),
        )

        val enabledOnly = buildSourcesFilterResult(
            items = items,
            enabledLanguages = setOf("en"),
            disabledSources = emptySet(),
            selectedChip = SourcesFilterChip.Enabled,
            query = "",
            languageNameProvider = ::languageLabel,
        )
        enabledOnly.activeGroups.map { it.language } shouldContainExactly listOf("en")
        enabledOnly.inactiveGroups.shouldBeEmpty()
        enabledOnly.totalLanguagesCount shouldBe 2
        enabledOnly.enabledLanguagesCount shouldBe 1
        enabledOnly.disabledLanguagesCount shouldBe 1

        val disabledOnly = buildSourcesFilterResult(
            items = items,
            enabledLanguages = setOf("en"),
            disabledSources = emptySet(),
            selectedChip = SourcesFilterChip.Disabled,
            query = "",
            languageNameProvider = ::languageLabel,
        )
        disabledOnly.activeGroups.shouldBeEmpty()
        disabledOnly.inactiveGroups.map { it.language } shouldContainExactly listOf("es")
    }

    @Test
    fun `buildSourcesFilterResult filters by language name, language code, iso short code, and source name`() {
        val en1 = createSource(1L, "en", "Atsumaru")
        val en2 = createSource(2L, "en", "MangaFire")
        val en3 = createSource(3L, "en", "ComicK")
        val all1 = createSource(4L, "all", "MangaDex")
        val es419 = createSource(5L, "es-419", "LectorManga")

        val items = linkedMapOf(
            "en" to listOf(en1, en2, en3),
            "all" to listOf(all1),
            "es-419" to listOf(es419),
        )

        // Matching language name keeps all child sources visible in the active card.
        val byLangName = buildSourcesFilterResult(
            items = items,
            enabledLanguages = setOf("en"),
            disabledSources = setOf("3"),
            selectedChip = SourcesFilterChip.All,
            query = "  eng ",
            languageNameProvider = ::languageLabel,
        )
        byLangName.activeGroups.single().visibleSources shouldContainExactly listOf(en1, en2, en3)
        byLangName.inactiveGroups.shouldBeEmpty()

        // Matching source name narrows child sources while keeping full group coverage totals.
        val bySourceName = buildSourcesFilterResult(
            items = items,
            enabledLanguages = setOf("en"),
            disabledSources = setOf("3"),
            selectedChip = SourcesFilterChip.All,
            query = "manga",
            languageNameProvider = ::languageLabel,
        )
        bySourceName.activeGroups.single().let { enGroup ->
            enGroup.visibleSources shouldContainExactly listOf(en2)
            enGroup.allSources shouldContainExactly listOf(en1, en2, en3)
            enGroup.enabledSourceCount shouldBe 2
            enGroup.totalSourceCount shouldBe 3
        }
        bySourceName.inactiveGroups.map { it.language } shouldContainExactly listOf("all", "es-419")

        // Matching raw language code and short ISO code.
        val byLangCode = buildSourcesFilterResult(
            items = items,
            enabledLanguages = setOf("en"),
            disabledSources = emptySet(),
            selectedChip = SourcesFilterChip.All,
            query = "ALL",
            languageNameProvider = ::languageLabel,
        )
        byLangCode.activeGroups.shouldBeEmpty()
        byLangCode.inactiveGroups.map { it.language } shouldContainExactly listOf("all")

        val byShortIso = buildSourcesFilterResult(
            items = items,
            enabledLanguages = setOf("en"),
            disabledSources = emptySet(),
            selectedChip = SourcesFilterChip.All,
            query = "es-la",
            languageNameProvider = ::languageLabel,
        )
        byShortIso.inactiveGroups.map { it.language } shouldContainExactly listOf("es-419")
    }

    @Test
    fun `buildSourcesFilterResult reports empty filtered state when query and chip have no matches`() {
        val en1 = createSource(1L, "en", "Atsumaru")
        val result = buildSourcesFilterResult(
            items = mapOf("en" to listOf(en1)),
            enabledLanguages = setOf("en"),
            disabledSources = emptySet(),
            selectedChip = SourcesFilterChip.Disabled,
            query = "atsumaru",
            languageNameProvider = ::languageLabel,
        )

        result.isEmpty shouldBe true
        result.activeGroups.shouldBeEmpty()
        result.inactiveGroups.shouldBeEmpty()
        result.visibleSourcesCount shouldBe 1
        result.totalLanguagesCount shouldBe 1
        result.enabledLanguagesCount shouldBe 1
        result.disabledLanguagesCount shouldBe 0
    }

    @Test
    fun `SourcesFilterChip fromId resolves known ids and defaults to All`() {
        SourcesFilterChip.fromId("all") shouldBe SourcesFilterChip.All
        SourcesFilterChip.fromId("enabled") shouldBe SourcesFilterChip.Enabled
        SourcesFilterChip.fromId("disabled") shouldBe SourcesFilterChip.Disabled
        SourcesFilterChip.fromId("unknown") shouldBe SourcesFilterChip.All
    }

    @Test
    fun `formatSourceVersionLabel and formatLanguageIsoCode format cleanly`() {
        formatSourceVersionLabel("1.6.29") shouldBe "v1.6.29"
        formatSourceVersionLabel("  1.6.29  ") shouldBe "v1.6.29"
        formatSourceVersionLabel("v1.6.29") shouldBe "v1.6.29"
        formatSourceVersionLabel("V1.6.29") shouldBe "V1.6.29"
        formatSourceVersionLabel("") shouldBe null
        formatSourceVersionLabel("   ") shouldBe null
        formatSourceVersionLabel(null) shouldBe null

        formatLanguageIsoCode("en") shouldBe "EN"
        formatLanguageIsoCode("es-419") shouldBe "ES-LA"
        formatLanguageIsoCode("zh-CN") shouldBe "ZH-HANS"
        formatLanguageIsoCode("zh-TW") shouldBe "ZH-HANT"
        formatLanguageIsoCode("all") shouldBe "ALL"
        formatLanguageIsoCode("") shouldBe ""
    }
}
