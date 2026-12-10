package eu.kanade.presentation.browse

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import org.junit.jupiter.api.Test
import tachiyomi.domain.source.model.Source

class MigrateSourceHelpersTest {

    private fun createSource(
        id: Long,
        lang: String,
        name: String,
        isStub: Boolean = false,
    ): Source = Source(
        id = id,
        lang = lang,
        name = name,
        supportsLatest = true,
        isStub = isStub,
    )

    private fun languageLabel(lang: String): String = when (lang) {
        "all" -> "Multi"
        "en" -> "English"
        "ja" -> "日本語"
        "es-419" -> "Español (Latinoamérica)"
        else -> lang
    }

    @Test
    fun `filterMigrateSources returns all items when query is blank and handles empty input`() {
        val atsumaru = createSource(7491820412L, "en", "Atsumaru") to 89L
        val mangadex = createSource(2499283573021220255L, "all", "MangaDex") to 12L
        val items = persistentListOf(atsumaru, mangadex)

        filterMigrateSources(items, "", ::languageLabel) shouldContainExactly listOf(atsumaru, mangadex)
        filterMigrateSources(items, "   ", ::languageLabel) shouldContainExactly listOf(atsumaru, mangadex)
        filterMigrateSources(emptyList(), "atsumaru", ::languageLabel).shouldBeEmpty()
    }

    @Test
    fun `filterMigrateSources matches source name, source id, and localized language display name`() {
        val atsumaru = createSource(7491820412L, "en", "Atsumaru") to 89L
        val rawkuma = createSource(3819204115L, "ja", "Rawkuma") to 7L
        val mangasee = createSource(1094827103L, "en", "MangaSee", isStub = true) to 12L
        val nameless = createSource(5544332211L, "", "") to 3L
        val items = persistentListOf(atsumaru, rawkuma, mangasee, nameless)

        filterMigrateSources(items, "  ATSU ", ::languageLabel) shouldContainExactly listOf(atsumaru)
        filterMigrateSources(items, "381920", ::languageLabel) shouldContainExactly listOf(rawkuma)
        filterMigrateSources(items, "#109482", ::languageLabel) shouldContainExactly listOf(mangasee)
        filterMigrateSources(items, "554433", ::languageLabel) shouldContainExactly listOf(nameless)
        filterMigrateSources(items, "english", ::languageLabel) shouldContainExactly listOf(atsumaru, mangasee)
        filterMigrateSources(items, "日本語", ::languageLabel) shouldContainExactly listOf(rawkuma)
        filterMigrateSources(items, "#", ::languageLabel).shouldBeEmpty()
        filterMigrateSources(items, "nonexistent", ::languageLabel).shouldBeEmpty()
    }

    @Test
    fun `filterMigrateSources skips language lookup when source lang is blank`() {
        val stub = createSource(12345678L, "", "Unknown Stub", isStub = true) to 4L
        val result = filterMigrateSources(
            items = persistentListOf(stub),
            query = "english",
            languageNameProvider = { "English" },
        )

        result.shouldBeEmpty()
    }

    @Test
    fun `countMigrateTitles sums filtered counts and clamps negative values`() {
        val a = createSource(1L, "en", "Atsumaru") to 89L
        val b = createSource(2L, "en", "MangaFire") to 7L
        val stub = createSource(3L, "en", "MangaSee", isStub = true) to 12L
        val negative = createSource(4L, "en", "BadCount") to -5L

        countMigrateTitles(emptyList()) shouldBe 0L
        countMigrateTitles(persistentListOf(a, b, stub)) shouldBe 108L
        countMigrateTitles(persistentListOf(stub)) shouldBe 12L
        countMigrateTitles(persistentListOf(b, negative)) shouldBe 7L
    }

    @Test
    fun `formatMigrateSourceShortId formats short and long source ids cleanly`() {
        formatMigrateSourceShortId(7491820412L) shouldBe "#749182"
        formatMigrateSourceShortId(123456L) shouldBe "#123456"
        formatMigrateSourceShortId(42L) shouldBe "#42"
        formatMigrateSourceShortId(0L) shouldBe "#0"
        formatMigrateSourceShortId(-987654321L) shouldBe "#-98765"
    }
}
