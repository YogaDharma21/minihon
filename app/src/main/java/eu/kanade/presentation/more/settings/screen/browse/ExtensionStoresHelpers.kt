package eu.kanade.presentation.more.settings.screen.browse

import mihon.domain.extension.model.ExtensionStore
import java.util.Locale

internal const val NO_SIGNING_KEY = "NO_SIGNING_KEY"

sealed interface StoreBadgeKind {
    data object Legacy : StoreBadgeKind
    data object Unverified : StoreBadgeKind
    data object Verified : StoreBadgeKind
    data class Custom(val label: String) : StoreBadgeKind
}

enum class StoreUrlValidation {
    Blank,
    AlreadyExists,
    Valid,
}

fun resolveStoreBadge(store: ExtensionStore): StoreBadgeKind {
    if (store.isLegacy) return StoreBadgeKind.Legacy
    val trimmedKey = store.signingKey.trim()
    if (trimmedKey.isEmpty() || trimmedKey.equals(NO_SIGNING_KEY, ignoreCase = true)) {
        return StoreBadgeKind.Unverified
    }
    val trimmedLabel = store.badgeLabel.trim()
    if (
        trimmedLabel.isEmpty() ||
        trimmedLabel.equals(store.name.trim(), ignoreCase = true) ||
        trimmedLabel.equals("Verified", ignoreCase = true)
    ) {
        return StoreBadgeKind.Verified
    }
    return StoreBadgeKind.Custom(trimmedLabel)
}

fun formatStoreSigningKey(signingKey: String?): String? {
    val trimmed = signingKey?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed.equals(NO_SIGNING_KEY, ignoreCase = true)) {
        return null
    }
    val compactHex = buildString(trimmed.length) {
        for (ch in trimmed) {
            if (ch != ':' && !ch.isWhitespace()) {
                append(ch)
            }
        }
    }
    val isHex = compactHex.isNotEmpty() && compactHex.all {
        it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F'
    }
    if (!isHex) {
        return trimmed
    }
    val grouped = compactHex
        .uppercase(Locale.ROOT)
        .take(16)
        .chunked(4)
        .joinToString(":")
    return "SHA-256 · $grouped"
}

fun validateStoreUrlInput(
    rawInput: String,
    existingUrls: Set<String>,
): StoreUrlValidation {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return StoreUrlValidation.Blank
    if (existingUrls.any { it.trim() == trimmed }) return StoreUrlValidation.AlreadyExists
    return StoreUrlValidation.Valid
}
