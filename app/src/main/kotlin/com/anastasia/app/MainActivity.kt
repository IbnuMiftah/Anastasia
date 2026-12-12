package com.anastasia.app

import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.BookId
import com.anastasia.core.ui.AnastasiaDock
import com.anastasia.core.ui.AnastasiaMotion
import com.anastasia.core.ui.AnastasiaSplash
import com.anastasia.core.ui.AnastasiaTab
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.LocalGlassBackdrop
import com.anastasia.core.ui.ThemeMode
import com.anastasia.core.ui.rememberAnastasiaHaptics
import com.anastasia.feature.library.DiscoverScreen
import com.anastasia.feature.library.LibraryScreen
import com.anastasia.feature.library.LibrarySheetHost
import com.anastasia.feature.library.LibraryViewModel
import com.anastasia.feature.lookuphistory.LookupHistoryScreen
import com.anastasia.feature.lookuphistory.LookupHistorySheetHost
import com.anastasia.feature.lookuphistory.LookupHistoryViewModel
import com.anastasia.feature.reader.ReaderScreen
import com.anastasia.feature.reader.ReaderViewModel
import android.graphics.Color as AndroidColor

private const val SPLASH_DURATION_MS = 1670

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialSystemDark =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        applySystemBars(initialSystemDark)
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
            AnastasiaApp(
                libraryViewModel = libraryViewModel,
                readerViewModel = readerViewModel,
                lookupHistoryViewModel = lookupHistoryViewModel,
                initialSystemDark = initialSystemDark,
                onDarkModeChanged = ::applySystemBars,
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
    libraryViewModel: LibraryViewModel,
    readerViewModel: ReaderViewModel,
    lookupHistoryViewModel: LookupHistoryViewModel,
    onDarkModeChanged: (Boolean) -> Unit,
    initialSystemDark: Boolean = isSystemInDarkTheme(),
    initialShowSplash: Boolean = true,
) {
    val systemDark = isSystemInDarkTheme()
    var userThemeOverride by remember { mutableStateOf<ThemeMode?>(null) }
    val resolvedThemeMode =
        userThemeOverride ?: if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT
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
            libraryViewModel = libraryViewModel,
            readerViewModel = readerViewModel,
            lookupHistoryViewModel = lookupHistoryViewModel,
            animateThemeTransition = userThemeOverride != null,
            onToggleTheme = toggleTheme,
            initialShowSplash = initialShowSplash,
        )
    }
}

@Composable
private fun AnastasiaShell(
    libraryViewModel: LibraryViewModel,
    readerViewModel: ReaderViewModel,
    lookupHistoryViewModel: LookupHistoryViewModel,
    animateThemeTransition: Boolean,
    onToggleTheme: () -> Unit,
    initialShowSplash: Boolean,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var selectedTab by remember { mutableStateOf(AnastasiaTab.Library) }
    var readingBookId by remember { mutableStateOf<BookId?>(null) }
    var showSplash by remember { mutableStateOf(initialShowSplash && !reducedMotion) }
    val clock = rememberSplashClock(showSplash = showSplash, onFinished = { showSplash = false })
    val libraryState by libraryViewModel.uiState.collectAsState()
    val historyState by lookupHistoryViewModel.uiState.collectAsState()
    val hasModalSheet = libraryState.activeSheet != null || historyState.expandedLookupId != null

    ShellBackHandler(
        showSplash = showSplash,
        readingBookId = readingBookId,
        selectedTab = selectedTab,
        hasLibrarySheet = libraryState.activeSheet != null,
        expandedLookupId = historyState.expandedLookupId != null,
        onDismissSplash = { showSplash = false },
        onDismissLibrarySheet = libraryViewModel::dismissSheet,
        onDismissLookupSheet = {
            historyState.expandedLookupId?.let { lookupHistoryViewModel.toggleExpanded(it) }
        },
        onCloseBook = { readingBookId = null },
        onResetTab = { selectedTab = AnastasiaTab.Library },
    )
    AnastasiaShellViewport(
        clock = clock,
        hasModalSheet = hasModalSheet,
        animateThemeTransition = animateThemeTransition,
        selectedTab = selectedTab,
        readingBookId = readingBookId,
        libraryViewModel = libraryViewModel,
        readerViewModel = readerViewModel,
        lookupHistoryViewModel = lookupHistoryViewModel,
        onSelectTab = { selectedTab = it },
        onOpenBook = { readingBookId = it },
        onCloseBook = { readingBookId = null },
        onToggleTheme = onToggleTheme,
        onReplaySplash = { showSplash = true },
    )
}

@Composable
private fun AnastasiaShellViewport(
    clock: Float,
    hasModalSheet: Boolean,
    animateThemeTransition: Boolean,
    selectedTab: AnastasiaTab,
    readingBookId: BookId?,
    libraryViewModel: LibraryViewModel,
    readerViewModel: ReaderViewModel,
    lookupHistoryViewModel: LookupHistoryViewModel,
    onSelectTab: (AnastasiaTab) -> Unit,
    onOpenBook: (BookId) -> Unit,
    onCloseBook: () -> Unit,
    onToggleTheme: () -> Unit,
    onReplaySplash: () -> Unit,
) {
    val backdropLayer = rememberGraphicsLayer()
    val bg by
        animateColorAsState(
            targetValue = AnastasiaTheme.colors.canvas,
            animationSpec = if (animateThemeTransition) tween(270) else snap(),
            label = "CanvasBg",
        )
    val blurRadius by animateDpAsState(if (hasModalSheet) 3.dp else 0.dp, tween(190), label = "SheetBlur")
    Box(modifier = Modifier.fillMaxSize().background(bg).imePadding()) {
        Box(modifier = Modifier.fillMaxSize().splashScaleAndBackdrop(clock = clock, backdropLayer = backdropLayer)) {
            MainContentSwitcher(
                readingBookId = readingBookId,
                selectedTab = selectedTab,
                libraryViewModel = libraryViewModel,
                readerViewModel = readerViewModel,
                lookupHistoryViewModel = lookupHistoryViewModel,
                onOpenBook = onOpenBook,
                onCloseBook = onCloseBook,
                onSelectTab = onSelectTab,
                onToggleTheme = onToggleTheme,
                modifier = Modifier.fillMaxSize().systemBarsPadding().blur(blurRadius),
            )
        }
        AnastasiaGlassOverlays(
            backdropLayer = backdropLayer,
            showDock = readingBookId == null,
            selectedTab = selectedTab,
            libraryViewModel = libraryViewModel,
            lookupHistoryViewModel = lookupHistoryViewModel,
            onSelectTab = onSelectTab,
            onOpenBook = onOpenBook,
            onReplaySplash = onReplaySplash,
        )
        if (clock < 1f) {
            SplashVeilAndMark(clock = clock)
        }
    }
}

@Composable
private fun rememberReducedMotionEnabled(): Boolean {
    val view = LocalView.current
    return remember(view) {
        Settings.Global.getFloat(view.context.contentResolver, "animator_duration_scale", 1f) == 0f
    }
}

@Composable
private fun rememberSplashClock(
    showSplash: Boolean,
    onFinished: () -> Unit,
): Float {
    val haptics = rememberAnastasiaHaptics()
    val splashProgress = remember { Animatable(if (showSplash) 0f else 1f) }
    LaunchedEffect(showSplash) {
        if (showSplash) {
            splashProgress.snapTo(0f)
            var hapticFired = false
            splashProgress.animateTo(1f, tween(SPLASH_DURATION_MS, easing = LinearEasing)) {
                if (value > 0.64f && value < 0.95f && velocity > 0f && !hapticFired) {
                    hapticFired = true
                    haptics.longPress()
                }
            }
            onFinished()
        }
    }
    return if (showSplash) splashProgress.value else 1f
}

@Composable
private fun ShellBackHandler(
    showSplash: Boolean,
    readingBookId: BookId?,
    selectedTab: AnastasiaTab,
    hasLibrarySheet: Boolean,
    expandedLookupId: Boolean,
    onDismissSplash: () -> Unit,
    onDismissLibrarySheet: () -> Unit,
    onDismissLookupSheet: () -> Unit,
    onCloseBook: () -> Unit,
    onResetTab: () -> Unit,
) {
    val enabled =
        showSplash ||
            readingBookId != null ||
            hasLibrarySheet ||
            expandedLookupId ||
            selectedTab != AnastasiaTab.Library
    BackHandler(enabled = enabled) {
        when {
            showSplash -> onDismissSplash()
            hasLibrarySheet -> onDismissLibrarySheet()
            expandedLookupId -> onDismissLookupSheet()
            readingBookId != null -> onCloseBook()
            else -> onResetTab()
        }
    }
}

private fun Modifier.splashScaleAndBackdrop(
    clock: Float,
    backdropLayer: GraphicsLayer,
): Modifier =
    this
        .graphicsLayer {
            val eased = AnastasiaMotion.Ease.transform(((clock - 0.63f) / 0.37f).coerceIn(0f, 1f))
            val scale = 0.957f + 0.043f * eased
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.drawWithContent {
                    backdropLayer.record { this@drawWithContent.drawContent() }
                    drawLayer(backdropLayer)
                }
            } else {
                Modifier
            },
        )

@Composable
private fun BoxScope.AnastasiaGlassOverlays(
    backdropLayer: GraphicsLayer,
    showDock: Boolean,
    selectedTab: AnastasiaTab,
    libraryViewModel: LibraryViewModel,
    lookupHistoryViewModel: LookupHistoryViewModel,
    onSelectTab: (AnastasiaTab) -> Unit,
    onOpenBook: (BookId) -> Unit,
    onReplaySplash: () -> Unit,
) {
    CompositionLocalProvider(LocalGlassBackdrop provides backdropLayer) {
        val bottomSafe = Modifier.navigationBarsPadding()
        AnimatedVisibility(
            visible = showDock,
            modifier = Modifier.align(Alignment.BottomCenter).then(bottomSafe).padding(bottom = 10.dp),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            AnastasiaDock(selectedTab = selectedTab, onSelectTab = onSelectTab)
        }
        LibrarySheetHost(
            viewModel = libraryViewModel,
            onOpenBook = onOpenBook,
            onOpenDiscover = { onSelectTab(AnastasiaTab.Discover) },
            onReplaySplash = onReplaySplash,
            modifier = bottomSafe,
        )
        LookupHistorySheetHost(
            viewModel = lookupHistoryViewModel,
            onOpenBook = onOpenBook,
            modifier = bottomSafe,
        )
    }
}

@Composable
private fun MainContentSwitcher(
    readingBookId: BookId?,
    selectedTab: AnastasiaTab,
    libraryViewModel: LibraryViewModel,
    readerViewModel: ReaderViewModel,
    lookupHistoryViewModel: LookupHistoryViewModel,
    onOpenBook: (BookId) -> Unit,
    onCloseBook: () -> Unit,
    onSelectTab: (AnastasiaTab) -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier,
) {
    AnimatedContent(
        targetState = readingBookId,
        modifier = modifier,
        transitionSpec = {
            val slideIn =
                slideInHorizontally(spring(0.84f, 420f)) { width ->
                    if (targetState != null) width / 6 else -width / 9
                }
            (fadeIn(tween(240)) + slideIn).togetherWith(fadeOut(tween(150)))
        },
        label = "ReaderTransition",
    ) { activeBookId ->
        if (activeBookId != null) {
            ReaderScreen(
                bookId = activeBookId,
                viewModel = readerViewModel,
                onBack = onCloseBook,
                onToggleTheme = onToggleTheme,
            )
        } else {
            TopLevelTabHost(
                selectedTab = selectedTab,
                libraryViewModel = libraryViewModel,
                lookupHistoryViewModel = lookupHistoryViewModel,
                onOpenBook = onOpenBook,
                onOpenDiscover = { onSelectTab(AnastasiaTab.Discover) },
                onToggleTheme = onToggleTheme,
            )
        }
    }
}

@Composable
private fun TopLevelTabHost(
    selectedTab: AnastasiaTab,
    libraryViewModel: LibraryViewModel,
    lookupHistoryViewModel: LookupHistoryViewModel,
    onOpenBook: (BookId) -> Unit,
    onOpenDiscover: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        AnimatedContent(
            targetState = selectedTab,
            modifier = Modifier.widthIn(max = 630.dp).fillMaxSize(),
            transitionSpec = {
                val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (fadeIn(tween(210)) + slideInHorizontally(spring(0.86f, 360f)) { it / 10 * direction })
                    .togetherWith(fadeOut(tween(130)))
            },
            label = "TabTransition",
        ) { tab ->
            when (tab) {
                AnastasiaTab.Library ->
                    LibraryScreen(
                        viewModel = libraryViewModel,
                        onOpenBook = onOpenBook,
                        onOpenDiscover = onOpenDiscover,
                        onToggleTheme = onToggleTheme,
                    )
                AnastasiaTab.Discover ->
                    DiscoverScreen(
                        viewModel = libraryViewModel,
                        onOpenBook = onOpenBook,
                        onToggleTheme = onToggleTheme,
                    )
                AnastasiaTab.Saved ->
                    LookupHistoryScreen(
                        viewModel = lookupHistoryViewModel,
                        onToggleTheme = onToggleTheme,
                    )
            }
        }
        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(116.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.52f to colors.canvas.copy(alpha = 0.48f),
                            1f to colors.canvas,
                        ),
                    ),
        )
    }
}

@Composable
private fun SplashVeilAndMark(clock: Float) {
    val colors = AnastasiaTheme.colors
    val veil = if (colors.isDark) colors.paper else colors.night
    val fade = 1f - ((clock - 0.69f) / 0.25f).coerceIn(0f, 1f)
    Box(modifier = Modifier.fillMaxSize().background(veil.copy(alpha = 0.19f * fade)))
    AnastasiaSplash(progress = clock)
}
