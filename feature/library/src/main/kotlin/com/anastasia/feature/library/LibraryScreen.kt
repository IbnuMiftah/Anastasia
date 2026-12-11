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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.CatalogBook

private object LibrarySpacing {
    val Screen = 16.dp
    val Card = 12.dp
    val Small = 8.dp
}

private data class LibraryActions(
    val onImportClick: () -> Unit,
    val onOpenBook: (BookId) -> Unit,
    val onQueryChange: (String) -> Unit,
    val onSearch: () -> Unit,
    val onDownload: (CatalogBook) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenBook: (BookId) -> Unit,
    onOpenHistory: () -> Unit,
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Anastasia") },
                actions = {
                    OutlinedButton(onClick = onOpenHistory) { Text("Saved Lookups") }
                },
            )
        },
    ) { padding ->
        LibraryContent(
            state = state,
            actions = actions,
            modifier = Modifier.fillMaxSize().padding(padding).padding(LibrarySpacing.Screen),
        )
    }
}

@Composable
private fun LibraryContent(
    state: LibraryUiState,
    actions: LibraryActions,
    modifier: Modifier,
) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LibrarySpacing.Card)) {
        item {
            OfflineHeader(onImportClick = actions.onImportClick)
        }

        if (state.errorMessage != null) {
            item { Text(state.errorMessage, color = MaterialTheme.colorScheme.error) }
        }

        if (state.offlineBooks.isEmpty()) {
            item { Text("No offline books yet. Download a classic below or import your own file.") }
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
            CatalogLoadState.Idle -> item { Text("Search Project Gutenberg public-domain classics.") }
            CatalogLoadState.Loading -> item { CircularProgressIndicator() }
            is CatalogLoadState.OfflineError ->
                item { Text(catalog.message, color = MaterialTheme.colorScheme.error) }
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
        Text("My Offline Books", style = MaterialTheme.typography.titleMedium)
        Button(onClick = onImportClick) { Text("Import EPUB / TXT") }
    }
}

@Composable
private fun CatalogSearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
) {
    Spacer(modifier = Modifier.height(LibrarySpacing.Small))
    Text("Public Domain Classics", style = MaterialTheme.typography.titleMedium)
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = LibrarySpacing.Small),
        horizontalArrangement = Arrangement.spacedBy(LibrarySpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search e.g. White Nights") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onSearch) { Text("Search") }
    }
}

@Composable
private fun OfflineBookCard(
    book: Book,
    onClick: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(LibrarySpacing.Card)) {
            Text(book.title, style = MaterialTheme.typography.titleSmall)
            Text(book.author, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CatalogBookCard(
    book: CatalogBook,
    isDownloading: Boolean,
    onDownload: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(LibrarySpacing.Card),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(book.title, style = MaterialTheme.typography.titleSmall)
                Text(book.author, style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onDownload, enabled = !isDownloading) {
                Text(if (isDownloading) "Saving..." else "Download")
            }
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
