package eu.kanade.tachiyomi.ui.stats

import androidx.compose.ui.util.fastDistinctBy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.StatsTimeframe
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import tachiyomi.domain.history.interactor.GetReadingPulseEntries
import tachiyomi.domain.history.model.ReadingPulseEntry
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.interactor.GetLibraryManga
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.domain.track.interactor.GetTracksPerManga
import tachiyomi.domain.track.model.Track

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class StatsViewModel internal constructor(
    private val downloadManager: DownloadManager,
    private val getLibraryManga: GetLibraryManga,
    private val getReadingPulseEntries: GetReadingPulseEntries,
    private val getTracksPerManga: GetTracksPerManga,
    private val sourceManager: SourceManager,
    private val trackerManager: TrackerManager,
    private val calculator: StatsCalculator,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    @Inject
    constructor(
        downloadManager: DownloadManager,
        getLibraryManga: GetLibraryManga,
        getReadingPulseEntries: GetReadingPulseEntries,
        getTracksPerManga: GetTracksPerManga,
        sourceManager: SourceManager,
        trackerManager: TrackerManager,
    ) : this(
        downloadManager = downloadManager,
        getLibraryManga = getLibraryManga,
        getReadingPulseEntries = getReadingPulseEntries,
        getTracksPerManga = getTracksPerManga,
        sourceManager = sourceManager,
        trackerManager = trackerManager,
        calculator = StatsCalculator(),
        ioDispatcher = Dispatchers.IO,
    )

    val state: StateFlow<StatsScreenState>
        field = MutableStateFlow<StatsScreenState>(StatsScreenState.Loading)

    private val stateLock = Any()
    private var snapshot: StatsSnapshot? = null
    private var activeTimeframe: StatsTimeframe = StatsTimeframe.ALL

    init {
        viewModelScope.launch(ioDispatcher) {
            val distinctLibraryManga = getLibraryManga.await().fastDistinctBy { it.id }
            val pulseEntries = getReadingPulseEntries.await()
            val downloadCount = downloadManager.getDownloadCount()
            val tracksPerManga = getTracksPerManga.await()
            val loggedInTrackers = trackerManager.loggedInTrackers()
            val sourceNames = distinctLibraryManga
                .map { it.manga.source }
                .distinct()
                .associateWith { sourceId -> sourceManager.getOrStub(sourceId).name }

            val loadedSnapshot = StatsSnapshot(
                libraryManga = distinctLibraryManga,
                pulseEntries = pulseEntries,
                downloadCount = downloadCount,
                tracksPerManga = tracksPerManga,
                sourceNames = sourceNames,
                loggedInTrackers = loggedInTrackers,
            )

            synchronized(stateLock) {
                snapshot = loadedSnapshot
                state.value = computeState(loadedSnapshot, activeTimeframe)
            }
        }
    }

    fun setTimeframe(timeframe: StatsTimeframe) {
        synchronized(stateLock) {
            if (activeTimeframe == timeframe && state.value is StatsScreenState.Success) {
                return
            }
            activeTimeframe = timeframe
            val currentSnapshot = snapshot ?: return
            state.value = computeState(currentSnapshot, timeframe)
        }
    }

    private fun computeState(
        snapshot: StatsSnapshot,
        timeframe: StatsTimeframe,
    ): StatsScreenState.Success {
        return calculator.compute(
            libraryManga = snapshot.libraryManga,
            pulseEntries = snapshot.pulseEntries,
            downloadCount = snapshot.downloadCount,
            tracksPerManga = snapshot.tracksPerManga,
            sourceNames = snapshot.sourceNames,
            loggedInTrackers = snapshot.loggedInTrackers,
            timeframe = timeframe,
        )
    }

    private data class StatsSnapshot(
        val libraryManga: List<LibraryManga>,
        val pulseEntries: List<ReadingPulseEntry>,
        val downloadCount: Int,
        val tracksPerManga: Map<Long, List<Track>>,
        val sourceNames: Map<Long, String>,
        val loggedInTrackers: List<Tracker>,
    )
}
