package com.anastasia.feature.library

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.ui.AnastasiaCircleAction
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaLabelStyle
import com.anastasia.core.ui.AnastasiaMark
import com.anastasia.core.ui.AnastasiaSearchField
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaThemeAction
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.anastasiaPress

private const val LIBRARY_GRID_COLUMNS = 3

private data class LibraryScreenActions(
    val onOpenBook: (BookId) -> Unit,
    val onOpenDiscover: () -> Unit,
    val onToggleTheme: () -> Unit,
    val onImportClick: () -> Unit,
)

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenBook: (BookId) -> Unit,
    onOpenDiscover: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val documentPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                val fileName = resolveDisplayName(context, uri)
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    viewModel.importLocalFile(fileName, bytes)
                }
            }
        }
    LibraryBookLazyList(
        state = state,
        viewModel = viewModel,
        actions =
            LibraryScreenActions(
                onOpenBook = onOpenBook,
                onOpenDiscover = onOpenDiscover,
                onToggleTheme = onToggleTheme,
                onImportClick = { documentPicker.launch(arrayOf("application/epub+zip", "text/plain")) },
            ),
    )
}

@Composable
private fun LibraryBookLazyList(
    state: LibraryUiState,
    viewModel: LibraryViewModel,
    actions: LibraryScreenActions,
) {
    val filteredBooks = filterOfflineBooks(state.offlineBooks, state.libraryQuery)
    val continueBook = state.offlineBooks.firstOrNull()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 17.dp, bottom = 120.dp),
    ) {
        item {
            LibraryBrandHeader(
                onAboutClick = { viewModel.setSheet(LibrarySheet.About) },
                onToggleTheme = actions.onToggleTheme,
                onAddClick = { viewModel.setSheet(LibrarySheet.Add) },
            )
            Spacer(modifier = Modifier.height(25.dp))
        }
        if (state.errorMessage != null) {
            item {
                AnastasiaLabel(
                    text = state.errorMessage,
                    color = AnastasiaTheme.colors.destructive,
                    style = AnastasiaLabelStyle(sizeSp = 13, maxLines = 3),
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
        if (!state.isLibrarySearchOpen && continueBook != null) {
            item {
                ContinueReadingCard(book = continueBook, onClick = { actions.onOpenBook(continueBook.id) })
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
        item {
            MyLibraryHeader(
                state = state,
                onToggleSearch = viewModel::toggleLibrarySearch,
                onToggleGrid = viewModel::toggleGridView,
                onQueryChange = viewModel::onLibraryQueryChange,
            )
        }
        libraryBooksItems(
            filteredBooks = filteredBooks,
            hasAnyBooks = state.offlineBooks.isNotEmpty(),
            isGridView = state.isGridView,
            actions = actions,
        )
    }
}

@Composable
private fun LibraryBrandHeader(
    onAboutClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onAddClick: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier.weight(1f).anastasiaPress(contentDesc = "About Anastasia", onClick = onAboutClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaMark(widthDp = 33)
            Spacer(modifier = Modifier.width(9.dp))
            AnastasiaTitle(text = "Anastasia", sizeSp = 30, modifier = Modifier.offset(y = 3.dp))
        }
        AnastasiaThemeAction(onToggleTheme = onToggleTheme)
        Spacer(modifier = Modifier.width(10.dp))
        AnastasiaCircleAction(
            iconRes = AnastasiaIcons.Plus,
            contentDesc = "Add a book",
            filled = true,
            glyphDp = 24,
            onClick = onAddClick,
        )
    }
}

@Composable
private fun MyLibraryHeader(
    state: LibraryUiState,
    onToggleSearch: () -> Unit,
    onToggleGrid: () -> Unit,
    onQueryChange: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        AnastasiaTitle(text = "My library", sizeSp = 31, modifier = Modifier.weight(1f).offset(y = 3.dp))
        Box(
            modifier =
                Modifier
                    .size(44.dp)
                    .anastasiaPress(
                        contentDesc = if (state.isLibrarySearchOpen) "Close search" else "Search library",
                        onClick = onToggleSearch,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaIcon(
                iconRes = if (state.isLibrarySearchOpen) AnastasiaIcons.Close else AnastasiaIcons.Search,
                sizeDp = 22,
            )
        }
        Box(
            modifier =
                Modifier
                    .width(38.dp)
                    .height(44.dp)
                    .anastasiaPress(
                        contentDesc = if (state.isGridView) "List view" else "Grid view",
                        onClick = onToggleGrid,
                    ),
            contentAlignment = Alignment.CenterEnd,
        ) {
            AnastasiaIcon(
                iconRes = if (state.isGridView) AnastasiaIcons.List else AnastasiaIcons.Grid,
                sizeDp = 23,
            )
        }
    }
    if (state.isLibrarySearchOpen) {
        Spacer(modifier = Modifier.height(12.dp))
        AnastasiaSearchField(
            value = state.libraryQuery,
            hint = "Search titles or authors",
            onValueChange = onQueryChange,
        )
    }
    Spacer(modifier = Modifier.height(11.dp))
}

private fun filterOfflineBooks(
    books: List<Book>,
    query: String,
): List<Book> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return books
    return books.filter { "${it.title} ${it.author}".contains(trimmed, ignoreCase = true) }
}

internal fun resolveDisplayName(
    context: Context,
    uri: Uri,
): String {
    val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
    val name =
        cursor?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    return name?.takeIf { it.isNotBlank() } ?: "imported.txt"
}

private fun LazyListScope.libraryBooksItems(
    filteredBooks: List<Book>,
    hasAnyBooks: Boolean,
    isGridView: Boolean,
    actions: LibraryScreenActions,
) {
    when {
        filteredBooks.isEmpty() ->
            item {
                LibraryEmptySection(
                    hasAnyBooks = hasAnyBooks,
                    onImportClick = actions.onImportClick,
                    onDiscoverClick = actions.onOpenDiscover,
                )
            }
        isGridView ->
            items(filteredBooks.chunked(LIBRARY_GRID_COLUMNS)) { rowBooks ->
                LibraryGridRow(books = rowBooks, onOpenBook = actions.onOpenBook)
                Spacer(modifier = Modifier.height(22.dp))
            }
        else ->
            items(filteredBooks, key = { it.id.value }) { book ->
                OfflineBookLine(book = book, onClick = { actions.onOpenBook(book.id) })
            }
    }
}
