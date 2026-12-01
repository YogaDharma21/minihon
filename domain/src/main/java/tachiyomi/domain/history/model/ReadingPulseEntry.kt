package tachiyomi.domain.history.model

import tachiyomi.domain.manga.model.MangaCover
import kotlin.time.Instant

data class ReadingPulseEntry(
    val mangaId: Long,
    val title: String,
    val readAt: Instant?,
    val readDuration: Long,
    val coverData: MangaCover,
)
