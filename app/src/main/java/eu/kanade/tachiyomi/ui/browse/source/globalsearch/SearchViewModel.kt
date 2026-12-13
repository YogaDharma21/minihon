package eu.kanade.tachiyomi.ui.browse.source.globalsearch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.produceState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.domain.manga.model.toDomainManga
import tachiyomi.core.common.preference.toggle
import tachiyomi.domain.manga.interactor.GetLibraryManga
import tachiyomi.domain.manga.interactor.GetManga
import tachiyomi.domain.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.source.local.isLocal
import java.util.concurrent.ConcurrentHashMap

abstract class SearchViewModel(
    initialState: State = State(),
    sourcePreferences: SourcePreferences,
    private val sourceManager: SourceManager,
    private val extensionManager: ExtensionManager,
    private val networkToLocalManga: NetworkToLocalManga,
    private val getManga: GetManga,
    private val preferences: SourcePreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val getLibraryManga: GetLibraryManga? = null,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(initialState)

    // Subclasses can't touch the backing field (Kotlin forbids a visibility modifier on one),
    // so state writes from them go through here.
    protected fun updateState(function: (State) -> State) {
        state.update(function)
    }

    private val coroutineDispatcher = if (ioDispatcher === Dispatchers.IO) {
        ioDispatcher.limitedParallelism(5)
    } else {
        ioDispatcher
    }
    private var searchJob: Job? = null
    private val retryJobs = ConcurrentHashMap<Long, Job>()
    private val defaultFilterSnapshots = ConcurrentHashMap<Long, List<Any?>>()
    private val sourceRequestTokens = ConcurrentHashMap<Long, Any>()

    private val enabledLanguages = sourcePreferences.enabledLanguages.get()
    private val disabledSources = sourcePreferences.disabledSources.get()
    protected val pinnedSources = sourcePreferences.pinnedSources.get()

    private var lastQuery: String? = null
    private var lastSourceFilter: SourceFilter? = null

    protected var extensionFilter: String? = null

    open val sortComparator = { map: Map<Source, SearchItemResult> ->
        compareBy<Source>(
            { (map[it] as? SearchItemResult.Success)?.isEmpty ?: true },
            { "${it.id}" !in pinnedSources },
            { "${it.name.lowercase()} (${it.lang})" },
        )
    }

    init {
        viewModelScope.launch {
            preferences.globalSearchFilterState.changes().collectLatest { onlyShowHasResults ->
                state.update {
                    it.copy(onlyShowHasResults = onlyShowHasResults).clearExcludedSelection()
                }
            }
        }
        getLibraryManga?.let { libraryMangaInteractor ->
            viewModelScope.launch {
                libraryMangaInteractor.subscribe().collectLatest { libraryManga ->
                    val keys = libraryManga.mapTo(HashSet(libraryManga.size)) {
                        it.manga.source to it.manga.url
                    }
                    state.update {
                        it.copy(libraryMangaKeys = keys).clearExcludedSelection()
                    }
                }
            }
        }
    }

    @Composable
    fun getManga(initialManga: Manga): androidx.compose.runtime.State<Manga> {
        return produceState(initialValue = initialManga, initialManga.url, initialManga.source) {
            getManga.subscribe(initialManga.url, initialManga.source)
                .filterNotNull()
                .collectLatest { manga ->
                    value = manga
                }
        }
    }

    open suspend fun getEnabledSources(): List<Source> {
        return sourceManager.getAll()
            .filter { (it.lang in enabledLanguages || it.isLocal()) && "${it.id}" !in disabledSources }
            .sortedWith(
                compareBy(
                    { "${it.id}" !in pinnedSources },
                    { "${it.name.lowercase()} (${it.lang})" },
                ),
            )
    }

    private suspend fun getSelectedSources(): List<Source> {
        val enabledSources = getEnabledSources()

        val filter = extensionFilter
        if (filter.isNullOrEmpty()) {
            return enabledSources
        }

        return extensionManager.getLoadedExtensions()
            .filter { it.pkgName == filter }
            .flatMap { it.sources }
            .filter { it in enabledSources }
    }

    fun updateSearchQuery(query: String?) {
        state.update { current ->
            current.copy(
                searchQuery = query,
                sheetSourceId = if (query.isNullOrBlank()) null else current.sheetSourceId,
            )
        }
    }

    fun setSourceFilter(filter: SourceFilter) {
        state.update { it.copy(sourceFilter = filter) }
        search()
    }

    fun toggleFilterResults() {
        preferences.globalSearchFilterState.toggle()
    }

    fun selectLanguageFilter(lang: String?) {
        state.update { it.withLanguageFilter(lang) }
    }

    fun toggleHideInLibrary() {
        state.update {
            it.copy(hideInLibrary = !it.hideInLibrary).clearExcludedSelection()
        }
    }

    fun resetFilters() {
        preferences.globalSearchFilterState.set(false)
        state.update {
            it.copy(
                selectedLang = null,
                hideInLibrary = false,
            )
        }
    }

    private fun State.withLanguageFilter(lang: String?): State {
        return copy(selectedLang = lang).clearExcludedSelection()
    }

    private fun State.clearExcludedSelection(): State {
        val nextFocused = effectiveFocusedSourceId
        val nextSheet = sheetSourceId?.takeIf { id ->
            visibleSourceResults.keys.any { it.id == id }
        }
        return if (nextFocused == focusedSourceId && nextSheet == sheetSourceId) {
            this
        } else {
            copy(
                focusedSourceId = nextFocused,
                sheetSourceId = nextSheet,
            )
        }
    }

    fun selectFocusedSource(sourceId: Long?) {
        state.update { current ->
            val nextSourceId = if (sourceId == null || current.focusedSourceId == sourceId) {
                null
            } else {
                sourceId
            }
            current.copy(
                focusedSourceId = nextSourceId,
                sheetSourceId = null,
            )
        }
    }

    fun openSourceSheet(sourceId: Long) {
        state.update { it.copy(sheetSourceId = sourceId) }
        if (sourceId !in state.value.sourceFilters) {
            val source = state.value.items.keys.firstOrNull { it.id == sourceId } ?: return
            viewModelScope.launch(ioDispatcher) {
                val filters = source.getFilterList()
                defaultFilterSnapshots.putIfAbsent(sourceId, snapshotFilterStates(filters))
                state.update { current ->
                    if (sourceId in current.sourceFilters) {
                        current
                    } else {
                        current.copy(sourceFilters = current.sourceFilters + (sourceId to filters))
                    }
                }
            }
        }
    }

    fun closeSourceSheet() {
        state.update { it.copy(sheetSourceId = null) }
    }

    fun updateSourceFilters(sourceId: Long, filters: FilterList) {
        state.update { current ->
            current.copy(sourceFilters = current.sourceFilters + (sourceId to filters))
        }
    }

    fun resetSourceFilters(source: Source) {
        viewModelScope.launch(ioDispatcher) {
            val freshFilters = source.getFilterList()
            defaultFilterSnapshots[source.id] = snapshotFilterStates(freshFilters)
            state.update { current ->
                current.copy(sourceFilters = current.sourceFilters + (source.id to freshFilters))
            }
        }
    }

    fun applySourceFilters(source: Source, filters: FilterList) {
        val query = lastQuery?.takeIf { it.isNotBlank() } ?: state.value.searchQuery.orEmpty()
        retryJobs.remove(source.id)?.cancel()

        val currentSnapshot = snapshotFilterStates(filters)
        val existingDefault = defaultFilterSnapshots[source.id]
        state.update { current ->
            val newItems = current.items + (source to SearchItemResult.Loading)
            val newActiveIds = if (existingDefault != null) {
                if (currentSnapshot != existingDefault) {
                    current.activeFilterSourceIds + source.id
                } else {
                    current.activeFilterSourceIds - source.id
                }
            } else {
                current.activeFilterSourceIds
            }
            current.copy(
                items = newItems.toSortedMap(sortComparator(newItems)),
                sourceFilters = current.sourceFilters + (source.id to filters),
                activeFilterSourceIds = newActiveIds,
            )
        }

        val token = Any()
        sourceRequestTokens[source.id] = token
        val job = viewModelScope.launch(ioDispatcher, start = CoroutineStart.LAZY) {
            if (existingDefault == null) {
                val defaultSnapshot = defaultFilterSnapshots.getOrPut(source.id) {
                    snapshotFilterStates(source.getFilterList())
                }
                val isActiveFilter = currentSnapshot != defaultSnapshot
                state.update { current ->
                    val newActiveIds = if (isActiveFilter) {
                        current.activeFilterSourceIds + source.id
                    } else {
                        current.activeFilterSourceIds - source.id
                    }
                    current.copy(activeFilterSourceIds = newActiveIds)
                }
            }

            val result = fetchSourceResult(source, query, filters)
            if (isActive && sourceRequestTokens[source.id] === token) {
                updateItem(source, result)
            }
        }
        retryJobs[source.id] = job
        job.invokeOnCompletion { retryJobs.remove(source.id, job) }
        job.start()
    }

    fun retrySource(source: Source) {
        val query = lastQuery?.takeIf { it.isNotBlank() } ?: state.value.searchQuery
        if (query.isNullOrBlank()) return

        retryJobs.remove(source.id)?.cancel()
        updateItem(source, SearchItemResult.Loading)

        val filters = state.value.sourceFilters[source.id]
        val token = Any()
        sourceRequestTokens[source.id] = token
        val job = viewModelScope.launch(ioDispatcher, start = CoroutineStart.LAZY) {
            val result = fetchSourceResult(source, query, filters ?: source.getFilterList())
            if (isActive && sourceRequestTokens[source.id] === token) {
                updateItem(source, result)
            }
        }
        retryJobs[source.id] = job
        job.invokeOnCompletion { retryJobs.remove(source.id, job) }
        job.start()
    }

    fun search() {
        val query = state.value.searchQuery
        val sourceFilter = state.value.sourceFilter

        if (query.isNullOrBlank()) return

        val sameQuery = this.lastQuery == query
        if (sameQuery && this.lastSourceFilter == sourceFilter) return

        this.lastQuery = query
        this.lastSourceFilter = sourceFilter

        searchJob?.cancel()
        retryJobs.values.forEach { it.cancel() }
        retryJobs.clear()
        if (!sameQuery) {
            defaultFilterSnapshots.clear()
            sourceRequestTokens.clear()
        }
        state.update { current ->
            current.copy(
                sheetSourceId = null,
                focusedSourceId = if (sameQuery) current.focusedSourceId else null,
                sourceFilters = if (sameQuery) current.sourceFilters else emptyMap(),
                activeFilterSourceIds = if (sameQuery) current.activeFilterSourceIds else emptySet(),
            )
        }

        searchJob = viewModelScope.launch(ioDispatcher) {
            val sources = getSelectedSources()

            // Reuse previous results if possible
            if (sameQuery) {
                val existingResults = state.value.items
                updateItems(
                    sources
                        .associateWith { existingResults[it] ?: SearchItemResult.Loading },
                )
            } else {
                updateItems(
                    sources
                        .associateWith { SearchItemResult.Loading },
                )
            }

            sources.map { source ->
                async {
                    if (state.value.items[source] !is SearchItemResult.Loading) {
                        return@async
                    }

                    val token = Any()
                    sourceRequestTokens[source.id] = token
                    val filters = state.value.sourceFilters[source.id] ?: source.getFilterList()
                    val result = fetchSourceResult(source, query, filters)
                    if (isActive && sourceRequestTokens[source.id] === token) {
                        updateItem(source, result)
                    }
                }
            }
                .awaitAll()
        }
    }

    private suspend fun fetchSourceResult(
        source: Source,
        query: String,
        filters: FilterList,
    ): SearchItemResult {
        return try {
            val page = withContext(coroutineDispatcher) {
                source.getSearchManga(1, query, filters)
            }

            val titles = page.mangas
                .map { it.toDomainManga(source.id) }
                .distinctBy { it.url }
                .let { networkToLocalManga(it) }

            SearchItemResult.Success(titles)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SearchItemResult.Error(e)
        }
    }

    private fun updateItems(items: Map<Source, SearchItemResult>) {
        state.update {
            it.copy(
                items = items
                    .toSortedMap(sortComparator(items)),
            ).clearExcludedSelection()
        }
    }

    private fun updateItem(source: Source, result: SearchItemResult) {
        state.update { currentState ->
            val newItems = currentState.items + (source to result)
            currentState.copy(
                items = newItems.toSortedMap(sortComparator(newItems)),
            ).clearExcludedSelection()
        }
    }

    fun setMigrateDialog(currentId: Long, target: Manga) {
        viewModelScope.launch(ioDispatcher) {
            val current = getManga.await(currentId) ?: return@launch
            state.update { it.copy(dialog = Dialog.Migrate(target, current)) }
        }
    }

    fun clearDialog() {
        state.update { it.copy(dialog = null) }
    }

    @Immutable
    data class State(
        val from: Manga? = null,
        val searchQuery: String? = null,
        val sourceFilter: SourceFilter = SourceFilter.PinnedOnly,
        val onlyShowHasResults: Boolean = false,
        val selectedLang: String? = null,
        val hideInLibrary: Boolean = false,
        val focusedSourceId: Long? = null,
        val sheetSourceId: Long? = null,
        val libraryMangaKeys: Set<Pair<Long, String>>? = null,
        val items: Map<Source, SearchItemResult> = mapOf(),
        val sourceFilters: Map<Long, FilterList> = emptyMap(),
        val activeFilterSourceIds: Set<Long> = emptySet(),
        val dialog: Dialog? = null,
    ) {
        val progress: Int = items.count { it.value !is SearchItemResult.Loading }
        val total: Int = items.size
        val activeFilterCount: Int =
            (if (onlyShowHasResults) 1 else 0) +
                (if (selectedLang != null) 1 else 0) +
                (if (hideInLibrary) 1 else 0)

        fun isInLibrary(manga: Manga): Boolean {
            return libraryMangaKeys?.contains(manga.source to manga.url) ?: manga.favorite
        }

        val availableLanguages: List<String> = items.keys
            .asSequence()
            .map { it.lang }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
            .toList()

        private val unfocusedVisibleResults: Map<Source, SearchItemResult> =
            projectVisibleResults()

        val effectiveFocusedSourceId: Long? = focusedSourceId?.takeIf { id ->
            unfocusedVisibleResults.keys.any { it.id == id }
        }

        val visibleSourceResults: Map<Source, SearchItemResult> =
            if (effectiveFocusedSourceId == null) {
                unfocusedVisibleResults
            } else {
                unfocusedVisibleResults.filterKeys { it.id == effectiveFocusedSourceId }
            }

        val resultPartitions: SearchResultPartitions =
            partitionSearchResults(visibleSourceResults)

        val jumpStripPills: List<JumpStripPill> =
            buildJumpStripPills(
                entries = unfocusedVisibleResults,
                focusedSourceId = effectiveFocusedSourceId,
            )

        val sheetSourceEntry: SourceSearchEntry? = sheetSourceId?.let { id ->
            items.entries
                .firstOrNull { (source, _) ->
                    source.id == id && (selectedLang == null || source.lang == selectedLang)
                }
                ?.let { (source, result) -> SourceSearchEntry(source, projectResult(result)) }
        }

        private fun projectResult(result: SearchItemResult): SearchItemResult {
            return if (hideInLibrary && result is SearchItemResult.Success) {
                SearchItemResult.Success(result.result.filterNot(::isInLibrary))
            } else {
                result
            }
        }

        private fun projectVisibleResults(): Map<Source, SearchItemResult> {
            return buildMap {
                for ((source, result) in items) {
                    if (selectedLang != null && source.lang != selectedLang) continue

                    val projectedResult = projectResult(result)

                    if (source.id in activeFilterSourceIds || projectedResult.isVisible(onlyShowHasResults)) {
                        put(source, projectedResult)
                    }
                }
            }
        }
    }

    sealed interface Dialog {
        data class Migrate(val target: Manga, val current: Manga) : Dialog
    }
}

enum class SourceFilter {
    All,
    PinnedOnly,
}

sealed interface SearchItemResult {
    data object Loading : SearchItemResult

    data class Error(
        val throwable: Throwable,
    ) : SearchItemResult

    data class Success(
        val result: List<Manga>,
    ) : SearchItemResult {
        val isEmpty: Boolean
            get() = result.isEmpty()
    }

    fun isVisible(onlyShowHasResults: Boolean): Boolean {
        return !onlyShowHasResults || (this is Success && !this.isEmpty)
    }
}

@Immutable
data class SourceSearchEntry(
    val source: Source,
    val result: SearchItemResult,
)

@Immutable
data class SearchResultPartitions(
    val populated: List<SourceSearchEntry> = emptyList(),
    val loading: List<SourceSearchEntry> = emptyList(),
    val errored: List<SourceSearchEntry> = emptyList(),
    val empty: List<SourceSearchEntry> = emptyList(),
) {
    val active: List<SourceSearchEntry>
        get() = populated + loading
}

@Immutable
sealed interface JumpStripPill {
    val selected: Boolean

    @Immutable
    data class SourcePill(
        val source: Source,
        val status: SourcePillStatus,
        override val selected: Boolean,
    ) : JumpStripPill
}

@Immutable
sealed interface SourcePillStatus {
    data object Loading : SourcePillStatus
    data object Error : SourcePillStatus
    data class Success(val count: Int) : SourcePillStatus
}

fun partitionSearchResults(results: Map<Source, SearchItemResult>): SearchResultPartitions {
    val populated = mutableListOf<SourceSearchEntry>()
    val loading = mutableListOf<SourceSearchEntry>()
    val errored = mutableListOf<SourceSearchEntry>()
    val empty = mutableListOf<SourceSearchEntry>()

    for ((source, result) in results) {
        val entry = SourceSearchEntry(source, result)
        when (result) {
            SearchItemResult.Loading -> loading.add(entry)
            is SearchItemResult.Error -> errored.add(entry)
            is SearchItemResult.Success -> {
                if (result.isEmpty) {
                    empty.add(entry)
                } else {
                    populated.add(entry)
                }
            }
        }
    }

    return SearchResultPartitions(
        populated = populated,
        loading = loading,
        errored = errored,
        empty = empty,
    )
}

fun buildJumpStripPills(
    entries: Map<Source, SearchItemResult>,
    focusedSourceId: Long?,
): List<JumpStripPill> {
    if (entries.isEmpty()) return emptyList()

    return buildList(entries.size) {
        for ((source, result) in entries) {
            val status = when (result) {
                SearchItemResult.Loading -> SourcePillStatus.Loading
                is SearchItemResult.Error -> SourcePillStatus.Error
                is SearchItemResult.Success -> SourcePillStatus.Success(count = result.result.size)
            }
            add(
                JumpStripPill.SourcePill(
                    source = source,
                    status = status,
                    selected = focusedSourceId == source.id,
                ),
            )
        }
    }
}

fun snapshotFilterStates(filters: List<*>): List<Any?> {
    return filters.map { filter ->
        when (filter) {
            is Filter.Group<*> -> snapshotFilterStates(filter.state)
            is Filter<*> -> filter.state
            else -> filter
        }
    }
}

fun restoreFilterStates(filters: List<*>, snapshot: List<Any?>) {
    filters.forEachIndexed { index, filter ->
        if (index >= snapshot.size) return@forEachIndexed
        val saved = snapshot[index]
        if (filter is Filter<*>) {
            when (filter) {
                is Filter.Group<*> -> {
                    if (saved is List<*>) {
                        restoreFilterStates(filter.state, saved)
                    }
                }
                is Filter.Select<*> -> if (saved is Int) filter.state = saved
                is Filter.Text -> if (saved is String) filter.state = saved
                is Filter.CheckBox -> if (saved is Boolean) filter.state = saved
                is Filter.TriState -> if (saved is Int) filter.state = saved
                is Filter.Sort -> if (saved == null || saved is Filter.Sort.Selection) filter.state = saved
                is Filter.Header, is Filter.Separator -> Unit
            }
        }
    }
}
