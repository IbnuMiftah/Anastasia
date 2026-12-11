package com.anastasia.feature.library

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.CatalogBook
import com.anastasia.core.ui.AnastasiaBackdrop
import com.anastasia.core.ui.AnastasiaGhostButton
import com.anastasia.core.ui.AnastasiaGlassBar
import com.anastasia.core.ui.AnastasiaGlassCard
import com.anastasia.core.ui.AnastasiaPrimaryButton
import com.anastasia.core.ui.AnastasiaSpacing
import com.anastasia.core.ui.AnastasiaTextField
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.ThemeToggleButton

private data class LibraryActions(
    val onImportClick: () -> Unit,
    val onOpenBook: (BookId) -> Unit,
    val onQueryChange: (String) -> Unit,
    val onSearch: () -> Unit,
    val onDownload: (CatalogBook) -> Unit,
)

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenBook: (BookId) -> Unit,
    onOpenHistory: () -> Unit,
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

    val actions =
        LibraryActions(
            onImportClick = { documentPicker.launch(arrayOf("application/epub+zip", "text/plain")) },
            onOpenBook = onOpenBook,
            onQueryChange = viewModel::onQueryChange,
            onSearch = { viewModel.searchCatalog() },
            onDownload = viewModel::downloadBook,
        )

    AnastasiaBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(AnastasiaSpacing.Screen)) {
            LibraryTopBar(onOpenHistory = onOpenHistory, onToggleTheme = onToggleTheme)
            Spacer(modifier = Modifier.height(AnastasiaSpacing.Medium))
            LibraryContent(
                state = state,
                actions = actions,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LibraryTopBar(
    onOpenHistory: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    AnastasiaGlassBar(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Anastasia", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Small)) {
                AnastasiaGhostButton(text = "Lookups", onClick = onOpenHistory)
                ThemeToggleButton(isDark = colors.isDark, onToggle = onToggleTheme)
            }
        }
    }
}

@Composable
private fun LibraryContent(
    state: LibraryUiState,
    actions: LibraryActions,
    modifier: Modifier,
) {
    val colors = AnastasiaTheme.colors
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Medium)) {
        item { OfflineHeader(onImportClick = actions.onImportClick) }

        if (state.errorMessage != null) {
            item { Text(text = state.errorMessage, color = colors.destructive) }
        }

        if (state.offlineBooks.isEmpty()) {
            item {
                AnastasiaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No offline books yet. Download a classic below or import an EPUB/TXT file.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
            }
        } else {
            items(state.offlineBooks, key = { it.id.value }) { book ->
                OfflineBookCard(book = book, onClick = { actions.onOpenBook(book.id) })
            }
        }

        item {
            CatalogSearchHeader(
                query = state.searchQuery,
                onQueryChange = actions.onQueryChange,
                onSearch = actions.onSearch,
            )
        }

        when (val catalog = state.catalogState) {
            CatalogLoadState.Idle ->
                item {
                    Text(
                        text = "Search Project Gutenberg public-domain classics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            CatalogLoadState.Loading -> item { CircularProgressIndicator() }
            is CatalogLoadState.OfflineError ->
                item { Text(text = catalog.message, color = colors.destructive) }
            is CatalogLoadState.Loaded ->
                items(catalog.books, key = { it.remoteId }) { item ->
                    CatalogBookCard(
                        book = item,
                        isDownloading = state.downloadingRemoteId == item.remoteId,
                        onDownload = { actions.onDownload(item) },
                    )
                }
        }
    }
}

@Composable
private fun OfflineHeader(onImportClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "My Offline Books",
            style = MaterialTheme.typography.titleMedium,
            color = AnastasiaTheme.colors.textPrimary,
        )
        AnastasiaPrimaryButton(text = "Import EPUB / TXT", onClick = onImportClick)
    }
}

@Composable
private fun CatalogSearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
) {
    Spacer(modifier = Modifier.height(AnastasiaSpacing.Small))
    Text(
        text = "Public Domain Classics",
        style = MaterialTheme.typography.titleMedium,
        color = AnastasiaTheme.colors.textPrimary,
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = AnastasiaSpacing.Small),
        horizontalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnastasiaTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "Search e.g. White Nights",
            modifier = Modifier.weight(1f),
        )
        AnastasiaPrimaryButton(text = "Search", onClick = onSearch)
    }
}

@Composable
private fun OfflineBookCard(
    book: Book,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    AnastasiaGlassCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Text(text = book.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
        Text(text = book.author, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
}

@Composable
private fun CatalogBookCard(
    book: CatalogBook,
    isDownloading: Boolean,
    onDownload: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    AnastasiaGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = AnastasiaSpacing.Small)) {
                Text(text = book.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text(text = book.author, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
            AnastasiaPrimaryButton(
                text = if (isDownloading) "Saving..." else "Download",
                onClick = onDownload,
                enabled = !isDownloading,
            )
        }
    }
}

private fun resolveDisplayName(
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
