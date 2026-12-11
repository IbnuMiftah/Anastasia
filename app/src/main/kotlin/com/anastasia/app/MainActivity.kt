package com.anastasia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.anastasia.core.model.BookId
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.ThemeMode
import com.anastasia.feature.library.LibraryScreen
import com.anastasia.feature.library.LibraryViewModel
import com.anastasia.feature.lookuphistory.LookupHistoryScreen
import com.anastasia.feature.lookuphistory.LookupHistoryViewModel
import com.anastasia.feature.reader.ReaderScreen
import com.anastasia.feature.reader.ReaderViewModel

private sealed interface AppDestination {
    data object Library : AppDestination

    data class Reader(val bookId: BookId) : AppDestination

    data object LookupHistory : AppDestination
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = AppContainer(applicationContext)
        val libraryViewModel =
            LibraryViewModel(
                bookRepository = container.bookRepository,
                catalogService = container.catalogService,
            )
        val readerViewModel =
            ReaderViewModel(
                bookRepository = container.bookRepository,
                lookupOrchestrator = container.lookupOrchestrator,
            )
        val lookupHistoryViewModel =
            LookupHistoryViewModel(
                bookRepository = container.bookRepository,
                lookupRepository = container.lookupRepository,
                lookupOrchestrator = container.lookupOrchestrator,
            )

        setContent {
            val systemDark = isSystemInDarkTheme()
            var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
            val toggleTheme = {
                val currentlyDark =
                    when (themeMode) {
                        ThemeMode.SYSTEM -> systemDark
                        ThemeMode.LIGHT -> false
                        ThemeMode.DARK -> true
                    }
                themeMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
            }

            AnastasiaTheme(themeMode = themeMode) {
                var destination by remember { mutableStateOf<AppDestination>(AppDestination.Library) }
                when (val current = destination) {
                    AppDestination.Library ->
                        LibraryScreen(
                            viewModel = libraryViewModel,
                            onOpenBook = { bookId -> destination = AppDestination.Reader(bookId) },
                            onOpenHistory = { destination = AppDestination.LookupHistory },
                            onToggleTheme = toggleTheme,
                        )
                    is AppDestination.Reader ->
                        ReaderScreen(
                            bookId = current.bookId,
                            viewModel = readerViewModel,
                            onBack = { destination = AppDestination.Library },
                            onToggleTheme = toggleTheme,
                        )
                    AppDestination.LookupHistory ->
                        LookupHistoryScreen(
                            viewModel = lookupHistoryViewModel,
                            onBack = { destination = AppDestination.Library },
                            onOpenBook = { bookId -> destination = AppDestination.Reader(bookId) },
                            onToggleTheme = toggleTheme,
                        )
                }
            }
        }
    }
}
