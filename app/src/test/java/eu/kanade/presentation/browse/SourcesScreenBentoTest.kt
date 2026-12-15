package eu.kanade.presentation.browse

import eu.kanade.presentation.browse.components.BentoFilterChip
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Keep
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Schedule
import org.junit.jupiter.api.Test
import tachiyomi.domain.source.model.Pin
import tachiyomi.domain.source.model.Pins
import tachiyomi.domain.source.model.Source

class SourcesScreenBentoTest {

    private fun createSource(
        id: Long,
        lang: String = "en",
        name: String = "Source $id",
        supportsLatest: Boolean = true,
        isStub: Boolean = false,
        pin: Pins = Pins.unpinned,
        isUsedLast: Boolean = false,
    ): Source = Source(
        id = id,
        lang = lang,
        name = name,
        supportsLatest = supportsLatest,
        isStub = isStub,
        pin = pin,
        isUsedLast = isUsedLast,
    )

    @Test
    fun `pinned source partitioning distinguishes pinned vs unpinned catalog items`() {
        val s1 = createSource(id = 1L, pin = Pins(Pin.Pinned))
        val s2 = createSource(id = 2L, pin = Pins(Pin.Actual))
        val s3 = createSource(id = 3L, pin = Pins(Pin.Pinned, Pin.Actual))
        val s4 = createSource(id = 4L, pin = Pins.unpinned)
        val s5 = createSource(id = 5L, pin = Pins.unpinned, isUsedLast = true)

        isPinnedSource(s1) shouldBe true
        isPinnedSource(s2) shouldBe true
        isPinnedSource(s3) shouldBe true
        isPinnedSource(s4) shouldBe false
        isPinnedSource(s5) shouldBe false

        val partition = partitionSources(listOf(s1, s2, s3, s4, s5))
        partition.pinned shouldContainExactly listOf(s1, s2, s3)
        partition.catalog shouldContainExactly listOf(s4, s5)

        val (pinned, catalog) = partitionSources(listOf(s1, s4))
        pinned shouldContainExactly listOf(s1)
        catalog shouldContainExactly listOf(s4)
    }

    @Test
    fun `pinned engines header typography renders correct count`() {
        formatPinnedEnginesHeader(0) shouldBe "Pinned Engines (0)"
        formatPinnedEnginesHeader(1) shouldBe "Pinned Engines (1)"
        formatPinnedEnginesHeader(4) shouldBe "Pinned Engines (4)"
        formatPinnedEnginesHeader(12) shouldBe "Pinned Engines (12)"
    }

    @Test
    fun `catalog language header typography formats display name with count`() {
        formatCatalogLanguageHeader("English", 12) shouldBe "English (12)"
        formatCatalogLanguageHeader("Japanese", 1) shouldBe "Japanese (1)"
        formatCatalogLanguageHeader("Multi", 5) shouldBe "Multi (5)"
    }

    @Test
    fun `grouping of sources by language preserves order and clusters by language`() {
        val s1 = createSource(id = 1L, lang = "en", name = "MangaDex")
        val s2 = createSource(id = 2L, lang = "ja", name = "Jump+")
        val s3 = createSource(id = 3L, lang = "en", name = "Webtoons")
        val s4 = createSource(id = 4L, lang = "all", name = "MultiSource")
        val s5 = createSource(id = 5L, lang = "es", name = "TuManga")

        val grouped = groupSourcesByLanguage(listOf(s1, s2, s3, s4, s5))

        grouped.keys.toList() shouldBe listOf("all", "en", "es", "ja")
        grouped["all"]?.map { it.name } shouldBe listOf("MultiSource")
        grouped["en"]?.map { it.name } shouldBe listOf("MangaDex", "Webtoons")
        grouped["es"]?.map { it.name } shouldBe listOf("TuManga")
        grouped["ja"]?.map { it.name } shouldBe listOf("Jump+")
    }

    @Test
    fun `buildSourceFilterChips creates all, pinned, last used, and language chips`() {
        val s1 = createSource(id = 1L, lang = "all", name = "MangaDex", pin = Pins(Pin.Pinned))
        val s2 = createSource(id = 2L, lang = "en", name = "Webtoons", isUsedLast = true)
        val s3 = createSource(id = 3L, lang = "en", name = "MangaPlus", pin = Pins(Pin.Actual))
        val s4 = createSource(id = 4L, lang = "ja", name = "Jump+")

        val chips = buildSourceFilterChips(
            sources = listOf(s1, s2, s3, s4),
            languageNameResolver = { lang ->
                when (lang) {
                    "all" -> "Multi"
                    "en" -> "English"
                    "ja" -> "Japanese"
                    else -> lang
                }
            },
        )

        chips.map { it.id } shouldContainExactly listOf(
            SOURCE_FILTER_ALL,
            SOURCE_FILTER_PINNED,
            SOURCE_FILTER_LAST_USED,
            "lang-multi",
            "lang-en",
            "lang-ja",
        )
        chips.map { it.label } shouldContainExactly listOf(
            "All (4)",
            "Pinned (2)",
            "Last Used (1)",
            "Multi (1)",
            "English (2)",
            "Japanese (1)",
        )
        chips.map { it.leadingIcon } shouldContainExactly listOf(
            MaterialSymbols.Rounded.DoneAll,
            MaterialSymbols.Rounded.Keep,
            MaterialSymbols.Rounded.Schedule,
            MaterialSymbols.Rounded.Public,
            MaterialSymbols.Rounded.Public,
            MaterialSymbols.Rounded.Public,
        )
    }

    @Test
    fun `buildSourceFilterChips omits pinned and last used when zero and skips blank lang`() {
        val s1 = createSource(id = 1L, lang = "en", name = "Webtoons")
        val s2 = createSource(id = 2L, lang = "", name = "Local")

        val chips = buildSourceFilterChips(sources = listOf(s1, s2))

        chips.map { it.id } shouldContainExactly listOf(
            SOURCE_FILTER_ALL,
            "lang-en",
        )
        chips.map { it.label } shouldContainExactly listOf(
            "All (2)",
            "en (1)",
        )
        chips.map { it.leadingIcon } shouldContainExactly listOf(
            MaterialSymbols.Rounded.DoneAll,
            MaterialSymbols.Rounded.Public,
        )
    }

    @Test
    fun `filterSources filters by all, pinned, last used, and language`() {
        val s1 = createSource(id = 1L, lang = "all", name = "MangaDex", pin = Pins(Pin.Pinned))
        val s2 = createSource(id = 2L, lang = "en", name = "Webtoons", isUsedLast = true)
        val s3 = createSource(id = 3L, lang = "en", name = "MangaPlus", pin = Pins(Pin.Actual))
        val s4 = createSource(id = 4L, lang = "ja", name = "Jump+")
        val all = listOf(s1, s2, s3, s4)

        filterSources(all, SOURCE_FILTER_ALL) shouldContainExactly all
        filterSources(all, SOURCE_FILTER_PINNED) shouldContainExactly listOf(s1, s3)
        filterSources(all, SOURCE_FILTER_LAST_USED) shouldContainExactly listOf(s2)
        filterSources(all, "lang-multi") shouldContainExactly listOf(s1)
        filterSources(all, "lang-en") shouldContainExactly listOf(s2, s3)
        filterSources(all, "lang-ja") shouldContainExactly listOf(s4)
        filterSources(all, "lang-es") shouldContainExactly emptyList()
    }

    @Test
    fun `formatLastUsedHeader and formatSourceSublabel cover local, pinned, and language states`() {
        formatLastUsedHeader(2) shouldBe "Last Used (2)"

        formatSourceSublabel("English", isLocal = false, isPinned = false) shouldBe "English"
        formatSourceSublabel("English", isLocal = false, isPinned = true) shouldBe "Pinned · English"
        formatSourceSublabel(null, isLocal = false, isPinned = true) shouldBe "Pinned"
        formatSourceSublabel(null, isLocal = false, isPinned = false) shouldBe ""
        formatSourceSublabel("English", isLocal = true, isPinned = false) shouldBe "Local"
        formatSourceSublabel("English", isLocal = true, isPinned = true) shouldBe "Pinned · Local"
    }

    @Test
    fun `resolveSourceStatusTone assigns amber for pinned and emerald for last used`() {
        resolveSourceStatusTone(isPinned = true, isUsedLast = false) shouldBe SourceStatusTone.Pinned
        resolveSourceStatusTone(isPinned = false, isUsedLast = true) shouldBe SourceStatusTone.LastUsed
        resolveSourceStatusTone(
            isPinned = true,
            isUsedLast = true,
            isLastUsedSection = false,
        ) shouldBe SourceStatusTone.Pinned
        resolveSourceStatusTone(
            isPinned = true,
            isUsedLast = true,
            isLastUsedSection = true,
        ) shouldBe SourceStatusTone.LastUsed
        resolveSourceStatusTone(isPinned = false, isUsedLast = false) shouldBe null
    }

    @Test
    fun `buildSourceSections orders last used, pinned, and language sections across filters`() {
        val lastUsed = createSource(id = 1L, lang = "en", name = "Webtoons", isUsedLast = true)
        val pinned = createSource(id = 2L, lang = "all", name = "MangaDex", pin = Pins(Pin.Pinned))
        val catalogEn = createSource(id = 3L, lang = "en", name = "MangaPlus")
        val catalogJa = createSource(id = 4L, lang = "ja", name = "Jump+")
        val all = listOf(lastUsed, pinned, catalogEn, catalogJa)
        val resolver: (String) -> String = { lang ->
            when (lang) {
                "all" -> "Multi"
                "en" -> "English"
                "ja" -> "Japanese"
                else -> lang
            }
        }

        val allSections = buildSourceSections(all, SOURCE_FILTER_ALL, resolver)
        allSections.map { it.title } shouldContainExactly listOf(
            "Last Used (1)",
            "Pinned Engines (1)",
            "English (2)",
            "Japanese (1)",
        )
        allSections[0].isLastUsed shouldBe true
        allSections[0].sources shouldContainExactly listOf(lastUsed)
        allSections[1].sources shouldContainExactly listOf(pinned)
        allSections[2].sources shouldContainExactly listOf(lastUsed, catalogEn)
        allSections[3].sources shouldContainExactly listOf(catalogJa)

        val pinnedSections = buildSourceSections(all, SOURCE_FILTER_PINNED, resolver)
        pinnedSections.map { it.title } shouldContainExactly listOf("Pinned Engines (1)")
        pinnedSections.single().sources shouldContainExactly listOf(pinned)

        val lastUsedSections = buildSourceSections(all, SOURCE_FILTER_LAST_USED, resolver)
        lastUsedSections.map { it.title } shouldContainExactly listOf("Last Used (1)")
        lastUsedSections.single().isLastUsed shouldBe true

        val enSections = buildSourceSections(all, "lang-en", resolver)
        enSections.map { it.title } shouldContainExactly listOf("English (2)")
        enSections.single().sources shouldContainExactly listOf(lastUsed, catalogEn)
    }

    @Test
    fun `extractDistinctSources extracts unique sources by id and skips headers`() {
        val s1 = createSource(id = 1L, lang = "en", name = "Webtoons")
        val s2 = createSource(id = 2L, lang = "ja", name = "Jump+")
        val duplicateS1 = createSource(id = 1L, lang = "en", name = "Webtoons (Last Used)", isUsedLast = true)

        val uiModels = listOf(
            SourceUiModel.Header("last_used"),
            SourceUiModel.Item(duplicateS1),
            SourceUiModel.Header("en"),
            SourceUiModel.Item(s1),
            SourceUiModel.Header("ja"),
            SourceUiModel.Item(s2),
        )

        extractDistinctSources(uiModels) shouldContainExactly listOf(duplicateS1, s2)
    }

    @Test
    fun `resolveEffectiveSourceFilter returns selectedFilterId if present in chips or falls back to all`() {
        val chips = listOf(
            BentoFilterChip(id = SOURCE_FILTER_ALL, label = "All (2)", count = 2),
            BentoFilterChip(id = SOURCE_FILTER_PINNED, label = "Pinned (1)", count = 1),
            BentoFilterChip(id = "lang-en", label = "English (1)", count = 1),
        )

        resolveEffectiveSourceFilter(chips, SOURCE_FILTER_PINNED) shouldBe SOURCE_FILTER_PINNED
        resolveEffectiveSourceFilter(chips, "lang-en") shouldBe "lang-en"
        resolveEffectiveSourceFilter(chips, "lang-ja") shouldBe SOURCE_FILTER_ALL
        resolveEffectiveSourceFilter(emptyList(), SOURCE_FILTER_PINNED) shouldBe SOURCE_FILTER_ALL
    }
}
