package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.reader.components.ChapterNavigator
import eu.kanade.presentation.reader.components.ChapterNavigatorType
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.FormatListBulleted
import mihon.icons.materialsymbols.automirroredrounded.OpenInNew
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Settings
import mihon.icons.materialsymbols.rounded.Share
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle

@Composable
fun ReaderBottomBar(
    onClickSettings: () -> Unit,
    onClickChapterList: (() -> Unit)? = null,
    onOpenInWebView: (() -> Unit)? = null,
    onOpenInBrowser: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    chapterNavigatorType: ChapterNavigatorType = ChapterNavigatorType.HORIZONTAL_LTR,
    onNextChapter: () -> Unit = {},
    enabledNext: Boolean = false,
    onPreviousChapter: () -> Unit = {},
    enabledPrevious: Boolean = false,
    currentPage: Int = 0,
    totalPages: Int = 0,
    onPageIndexChange: (Int) -> Unit = {},
    onPageIndexChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val overflowActions = buildReaderOverflowActions(
        onOpenInWebView = onOpenInWebView,
        onOpenInBrowser = onOpenInBrowser,
        onShare = onShare,
        webViewTitle = stringResource(MR.strings.action_open_in_web_view),
        browserTitle = stringResource(MR.strings.action_open_in_browser),
        shareTitle = stringResource(MR.strings.action_share),
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {},
        shape = RectangleShape,
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.borderHairline,
            )

            if (chapterNavigatorType.isHorizontal()) {
                ChapterNavigator(
                    type = chapterNavigatorType,
                    onNextChapter = onNextChapter,
                    enabledNext = enabledNext,
                    onPreviousChapter = onPreviousChapter,
                    enabledPrevious = enabledPrevious,
                    currentPage = currentPage,
                    totalPages = totalPages,
                    onPageIndexChange = onPageIndexChange,
                    onPageIndexChangeFinished = onPageIndexChangeFinished,
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.borderHairline,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReaderBottomBarActions(
                    onClickChapterList = onClickChapterList,
                    onClickSettings = onClickSettings,
                    overflowActions = overflowActions,
                )
            }
        }
    }
}

@Composable
private fun ReaderBottomBarActions(
    onClickChapterList: (() -> Unit)?,
    onClickSettings: () -> Unit,
    overflowActions: List<AppBar.OverflowAction>,
) {
    if (onClickChapterList != null) {
        IconButton(onClick = onClickChapterList) {
            Icon(
                imageVector = MaterialSymbols.AutoMirroredRounded.FormatListBulleted,
                contentDescription = stringResource(MR.strings.chapters),
                tint = MaterialTheme.colorScheme.subtle,
            )
        }
    }

    IconButton(onClick = onClickSettings) {
        Icon(
            imageVector = MaterialSymbols.Rounded.Settings,
            contentDescription = stringResource(MR.strings.action_settings),
            tint = MaterialTheme.colorScheme.subtle,
        )
    }

    if (overflowActions.isNotEmpty()) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.subtle,
        ) {
            AppBarActions(
                actions = overflowActions,
                overflowMenuOffset = DpOffset(0.dp, (-4).dp),
            )
        }
    }
}

internal fun buildReaderOverflowActions(
    onOpenInWebView: (() -> Unit)?,
    onOpenInBrowser: (() -> Unit)?,
    onShare: (() -> Unit)?,
    webViewTitle: String,
    browserTitle: String,
    shareTitle: String,
): List<AppBar.OverflowAction> = buildList {
    onOpenInWebView?.let {
        add(
            AppBar.OverflowAction(
                title = webViewTitle,
                onClick = it,
                icon = MaterialSymbols.Rounded.Public,
                group = 0,
            ),
        )
    }
    onOpenInBrowser?.let {
        add(
            AppBar.OverflowAction(
                title = browserTitle,
                onClick = it,
                icon = MaterialSymbols.AutoMirroredRounded.OpenInNew,
                group = 0,
            ),
        )
    }
    onShare?.let {
        add(
            AppBar.OverflowAction(
                title = shareTitle,
                onClick = it,
                icon = MaterialSymbols.Rounded.Share,
                group = 1,
            ),
        )
    }
}
