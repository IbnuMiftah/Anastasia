package com.anastasia.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.ui.AnastasiaBookJacket
import com.anastasia.core.ui.AnastasiaEmptyState
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaLabelStyle
import com.anastasia.core.ui.AnastasiaMark
import com.anastasia.core.ui.AnastasiaPillButton
import com.anastasia.core.ui.AnastasiaRadii
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.anastasiaPress

private const val HERO_MARK_WIDTH_FRACTION = 0.42f
private const val HERO_SCRIM_MID_STOP = 0.38f
private const val HERO_SCRIM_END_STOP = 0.85f
private const val HERO_TITLE_WIDTH_FRACTION = 0.72f
private const val HERO_AUTHOR_WIDTH_FRACTION = 0.66f
private const val HERO_SPACER_WEIGHT = 1.12f
private const val GRID_COLUMNS = 3
private const val PERCENT_SCALE = 100f
private const val PERCENT_MAX = 100

@Composable
internal fun ContinueReadingCard(
    book: Book,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val percent = bookProgressPercent(book)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(186.dp)
                .anastasiaPress(contentDesc = "Continue reading ${book.title}", onClick = onClick)
                .clip(RoundedCornerShape(AnastasiaRadii.Hero))
                .background(colors.heroBackground),
    ) {
        Box(
            modifier = Modifier.fillMaxHeight().fillMaxWidth(HERO_MARK_WIDTH_FRACTION).align(Alignment.CenterEnd),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaMark(widthDp = 93, color = colors.paper.copy(alpha = 0.28f))
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to colors.heroScrimStart,
                            HERO_SCRIM_MID_STOP to colors.heroScrimMid.copy(alpha = 0.85f),
                            HERO_SCRIM_END_STOP to Color.Transparent,
                        ),
                    ),
        )
        ContinueCardTextColumn(book = book, percent = percent)
        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(15.dp)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(colors.heroButtonFill.copy(alpha = 0.36f))
                    .background(
                        Brush.linearGradient(
                            listOf(colors.paper.copy(alpha = 0.42f), colors.paper.copy(alpha = 0.09f)),
                        ),
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(colors.paper, colors.paper.copy(alpha = 0.24f), colors.paper.copy(alpha = 0.78f)),
                        ),
                        CircleShape,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaIcon(iconRes = AnastasiaIcons.ArrowRight, sizeDp = 23, tint = colors.paper)
        }
    }
}

@Composable
private fun ContinueCardTextColumn(
    book: Book,
    percent: Int,
) {
    val colors = AnastasiaTheme.colors
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 21.dp, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnastasiaIcon(iconRes = AnastasiaIcons.BookOpen, sizeDp = 16, tint = colors.paper.copy(alpha = 0.94f))
            Spacer(modifier = Modifier.width(7.dp))
            AnastasiaLabel(
                text = "CONTINUE READING",
                color = colors.paper.copy(alpha = 0.94f),
                style = AnastasiaLabelStyle(sizeSp = 10, weight = FontWeight.SemiBold, trackingSp = 1.23f),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        AnastasiaTitle(
            text = book.title,
            sizeSp = 28,
            color = colors.paper,
            modifier = Modifier.fillMaxWidth(HERO_TITLE_WIDTH_FRACTION),
            maxLines = 2,
        )
        AnastasiaLabel(
            text = book.author,
            color = colors.paper.copy(alpha = 0.86f),
            modifier = Modifier.fillMaxWidth(HERO_AUTHOR_WIDTH_FRACTION),
            style = AnastasiaLabelStyle(sizeSp = 14),
        )
        Spacer(modifier = Modifier.weight(HERO_SPACER_WEIGHT))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier
                        .width(104.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.paper.copy(alpha = 0.30f)),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((percent / PERCENT_SCALE).coerceIn(0f, 1f))
                            .background(colors.paper, CircleShape),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            AnastasiaLabel(
                text = "$percent%",
                color = colors.paper,
                style = AnastasiaLabelStyle(sizeSp = 12, weight = FontWeight.Medium),
            )
        }
    }
}

@Composable
internal fun LibraryGridRow(
    books: List<Book>,
    onOpenBook: (BookId) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        books.forEach { book ->
            AnastasiaBookJacket(
                bookKey = book.id.value,
                title = book.title,
                modifier =
                    Modifier
                        .weight(1f)
                        .anastasiaPress(contentDesc = "Read ${book.title}") { onOpenBook(book.id) },
            )
        }
        repeat(GRID_COLUMNS - books.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
internal fun OfflineBookLine(
    book: Book,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val percent = bookProgressPercent(book)
    val formatLabel = bookFormatLabel(book.source)
    Row(
        modifier = Modifier.fillMaxWidth().anastasiaPress(onClick = onClick).padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnastasiaBookJacket(bookKey = book.id.value, title = book.title, modifier = Modifier.width(52.dp), small = true)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            AnastasiaLabel(
                text = book.title,
                style = AnastasiaLabelStyle(sizeSp = 16, weight = FontWeight.SemiBold, maxLines = 2),
            )
            Spacer(modifier = Modifier.height(3.dp))
            AnastasiaLabel(text = book.author, color = colors.muted, style = AnastasiaLabelStyle(sizeSp = 13))
            Spacer(modifier = Modifier.height(3.dp))
            AnastasiaLabel(
                text = if (percent > 0) "$formatLabel  ·  $percent%" else formatLabel,
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 11),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        AnastasiaIcon(iconRes = AnastasiaIcons.ChevronRight, sizeDp = 20, tint = colors.muted)
    }
}

@Composable
internal fun LibraryEmptySection(
    hasAnyBooks: Boolean,
    onImportClick: () -> Unit,
    onDiscoverClick: () -> Unit,
) {
    if (hasAnyBooks) {
        AnastasiaEmptyState(title = "No books found", body = "Try a different title or author.")
    } else {
        AnastasiaEmptyState(
            title = "Your library is ready",
            body = "Import an EPUB or TXT from your device, or download free public-domain books to read offline.",
        )
        AnastasiaPillButton(
            text = "Import EPUB or TXT",
            iconRes = AnastasiaIcons.FolderOpen,
            onClick = onImportClick,
        )
        Spacer(modifier = Modifier.height(10.dp))
        AnastasiaPillButton(
            text = "Find free books",
            iconRes = AnastasiaIcons.Compass,
            onClick = onDiscoverClick,
        )
    }
}

private fun bookProgressPercent(book: Book): Int {
    val total = book.chapters.size.coerceAtLeast(1)
    return ((book.currentPosition.chapterIndex.value * PERCENT_SCALE) / total).toInt().coerceIn(0, PERCENT_MAX)
}

private fun bookFormatLabel(source: BookSource): String =
    when (source) {
        is BookSource.LocalImport -> if (source.format == BookFormat.EPUB) "EPUB" else "TXT"
        is BookSource.PublicDomainCatalog -> "Gutenberg"
    }
