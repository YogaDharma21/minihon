package eu.kanade.presentation.browse.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.source.Source
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.borderHairline
import tachiyomi.presentation.core.theme.subtle

private val SheetContainerColor = Color(0xFF121316)
private val SheetContentColor = Color(0xFFF4F4F2)
private val SheetSecondaryColor = Color(0xFF9CA3AF)
private val SheetTopShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

fun filterSourceSheetItems(
    items: List<Manga>,
    query: String,
): List<Manga> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return items
    return items.filter { it.title.contains(trimmed, ignoreCase = true) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSourceSheet(
    source: Source,
    items: List<Manga>,
    hideInLibrary: Boolean,
    getManga: @Composable (Manga) -> State<Manga>,
    onDismissRequest: () -> Unit,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    displayTitle: String = source.name,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val filterFieldState = key(source.id) { rememberTextFieldState() }
    val filterQuery = filterFieldState.text.toString()

    val visibleItems = if (hideInLibrary) {
        items.mapNotNull { item ->
            key(item.url) { getManga(item).value }.takeUnless { it.favorite }
        }
    } else {
        items
    }
    val filteredItems = filterSourceSheetItems(visibleItems, filterQuery)
    val countText = pluralStringResource(
        MR.plurals.global_search_result_count,
        filteredItems.size,
        filteredItems.size,
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = SheetTopShape,
        containerColor = SheetContainerColor,
        contentColor = SheetContentColor,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.subtle)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SourceHeaderIdentity(
                    title = displayTitle,
                    langCode = source.lang,
                    countText = countText,
                    modifier = Modifier.weight(1f),
                )

                Surface(
                    onClick = {
                        onDismissRequest()
                        onClickSource(source)
                    },
                    shape = BentoCardDefaults.PillShape,
                    color = BentoCardDefaults.IconWellColor,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                ) {
                    Text(
                        text = stringResource(MR.strings.browse),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SheetContentColor,
                        ),
                    )
                }

                BentoCardActionContainer(
                    onClick = onDismissRequest,
                    color = BentoCardDefaults.IconWellColor,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = stringResource(MR.strings.action_close),
                        tint = SheetSecondaryColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            SheetFilterField(
                state = filterFieldState,
                placeholder = stringResource(
                    MR.strings.global_search_sheet_filter_hint,
                    displayTitle.removePrefix("▶ "),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.borderHairline)

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(MR.strings.no_results_found),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = SheetSecondaryColor,
                        ),
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = filteredItems,
                        key = { it.url },
                    ) { item ->
                        val manga = if (hideInLibrary) item else getManga(item).value
                        BentoSearchMangaCard(
                            title = manga.title,
                            cover = manga.asMangaCover(),
                            isFavorite = manga.favorite,
                            onClick = {
                                onDismissRequest()
                                onClickItem(manga)
                            },
                            onLongClick = {
                                onDismissRequest()
                                onLongClickItem(manga)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetFilterField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = 42.dp),
        shape = BentoCardDefaults.PillShape,
        color = BentoCardDefaults.IconWellColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.borderHairline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.subtle,
                modifier = Modifier.size(16.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.subtle,
                        ),
                    )
                }
                BasicTextField(
                    state = state,
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = SheetContentColor,
                    ),
                    cursorBrush = SolidColor(SheetContentColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )
            }
            if (state.text.isNotEmpty()) {
                IconButton(
                    onClick = { state.clearText() },
                    modifier = Modifier.size(22.dp),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = stringResource(MR.strings.action_cancel),
                        tint = SheetSecondaryColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
