package eu.kanade.presentation.browse

import eu.kanade.presentation.browse.components.BentoFilterChip
import eu.kanade.presentation.browse.components.extractSourceHost
import eu.kanade.presentation.browse.components.isHttpWebUrl
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.InstallStep
import eu.kanade.tachiyomi.ui.browse.extension.ExtensionUiModel
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import mihon.domain.extension.model.ContentWarning
import mihon.domain.extension.model.ExtensionStore
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Block
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.roundedfilled.Warning
import org.junit.jupiter.api.Test
import tachiyomi.i18n.MR

class CatalogContainerScreenTest {

    private val testStore = ExtensionStore(
        indexUrl = "https://example.com",
        name = "Keiyoushi",
        badgeLabel = "KEI",
        signingKey = "key123",
        contact = ExtensionStore.Contact(website = "https://example.com", discord = null),
        isLegacy = false,
        extensionListUrl = null,
    )

    private fun createAvailable(
        name: String,
        pkgName: String,
        lang: String,
        contentWarning: ContentWarning = ContentWarning.SAFE,
        version: String = "1.4.2",
    ): ExtensionUiModel.Item {
        val ext = Extension.Available(
            name = name,
            pkgName = pkgName,
            versionName = version,
            versionCode = 1L,
            libVersion = 1.4,
            lang = lang,
            contentWarning = contentWarning,
            sources = emptyList(),
            apkUrl = "https://example.com/apk",
            iconUrl = "https://example.com/icon",
            store = testStore,
        )
        return ExtensionUiModel.Item(ext, InstallStep.Idle)
    }

    private fun createInstalled(
        name: String,
        pkgName: String,
        hasUpdate: Boolean = false,
    ): ExtensionUiModel.Item {
        val ext = Extension.Loaded(
            name = name,
            pkgName = pkgName,
            versionName = "1.0.0",
            versionCode = 1L,
            libVersion = 1.4,
            lang = "en",
            contentWarning = ContentWarning.SAFE,
            isShared = false,
            signatures = listOf("key123"),
            pkgFactory = null,
            sources = emptyList(),
            hasUpdate = hasUpdate,
            isObsolete = false,
            store = testStore,
        )
        return ExtensionUiModel.Item(ext, InstallStep.Idle)
    }

    private fun createNotLoaded(
        name: String,
        pkgName: String,
        lang: String? = "en",
        hasUpdate: Boolean = false,
    ): ExtensionUiModel.Item {
        val ext = Extension.NotLoaded(
            name = name,
            pkgName = pkgName,
            versionName = "1.0.0",
            versionCode = 1L,
            isShared = false,
            contentWarning = ContentWarning.SAFE,
            signatures = listOf("key123"),
            lang = lang,
            hasUpdate = hasUpdate,
            store = testStore,
            reason = Extension.NotLoaded.Reason.Untrusted("key123"),
        )
        return ExtensionUiModel.Item(ext, InstallStep.Idle)
    }

    @Test
    fun `extensionSourceDotCount clamps multi-source counts between 0 and 5`() {
        extensionSourceDotCount(-1) shouldBe 0
        extensionSourceDotCount(0) shouldBe 0
        extensionSourceDotCount(1) shouldBe 0
        extensionSourceDotCount(2) shouldBe 2
        extensionSourceDotCount(4) shouldBe 4
        extensionSourceDotCount(5) shouldBe 5
        extensionSourceDotCount(12) shouldBe 5
    }

    @Test
    fun `resolveExtensionLangLabel handles NotLoaded with null lang without throwing`() {
        val notLoadedNullLang = createNotLoaded("Broken", "pkg.null", lang = null).extension
        val notLoadedEn = createNotLoaded("BrokenEn", "pkg.en", lang = "en").extension
        val notLoadedAll = createNotLoaded("BrokenMulti", "pkg.all", lang = "all").extension
        val notLoadedLong = createNotLoaded("BrokenLong", "pkg.zh", lang = "zh-Hans").extension

        resolveExtensionLangLabel(notLoadedNullLang) shouldBe null
        resolveExtensionLangLabel(notLoadedEn) shouldBe "EN"
        resolveExtensionLangLabel(notLoadedAll) shouldBe "Multi"
        resolveExtensionLangLabel(notLoadedLong) { "Chinese (Simplified)" } shouldBe "Chinese (Simplified)"
    }

    @Test
    fun `isHttpWebUrl accepts http and https urls case-insensitively and rejects others`() {
        isHttpWebUrl("https://mangadex.org") shouldBe true
        isHttpWebUrl("http://example.com/path") shouldBe true
        isHttpWebUrl("  HTTPS://EXAMPLE.COM  ") shouldBe true
        isHttpWebUrl("Http://localhost:8080") shouldBe true

        isHttpWebUrl(null) shouldBe false
        isHttpWebUrl("") shouldBe false
        isHttpWebUrl("   ") shouldBe false
        isHttpWebUrl("javascript:alert(1)") shouldBe false
        isHttpWebUrl("file:///etc/passwd") shouldBe false
        isHttpWebUrl("ftp://example.com") shouldBe false
        isHttpWebUrl("intent://example.com") shouldBe false
        isHttpWebUrl("example.com") shouldBe false
    }

    @Test
    fun `buildExtensionFilterChips creates all, installed, attention, language, and 18+ chips`() {
        val multiItem = createAvailable("MangaDex", "dex", "all")
        val enSafeItem = createAvailable("ReadManga", "rm", "en", ContentWarning.SAFE)
        val enNsfwItem = createAvailable("AdultManga", "am", "en", ContentWarning.NSFW)

        val catalogEntries = mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(
            ExtensionUiModel.Header.Text("Multi") to listOf(multiItem),
            ExtensionUiModel.Header.Text("English") to listOf(enSafeItem, enNsfwItem),
        )

        val chips = buildExtensionFilterChips(
            catalogEntries = catalogEntries,
            updatesCount = 2,
            installedCount = 4,
            notLoadedCount = 1,
        )

        chips.map { it.id } shouldContainExactly listOf(
            FILTER_ALL,
            FILTER_INSTALLED,
            FILTER_ATTENTION,
            "lang-multi",
            "lang-en",
            FILTER_NSFW,
        )
        chips.map { it.label } shouldContainExactly listOf(
            "All (8)",
            "Installed (4)",
            "Attention (3)",
            "Multi (1)",
            "English (2)",
            "18+ (1)",
        )
        chips.map { it.leadingIcon } shouldContainExactly listOf(
            MaterialSymbols.Rounded.DoneAll,
            MaterialSymbols.Rounded.Check,
            MaterialSymbols.RoundedFilled.Warning,
            MaterialSymbols.Rounded.Public,
            MaterialSymbols.Rounded.Public,
            MaterialSymbols.Rounded.Block,
        )
    }

    @Test
    fun `buildExtensionFilterChips omits installed, attention, and 18+ when counts are zero`() {
        val enSafeItem = createAvailable("ReadManga", "rm", "en", ContentWarning.SAFE)

        val catalogEntries = mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(
            ExtensionUiModel.Header.Text("English") to listOf(enSafeItem),
        )

        val chips = buildExtensionFilterChips(
            catalogEntries = catalogEntries,
            updatesCount = 0,
        )

        chips.map { it.label } shouldContainExactly listOf(
            "All (1)",
            "English (1)",
        )
        chips.map { it.leadingIcon } shouldContainExactly listOf(
            MaterialSymbols.Rounded.DoneAll,
            MaterialSymbols.Rounded.Public,
        )
    }

    @Test
    fun `filterCatalogEntries returns all when FILTER_ALL is selected`() {
        val item1 = createAvailable("Ext1", "e1", "en")
        val item2 = createAvailable("Ext2", "e2", "ja")
        val entries = mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(
            ExtensionUiModel.Header.Text("English") to listOf(item1),
            ExtensionUiModel.Header.Text("Japanese") to listOf(item2),
        )

        val filtered = filterCatalogEntries(entries, FILTER_ALL)
        filtered shouldBe entries
    }

    @Test
    fun `filterCatalogEntries returns pending updates when FILTER_UPDATES is selected`() {
        val updateItem = createInstalled("ExtUpdate", "up1", hasUpdate = true)
        val entries = mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(
            ExtensionUiModel.Header.Text("English") to listOf(createAvailable("Ext1", "e1", "en")),
        )

        val filtered = filterCatalogEntries(
            catalogEntries = entries,
            selectedFilterId = FILTER_UPDATES,
            updateItems = listOf(updateItem),
        )

        filtered.keys.single() shouldBe ExtensionUiModel.Header.Resource(MR.strings.ext_updates_pending)
        filtered.values.single() shouldBe listOf(updateItem)
    }

    @Test
    fun `filterCatalogEntries filters by 18+ content rating`() {
        val safeItem = createAvailable("Safe", "s1", "en", ContentWarning.SAFE)
        val nsfwItem = createAvailable("NSFW", "n1", "en", ContentWarning.NSFW)
        val safeJa = createAvailable("SafeJa", "sj", "ja", ContentWarning.SAFE)

        val entries = mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(
            ExtensionUiModel.Header.Text("English") to listOf(safeItem, nsfwItem),
            ExtensionUiModel.Header.Text("Japanese") to listOf(safeJa),
        )

        val filtered = filterCatalogEntries(entries, FILTER_NSFW)
        filtered.size shouldBe 1
        filtered.values.single() shouldBe listOf(nsfwItem)
    }

    @Test
    fun `filterCatalogEntries filters by language id`() {
        val enItem = createAvailable("En1", "en1", "en")
        val multiItem = createAvailable("Multi1", "m1", "all")

        val enHeader = ExtensionUiModel.Header.Text("English")
        val multiHeader = ExtensionUiModel.Header.Text("Multi")
        val entries = mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(
            multiHeader to listOf(multiItem),
            enHeader to listOf(enItem),
        )

        val filteredEn = filterCatalogEntries(entries, "lang-en")
        filteredEn shouldBe mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(enHeader to listOf(enItem))

        val filteredMulti = filterCatalogEntries(entries, "lang-multi")
        filteredMulti shouldBe
            mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(multiHeader to listOf(multiItem))
    }

    @Test
    fun `filterCatalogEntries handles FILTER_INSTALLED and FILTER_ATTENTION`() {
        val installedItem = createInstalled("LoadedExt", "ld1")
        val updateItem = createInstalled("UpdateExt", "up1", hasUpdate = true)
        val notLoadedItem = createNotLoaded("UntrustedExt", "nl1")
        val availItem = createAvailable("AvailExt", "av1", "en")

        val entries = mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(
            ExtensionUiModel.Header.Resource(MR.strings.ext_not_loaded) to listOf(notLoadedItem),
            ExtensionUiModel.Header.Text("English") to listOf(availItem),
        )

        val installedFiltered = filterCatalogEntries(
            catalogEntries = entries,
            selectedFilterId = FILTER_INSTALLED,
            installedItems = listOf(installedItem, updateItem),
        )
        installedFiltered.keys.single() shouldBe ExtensionUiModel.Header.Resource(MR.strings.ext_installed)
        installedFiltered.values.single() shouldContainExactly listOf(installedItem, updateItem)

        val attentionFiltered = filterCatalogEntries(
            catalogEntries = entries,
            selectedFilterId = FILTER_ATTENTION,
            updateItems = listOf(updateItem),
        )
        attentionFiltered[ExtensionUiModel.Header.Resource(MR.strings.ext_updates_pending)] shouldBe listOf(updateItem)
        attentionFiltered[ExtensionUiModel.Header.Resource(MR.strings.ext_not_loaded)] shouldBe listOf(notLoadedItem)
    }

    @Test
    fun `formatRepoProvenance respects badge label over store name and defaults to Official`() {
        formatRepoProvenance("KEI", "Keiyoushi") shouldBe "KEI"
        formatRepoProvenance("", "Keiyoushi") shouldBe "Keiyoushi"
        formatRepoProvenance("   ", "Keiyoushi") shouldBe "Keiyoushi"
        formatRepoProvenance(null, "Keiyoushi") shouldBe "Keiyoushi"
        formatRepoProvenance(null, null) shouldBe "Official"
    }

    @Test
    fun `formatExtensionVersion normalizes v-prefix`() {
        formatExtensionVersion("1.4.2") shouldBe "v1.4.2"
        formatExtensionVersion("v1.4.2") shouldBe "v1.4.2"
        formatExtensionVersion("V2.0") shouldBe "V2.0"
        formatExtensionVersion("") shouldBe null
        formatExtensionVersion("  ") shouldBe null
        formatExtensionVersion(null) shouldBe null
    }

    @Test
    fun `formatExtensionLanguage formats multi, short uppercase and localized fallbacks`() {
        formatExtensionLanguage("all") shouldBe "Multi"
        formatExtensionLanguage("ALL") shouldBe "Multi"
        formatExtensionLanguage("en") shouldBe "EN"
        formatExtensionLanguage("ja") shouldBe "JA"
        formatExtensionLanguage("portuguese", "Portuguese (Brazil)") shouldBe "Portuguese (Brazil)"
        formatExtensionLanguage(null) shouldBe null
        formatExtensionLanguage("") shouldBe null
    }

    @Test
    fun `formatInstalledEnginesHeader renders expected count string`() {
        formatInstalledEnginesHeader(0) shouldBe "Installed Engines (0)"
        formatInstalledEnginesHeader(42) shouldBe "Installed Engines (42)"
    }

    @Test
    fun `buildExtensionFilterChips deduplicates chips with identical identifiers`() {
        val en1 = createAvailable("En1", "e1", "en")
        val en2 = createAvailable("En2", "e2", "en")
        val catalogEntries = mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(
            ExtensionUiModel.Header.Text("English") to listOf(en1),
            ExtensionUiModel.Header.Text("English") to listOf(en2),
        )

        val chips = buildExtensionFilterChips(
            catalogEntries = catalogEntries,
            updatesCount = 0,
        )

        chips.map { it.id } shouldContainExactly listOf(
            FILTER_ALL,
            "lang-en",
        )
    }

    @Test
    fun `extractSourceHost strips www and handles invalid or blank urls`() {
        extractSourceHost("https://www.mangadex.org/title/1") shouldBe "mangadex.org"
        extractSourceHost("http://sub.example.com:8080/path") shouldBe "sub.example.com"
        extractSourceHost("  ") shouldBe null
        extractSourceHost(null) shouldBe null
    }

    @Test
    fun `formatExtensionSublabel prioritizes notLoaded reason, multi-source count, then host and lang`() {
        formatExtensionSublabel("Untrusted", 3, "example.com", "EN") shouldBe "Untrusted"
        formatExtensionSublabel(null, 3, "example.com", "Multi") shouldBe "3 sources · Multi"
        formatExtensionSublabel(null, 2, "example.com", null) shouldBe "2 sources"
        formatExtensionSublabel(null, 1, "mangadex.org", "EN") shouldBe "mangadex.org · EN"
        formatExtensionSublabel(null, 1, null, "EN") shouldBe "EN"
        formatExtensionSublabel(null, 0, null, null) shouldBe null
    }

    @Test
    fun `formatUpdatesReadyBanner handles singular and plural counts`() {
        formatUpdatesReadyBanner(1) shouldBe "1 update ready"
        formatUpdatesReadyBanner(3) shouldBe "3 updates ready"
    }

    @Test
    fun `resolveLiveExtensionItem finds direct pkgName match and installed transition from split available pkgName`() {
        val avail = createAvailable("MangaDex", "eu.kanade.tachiyomi.en.mangadex-12345", "en")
        val installed = createInstalled("MangaDex", "eu.kanade.tachiyomi.en.mangadex")

        resolveLiveExtensionItem(listOf(avail), "eu.kanade.tachiyomi.en.mangadex-12345") shouldBe avail
        resolveLiveExtensionItem(listOf(installed), "eu.kanade.tachiyomi.en.mangadex-12345") shouldBe installed
        resolveLiveExtensionItem(listOf(installed), "eu.kanade.tachiyomi.en.other") shouldBe null
        resolveLiveExtensionItem(listOf(installed), null) shouldBe null
    }

    @Test
    fun `consolidateExtensionItems merges updates and installed, deduplicates by pkgName, and sorts updates first`() {
        val updateItem = createInstalled("Zeta", "pkg.zeta", hasUpdate = true)
        val loadedItem = createInstalled("Alpha", "pkg.alpha", hasUpdate = false)
        val duplicateUpdateInLoaded = createInstalled("Zeta", "pkg.zeta", hasUpdate = false)
        val notLoadedItem = createNotLoaded("Broken", "pkg.broken")
        val availItem = createAvailable("Beta", "pkg.beta", "en")

        val rawItems = mapOf<ExtensionUiModel.Header, List<ExtensionUiModel.Item>>(
            ExtensionUiModel.Header.Resource(MR.strings.ext_updates_pending) to listOf(updateItem),
            ExtensionUiModel.Header.Resource(MR.strings.ext_not_loaded) to listOf(notLoadedItem),
            ExtensionUiModel.Header.Resource(MR.strings.ext_installed) to listOf(loadedItem, duplicateUpdateInLoaded),
            ExtensionUiModel.Header.Text("English") to listOf(availItem),
        )

        val consolidated = consolidateExtensionItems(rawItems)

        consolidated.keys.toList() shouldContainExactly listOf(
            ExtensionUiModel.Header.Resource(MR.strings.ext_installed),
            ExtensionUiModel.Header.Resource(MR.strings.ext_not_loaded),
            ExtensionUiModel.Header.Text("English"),
        )
        consolidated[ExtensionUiModel.Header.Resource(MR.strings.ext_installed)] shouldContainExactly listOf(
            updateItem,
            loadedItem,
        )
        consolidated[ExtensionUiModel.Header.Resource(MR.strings.ext_not_loaded)] shouldContainExactly listOf(
            notLoadedItem,
        )
        consolidated[ExtensionUiModel.Header.Text("English")] shouldContainExactly listOf(availItem)
    }

    @Test
    fun `resolveEffectiveExtensionFilter returns selectedFilterId if present in chips or falls back to FILTER_ALL`() {
        val chips = listOf(
            BentoFilterChip(id = FILTER_ALL, label = "All (3)", count = 3),
            BentoFilterChip(id = FILTER_INSTALLED, label = "Installed (1)", count = 1),
            BentoFilterChip(id = "lang-en", label = "English (2)", count = 2),
        )

        resolveEffectiveExtensionFilter(chips, FILTER_INSTALLED) shouldBe FILTER_INSTALLED
        resolveEffectiveExtensionFilter(chips, "lang-en") shouldBe "lang-en"
        resolveEffectiveExtensionFilter(chips, FILTER_ATTENTION) shouldBe FILTER_ALL
        resolveEffectiveExtensionFilter(emptyList(), FILTER_INSTALLED) shouldBe FILTER_ALL
    }
}
