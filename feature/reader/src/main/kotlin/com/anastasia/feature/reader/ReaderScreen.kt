package com.anastasia.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.LookupSheetState
import com.anastasia.core.model.TextSelection
import com.anastasia.core.ui.AnastasiaCenteredTitle
import com.anastasia.core.ui.AnastasiaEmptyState
import com.anastasia.core.ui.AnastasiaFonts
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaLabelStyle
import com.anastasia.core.ui.AnastasiaPillButton
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.rememberAnastasiaHaptics

private const val LINE_SPACING_PERCENT_DIVISOR = 100f
private const val SANS_TRACKING_SP = -0.15f

private data class ChapterGestureCallbacks(
    val onTapWord: (Int) -> Unit,
    val onDoubleTapSentence: (Int) -> Unit,
    val onDragPhrase: (Int, Int) -> Unit,
    val onToggleImmersive: () -> Unit,
)

@Composable
fun ReaderScreen(
    bookId: BookId,
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    LaunchedEffect(bookId) {
        viewModel.loadBook(bookId)
    }

    val state by viewModel.uiState.collectAsState()
    val book = state.book
    Box(modifier = Modifier.fillMaxSize().background(AnastasiaTheme.colors.canvas)) {
        when {
            state.loadError != null -> ReaderLoadError(message = state.loadError.orEmpty(), onBack = onBack)
            book == null ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AnastasiaTheme.colors.ink)
                }
            else ->
                ReaderContentHost(
                    book = book,
                    state = state,
                    viewModel = viewModel,
                    onBack = onBack,
                    onToggleTheme = onToggleTheme,
                )
        }
    }
}

@Composable
private fun ReaderLoadError(
    message: String,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnastasiaEmptyState(title = "Unable to open book", body = message)
        AnastasiaPillButton(text = "Back to library", iconRes = AnastasiaIcons.BookCheck, onClick = onBack)
    }
}

@Composable
private fun BoxScope.ReaderContentHost(
    book: Book,
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val chapterIndex = state.currentChapterIndex.value
    val chapter = book.chapters.getOrNull(chapterIndex) ?: return

    ReaderChapterScroll(
        book = book,
        chapter = chapter,
        state = state,
        viewModel = viewModel,
        onBack = onBack,
    )
    ReaderTopChrome(
        visible = !state.isImmersive,
        bookTitle = book.title,
        onBack = onBack,
        onOpenChapters = { viewModel.onReaderAction(ReaderAction.SetUtilitySheet(ReaderUtilitySheet.Chapters)) },
        onOpenTypography = { viewModel.onReaderAction(ReaderAction.SetUtilitySheet(ReaderUtilitySheet.Typography)) },
    )
    ReaderBottomProgressBar(
        visible = !state.isImmersive && state.lookupState is LookupSheetState.Hidden,
        chapterIndex = chapterIndex,
        totalChapters = book.chapters.size,
        callbacks =
            ReaderProgressCallbacks(
                onPrevious = { viewModel.onReaderAction(ReaderAction.PreviousChapter) },
                onNext = viewModel::nextChapter,
                onOpenChapters = {
                    viewModel.onReaderAction(ReaderAction.SetUtilitySheet(ReaderUtilitySheet.Chapters))
                },
            ),
    )
    ReaderSheetHost(
        book = book,
        state = state,
        viewModel = viewModel,
        onToggleTheme = onToggleTheme,
    )
}

@Composable
private fun BoxScope.ReaderChapterScroll(
    book: Book,
    chapter: Chapter,
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
) {
    val chapterIndex = state.currentChapterIndex.value
    val listState = rememberLazyListState()
    LaunchedEffect(chapter.index) { listState.scrollToItem(0) }

    LazyColumn(
        modifier =
            Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .pointerInput(Unit) {
                    detectTapGestures { viewModel.onReaderAction(ReaderAction.ToggleImmersive) }
                },
        state = listState,
        contentPadding = PaddingValues(start = 26.dp, top = 107.dp, end = 26.dp, bottom = 128.dp),
    ) {
        item { ChapterHeading(chapterNumber = chapterIndex + 1, title = chapter.title) }
        item {
            InteractiveChapterBody(
                chapter = chapter,
                state = state,
                callbacks =
                    ChapterGestureCallbacks(
                        onTapWord = { viewModel.onReaderAction(ReaderAction.TapWord(it)) },
                        onDoubleTapSentence = { viewModel.onReaderAction(ReaderAction.DoubleTapSentence(it)) },
                        onDragPhrase = { start, end ->
                            viewModel.onReaderAction(ReaderAction.SelectPhrase(start, end))
                        },
                        onToggleImmersive = { viewModel.onReaderAction(ReaderAction.ToggleImmersive) },
                    ),
            )
        }
        item {
            ChapterEndAction(
                hasNextChapter = chapterIndex < book.chapters.lastIndex,
                onNextChapter = viewModel::nextChapter,
                onBack = onBack,
            )
        }
    }
}

@Composable
private fun ChapterHeading(
    chapterNumber: Int,
    title: String,
) {
    val colors = AnastasiaTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        AnastasiaLabel(
            text = "CHAPTER $chapterNumber",
            color = colors.muted,
            style = AnastasiaLabelStyle(sizeSp = 11, weight = FontWeight.SemiBold, trackingSp = 2.15f),
        )
        Spacer(modifier = Modifier.height(14.dp))
        AnastasiaCenteredTitle(text = title, sizeSp = 36, maxLines = 4)
        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun InteractiveChapterBody(
    chapter: Chapter,
    state: ReaderUiState,
    callbacks: ChapterGestureCallbacks,
) {
    val colors = AnastasiaTheme.colors
    val haptics = rememberAnastasiaHaptics()
    var layoutResult by remember(chapter.index) { mutableStateOf<TextLayoutResult?>(null) }
    var dragPreviewRange by remember(chapter.index) { mutableStateOf<IntRange?>(null) }
    val annotated =
        buildHighlightedChapterText(
            chapter = chapter,
            activeSelection = state.activeSelection,
            dragRange = dragPreviewRange,
            highlightColor = colors.highlightSelection,
        )
    val style =
        TextStyle(
            color = colors.ink,
            fontFamily = if (state.useSerif) AnastasiaFonts.Roman else AnastasiaFonts.Sans,
            fontSize = state.fontSizeSp.sp,
            lineHeight = (state.fontSizeSp * state.lineSpacingPercent / LINE_SPACING_PERCENT_DIVISOR).sp,
            letterSpacing = if (state.useSerif) 0.sp else SANS_TRACKING_SP.sp,
            lineBreak = LineBreak.Paragraph,
            hyphens = Hyphens.Auto,
        )

    BasicText(
        text = annotated,
        style = style,
        onTextLayout = { layoutResult = it },
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction("Explain chapter opening") {
                                callbacks.onDoubleTapSentence(0)
                                true
                            },
                        )
                }
                .chapterTapGestures(chapter = chapter, layoutProvider = { layoutResult }, callbacks = callbacks)
                .chapterDragGestures(
                    chapter = chapter,
                    layoutProvider = { layoutResult },
                    onTick = haptics::tick,
                    onRangeChange = { dragPreviewRange = it },
                    onCommitPhrase = { range ->
                        dragPreviewRange = null
                        callbacks.onDragPhrase(range.first, range.last)
                    },
                ),
    )
}

private fun Modifier.chapterTapGestures(
    chapter: Chapter,
    layoutProvider: () -> TextLayoutResult?,
    callbacks: ChapterGestureCallbacks,
): Modifier =
    pointerInput(chapter.index, chapter.body) {
        detectTapGestures(
            onTap = { point ->
                val result = layoutProvider() ?: return@detectTapGestures
                val line = result.getLineForVerticalPosition(point.y)
                val outsideLine =
                    point.x > result.getLineRight(line) + 4.dp.toPx() || point.x < result.getLineLeft(line)
                if (outsideLine) {
                    callbacks.onToggleImmersive()
                } else {
                    callbacks.onTapWord(result.getOffsetForPosition(point))
                }
            },
            onDoubleTap = { point ->
                val result = layoutProvider() ?: return@detectTapGestures
                callbacks.onDoubleTapSentence(result.getOffsetForPosition(point))
            },
        )
    }

private fun Modifier.chapterDragGestures(
    chapter: Chapter,
    layoutProvider: () -> TextLayoutResult?,
    onTick: () -> Unit,
    onRangeChange: (IntRange?) -> Unit,
    onCommitPhrase: (IntRange) -> Unit,
): Modifier =
    pointerInput(chapter.index, chapter.body) {
        var anchor = 0
        var activeRange: IntRange? = null
        detectDragGesturesAfterLongPress(
            onDragStart = { point ->
                val result = layoutProvider() ?: return@detectDragGesturesAfterLongPress
                anchor = result.getOffsetForPosition(point)
                activeRange = anchor..anchor
                onRangeChange(activeRange)
                onTick()
            },
            onDragEnd = {
                val finalRange = activeRange
                activeRange = null
                if (finalRange != null) {
                    onCommitPhrase(finalRange)
                } else {
                    onRangeChange(null)
                }
            },
            onDragCancel = {
                activeRange = null
                onRangeChange(null)
            },
            onDrag = { change, _ ->
                change.consume()
                val result = layoutProvider() ?: return@detectDragGesturesAfterLongPress
                val current = result.getOffsetForPosition(change.position)
                activeRange = minOf(anchor, current)..maxOf(anchor, current)
                onRangeChange(activeRange)
            },
        )
    }

private fun buildHighlightedChapterText(
    chapter: Chapter,
    activeSelection: TextSelection?,
    dragRange: IntRange?,
    highlightColor: Color,
) = buildAnnotatedString {
    append(chapter.body)
    val range =
        when {
            dragRange != null -> dragRange.first to (dragRange.last + 1)
            activeSelection != null && activeSelection.chapterIndex == chapter.index ->
                activeSelection.startOffset.value to activeSelection.endOffset.value
            else -> null
        }
    if (range != null) {
        val start = range.first.coerceIn(0, chapter.body.length)
        val end = range.second.coerceIn(start, chapter.body.length)
        if (end > start) {
            addStyle(SpanStyle(background = highlightColor), start, end)
        }
    }
}
