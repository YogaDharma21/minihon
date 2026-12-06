package eu.kanade.tachiyomi.data.coil

import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.disk.DiskCache
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.hippo.unifile.UniFile
import eu.kanade.domain.chapter.model.toSChapter
import eu.kanade.tachiyomi.data.download.DownloadProvider
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.util.lang.compareToCaseInsensitiveNaturalOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import mihon.core.archive.ArchiveReader
import mihon.core.archive.EpubReader
import mihon.core.archive.archiveReader
import mihon.core.archive.epubReader
import mihon.data.cache.ChapterCache
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import okio.buffer
import okio.source
import tachiyomi.core.common.util.system.ImageUtil
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.source.local.LocalSource
import tachiyomi.source.local.io.Format
import tachiyomi.source.local.isLocal
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.Locale

/**
 * A [Fetcher] that resolves a preview image for a [ChapterPreview] from
 * Coil's disk cache, local/downloaded storage, [ChapterCache], or the online [HttpSource].
 */
class ChapterPreviewFetcher(
    private val manga: Manga,
    private val chapter: Chapter,
    private val options: Options,
    private val diskCacheKeyLazy: Lazy<String>,
    private val chapterCache: ChapterCache,
    private val downloadProvider: DownloadProvider,
    private val sourceManager: SourceManager,
    private val imageLoader: ImageLoader,
    private val openArchiveReader: (UniFile) -> ArchiveReader = { it.archiveReader(options.context) },
    private val openEpubReader: (UniFile) -> EpubReader = { it.epubReader(options.context) },
    private val inspectPreviewPixels: (ByteArray) -> SampledPreviewPixels? = ::decodeSampledPreviewPixels,
    private val dedupeStore: PreviewDedupeStore = sharedDedupeStore,
) : Fetcher {

    private val diskCacheKey: String
        get() = diskCacheKeyLazy.value

    private val resumePageIndex: Int
        get() = chapter.previewResumePageIndex

    override suspend fun fetch(): FetchResult {
        return concurrentRequests.apply(diskCacheKey) {
            resolvePreview()
        }
    }

    private suspend fun resolvePreview(): FetchResult {
        readFromDiskCache()?.let { snapshot ->
            return SourceFetchResult(
                source = snapshot.toImageSource(),
                mimeType = MIME_IMAGE,
                dataSource = DataSource.DISK,
            )
        }

        val source = sourceManager.getOrStub(manga.source)

        resolveLocalOrDownloaded(source)?.let { return it }

        val cachedPages = chapterCache.getPageList(chapter)?.takeIf { it.isNotEmpty() }
        val networkAllowed = options.networkCachePolicy.readEnabled && source is HttpSource

        if (cachedPages != null) {
            val (pool, initialIndex) = orderCandidates(cachedPages, ::isBannerPage)
            val initialFile = pool[initialIndex].cachedFile()
            if (initialFile != null) {
                val evaluated = if (resumePageIndex == 0) {
                    readPreviewFileBytes(initialFile)?.let {
                        evaluateBytes(it, canHop = initialIndex + 1 < pool.size)
                    }
                } else {
                    null
                }
                if (evaluated?.shouldHop == true) {
                    val hopPage = pool[initialIndex + 1]
                    val hopFile = hopPage.cachedFile()
                    if (hopFile != null) {
                        readPreviewFileBytes(hopFile)?.let(::recordBytesHash)
                        return fileResult(hopFile, DataSource.DISK)
                    }
                    if (networkAllowed) {
                        tryFetchOnlineHopResult(source, cachedPages, hopPage)?.let { return it }
                    }
                }
                evaluated?.hash?.let(::recordHash)
                return fileResult(initialFile, DataSource.DISK)
            }

            if (!networkAllowed) {
                val fallbackFile = findAnyCachedFile(pool) ?: findAnyCachedFile(cachedPages)
                if (fallbackFile != null) {
                    if (resumePageIndex == 0) {
                        readPreviewFileBytes(fallbackFile)?.let(::recordBytesHash)
                    }
                    return fileResult(fallbackFile, DataSource.DISK)
                }
            }
        }

        if (!networkAllowed) {
            error("Chapter preview unavailable for ${chapter.name}")
        }

        return fetchFromHttpSource(source, cachedPages)
    }

    private suspend fun resolveLocalOrDownloaded(source: Source): FetchResult? {
        if (manga.isLocal()) {
            val localSource = source as? LocalSource ?: return null
            return when (val format = localSource.getFormat(chapter.toSChapter())) {
                is Format.Directory -> fetchFromDirectory(format.file)
                is Format.Archive -> fetchFromArchive(format.file)
                is Format.Epub -> fetchFromEpub(format.file)
            }
        }

        val chapterDir = downloadProvider.findChapterDir(
            chapter.name,
            chapter.scanlator,
            chapter.url,
            manga.title,
            source,
        ) ?: return null

        return if (chapterDir.isFile) {
            fetchFromArchive(chapterDir)
        } else {
            fetchFromDirectory(chapterDir)
        }
    }

    private fun fetchFromDirectory(dir: UniFile): FetchResult? {
        val images = dir.listFiles()
            ?.asSequence()
            ?.filter { !it.isDirectory }
            ?.filter { isImageEntry(it.name) { it.openInputStream() } }
            ?.sortedWith { f1, f2 ->
                f1.name.orEmpty().compareToCaseInsensitiveNaturalOrder(f2.name.orEmpty())
            }
            ?.toList()
            .orEmpty()
        if (images.isEmpty()) return null

        val bytes = selectAndReadCandidate(
            items = images,
            isBanner = { isBannerCandidateName(it.name) },
            readBytes = { it.openInputStream().let(::readPreviewBytes) },
        ) ?: return null

        return bytesResult(bytes, DataSource.DISK)
    }

    private fun fetchFromArchive(file: UniFile): FetchResult? {
        val bytes = openArchiveReader(file).use { reader ->
            val entries = reader.useEntries { seq ->
                seq
                    .filter { it.isFile }
                    .filter { entry ->
                        isImageEntry(entry.name) {
                            reader.getInputStream(entry.name) ?: ByteArray(0).inputStream()
                        }
                    }
                    .map { it.name }
                    .sortedWith { n1, n2 -> n1.compareToCaseInsensitiveNaturalOrder(n2) }
                    .toList()
            }
            selectAndReadCandidate(
                items = entries,
                isBanner = ::isBannerCandidateName,
                readBytes = { entryName -> reader.getInputStream(entryName)?.let(::readPreviewBytes) },
            )
        } ?: return null

        return bytesResult(bytes, DataSource.DISK)
    }

    private fun isImageEntry(name: String?, openStream: () -> InputStream): Boolean {
        if (name == null) return false
        val leaf = name.substringAfterLast('/').substringAfterLast('\\')
        val extension = leaf.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (extension in IMAGE_EXTENSIONS) return true
        return ImageUtil.isImage(name, openStream)
    }

    private fun fetchFromEpub(file: UniFile): FetchResult? {
        val bytes = openEpubReader(file).use { epub ->
            val entries = epub.getImagesFromPages()
            selectAndReadCandidate(
                items = entries,
                isBanner = ::isBannerCandidateName,
                readBytes = { entry -> epub.getInputStream(entry)?.let(::readPreviewBytes) },
            )
        } ?: return null

        return bytesResult(bytes, DataSource.DISK)
    }

    private fun <T> orderCandidates(
        items: List<T>,
        isBanner: (T) -> Boolean,
    ): Pair<List<T>, Int> {
        if (items.isEmpty()) return emptyList<T>() to 0
        val pool = if (resumePageIndex > 0) {
            items
        } else {
            items.filterNot(isBanner).ifEmpty { items }
        }
        val initialIndex = selectInitialPreviewIndex(pool.size, resumePageIndex)
        return pool to initialIndex
    }

    private inline fun <T, R : Any> selectCandidateWithHop(
        items: List<T>,
        noinline isBanner: (T) -> Boolean,
        extractBytes: (R) -> ByteArray,
        readCandidate: (T) -> R?,
    ): R? {
        val (pool, initialIndex) = orderCandidates(items, isBanner)
        if (pool.isEmpty()) return null

        val initialResult = readCandidate(pool[initialIndex]) ?: return null
        val evaluated = evaluateBytes(extractBytes(initialResult), canHop = initialIndex + 1 < pool.size)
        if (evaluated.shouldHop) {
            val hopResult = try {
                readCandidate(pool[initialIndex + 1])
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                null
            }
            if (hopResult != null) {
                recordBytesHash(extractBytes(hopResult))
                return hopResult
            }
        }
        evaluated.hash?.let(::recordHash)
        return initialResult
    }

    private fun <T> selectAndReadCandidate(
        items: List<T>,
        isBanner: (T) -> Boolean,
        readBytes: (T) -> ByteArray?,
    ): ByteArray? {
        return selectCandidateWithHop(
            items = items,
            isBanner = isBanner,
            extractBytes = { it },
            readCandidate = readBytes,
        )
    }

    private fun evaluateBytes(bytes: ByteArray, canHop: Boolean): EvaluatedPreview {
        if (resumePageIndex != 0) return EvaluatedPreview(hash = null, shouldHop = false)
        val sample = inspectPreviewPixels(bytes) ?: return EvaluatedPreview(hash = null, shouldHop = false)
        val hash = computeDHash(sample)
        val shouldHop = canHop && (
            computeDetailScore(sample) < MIN_PREVIEW_DETAIL_SCORE ||
                dedupeStore.isNearDuplicate(
                    sourceId = manga.source,
                    mangaId = manga.id,
                    chapterId = chapter.id,
                    hash = hash,
                )
            )
        return EvaluatedPreview(hash = hash, shouldHop = shouldHop)
    }

    private fun recordBytesHash(bytes: ByteArray) {
        if (resumePageIndex != 0) return
        val sample = inspectPreviewPixels(bytes) ?: return
        recordHash(computeDHash(sample))
    }

    private fun recordHash(hash: Long) {
        dedupeStore.record(
            sourceId = manga.source,
            mangaId = manga.id,
            chapterId = chapter.id,
            hash = hash,
        )
    }

    private fun readPreviewBytes(stream: InputStream): ByteArray {
        return stream.use { readPreviewBufferedSource(it.source().buffer()) }
    }

    private fun readPreviewBytes(responseBody: ResponseBody): ByteArray {
        return responseBody.use { readPreviewBufferedSource(it.source()) }
    }

    private fun readPreviewFileBytes(file: File): ByteArray? {
        return try {
            file.source().buffer().use(::readPreviewBufferedSource)
        } catch (_: IOException) {
            null
        }
    }

    private fun readPreviewBufferedSource(source: BufferedSource): ByteArray {
        return source.use { buffered ->
            val buffer = Buffer()
            var remaining = MAX_PREVIEW_BYTES
            while (remaining > 0L) {
                val read = buffered.read(buffer, remaining)
                if (read == -1L) break
                remaining -= read
            }
            if (!buffered.exhausted()) {
                throw IOException("Chapter preview exceeds maximum size of $MAX_PREVIEW_BYTES bytes")
            }
            buffer.readByteArray()
        }
    }

    private fun bytesResult(bytes: ByteArray, dataSource: DataSource): FetchResult {
        return SourceFetchResult(
            source = ImageSource(
                source = Buffer().write(bytes),
                fileSystem = FileSystem.SYSTEM,
            ),
            mimeType = MIME_IMAGE,
            dataSource = dataSource,
        )
    }

    private suspend fun tryFetchOnlineHopResult(
        source: HttpSource,
        pages: List<Page>,
        hopPage: Page,
    ): FetchResult? {
        return try {
            networkSemaphore.withPermit {
                var resolved = false
                val hopResult = fetchCandidatePage(source, hopPage) { resolved = true }
                if (resolved) {
                    chapterCache.putPageList(chapter, pages)
                }
                recordBytesHash(hopResult.bytes)
                commitOrBufferResult(hopResult.bytes, hopResult.dataSource)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            null
        }
    }

    private suspend fun fetchFromHttpSource(
        source: HttpSource,
        cachedPages: List<Page>?,
    ): FetchResult {
        return networkSemaphore.withPermit {
            var pages = cachedPages?.takeIf { it.isNotEmpty() }
            var shouldCachePages = false
            if (pages == null) {
                pages = source.getPageList(chapter.toSChapter())
                shouldCachePages = pages.isNotEmpty()
            }
            if (pages.isEmpty()) error("Chapter ${chapter.name} has no pages")

            val result = try {
                selectCandidateWithHop(
                    items = pages,
                    isBanner = ::isBannerPage,
                    extractBytes = FetchedPageBytes::bytes,
                ) { page ->
                    fetchCandidatePage(source, page) { shouldCachePages = true }
                } ?: error("Chapter ${chapter.name} has no pages")
            } catch (e: Throwable) {
                if (e !is CancellationException && shouldCachePages) {
                    runCatching { chapterCache.putPageList(chapter, pages) }
                }
                throw e
            }

            if (shouldCachePages) {
                chapterCache.putPageList(chapter, pages)
            }

            commitOrBufferResult(result.bytes, result.dataSource)
        }
    }

    private suspend fun fetchCandidatePage(
        source: HttpSource,
        page: Page,
        onUrlResolved: () -> Unit,
    ): FetchedPageBytes {
        page.cachedFile()?.let { file ->
            readPreviewFileBytes(file)?.let { return FetchedPageBytes(it, DataSource.DISK) }
        }
        if (page.imageUrl.isNullOrBlank()) {
            val resolved = source.getImageUrl(page)
            check(resolved.isNotBlank()) { "Blank image URL for ${chapter.name}" }
            page.imageUrl = resolved
            onUrlResolved()
            page.cachedFile()?.let { file ->
                readPreviewFileBytes(file)?.let { return FetchedPageBytes(it, DataSource.DISK) }
            }
        }
        val response = source.getImage(page)
        val bytes = readPreviewBytes(response.body)
        return FetchedPageBytes(bytes, DataSource.NETWORK)
    }

    private fun commitOrBufferResult(bytes: ByteArray, dataSource: DataSource): FetchResult {
        if (dataSource == DataSource.NETWORK) {
            val diskCache = imageLoader.diskCache
            if (options.diskCachePolicy.writeEnabled && diskCache != null) {
                val snapshot = writeBytesToDiskCache(diskCache, bytes)
                    ?: throw IOException("Failed to commit chapter preview to disk cache")
                return SourceFetchResult(
                    source = snapshot.toImageSource(),
                    mimeType = MIME_IMAGE,
                    dataSource = DataSource.NETWORK,
                )
            }
        }
        return bytesResult(bytes, dataSource)
    }

    private suspend fun Page.cachedFile(): File? {
        val url = imageUrl?.takeIf { it.isNotBlank() } ?: return null
        return chapterCache.getImageFile(url)?.takeIf { it.exists() }
    }

    private suspend fun findAnyCachedFile(pages: List<Page>): File? {
        for (page in pages) {
            page.cachedFile()?.let { return it }
        }
        return null
    }

    private fun isBannerPage(page: Page): Boolean {
        return isBannerCandidateName(page.imageUrl) || isBannerCandidateName(page.url)
    }

    private fun fileResult(file: File, dataSource: DataSource): FetchResult {
        return SourceFetchResult(
            source = ImageSource(
                file = file.toOkioPath(),
                fileSystem = FileSystem.SYSTEM,
                diskCacheKey = diskCacheKey,
            ),
            mimeType = MIME_IMAGE,
            dataSource = dataSource,
        )
    }

    private fun readFromDiskCache(): DiskCache.Snapshot? {
        return if (options.diskCachePolicy.readEnabled) {
            imageLoader.diskCache?.openSnapshot(diskCacheKey)
        } else {
            null
        }
    }

    private fun writeBytesToDiskCache(
        diskCache: DiskCache,
        bytes: ByteArray,
    ): DiskCache.Snapshot? {
        val editor = diskCache.openEditor(diskCacheKey) ?: return null
        return try {
            diskCache.fileSystem.write(editor.data) {
                write(bytes)
            }
            editor.commitAndOpenSnapshot()
        } catch (e: Throwable) {
            try {
                editor.abort()
            } catch (_: Throwable) {
            }
            throw e
        }
    }

    private fun DiskCache.Snapshot.toImageSource(): ImageSource {
        return ImageSource(
            file = data,
            fileSystem = FileSystem.SYSTEM,
            diskCacheKey = diskCacheKey,
            closeable = this,
        )
    }

    private data class EvaluatedPreview(
        val hash: Long?,
        val shouldHop: Boolean,
    )

    private data class FetchedPageBytes(
        val bytes: ByteArray,
        val dataSource: DataSource,
    )

    class Factory(
        private val chapterCache: ChapterCache,
        private val downloadProvider: DownloadProvider,
        private val sourceManager: SourceManager,
    ) : Fetcher.Factory<ChapterPreview> {

        override fun create(data: ChapterPreview, options: Options, imageLoader: ImageLoader): Fetcher {
            return ChapterPreviewFetcher(
                manga = data.manga,
                chapter = data.chapter,
                options = options,
                diskCacheKeyLazy = lazy { imageLoader.components.key(data, options)!! },
                chapterCache = chapterCache,
                downloadProvider = downloadProvider,
                sourceManager = sourceManager,
                imageLoader = imageLoader,
            )
        }
    }

    companion object {
        private const val MIME_IMAGE = "image/*"
        private const val MAX_PREVIEW_BYTES = 32L * 1024L * 1024L

        private val IMAGE_EXTENSIONS: Set<String> =
            ImageUtil.ImageType.entries.mapTo(hashSetOf()) { it.extension } + "jpeg"

        private val concurrentRequests = DeDupeConcurrentRequests<FetchResult>()
        private val sharedDedupeStore = PreviewDedupeStore()

        // Bounds concurrent online page-list + image fetches across visible preview cards
        private val networkSemaphore = Semaphore(2)
    }
}
