package com.anastasia.feature.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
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
import com.anastasia.core.ui.AnastasiaCircleAction
import com.anastasia.core.ui.AnastasiaEmptyState
import com.anastasia.core.ui.AnastasiaFonts
import com.anastasia.core.ui.AnastasiaFrost
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaPillButton
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.anastasiaPress
import com.anastasia.core.ui.rememberAnastasiaHaptics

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
        chapterIndex = chapterIndex,
        state = state,
        viewModel = viewModel,
        onBack = onBack,
    )
    ReaderTopChrome(
        visible = !state.isImmersive,
        bookTitle = book.title,
        onBack = onBack,
        onOpenChapters = { viewModel.openUtilitySheet(ReaderUtilitySheet.Chapters) },
        onOpenTypography = { viewModel.openUtilitySheet(ReaderUtilitySheet.Typography) },
    )
    ReaderBottomProgressBar(
        visible = !state.isImmersive && state.lookupState is LookupSheetState.Hidden,
        chapterIndex = chapterIndex,
        totalChapters = book.chapters.size,
        onPrevious = viewModel::previousChapter,
        onNext = viewModel::nextChapter,
        onOpenChapters = { viewModel.openUtilitySheet(ReaderUtilitySheet.Chapters) },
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
    chapterIndex: Int,
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(chapter.index) { listState.scrollToItem(0) }

    LazyColumn(
        modifier =
            Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .pointerInput(Unit) { detectTapGestures { viewModel.toggleImmersive() } },
        state = listState,
        contentPadding = PaddingValues(start = 26.dp, top = 107.dp, end = 26.dp, bottom = 128.dp),
    ) {
        item { ChapterHeading(chapterNumber = chapterIndex + 1, title = chapter.title) }
        item {
            InteractiveChapterBody(
                chapter = chapter,
                state = state,
                onTapWord = viewModel::onWordTapped,
                onDoubleTapSentence = viewModel::onSentenceDoubleTapped,
                onDragPhrase = viewModel::onPhraseSelected,
                onToggleImmersive = viewModel::toggleImmersive,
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
private fun ChapterEndAction(
    hasNextChapter: Boolean,
    onNextChapter: () -> Unit,
    onBack: () -> Unit,
) {
    Spacer(modifier = Modifier.height(34.dp))
    if (hasNextChapter) {
        AnastasiaPillButton(
            text = "Next chapter",
            iconRes = AnastasiaIcons.ArrowRight,
            onClick = onNextChapter,
        )
    } else {
        AnastasiaPillButton(
            text = "Back to library",
            iconRes = AnastasiaIcons.BookCheck,
            onClick = onBack,
        )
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
            sizeSp = 11,
            color = colors.muted,
            weight = FontWeight.SemiBold,
            trackingSp = 2.15f,
        )
        Spacer(modifier = Modifier.height(14.dp))
        AnastasiaTitle(text = title, sizeSp = 36, maxLines = 4, center = true)
        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun InteractiveChapterBody(
    chapter: Chapter,
    state: ReaderUiState,
    onTapWord: (Int) -> Unit,
    onDoubleTapSentence: (Int) -> Unit,
    onDragPhrase: (Int, Int) -> Unit,
    onToggleImmersive: () -> Unit,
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
    val style = readerBodyTextStyle(state = state, inkColor = colors.ink)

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
                                onDoubleTapSentence(0)
                                true
                            },
                        )
                }
                .chapterTapGestures(
                    chapter = chapter,
                    layoutProvider = { layoutResult },
                    onTapWord = onTapWord,
                    onDoubleTapSentence = onDoubleTapSentence,
                    onToggleImmersive = onToggleImmersive,
                )
                .chapterDragGestures(
                    chapter = chapter,
                    layoutProvider = { layoutResult },
                    onTick = haptics::tick,
                    onRangeChange = { dragPreviewRange = it },
                    onCommitPhrase = { range ->
                        dragPreviewRange = null
                        onDragPhrase(range.first, range.last)
                    },
                ),
    )
}

private fun readerBodyTextStyle(
    state: ReaderUiState,
    inkColor: Color,
): TextStyle =
    TextStyle(
        color = inkColor,
        fontFamily = if (state.useSerif) AnastasiaFonts.Roman else AnastasiaFonts.Sans,
        fontSize = state.fontSizeSp.sp,
        lineHeight = (state.fontSizeSp * state.lineSpacingPercent / 100f).sp,
        letterSpacing = if (state.useSerif) 0.sp else (-0.15).sp,
        lineBreak = LineBreak.Paragraph,
        hyphens = Hyphens.Auto,
    )

private fun Modifier.chapterTapGestures(
    chapter: Chapter,
    layoutProvider: () -> TextLayoutResult?,
    onTapWord: (Int) -> Unit,
    onDoubleTapSentence: (Int) -> Unit,
    onToggleImmersive: () -> Unit,
): Modifier =
    pointerInput(chapter.index, chapter.body) {
        detectTapGestures(
            onTap = { point ->
                val result = layoutProvider() ?: return@detectTapGestures
                val line = result.getLineForVerticalPosition(point.y)
                val outsideLine =
                    point.x > result.getLineRight(line) + 4.dp.toPx() || point.x < result.getLineLeft(line)
                if (outsideLine) {
                    onToggleImmersive()
                } else {
                    onTapWord(result.getOffsetForPosition(point))
                }
            },
            onDoubleTap = { point ->
                val result = layoutProvider() ?: return@detectTapGestures
                onDoubleTapSentence(result.getOffsetForPosition(point))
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

@Composable
private fun BoxScope.ReaderTopChrome(
    visible: Boolean,
    bookTitle: String,
    onBack: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenTypography: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to colors.canvas,
                            0.69f to colors.canvas,
                            0.99f to Color.Transparent,
                        ),
                    )
                    .padding(start = 18.dp, end = 18.dp, bottom = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaCircleAction(
                iconRes = AnastasiaIcons.ChevronLeft,
                contentDesc = "Back to library",
                onClick = onBack,
            )
            ReaderTitleChip(
                bookTitle = bookTitle,
                onClick = onOpenChapters,
                modifier = Modifier.weight(1f),
            )
            ReaderTypographyButton(onClick = onOpenTypography)
        }
    }
}

@Composable
private fun ReaderTitleChip(
    bookTitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AnastasiaTheme.colors
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Row(
            modifier =
                Modifier
                    .anastasiaPress(contentDesc = "Table of contents", onClick = onClick)
                    .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaLabel(
                text = bookTitle,
                sizeSp = 14,
                color = colors.ink,
                weight = FontWeight.Medium,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(5.dp))
            AnastasiaIcon(iconRes = AnastasiaIcons.ChevronDown, sizeDp = 15, tint = colors.muted)
        }
    }
}

@Composable
private fun ReaderTypographyButton(onClick: () -> Unit) {
    AnastasiaFrost(
        modifier =
            Modifier
                .size(44.dp)
                .anastasiaPress(contentDesc = "Reading preferences", onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AnastasiaTitle(text = "Aa", sizeSp = 21, modifier = Modifier.offset(y = 2.dp))
        }
    }
}

@Composable
private fun BoxScope.ReaderBottomProgressBar(
    visible: Boolean,
    chapterIndex: Int,
    totalChapters: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenChapters: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val percent = (((chapterIndex + 1) * 100f) / totalChapters.coerceAtLeast(1)).toInt().coerceIn(0, 100)
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, colors.canvas, colors.canvas)))
                    .padding(start = 22.dp, top = 38.dp, end = 22.dp, bottom = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChapterStepButton(
                iconRes = AnastasiaIcons.ChevronLeft,
                contentDesc = "Previous chapter",
                enabled = chapterIndex > 0,
                onClick = onPrevious,
            )
            ReaderProgressTrack(
                chapterNumber = chapterIndex + 1,
                totalChapters = totalChapters,
                percent = percent,
                onClick = onOpenChapters,
                modifier = Modifier.weight(1f),
            )
            ChapterStepButton(
                iconRes = AnastasiaIcons.ChevronRight,
                contentDesc = "Next chapter",
                enabled = chapterIndex + 1 < totalChapters,
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun ChapterStepButton(
    iconRes: Int,
    contentDesc: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Box(
        modifier =
            Modifier
                .size(42.dp)
                .anastasiaPress(contentDesc = contentDesc, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnastasiaIcon(
            iconRes = iconRes,
            sizeDp = 20,
            tint = if (enabled) colors.ink else colors.muted,
        )
    }
}

@Composable
private fun ReaderProgressTrack(
    chapterNumber: Int,
    totalChapters: Int,
    percent: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AnastasiaTheme.colors
    Column(
        modifier =
            modifier
                .anastasiaPress(contentDesc = "Choose chapter", onClick = onClick)
                .padding(horizontal = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaLabel(
                text = "Chapter $chapterNumber of $totalChapters",
                sizeSp = 12,
                color = colors.muted,
            )
            AnastasiaLabel(text = "$percent%", sizeSp = 12, color = colors.ink, weight = FontWeight.Medium)
        }
        Spacer(modifier = Modifier.height(9.dp))
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(colors.line, CircleShape)) {
            Box(
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(percent / 100f)
                        .background(colors.ink, CircleShape),
            )
        }
    }
}
