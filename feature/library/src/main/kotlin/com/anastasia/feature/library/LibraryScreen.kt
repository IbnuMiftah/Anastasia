package com.anastasia.feature.library

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.ui.AnastasiaBookJacket
import com.anastasia.core.ui.AnastasiaCircleAction
import com.anastasia.core.ui.AnastasiaEmptyState
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaMark
import com.anastasia.core.ui.AnastasiaPillButton
import com.anastasia.core.ui.AnastasiaRadii
import com.anastasia.core.ui.AnastasiaSearchField
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaThemeAction
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.anastasiaPress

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
        onOpenBook = onOpenBook,
        onOpenDiscover = onOpenDiscover,
        onToggleTheme = onToggleTheme,
        onImportClick = { documentPicker.launch(arrayOf("application/epub+zip", "text/plain")) },
    )
}

@Composable
private fun LibraryBookLazyList(
    state: LibraryUiState,
    viewModel: LibraryViewModel,
    onOpenBook: (BookId) -> Unit,
    onOpenDiscover: () -> Unit,
    onToggleTheme: () -> Unit,
    onImportClick: () -> Unit,
) {
    val filteredBooks = filterOfflineBooks(state.offlineBooks, state.libraryQuery)
    val continueBook = state.offlineBooks.firstOrNull()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 17.dp, bottom = 120.dp),
    ) {
        item {
            LibraryBrandHeader(viewModel::openAboutSheet, onToggleTheme, viewModel::openAddSheet)
            Spacer(modifier = Modifier.height(25.dp))
        }
        if (state.errorMessage != null) {
            item {
                AnastasiaLabel(
                    text = state.errorMessage,
                    sizeSp = 13,
                    color = AnastasiaTheme.colors.destructive,
                    maxLines = 3,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
        if (!state.isLibrarySearchOpen && continueBook != null) {
            item {
                ContinueReadingCard(book = continueBook, onClick = { onOpenBook(continueBook.id) })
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
        when {
            filteredBooks.isEmpty() ->
                item { LibraryEmptySection(state.offlineBooks.isNotEmpty(), onImportClick, onOpenDiscover) }
            state.isGridView ->
                items(filteredBooks.chunked(3)) { rowBooks ->
                    LibraryGridRow(books = rowBooks, onOpenBook = onOpenBook)
                    Spacer(modifier = Modifier.height(22.dp))
                }
            else ->
                items(filteredBooks, key = { it.id.value }) { book ->
                    OfflineBookLine(book = book, onClick = { onOpenBook(book.id) })
                }
        }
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

@Composable
private fun ContinueReadingCard(
    book: Book,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val percent = bookProgressPercent(book)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(186.dp)
                .anastasiaPress(contentDesc = "Continue reading ${book.title}", onClick = onClick)
                .clip(RoundedCornerShape(AnastasiaRadii.Hero))
                .background(colors.heroBackground),
    ) {
        Box(
            modifier = Modifier.fillMaxHeight().fillMaxWidth(0.42f).align(Alignment.CenterEnd),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaMark(widthDp = 93, color = colors.paper.copy(alpha = 0.28f))
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to colors.heroScrimStart,
                            0.38f to colors.heroScrimMid.copy(alpha = 0.85f),
                            0.85f to Color.Transparent,
                        ),
                    ),
        )
        ContinueCardTextColumn(book = book, percent = percent)
        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(15.dp)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(colors.heroButtonFill.copy(alpha = 0.36f))
                    .background(
                        Brush.linearGradient(
                            listOf(colors.paper.copy(alpha = 0.42f), colors.paper.copy(alpha = 0.09f)),
                        ),
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(colors.paper, colors.paper.copy(alpha = 0.24f), colors.paper.copy(alpha = 0.78f)),
                        ),
                        CircleShape,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaIcon(iconRes = AnastasiaIcons.ArrowRight, sizeDp = 23, tint = colors.paper)
        }
    }
}

@Composable
private fun ContinueCardTextColumn(
    book: Book,
    percent: Int,
) {
    val colors = AnastasiaTheme.colors
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 21.dp, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnastasiaIcon(iconRes = AnastasiaIcons.BookOpen, sizeDp = 16, tint = colors.paper.copy(alpha = 0.94f))
            Spacer(modifier = Modifier.width(7.dp))
            AnastasiaLabel(
                text = "CONTINUE READING",
                sizeSp = 10,
                color = colors.paper.copy(alpha = 0.94f),
                weight = FontWeight.SemiBold,
                trackingSp = 1.23f,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        AnastasiaTitle(
            text = book.title,
            sizeSp = 28,
            color = colors.paper,
            modifier = Modifier.fillMaxWidth(0.72f),
            maxLines = 2,
        )
        AnastasiaLabel(
            text = book.author,
            sizeSp = 14,
            color = colors.paper.copy(alpha = 0.86f),
            modifier = Modifier.fillMaxWidth(0.66f),
        )
        Spacer(modifier = Modifier.weight(1.12f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier
                        .width(104.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.paper.copy(alpha = 0.30f)),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((percent / 100f).coerceIn(0f, 1f))
                            .background(colors.paper, CircleShape),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            AnastasiaLabel(text = "$percent%", sizeSp = 12, color = colors.paper, weight = FontWeight.Medium)
        }
    }
}

@Composable
private fun LibraryGridRow(
    books: List<Book>,
    onOpenBook: (BookId) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        books.forEach { book ->
            AnastasiaBookJacket(
                bookKey = book.id.value,
                title = book.title,
                modifier =
                    Modifier
                        .weight(1f)
                        .anastasiaPress(contentDesc = "Read ${book.title}") { onOpenBook(book.id) },
            )
        }
        repeat(3 - books.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun OfflineBookLine(
    book: Book,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val percent = bookProgressPercent(book)
    val formatLabel = bookFormatLabel(book.source)
    Row(
        modifier = Modifier.fillMaxWidth().anastasiaPress(onClick = onClick).padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnastasiaBookJacket(bookKey = book.id.value, title = book.title, modifier = Modifier.width(52.dp), small = true)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            AnastasiaLabel(text = book.title, sizeSp = 16, weight = FontWeight.SemiBold, maxLines = 2)
            Spacer(modifier = Modifier.height(3.dp))
            AnastasiaLabel(text = book.author, sizeSp = 13, color = colors.muted)
            Spacer(modifier = Modifier.height(3.dp))
            AnastasiaLabel(
                text = if (percent > 0) "$formatLabel  ·  $percent%" else formatLabel,
                sizeSp = 11,
                color = colors.muted,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        AnastasiaIcon(iconRes = AnastasiaIcons.ChevronRight, sizeDp = 20, tint = colors.muted)
    }
}

@Composable
private fun LibraryEmptySection(
    hasAnyBooks: Boolean,
    onImportClick: () -> Unit,
    onDiscoverClick: () -> Unit,
) {
    if (hasAnyBooks) {
        AnastasiaEmptyState(title = "No books found", body = "Try a different title or author.")
    } else {
        AnastasiaEmptyState(
            title = "Your library is ready",
            body = "Import an EPUB or TXT from your device, or download free public-domain books to read offline.",
        )
        AnastasiaPillButton(
            text = "Import EPUB or TXT",
            iconRes = AnastasiaIcons.FolderOpen,
            onClick = onImportClick,
        )
        Spacer(modifier = Modifier.height(10.dp))
        AnastasiaPillButton(
            text = "Find free books",
            iconRes = AnastasiaIcons.Compass,
            onClick = onDiscoverClick,
        )
    }
}

private fun filterOfflineBooks(
    books: List<Book>,
    query: String,
): List<Book> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return books
    return books.filter { "${it.title} ${it.author}".contains(trimmed, ignoreCase = true) }
}

private fun bookProgressPercent(book: Book): Int {
    val total = book.chapters.size.coerceAtLeast(1)
    return ((book.currentPosition.chapterIndex.value * 100f) / total).toInt().coerceIn(0, 100)
}

private fun bookFormatLabel(source: BookSource): String =
    when (source) {
        is BookSource.LocalImport -> if (source.format == BookFormat.EPUB) "EPUB" else "TXT"
        is BookSource.PublicDomainCatalog -> "Gutenberg"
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
