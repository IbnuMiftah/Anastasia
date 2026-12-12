package com.anastasia.app

import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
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
import com.anastasia.core.ui.rememberAnastasiaHaptics
import com.anastasia.feature.library.DiscoverScreen
import com.anastasia.feature.library.LibraryScreen
import com.anastasia.feature.library.LibrarySheetHost
import com.anastasia.feature.lookuphistory.LookupHistoryScreen
import com.anastasia.feature.lookuphistory.LookupHistorySheetHost
import com.anastasia.feature.reader.ReaderScreen

private const val SPLASH_DURATION_MS = 1670
private const val THEME_TRANSITION_MS = 270
private const val SHEET_BLUR_MS = 190
private const val SPLASH_HAPTIC_MIN = 0.64f
private const val SPLASH_HAPTIC_MAX = 0.95f
private const val SPLASH_SCALE_START = 0.63f
private const val SPLASH_SCALE_SPAN = 0.37f
private const val SPLASH_SCALE_BASE = 0.957f
private const val SPLASH_SCALE_GAIN = 0.043f
private const val READER_FADE_IN_MS = 240
private const val READER_FADE_OUT_MS = 150
private const val READER_SPRING_DAMPING = 0.84f
private const val READER_SPRING_STIFFNESS = 420f
private const val READER_ENTER_DIVISOR = 6
private const val READER_EXIT_DIVISOR = 9
private const val TAB_FADE_IN_MS = 210
private const val TAB_FADE_OUT_MS = 130
private const val TAB_SPRING_DAMPING = 0.86f
private const val TAB_SPRING_STIFFNESS = 360f
private const val TAB_SLIDE_DIVISOR = 10
private const val SCRIM_MID_STOP = 0.52f
private const val VEIL_FADE_START = 0.69f
private const val VEIL_FADE_SPAN = 0.25f

private data class ShellState(
    val clock: Float,
    val hasModalSheet: Boolean,
    val animateThemeTransition: Boolean,
    val selectedTab: AnastasiaTab,
    val readingBookId: BookId?,
)

private data class ShellCallbacks(
    val onSelectTab: (AnastasiaTab) -> Unit,
    val onOpenBook: (BookId) -> Unit,
    val onCloseBook: () -> Unit,
    val onToggleTheme: () -> Unit,
    val onReplaySplash: () -> Unit,
)

private enum class ShellBackTarget {
    SPLASH,
    LIBRARY_SHEET,
    LOOKUP_SHEET,
    READER,
    TAB,
}

private fun resolveShellBackTarget(
    showSplash: Boolean,
    hasLibrarySheet: Boolean,
    hasLookupSheet: Boolean,
    hasReaderBook: Boolean,
    isOnLibraryTab: Boolean,
): ShellBackTarget? =
    when {
        showSplash -> ShellBackTarget.SPLASH
        hasLibrarySheet -> ShellBackTarget.LIBRARY_SHEET
        hasLookupSheet -> ShellBackTarget.LOOKUP_SHEET
        hasReaderBook -> ShellBackTarget.READER
        !isOnLibraryTab -> ShellBackTarget.TAB
        else -> null
    }

@Composable
internal fun AnastasiaShell(
    viewModels: AnastasiaViewModels,
    animateThemeTransition: Boolean,
    onToggleTheme: () -> Unit,
    initialShowSplash: Boolean,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var selectedTab by remember { mutableStateOf(AnastasiaTab.Library) }
    var readingBookId by remember { mutableStateOf<BookId?>(null) }
    var showSplash by remember { mutableStateOf(initialShowSplash && !reducedMotion) }
    val clock = rememberSplashClock(showSplash = showSplash, onFinished = { showSplash = false })
    val libraryState by viewModels.library.uiState.collectAsState()
    val historyState by viewModels.lookupHistory.uiState.collectAsState()
    val expandedLookupId = historyState.expandedLookupId
    val hasModalSheet = libraryState.activeSheet != null || expandedLookupId != null
    val backTarget =
        resolveShellBackTarget(
            showSplash = showSplash,
            hasLibrarySheet = libraryState.activeSheet != null,
            hasLookupSheet = expandedLookupId != null,
            hasReaderBook = readingBookId != null,
            isOnLibraryTab = selectedTab == AnastasiaTab.Library,
        )

    BackHandler(enabled = backTarget != null) {
        when (backTarget) {
            ShellBackTarget.SPLASH -> showSplash = false
            ShellBackTarget.LIBRARY_SHEET -> viewModels.library.setSheet(null)
            ShellBackTarget.LOOKUP_SHEET -> expandedLookupId?.let(viewModels.lookupHistory::toggleExpanded)
            ShellBackTarget.READER -> readingBookId = null
            ShellBackTarget.TAB -> selectedTab = AnastasiaTab.Library
            null -> Unit
        }
    }
    AnastasiaShellViewport(
        viewModels = viewModels,
        shellState =
            ShellState(
                clock = clock,
                hasModalSheet = hasModalSheet,
                animateThemeTransition = animateThemeTransition,
                selectedTab = selectedTab,
                readingBookId = readingBookId,
            ),
        callbacks =
            ShellCallbacks(
                onSelectTab = { selectedTab = it },
                onOpenBook = { readingBookId = it },
                onCloseBook = { readingBookId = null },
                onToggleTheme = onToggleTheme,
                onReplaySplash = { showSplash = true },
            ),
    )
}

@Composable
private fun AnastasiaShellViewport(
    viewModels: AnastasiaViewModels,
    shellState: ShellState,
    callbacks: ShellCallbacks,
) {
    val backdropLayer = rememberGraphicsLayer()
    val bg by
        animateColorAsState(
            targetValue = AnastasiaTheme.colors.canvas,
            animationSpec = if (shellState.animateThemeTransition) tween(THEME_TRANSITION_MS) else snap(),
            label = "CanvasBg",
        )
    val blurRadius by
        animateDpAsState(
            targetValue = if (shellState.hasModalSheet) 3.dp else 0.dp,
            animationSpec = tween(SHEET_BLUR_MS),
            label = "SheetBlur",
        )
    Box(modifier = Modifier.fillMaxSize().background(bg).imePadding()) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .splashScaleAndBackdrop(clock = shellState.clock, backdropLayer = backdropLayer),
        ) {
            MainContentSwitcher(
                viewModels = viewModels,
                shellState = shellState,
                callbacks = callbacks,
                modifier = Modifier.fillMaxSize().systemBarsPadding().blur(blurRadius),
            )
        }
        AnastasiaGlassOverlays(
            backdropLayer = backdropLayer,
            viewModels = viewModels,
            shellState = shellState,
            callbacks = callbacks,
        )
        if (shellState.clock < 1f) {
            SplashVeilAndMark(clock = shellState.clock)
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
                val inHapticWindow = value in SPLASH_HAPTIC_MIN..SPLASH_HAPTIC_MAX && velocity > 0f
                if (inHapticWindow && !hapticFired) {
                    hapticFired = true
                    haptics.longPress()
                }
            }
            onFinished()
        }
    }
    return if (showSplash) splashProgress.value else 1f
}

private fun Modifier.splashScaleAndBackdrop(
    clock: Float,
    backdropLayer: GraphicsLayer,
): Modifier =
    this
        .graphicsLayer {
            val progress = ((clock - SPLASH_SCALE_START) / SPLASH_SCALE_SPAN).coerceIn(0f, 1f)
            val eased = AnastasiaMotion.Ease.transform(progress)
            val scale = SPLASH_SCALE_BASE + SPLASH_SCALE_GAIN * eased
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
    viewModels: AnastasiaViewModels,
    shellState: ShellState,
    callbacks: ShellCallbacks,
) {
    CompositionLocalProvider(LocalGlassBackdrop provides backdropLayer) {
        val bottomSafe = Modifier.navigationBarsPadding()
        AnimatedVisibility(
            visible = shellState.readingBookId == null,
            modifier = Modifier.align(Alignment.BottomCenter).then(bottomSafe).padding(bottom = 10.dp),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            AnastasiaDock(selectedTab = shellState.selectedTab, onSelectTab = callbacks.onSelectTab)
        }
        LibrarySheetHost(
            viewModel = viewModels.library,
            onOpenBook = callbacks.onOpenBook,
            onOpenDiscover = { callbacks.onSelectTab(AnastasiaTab.Discover) },
            onReplaySplash = callbacks.onReplaySplash,
            modifier = bottomSafe,
        )
        LookupHistorySheetHost(
            viewModel = viewModels.lookupHistory,
            onOpenBook = callbacks.onOpenBook,
            modifier = bottomSafe,
        )
    }
}

@Composable
private fun MainContentSwitcher(
    viewModels: AnastasiaViewModels,
    shellState: ShellState,
    callbacks: ShellCallbacks,
    modifier: Modifier,
) {
    AnimatedContent(
        targetState = shellState.readingBookId,
        modifier = modifier,
        transitionSpec = {
            val slideIn =
                slideInHorizontally(spring(READER_SPRING_DAMPING, READER_SPRING_STIFFNESS)) { width ->
                    if (targetState != null) width / READER_ENTER_DIVISOR else -width / READER_EXIT_DIVISOR
                }
            (fadeIn(tween(READER_FADE_IN_MS)) + slideIn).togetherWith(fadeOut(tween(READER_FADE_OUT_MS)))
        },
        label = "ReaderTransition",
    ) { activeBookId ->
        if (activeBookId != null) {
            ReaderScreen(
                bookId = activeBookId,
                viewModel = viewModels.reader,
                onBack = callbacks.onCloseBook,
                onToggleTheme = callbacks.onToggleTheme,
            )
        } else {
            TopLevelTabHost(
                selectedTab = shellState.selectedTab,
                viewModels = viewModels,
                callbacks = callbacks,
            )
        }
    }
}

@Composable
private fun TopLevelTabHost(
    selectedTab: AnastasiaTab,
    viewModels: AnastasiaViewModels,
    callbacks: ShellCallbacks,
) {
    val colors = AnastasiaTheme.colors
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        AnimatedContent(
            targetState = selectedTab,
            modifier = Modifier.widthIn(max = 630.dp).fillMaxSize(),
            transitionSpec = {
                val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                val slide =
                    slideInHorizontally(spring(TAB_SPRING_DAMPING, TAB_SPRING_STIFFNESS)) { width ->
                        width / TAB_SLIDE_DIVISOR * direction
                    }
                (fadeIn(tween(TAB_FADE_IN_MS)) + slide).togetherWith(fadeOut(tween(TAB_FADE_OUT_MS)))
            },
            label = "TabTransition",
        ) { tab ->
            when (tab) {
                AnastasiaTab.Library ->
                    LibraryScreen(
                        viewModel = viewModels.library,
                        onOpenBook = callbacks.onOpenBook,
                        onOpenDiscover = { callbacks.onSelectTab(AnastasiaTab.Discover) },
                        onToggleTheme = callbacks.onToggleTheme,
                    )
                AnastasiaTab.Discover ->
                    DiscoverScreen(
                        viewModel = viewModels.library,
                        onOpenBook = callbacks.onOpenBook,
                        onToggleTheme = callbacks.onToggleTheme,
                    )
                AnastasiaTab.Saved ->
                    LookupHistoryScreen(
                        viewModel = viewModels.lookupHistory,
                        onToggleTheme = callbacks.onToggleTheme,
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
                            SCRIM_MID_STOP to colors.canvas.copy(alpha = 0.48f),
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
    val fade = 1f - ((clock - VEIL_FADE_START) / VEIL_FADE_SPAN).coerceIn(0f, 1f)
    Box(modifier = Modifier.fillMaxSize().background(veil.copy(alpha = 0.19f * fade)))
    AnastasiaSplash(progress = clock)
}
