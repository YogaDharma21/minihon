package eu.kanade.presentation.more.settings.screen.browse

import io.kotest.matchers.shouldBe
import mihon.domain.extension.model.ExtensionStore
import org.junit.jupiter.api.Test

class ExtensionStoresHelpersTest {

    private fun createStore(
        indexUrl: String = "https://example.com/index.min.json",
        name: String = "Keiyoushi",
        badgeLabel: String = "",
        signingKey: String = "7a3f9e1244b0c91b8f12e45a90c3d1e2b7a8c9d0e1f2a3b4c5d6e7f8091a2b3c",
        isLegacy: Boolean = false,
    ): ExtensionStore = ExtensionStore(
        indexUrl = indexUrl,
        name = name,
        badgeLabel = badgeLabel,
        signingKey = signingKey,
        contact = ExtensionStore.Contact(
            website = "https://example.com",
            discord = null,
        ),
        isLegacy = isLegacy,
        extensionListUrl = null,
    )

    @Test
    fun `resolveStoreBadge returns Legacy when store is legacy regardless of key or label`() {
        resolveStoreBadge(createStore(isLegacy = true, badgeLabel = "Official")) shouldBe StoreBadgeKind.Legacy
        resolveStoreBadge(createStore(isLegacy = true, signingKey = "")) shouldBe StoreBadgeKind.Legacy
        resolveStoreBadge(createStore(isLegacy = true, signingKey = NO_SIGNING_KEY)) shouldBe StoreBadgeKind.Legacy
    }

    @Test
    fun `resolveStoreBadge returns Unverified when signing key is blank or sentinel`() {
        resolveStoreBadge(createStore(signingKey = "", badgeLabel = "Official")) shouldBe StoreBadgeKind.Unverified
        resolveStoreBadge(createStore(signingKey = "   ", badgeLabel = "Official")) shouldBe StoreBadgeKind.Unverified
        resolveStoreBadge(
            createStore(signingKey = NO_SIGNING_KEY, badgeLabel = "Keiyoushi"),
        ) shouldBe StoreBadgeKind.Unverified
        resolveStoreBadge(
            createStore(signingKey = " no_signing_key ", badgeLabel = "Official"),
        ) shouldBe StoreBadgeKind.Unverified
    }

    @Test
    fun `resolveStoreBadge returns Custom for non-blank non-duplicate badge labels`() {
        resolveStoreBadge(createStore(name = "Keiyoushi", badgeLabel = "Official")) shouldBe
            StoreBadgeKind.Custom("Official")
        resolveStoreBadge(createStore(name = "Keiyoushi", badgeLabel = "  Mirror  ")) shouldBe
            StoreBadgeKind.Custom("Mirror")
    }

    @Test
    fun `resolveStoreBadge falls back to Verified when badgeLabel duplicates store name or is blank`() {
        resolveStoreBadge(createStore(name = "Keiyoushi", badgeLabel = "Keiyoushi")) shouldBe
            StoreBadgeKind.Verified
        resolveStoreBadge(createStore(name = "Keiyoushi", badgeLabel = " keiyoushi ")) shouldBe
            StoreBadgeKind.Verified
        resolveStoreBadge(createStore(name = "Keiyoushi", badgeLabel = "")) shouldBe StoreBadgeKind.Verified
        resolveStoreBadge(createStore(name = "Keiyoushi", badgeLabel = "   ")) shouldBe StoreBadgeKind.Verified
        resolveStoreBadge(createStore(name = "Keiyoushi", badgeLabel = "Verified")) shouldBe StoreBadgeKind.Verified
    }

    @Test
    fun `formatStoreSigningKey omits blank or sentinel and formats hex or unexpected keys safely`() {
        formatStoreSigningKey(null) shouldBe null
        formatStoreSigningKey("") shouldBe null
        formatStoreSigningKey("   ") shouldBe null
        formatStoreSigningKey(NO_SIGNING_KEY) shouldBe null
        formatStoreSigningKey(" no_signing_key ") shouldBe null

        formatStoreSigningKey("7a3f9e1244b0c91b8f12e45a90c3d1e2b7a8c9d0e1f2a3b4c5d6e7f8091a2b3c") shouldBe
            "SHA-256 · 7A3F:9E12:44B0:C91B"
        formatStoreSigningKey("7a:3f:9e:12:44:b0:c9:1b:8f:12") shouldBe
            "SHA-256 · 7A3F:9E12:44B0:C91B"
        formatStoreSigningKey("deadbeef") shouldBe "SHA-256 · DEAD:BEEF"
        formatStoreSigningKey("abc") shouldBe "SHA-256 · ABC"
        formatStoreSigningKey("f") shouldBe "SHA-256 · F"
        formatStoreSigningKey("  custom-key-xyz  ") shouldBe "custom-key-xyz"
    }

    @Test
    fun `validateStoreUrlInput trims input and detects blank, duplicate, and valid urls`() {
        val existing = setOf(
            "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.min.json",
            "  https://legacy.example.com/repo.json  ",
        )

        validateStoreUrlInput("", existing) shouldBe StoreUrlValidation.Blank
        validateStoreUrlInput("   \t\n ", existing) shouldBe StoreUrlValidation.Blank

        validateStoreUrlInput(
            "https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.min.json",
            existing,
        ) shouldBe StoreUrlValidation.AlreadyExists
        validateStoreUrlInput(
            "  https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.min.json  ",
            existing,
        ) shouldBe StoreUrlValidation.AlreadyExists
        validateStoreUrlInput(
            "https://legacy.example.com/repo.json",
            existing,
        ) shouldBe StoreUrlValidation.AlreadyExists

        validateStoreUrlInput(
            "  https://new.example.com/index.min.json  ",
            existing,
        ) shouldBe StoreUrlValidation.Valid
        validateStoreUrlInput(
            "https://raw.githubusercontent.com/keiyoushi/extensions/Repo/index.min.json",
            existing,
        ) shouldBe StoreUrlValidation.Valid
    }
}
