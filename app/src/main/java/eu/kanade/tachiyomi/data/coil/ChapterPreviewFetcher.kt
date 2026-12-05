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
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import mihon.core.archive.ArchiveReader
import mihon.core.archive.EpubReader
import mihon.core.archive.archiveReader
import mihon.core.archive.epubReader
import mihon.data.cache.ChapterCache
import okhttp3.ResponseBody
import okio.Buffer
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

/**
 * A [Fetcher] that resolves a preview image (first page) for a [ChapterPreview] from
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
) : Fetcher {

    private val diskCacheKey: String
        get() = diskCacheKeyLazy.value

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

        val cachedPages = chapterCache.getPageList(chapter)
        val cachedImageUrl = cachedPages?.firstOrNull()?.imageUrl?.takeIf { it.isNotBlank() }
        if (cachedImageUrl != null) {
            val cachedFile = chapterCache.getImageFile(cachedImageUrl)
            if (cachedFile != null && cachedFile.exists()) {
                return fileResult(cachedFile, DataSource.DISK)
            }
        }

        if (!options.networkCachePolicy.readEnabled || source !is HttpSource) {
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
        val firstImage = dir.listFiles()
            ?.asSequence()
            ?.filter { !it.isDirectory }
            ?.sortedWith { f1, f2 ->
                f1.name.orEmpty().compareToCaseInsensitiveNaturalOrder(f2.name.orEmpty())
            }
            ?.firstOrNull { ImageUtil.isImage(it.name) { it.openInputStream() } }
            ?: return null

        return SourceFetchResult(
            source = ImageSource(
                source = firstImage.openInputStream().source().buffer(),
                fileSystem = FileSystem.SYSTEM,
            ),
            mimeType = MIME_IMAGE,
            dataSource = DataSource.DISK,
        )
    }

    private fun fetchFromArchive(file: UniFile): FetchResult? {
        val buffer = openArchiveReader(file).use { reader ->
            val entryName = reader.useEntries { entries ->
                entries
                    .filter { it.isFile }
                    .sortedWith { f1, f2 -> f1.name.compareToCaseInsensitiveNaturalOrder(f2.name) }
                    .firstOrNull { entry ->
                        ImageUtil.isImage(entry.name) {
                            reader.getInputStream(entry.name) ?: ByteArray(0).inputStream()
                        }
                    }
                    ?.name
            } ?: return@use null

            reader.getInputStream(entryName)?.let(::readPreviewStreamToBuffer)
        } ?: return null

        return bufferResult(buffer)
    }

    private fun fetchFromEpub(file: UniFile): FetchResult? {
        val buffer = openEpubReader(file).use { epub ->
            val entry = epub.getImagesFromPages().firstOrNull() ?: return@use null
            epub.getInputStream(entry)?.let(::readPreviewStreamToBuffer)
        } ?: return null

        return bufferResult(buffer)
    }

    private fun readPreviewStreamToBuffer(stream: InputStream): Buffer {
        return stream.use { input ->
            input.source().buffer().use { source ->
                val buffer = Buffer()
                var remaining = MAX_PREVIEW_BYTES
                while (remaining > 0L) {
                    val read = source.read(buffer, remaining)
                    if (read == -1L) break
                    remaining -= read
                }
                if (!source.exhausted()) {
                    throw IOException("Chapter preview exceeds maximum size of $MAX_PREVIEW_BYTES bytes")
                }
                buffer
            }
        }
    }

    private fun bufferResult(buffer: Buffer): FetchResult {
        return SourceFetchResult(
            source = ImageSource(
                source = buffer,
                fileSystem = FileSystem.SYSTEM,
            ),
            mimeType = MIME_IMAGE,
            dataSource = DataSource.DISK,
        )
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

            val firstPage = pages.firstOrNull() ?: error("Chapter ${chapter.name} has no pages")
            if (firstPage.imageUrl.isNullOrBlank()) {
                val resolved = source.getImageUrl(firstPage)
                check(resolved.isNotBlank()) { "Blank image URL for ${chapter.name}" }
                firstPage.imageUrl = resolved
                shouldCachePages = true
            }
            if (shouldCachePages) {
                chapterCache.putPageList(chapter, pages)
            }

            val response = source.getImage(firstPage)
            val responseBody = response.body
            val diskCache = imageLoader.diskCache
            if (options.diskCachePolicy.writeEnabled && diskCache != null) {
                val snapshot = writeToDiskCache(diskCache, responseBody)
                    ?: throw IOException("Failed to commit chapter preview to disk cache")
                return@withPermit SourceFetchResult(
                    source = snapshot.toImageSource(),
                    mimeType = MIME_IMAGE,
                    dataSource = DataSource.NETWORK,
                )
            }

            try {
                SourceFetchResult(
                    source = ImageSource(
                        source = responseBody.source(),
                        fileSystem = FileSystem.SYSTEM,
                    ),
                    mimeType = MIME_IMAGE,
                    dataSource = DataSource.NETWORK,
                )
            } catch (e: Throwable) {
                responseBody.close()
                throw e
            }
        }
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

    private fun writeToDiskCache(
        diskCache: DiskCache,
        responseBody: ResponseBody,
    ): DiskCache.Snapshot? {
        return responseBody.use { body ->
            val editor = diskCache.openEditor(diskCacheKey) ?: return null
            try {
                diskCache.fileSystem.write(editor.data) {
                    body.source().readAll(this)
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
    }

    private fun DiskCache.Snapshot.toImageSource(): ImageSource {
        return ImageSource(
            file = data,
            fileSystem = FileSystem.SYSTEM,
            diskCacheKey = diskCacheKey,
            closeable = this,
        )
    }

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

        private val concurrentRequests = DeDupeConcurrentRequests<FetchResult>()

        // Bounds concurrent online page-list + image fetches across visible preview cards
        private val networkSemaphore = Semaphore(2)
    }
}
