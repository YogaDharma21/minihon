package eu.kanade.tachiyomi.data.coil

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import ca.mpreg.imagedecoder.ImageDecoder
import kotlinx.coroutines.CancellationException
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val MIN_PREVIEW_DETAIL_SCORE = 0.025f
internal const val MAX_PREVIEW_DUPLICATE_DISTANCE = 8

private val BANNER_NAME_REGEX = Regex(
    "(?:credits?|recruit|discord|promo|banner|patreon|ko[-_]?fi|scanlat|" +
        "(?:^|[^a-z0-9])qr(?:[^a-z0-9]|$)|notice|title[-_]?card)",
    RegexOption.IGNORE_CASE,
)

class SampledPreviewPixels(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SampledPreviewPixels) return false
        return width == other.width && height == other.height && pixels.contentEquals(other.pixels)
    }

    override fun hashCode(): Int {
        var result = pixels.contentHashCode()
        result = 31 * result + width
        result = 31 * result + height
        return result
    }
}

fun isBannerCandidateName(nameOrUrl: String?): Boolean {
    if (nameOrUrl.isNullOrBlank()) return false
    val path = nameOrUrl
        .substringBefore('#')
        .substringBefore('?')
        .replace('\\', '/')
        .trimEnd('/')
    val schemeIndex = path.indexOf("://")
    val leaf = if (schemeIndex >= 0) {
        val afterScheme = path.substring(schemeIndex + 3)
        if ('/' !in afterScheme) return false
        afterScheme.substringAfterLast('/')
    } else {
        path.substringAfterLast('/')
    }
    if (leaf.isEmpty()) return false
    return BANNER_NAME_REGEX.containsMatchIn(leaf)
}

fun selectInitialPreviewIndex(pageCount: Int, resumePageIndex: Int): Int {
    if (pageCount <= 0) return 0
    if (resumePageIndex > 0) return resumePageIndex.coerceIn(0, pageCount - 1)
    if (pageCount >= 6) return (pageCount * 0.25f).roundToInt().coerceIn(2, 4)
    if (pageCount >= 3) return 1
    return 0
}

fun computeDHash(sample: SampledPreviewPixels): Long {
    val w = sample.width
    val h = sample.height
    if (w <= 0 || h <= 0 || sample.pixels.size < w * h) return 0L

    val grid = FloatArray(9 * 8)
    for (gy in 0 until 8) {
        val y0 = (gy * h) / 8
        val y1 = maxOf(y0 + 1, ((gy + 1) * h) / 8).coerceAtMost(h)
        for (gx in 0 until 9) {
            val x0 = (gx * w) / 9
            val x1 = maxOf(x0 + 1, ((gx + 1) * w) / 9).coerceAtMost(w)
            var sum = 0f
            var count = 0
            for (y in y0 until y1) {
                val row = y * w
                for (x in x0 until x1) {
                    sum += pixelLuma(sample.pixels[row + x])
                    count++
                }
            }
            grid[gy * 9 + gx] = if (count > 0) sum / count else 0f
        }
    }

    var hash = 0L
    var bit = 0
    for (y in 0 until 8) {
        val row = y * 9
        for (x in 0 until 8) {
            if (grid[row + x] > grid[row + x + 1]) {
                hash = hash or (1L shl bit)
            }
            bit++
        }
    }
    return hash
}

fun hammingDistance(a: Long, b: Long): Int = (a xor b).countOneBits()

fun computeDetailScore(sample: SampledPreviewPixels): Float {
    val w = sample.width
    val h = sample.height
    if (w <= 0 || h <= 0 || sample.pixels.size < w * h) return 0f
    if (w < 2 && h < 2) return 0f

    val lumas = FloatArray(w * h) { i -> pixelLuma(sample.pixels[i]) / 255f }

    var hSum = 0f
    var hCount = 0
    if (w >= 2) {
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w - 1) {
                hSum += abs(lumas[row + x + 1] - lumas[row + x])
                hCount++
            }
        }
    }

    var vSum = 0f
    var vCount = 0
    if (h >= 2) {
        for (y in 0 until h - 1) {
            val row = y * w
            val nextRow = (y + 1) * w
            for (x in 0 until w) {
                vSum += abs(lumas[nextRow + x] - lumas[row + x])
                vCount++
            }
        }
    }

    val hAvg = if (hCount > 0) hSum / hCount else 0f
    val vAvg = if (vCount > 0) vSum / vCount else 0f
    val activeAxes = (if (hCount > 0) 1 else 0) + (if (vCount > 0) 1 else 0)
    return if (activeAxes > 0) ((hAvg + vAvg) / activeAxes).coerceIn(0f, 1f) else 0f
}

class PreviewDedupeStore(
    private val maxManga: Int = 64,
    private val maxPerManga: Int = 8,
) {
    private data class MangaKey(val sourceId: Long, val mangaId: Long)
    private data class ChapterHash(val chapterId: Long, val dHash: Long)

    private val lock = Any()
    private val entries = LinkedHashMap<MangaKey, ArrayDeque<ChapterHash>>(16, 0.75f, true)

    fun isNearDuplicate(
        sourceId: Long,
        mangaId: Long,
        chapterId: Long,
        hash: Long,
        maxDistance: Int = MAX_PREVIEW_DUPLICATE_DISTANCE,
    ): Boolean {
        return synchronized(lock) {
            if (maxManga <= 0 || maxPerManga <= 0) return false
            val deque = entries[MangaKey(sourceId, mangaId)] ?: return false
            deque.any { it.chapterId != chapterId && hammingDistance(it.dHash, hash) <= maxDistance }
        }
    }

    fun record(
        sourceId: Long,
        mangaId: Long,
        chapterId: Long,
        hash: Long,
    ) {
        synchronized(lock) {
            if (maxManga <= 0 || maxPerManga <= 0) return
            val key = MangaKey(sourceId, mangaId)
            val deque = entries.getOrPut(key) { ArrayDeque() }
            deque.removeAll { it.chapterId == chapterId }
            deque.addLast(ChapterHash(chapterId, hash))
            while (deque.size > maxPerManga) {
                deque.removeFirst()
            }
            while (entries.size > maxManga) {
                val eldestKey = entries.keys.firstOrNull() ?: break
                entries.remove(eldestKey)
            }
        }
    }
}

fun decodeSampledPreviewPixels(bytes: ByteArray, targetSize: Int = 64): SampledPreviewPixels? {
    if (bytes.isEmpty() || targetSize <= 0) return null
    return try {
        val bitmap = decodeWithBitmapFactory(bytes, targetSize)
            ?: decodeWithImageDecoder(bytes, targetSize)
            ?: return null
        extractPixels(bitmap)
    } catch (t: Throwable) {
        if (t is CancellationException) throw t
        null
    }
}

internal fun pixelLuma(argb: Int): Float {
    val r = (argb ushr 16) and 0xFF
    val g = (argb ushr 8) and 0xFF
    val b = argb and 0xFF
    return 0.299f * r + 0.587f * g + 0.114f * b
}

private fun decodeWithBitmapFactory(bytes: ByteArray, targetSize: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetSize)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
    } catch (t: Throwable) {
        if (t is CancellationException) throw t
        null
    }
}

private fun decodeWithImageDecoder(bytes: ByteArray, targetSize: Int): Bitmap? {
    return try {
        ImageDecoder.open(bytes.inputStream()).use { dec ->
            if (dec.width <= 0 || dec.height <= 0) return@use null
            val sampleSize = calculateInSampleSize(dec.width, dec.height, targetSize)
            dec.decodeToBitmap(null, sampleSize)
        }
    } catch (t: Throwable) {
        if (t is CancellationException) throw t
        null
    }
}

private fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, targetSize: Int): Int {
    var inSampleSize = 1
    while (srcWidth / (inSampleSize * 2) >= targetSize && srcHeight / (inSampleSize * 2) >= targetSize) {
        inSampleSize *= 2
    }
    return inSampleSize
}

private fun extractPixels(bitmap: Bitmap): SampledPreviewPixels? {
    var argbBitmap: Bitmap? = null
    return try {
        argbBitmap = if (bitmap.config == Bitmap.Config.ARGB_8888) {
            bitmap
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val target = argbBitmap ?: return null
        val w = target.width
        val h = target.height
        if (w <= 0 || h <= 0) return null
        val pixels = IntArray(w * h)
        target.getPixels(pixels, 0, w, 0, 0, w, h)
        SampledPreviewPixels(pixels = pixels, width = w, height = h)
    } finally {
        if (argbBitmap != null && argbBitmap !== bitmap) {
            argbBitmap.recycle()
        }
        bitmap.recycle()
    }
}
