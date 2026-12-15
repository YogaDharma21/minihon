package eu.kanade.tachiyomi.ui.browse.extension

import android.content.Context
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.extension.interactor.GetExtensionsByType
import eu.kanade.domain.extension.model.Extensions
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.FILTER_ALL
import eu.kanade.presentation.browse.FILTER_INSTALLED
import eu.kanade.tachiyomi.extension.ExtensionManager
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExtensionsViewModelTest {

    private lateinit var preferences: SourcePreferences
    private lateinit var basePreferences: BasePreferences
    private lateinit var extensionManager: ExtensionManager
    private lateinit var getExtensions: GetExtensionsByType
    private lateinit var context: Context

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        preferences = mockk {
            every { extensionUpdatesCount.changes() } returns flowOf(0)
        }
        basePreferences = mockk {
            every { extensionInstaller.changes() } returns flowOf(BasePreferences.ExtensionInstaller.PACKAGEINSTALLER)
        }
        extensionManager = mockk(relaxed = true)
        getExtensions = mockk {
            every { subscribe() } returns flowOf(
                Extensions(
                    updates = emptyList(),
                    loaded = emptyList(),
                    available = emptyList(),
                    notLoaded = emptyList(),
                ),
            )
        }
        context = mockk(relaxed = true)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ExtensionsViewModel {
        return ExtensionsViewModel(
            preferences = preferences,
            basePreferences = basePreferences,
            extensionManager = extensionManager,
            getExtensions = getExtensions,
            context = context,
        )
    }

    @Test
    fun `setViewFilter and resetViewFilter update selectedFilterId in state`() = runBlocking<Unit> {
        val vm = createViewModel()
        val initialState = withTimeout(5_000) {
            vm.state.first { !it.isLoading }
        }
        initialState.selectedFilterId shouldBe FILTER_ALL

        vm.setViewFilter(FILTER_INSTALLED)
        val installedState = withTimeout(5_000) {
            vm.state.first { it.selectedFilterId == FILTER_INSTALLED }
        }
        installedState.selectedFilterId shouldBe FILTER_INSTALLED

        vm.setViewFilter("lang-en")
        val langState = withTimeout(5_000) {
            vm.state.first { it.selectedFilterId == "lang-en" }
        }
        langState.selectedFilterId shouldBe "lang-en"

        vm.resetViewFilter()
        val resetState = withTimeout(5_000) {
            vm.state.first { it.selectedFilterId == FILTER_ALL }
        }
        resetState.selectedFilterId shouldBe FILTER_ALL
    }
}
