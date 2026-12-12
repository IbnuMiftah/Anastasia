package com.anastasia.app

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.ThemeMode
import com.anastasia.feature.library.LibraryViewModel
import com.anastasia.feature.lookuphistory.LookupHistoryViewModel
import com.anastasia.feature.reader.ReaderViewModel
import android.graphics.Color as AndroidColor

data class AnastasiaViewModels(
    val library: LibraryViewModel,
    val reader: ReaderViewModel,
    val lookupHistory: LookupHistoryViewModel,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialSystemDark =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        applySystemBars(initialSystemDark)
        val container = AppContainer(applicationContext)
        val viewModels =
            AnastasiaViewModels(
                library =
                    LibraryViewModel(
                        bookRepository = container.bookRepository,
                        catalogService = container.catalogService,
                    ),
                reader =
                    ReaderViewModel(
                        bookRepository = container.bookRepository,
                        lookupOrchestrator = container.lookupOrchestrator,
                    ),
                lookupHistory =
                    LookupHistoryViewModel(
                        bookRepository = container.bookRepository,
                        lookupRepository = container.lookupRepository,
                        lookupOrchestrator = container.lookupOrchestrator,
                    ),
            )

        setContent {
            AnastasiaApp(
                viewModels = viewModels,
                onDarkModeChanged = ::applySystemBars,
                initialSystemDark = initialSystemDark,
            )
        }
    }

    private fun applySystemBars(isDark: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = systemBarStyle(isDark),
            navigationBarStyle = systemBarStyle(isDark),
        )
    }

    private fun systemBarStyle(isDark: Boolean): SystemBarStyle =
        if (isDark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
}

@Composable
fun AnastasiaApp(
    viewModels: AnastasiaViewModels,
    onDarkModeChanged: (Boolean) -> Unit,
    initialSystemDark: Boolean = isSystemInDarkTheme(),
    initialShowSplash: Boolean = true,
) {
    val systemDark = isSystemInDarkTheme()
    var userThemeOverride by remember { mutableStateOf<ThemeMode?>(null) }
    val resolvedThemeMode = userThemeOverride ?: if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT
    val isDark = resolvedThemeMode == ThemeMode.DARK
    var lastAppliedDark by remember { mutableStateOf(initialSystemDark) }
    LaunchedEffect(isDark) {
        if (isDark != lastAppliedDark) {
            lastAppliedDark = isDark
            onDarkModeChanged(isDark)
        }
    }
    val toggleTheme = { userThemeOverride = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK }

    AnastasiaTheme(themeMode = resolvedThemeMode) {
        AnastasiaShell(
            viewModels = viewModels,
            animateThemeTransition = userThemeOverride != null,
            onToggleTheme = toggleTheme,
            initialShowSplash = initialShowSplash,
        )
    }
}
