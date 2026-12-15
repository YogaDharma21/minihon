package eu.kanade.tachiyomi.ui.browse.extension.details

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import eu.kanade.domain.extension.interactor.ExtensionSourceItem
import eu.kanade.domain.extension.interactor.GetExtensionSources
import eu.kanade.domain.source.interactor.ToggleIncognito
import eu.kanade.domain.source.interactor.ToggleSource
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.extractCookieDomains
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.InstallStep
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import logcat.LogPriority
import okhttp3.HttpUrl.Companion.toHttpUrl
import tachiyomi.core.common.util.system.logcat
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class ExtensionDetailsViewModel(
    @Assisted pkgName: String,
    private val context: Context,
    private val network: NetworkHelper,
    private val extensionManager: ExtensionManager,
    private val getExtensionSources: GetExtensionSources,
    private val toggleSource: ToggleSource,
    private val toggleIncognito: ToggleIncognito,
    private val preferences: SourcePreferences,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(pkgName: String): ExtensionDetailsViewModel
    }

    private val installStep = MutableStateFlow<InstallStep>(InstallStep.Idle)
    private val cookieRefreshTrigger = MutableStateFlow(0)
    private var updateJob: Job? = null

    val state: StateFlow<State> = extensionManager.loadedExtensionsFlow
        .map { it.firstOrNull { extension -> extension.pkgName == pkgName } }
        .distinctUntilChanged()
        .flatMapLatest { extension ->
            if (extension == null) return@flatMapLatest flowOf(State.Uninstalled)
            val urls = extensionHttpUrls(extension)
            val cookieDomains = extractCookieDomains(urls)
            combine(
                subscribeToSources(extension),
                preferences.incognitoExtensions.changes().map { pkgName in it }.distinctUntilChanged(),
                extensionManager.availableExtensionsFlow
                    .map { available ->
                        if (extension.hasUpdate) extension.findUpdate(available)?.versionName else null
                    }
                    .distinctUntilChanged(),
                installStep,
                cookieRefreshTrigger
                    .map { countCookies(urls) }
                    .flowOn(Dispatchers.IO)
                    .distinctUntilChanged(),
            ) { sources, isIncognito, availableUpdateVersion, currentInstallStep, cookieCount ->
                State.Success(
                    extension = extension,
                    isIncognito = isIncognito,
                    sources = sources,
                    availableUpdateVersion = availableUpdateVersion,
                    installStep = currentInstallStep,
                    cookieCount = cookieCount,
                    cookieDomains = cookieDomains,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State.Loading)

    private val successState: State.Success?
        get() = state.value as? State.Success

    private fun extensionHttpUrls(extension: Extension.Loaded): List<String> {
        return extension.sources
            .filterIsInstance<HttpSource>()
            .flatMap { source ->
                listOfNotNull(
                    source.baseUrl,
                    runCatching { source.getHomeUrl() }.getOrNull(),
                )
            }
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun countCookies(urls: List<String>): Int {
        if (urls.isEmpty()) return 0
        return urls
            .flatMap { url ->
                runCatching {
                    network.cookieJar.get(url.toHttpUrl())
                }.getOrDefault(emptyList())
            }
            .distinctBy { Triple(it.name, it.domain, it.path) }
            .size
    }

    private fun subscribeToSources(extension: Extension.Loaded): Flow<List<ExtensionSourceItem>> {
        return getExtensionSources.subscribe(extension)
            .map {
                it.sortedWith(
                    compareBy(
                        { !it.enabled },
                        { item ->
                            item.source.name.takeIf { item.labelAsName }
                                ?: LocaleHelper.getSourceDisplayName(item.source.lang, context).lowercase()
                        },
                    ),
                )
            }
            .catch { throwable ->
                logcat(LogPriority.ERROR, throwable)
                emit(listOf())
            }
    }

    fun clearCookies() {
        val extension = successState?.extension ?: return

        val urls = extensionHttpUrls(extension)

        viewModelScope.launch(Dispatchers.IO) {
            val cleared = urls.sumOf {
                try {
                    network.cookieJar.remove(it.toHttpUrl())
                } catch (e: Exception) {
                    logcat(LogPriority.ERROR, e) { "Failed to clear cookies for $it" }
                    0
                }
            }

            cookieRefreshTrigger.update { it + 1 }

            logcat { "Cleared $cleared cookies for: ${urls.joinToString()}" }
        }
    }

    fun updateExtension() {
        if (updateJob?.isActive == true) return
        val extension = successState?.extension ?: return
        updateJob = viewModelScope.launch(Dispatchers.IO) {
            extensionManager.updateExtension(extension)
                .onEach { step -> installStep.value = step }
                .takeWhile { step -> step != InstallStep.Installed }
                .catch { e ->
                    logcat(LogPriority.ERROR, e)
                    installStep.value = InstallStep.Error
                }
                .onCompletion { cause ->
                    if (cause == null && installStep.value != InstallStep.Error) {
                        installStep.value = InstallStep.Idle
                    }
                }
                .collect()
        }
    }

    fun cancelUpdate() {
        val extension = successState?.extension ?: return
        updateJob?.cancel()
        updateJob = null
        extensionManager.cancelInstallUpdateExtension(extension)
        installStep.value = InstallStep.Idle
    }

    fun uninstallExtension() {
        val extension = successState?.extension ?: return
        extensionManager.uninstallExtension(extension)
    }

    fun toggleSource(sourceId: Long) {
        toggleSource.await(sourceId)
    }

    fun toggleSources(enable: Boolean) {
        successState?.extension?.sources
            ?.map { it.id }
            ?.let { toggleSource.await(it, enable) }
    }

    fun toggleIncognito(enable: Boolean) {
        successState?.extension?.pkgName?.let { packageName ->
            toggleIncognito.await(packageName, enable)
        }
    }

    sealed interface State {

        data object Loading : State

        data object Uninstalled : State

        @Immutable
        data class Success(
            val extension: Extension.Loaded,
            val isIncognito: Boolean,
            val sources: List<ExtensionSourceItem>,
            val availableUpdateVersion: String? = null,
            val installStep: InstallStep = InstallStep.Idle,
            val cookieCount: Int = 0,
            val cookieDomains: List<String> = emptyList(),
        ) : State
    }
}
