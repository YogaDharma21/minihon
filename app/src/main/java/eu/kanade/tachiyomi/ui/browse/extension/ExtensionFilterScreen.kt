package eu.kanade.tachiyomi.ui.browse.extension

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.ExtensionFilterScreen
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.flow.collectLatest
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.screens.LoadingScreen

class ExtensionFilterScreen : Screen() {

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val viewModel = metroViewModel<ExtensionFilterViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.events.collectLatest {
                when (it) {
                    ExtensionFilterEvent.FailedFetchingLanguages -> {
                        context.toast(MR.strings.internal_error)
                    }
                }
            }
        }

        when (val currentState = state) {
            ExtensionFilterState.Loading -> LoadingScreen()
            ExtensionFilterState.Error -> ExtensionFilterScreen(
                navigateUp = navigator::pop,
                state = ExtensionFilterState.Success(languages = emptyList()),
                onClickToggle = {},
                onKeepEnglishOnly = {},
            )
            is ExtensionFilterState.Success -> ExtensionFilterScreen(
                navigateUp = navigator::pop,
                state = currentState,
                onClickToggle = viewModel::toggle,
                onKeepEnglishOnly = viewModel::keepEnglishOnly,
            )
        }
    }
}
