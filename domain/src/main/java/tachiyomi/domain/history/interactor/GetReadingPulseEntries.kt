package tachiyomi.domain.history.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.model.ReadingPulseEntry
import tachiyomi.domain.history.repository.HistoryRepository

@Inject
class GetReadingPulseEntries(
    private val repository: HistoryRepository,
) {

    suspend fun await(): List<ReadingPulseEntry> {
        return repository.getReadingPulseEntries()
    }
}
