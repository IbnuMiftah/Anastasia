package com.anastasia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.anastasia.core.model.BookId
import com.anastasia.feature.library.LibraryScreen
import com.anastasia.feature.library.LibraryViewModel
import com.anastasia.feature.lookuphistory.LookupHistoryScreen
import com.anastasia.feature.reader.ReaderScreen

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

        setContent {
            MaterialTheme {
                Surface {
                    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Library) }
                    when (destination) {
                        AppDestination.Library ->
                            LibraryScreen(
                                viewModel = libraryViewModel,
                                onOpenBook = { bookId -> destination = AppDestination.Reader(bookId) },
                                onOpenHistory = { destination = AppDestination.LookupHistory },
                            )
                        is AppDestination.Reader -> ReaderScreen()
                        AppDestination.LookupHistory -> LookupHistoryScreen()
                    }
                }
            }
        }
    }
}
