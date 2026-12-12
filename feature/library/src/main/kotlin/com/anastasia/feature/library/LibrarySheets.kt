package com.anastasia.feature.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.CatalogBook
import com.anastasia.core.ui.AnastasiaBookJacket
import com.anastasia.core.ui.AnastasiaCenteredTitle
import com.anastasia.core.ui.AnastasiaDivider
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaLabelStyle
import com.anastasia.core.ui.AnastasiaPillButton
import com.anastasia.core.ui.AnastasiaSheetHeader
import com.anastasia.core.ui.AnastasiaSheetOption
import com.anastasia.core.ui.AnastasiaSheetOverlay
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.rememberAnastasiaHaptics

private data class LibrarySheetCallbacks(
    val onImportFromDevice: () -> Unit,
    val onOpenDiscover: () -> Unit,
    val onDownload: (CatalogBook) -> Unit,
    val onOpenBook: (BookId) -> Unit,
    val onReplaySplash: () -> Unit,
    val onDismiss: () -> Unit,
)

@Composable
fun BoxScope.LibrarySheetHost(
    viewModel: LibraryViewModel,
    onOpenBook: (BookId) -> Unit,
    onOpenDiscover: () -> Unit,
    onReplaySplash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val haptics = rememberAnastasiaHaptics()
    val launchImport = rememberLocalFileImporter(viewModel)
    LaunchedEffect(state.activeSheet) {
        if (state.activeSheet == LibrarySheet.Added) {
            haptics.confirm()
        }
    }
    val dismiss = { viewModel.setSheet(null) }
    AnastasiaSheetOverlay(
        visible = state.activeSheet != null,
        onDismiss = dismiss,
        modifier = modifier,
    ) {
        val sheet = state.activeSheet ?: return@AnastasiaSheetOverlay
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            AnastasiaSheetHeader(title = sheetTitle(sheet), onDismiss = dismiss)
            Spacer(modifier = Modifier.height(15.dp))
            LibrarySheetBody(
                sheet = sheet,
                state = state,
                callbacks =
                    LibrarySheetCallbacks(
                        onImportFromDevice = {
                            dismiss()
                            launchImport()
                        },
                        onOpenDiscover = {
                            dismiss()
                            onOpenDiscover()
                        },
                        onDownload = viewModel::downloadBook,
                        onOpenBook = { bookId ->
                            dismiss()
                            onOpenBook(bookId)
                        },
                        onReplaySplash = {
                            dismiss()
                            onReplaySplash()
                        },
                        onDismiss = dismiss,
                    ),
            )
        }
    }
}

@Composable
private fun LibrarySheetBody(
    sheet: LibrarySheet,
    state: LibraryUiState,
    callbacks: LibrarySheetCallbacks,
) {
    when (sheet) {
        LibrarySheet.Add -> {
            AnastasiaSheetOption(
                iconRes = AnastasiaIcons.FolderOpen,
                title = "Import from device",
                subtitle = "Choose an EPUB or TXT file",
                onClick = callbacks.onImportFromDevice,
            )
            AnastasiaDivider()
            AnastasiaSheetOption(
                iconRes = AnastasiaIcons.Compass,
                title = "Find free books",
                subtitle = "Browse Project Gutenberg",
                onClick = callbacks.onOpenDiscover,
            )
        }
        LibrarySheet.Details -> {
            val catalogBook = state.selectedCatalogBook ?: return
            val owned = findOwnedCatalogBook(state.offlineBooks, catalogBook)
            BookDetailsSheetContent(
                book = catalogBook,
                ownedBook = owned,
                isDownloading = state.downloadingRemoteId == catalogBook.remoteId,
                onDownload = { callbacks.onDownload(catalogBook) },
                onReadNow = { owned?.id?.let(callbacks.onOpenBook) },
            )
        }
        LibrarySheet.Added -> {
            val added = state.recentlyAddedBook ?: return
            AddedBookSheetContent(
                book = added,
                onReadNow = { callbacks.onOpenBook(added.id) },
                onDone = callbacks.onDismiss,
            )
        }
        LibrarySheet.About -> {
            AboutAnastasiaSheetContent(onReplaySplash = callbacks.onReplaySplash)
        }
    }
}

@Composable
private fun BookDetailsSheetContent(
    book: CatalogBook,
    ownedBook: Book?,
    isDownloading: Boolean,
    onDownload: () -> Unit,
    onReadNow: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val formatLabel = if (book.format == BookFormat.EPUB) "EPUB" else "TXT"
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(6.dp))
        AnastasiaBookJacket(bookKey = book.remoteId, title = book.title, modifier = Modifier.width(132.dp))
        Spacer(modifier = Modifier.height(24.dp))
        AnastasiaCenteredTitle(text = book.title, sizeSp = 29, maxLines = 3)
        Spacer(modifier = Modifier.height(4.dp))
        AnastasiaLabel(
            text = book.author,
            color = colors.muted,
            style = AnastasiaLabelStyle(sizeSp = 15, maxLines = 2, center = true),
        )
        Spacer(modifier = Modifier.height(20.dp))
        AnastasiaLabel(
            text =
                "Download this public-domain edition to read offline and save spoiler-free " +
                    "explanations on your device.",
            style = AnastasiaLabelStyle(sizeSp = 15, maxLines = 6, center = true, lineHeightSp = 23),
        )
        Spacer(modifier = Modifier.height(22.dp))
        AnastasiaPillButton(
            text =
                when {
                    ownedBook != null -> "Read now"
                    isDownloading -> "Downloading…"
                    else -> "Download free"
                },
            iconRes = if (ownedBook != null) AnastasiaIcons.BookOpen else AnastasiaIcons.Download,
            enabled = !isDownloading,
            onClick = if (ownedBook != null) onReadNow else onDownload,
        )
        Spacer(modifier = Modifier.height(12.dp))
        AnastasiaLabel(
            text = "Project Gutenberg  ·  $formatLabel",
            color = colors.muted,
            style = AnastasiaLabelStyle(sizeSp = 12),
        )
    }
}

@Composable
private fun AddedBookSheetContent(
    book: Book,
    onReadNow: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Spacer(modifier = Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        AnastasiaBookJacket(bookKey = book.id.value, title = book.title, modifier = Modifier.width(78.dp))
        Spacer(modifier = Modifier.width(17.dp))
        Column(modifier = Modifier.weight(1f)) {
            AnastasiaLabel(
                text = book.title,
                style = AnastasiaLabelStyle(sizeSp = 17, weight = FontWeight.SemiBold, maxLines = 2),
            )
            Spacer(modifier = Modifier.height(5.dp))
            AnastasiaLabel(
                text = book.author,
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 14, maxLines = 2),
            )
        }
    }
    Spacer(modifier = Modifier.height(24.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        AnastasiaIcon(iconRes = AnastasiaIcons.CircleCheck, sizeDp = 19, tint = colors.ink)
        Spacer(modifier = Modifier.width(8.dp))
        AnastasiaLabel(text = "Saved offline on this device", style = AnastasiaLabelStyle(sizeSp = 14))
    }
    Spacer(modifier = Modifier.height(24.dp))
    AnastasiaPillButton(text = "Read now", iconRes = AnastasiaIcons.BookOpen, onClick = onReadNow)
    Spacer(modifier = Modifier.height(10.dp))
    AnastasiaPillButton(text = "Done", onClick = onDone)
}

@Composable
private fun AboutAnastasiaSheetContent(onReplaySplash: () -> Unit) {
    val colors = AnastasiaTheme.colors
    AnastasiaLabel(
        text =
            "Tap a word or double-tap a sentence for a spoiler-free explanation. " +
                "Hold and drag across a phrase to select it. Tap the margin to hide the controls.",
        style = AnastasiaLabelStyle(sizeSp = 15, maxLines = 8, lineHeightSp = 23),
    )
    Spacer(modifier = Modifier.height(15.dp))
    AnastasiaLabel(
        text = "Your imported books, downloaded editions, and saved lookups stay 100% offline on this device.",
        color = colors.muted,
        style = AnastasiaLabelStyle(sizeSp = 14, maxLines = 5),
    )
    Spacer(modifier = Modifier.height(18.dp))
    AnastasiaPillButton(text = "Replay splash", iconRes = AnastasiaIcons.RotateCcw, onClick = onReplaySplash)
}

private fun sheetTitle(sheet: LibrarySheet): String =
    when (sheet) {
        LibrarySheet.Add -> "Add a book"
        LibrarySheet.Details -> "Book details"
        LibrarySheet.Added -> "Added to library"
        LibrarySheet.About -> "Anastasia"
    }

@Composable
private fun rememberLocalFileImporter(viewModel: LibraryViewModel): () -> Unit {
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                val fileName = resolveDisplayName(context, uri)
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    viewModel.importLocalFile(fileName, bytes)
                }
            }
        }
    return { picker.launch(arrayOf("application/epub+zip", "text/plain")) }
}
