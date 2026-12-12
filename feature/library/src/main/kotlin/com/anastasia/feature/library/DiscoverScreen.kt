package com.anastasia.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.CatalogBook
import com.anastasia.core.ui.AnastasiaBookJacket
import com.anastasia.core.ui.AnastasiaEmptyState
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaLabelStyle
import com.anastasia.core.ui.AnastasiaSearchField
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaThemeAction
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.SearchFieldAction
import com.anastasia.core.ui.anastasiaPress

private val SuggestedQueries = listOf("Frankenstein", "Moby-Dick", "Pride and Prejudice", "Jane Eyre", "Walden")

@Composable
fun DiscoverScreen(
    viewModel: LibraryViewModel,
    onOpenBook: (BookId) -> Unit,
    onToggleTheme: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 120.dp),
    ) {
        item {
            DiscoverHeaderBlock(
                query = state.searchQuery,
                onQueryChange = viewModel::onQueryChange,
                onSearch = { viewModel.searchCatalog() },
                onSelectTopic = { topic -> viewModel.searchCatalog(topic) },
                onToggleTheme = onToggleTheme,
            )
        }
        discoverCatalogItems(
            catalog = state.catalogState,
            offlineBooks = state.offlineBooks,
            onOpenOwnedBook = onOpenBook,
            onOpenCatalogDetails = viewModel::openBookDetails,
        )
    }
}

private fun LazyListScope.discoverCatalogItems(
    catalog: CatalogLoadState,
    offlineBooks: List<Book>,
    onOpenOwnedBook: (BookId) -> Unit,
    onOpenCatalogDetails: (CatalogBook) -> Unit,
) {
    when (catalog) {
        CatalogLoadState.Idle ->
            item {
                AnastasiaEmptyState(
                    title = "Browse free books",
                    body = "Search by title or author, or tap a suggestion above to explore Project Gutenberg.",
                )
            }
        CatalogLoadState.Loading ->
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = AnastasiaTheme.colors.ink)
                }
            }
        is CatalogLoadState.OfflineError ->
            item {
                AnastasiaEmptyState(title = "Offline right now", body = catalog.message)
            }
        is CatalogLoadState.Loaded ->
            if (catalog.books.isEmpty()) {
                item {
                    AnastasiaEmptyState(
                        title = "No matches",
                        body = "Try a different spelling or an author’s name.",
                    )
                }
            } else {
                items(catalog.books, key = { it.remoteId }) { item ->
                    val ownedBook = findOwnedCatalogBook(offlineBooks, item)
                    CatalogBookRow(
                        book = item,
                        ownedBook = ownedBook,
                        onClick = {
                            if (ownedBook != null) {
                                onOpenOwnedBook(ownedBook.id)
                            } else {
                                onOpenCatalogDetails(item)
                            }
                        },
                    )
                }
            }
    }
}

@Composable
private fun DiscoverHeaderBlock(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelectTopic: (String) -> Unit,
    onToggleTheme: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AnastasiaTitle(text = "Discover", sizeSp = 35, modifier = Modifier.weight(1f).offset(y = 3.dp))
        AnastasiaThemeAction(onToggleTheme = onToggleTheme)
    }
    Spacer(modifier = Modifier.height(22.dp))
    AnastasiaSearchField(
        value = query,
        hint = "Search Project Gutenberg",
        onValueChange = onQueryChange,
        action = SearchFieldAction.Search(onSubmit = onSearch),
    )
    Spacer(modifier = Modifier.height(16.dp))
    QuickTopicChips(onSelectQuery = onSelectTopic)
    Spacer(modifier = Modifier.height(24.dp))
    DiscoverSectionHeader(query = query)
}

@Composable
private fun QuickTopicChips(onSelectQuery: (String) -> Unit) {
    val colors = AnastasiaTheme.colors
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SuggestedQueries.forEach { query ->
            Box(
                modifier =
                    Modifier
                        .height(37.dp)
                        .background(colors.soft, CircleShape)
                        .anastasiaPress { onSelectQuery(query) }
                        .padding(horizontal = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnastasiaLabel(
                    text = query,
                    color = colors.ink,
                    style = AnastasiaLabelStyle(sizeSp = 13, weight = FontWeight.Medium),
                )
            }
        }
    }
}

@Composable
private fun DiscoverSectionHeader(query: String) {
    val colors = AnastasiaTheme.colors
    if (query.isBlank()) {
        AnastasiaTitle(text = "Free to read", sizeSp = 25)
        Spacer(modifier = Modifier.height(3.dp))
        AnastasiaLabel(
            text = "Public-domain books from Project Gutenberg",
            color = colors.muted,
            style = AnastasiaLabelStyle(sizeSp = 13, maxLines = 2),
        )
    } else {
        AnastasiaTitle(text = "Search results", sizeSp = 24)
    }
    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
private fun CatalogBookRow(
    book: CatalogBook,
    ownedBook: Book?,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().anastasiaPress(onClick = onClick).padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnastasiaBookJacket(
            bookKey = book.remoteId,
            title = book.title,
            modifier = Modifier.width(52.dp),
            small = true,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            AnastasiaLabel(
                text = book.title,
                style = AnastasiaLabelStyle(sizeSp = 16, weight = FontWeight.SemiBold, maxLines = 2),
            )
            Spacer(modifier = Modifier.height(3.dp))
            AnastasiaLabel(text = book.author, color = colors.muted, style = AnastasiaLabelStyle(sizeSp = 13))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier.size(42.dp).background(colors.soft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaIcon(
                iconRes = if (ownedBook != null) AnastasiaIcons.BookOpen else AnastasiaIcons.Download,
                sizeDp = 20,
                tint = colors.ink,
            )
        }
    }
}

internal fun findOwnedCatalogBook(
    offlineBooks: List<Book>,
    catalogBook: CatalogBook,
): Book? =
    offlineBooks.firstOrNull { book ->
        val source = book.source as? BookSource.PublicDomainCatalog
        source?.remoteId == catalogBook.remoteId
    }
