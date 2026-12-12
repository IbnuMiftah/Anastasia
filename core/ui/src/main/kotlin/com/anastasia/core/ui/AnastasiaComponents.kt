package com.anastasia.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

private const val DEFAULT_TRACKING_SP = -0.2f
private const val DEFAULT_LINE_HEIGHT_MULT = 1.4f
private const val TITLE_TRACKING_FACTOR = -0.035f
private const val TITLE_LINE_HEIGHT_MULT = 1.1f
private const val JACKET_ASPECT_RATIO = 0.66667f
private const val SPINE_STOP_HIGHLIGHT = 0.025f
private const val SPINE_STOP_CREASE = 0.049f
private const val SPINE_STOP_CLEAR = 0.073f
private const val EDGE_STOP_CLEAR = 0.975f

@Immutable
sealed interface SearchFieldAction {
    data class Search(val onSubmit: () -> Unit = {}) : SearchFieldAction

    data class Send(
        val enabled: Boolean,
        val onSend: () -> Unit,
    ) : SearchFieldAction
}

data class AnastasiaLabelStyle(
    val sizeSp: Int = 14,
    val weight: FontWeight = FontWeight.Normal,
    val maxLines: Int = 1,
    val trackingSp: Float = DEFAULT_TRACKING_SP,
    val center: Boolean = false,
    val lineHeightSp: Int = 0,
)

@Immutable
private data class TitleSpec(
    val sizeSp: Int,
    val maxLines: Int,
    val center: Boolean,
)

@Composable
fun AnastasiaLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AnastasiaTheme.colors.ink,
    style: AnastasiaLabelStyle = AnastasiaLabelStyle(),
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = style.sizeSp.sp,
        fontFamily = AnastasiaFonts.Sans,
        fontWeight = style.weight,
        maxLines = style.maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (style.center) TextAlign.Center else TextAlign.Start,
        letterSpacing = style.trackingSp.sp,
        lineHeight =
            if (style.lineHeightSp > 0) {
                style.lineHeightSp.sp
            } else {
                (style.sizeSp * DEFAULT_LINE_HEIGHT_MULT).sp
            },
    )
}

@Composable
fun AnastasiaTitle(
    text: String,
    sizeSp: Int = 30,
    color: Color = AnastasiaTheme.colors.ink,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    AnastasiaStyledTitle(
        text = text,
        color = color,
        modifier = modifier,
        spec = TitleSpec(sizeSp = sizeSp, maxLines = maxLines, center = false),
    )
}

@Composable
fun AnastasiaCenteredTitle(
    text: String,
    sizeSp: Int = 30,
    color: Color = AnastasiaTheme.colors.ink,
    maxLines: Int = 2,
) {
    AnastasiaStyledTitle(
        text = text,
        color = color,
        modifier = Modifier,
        spec = TitleSpec(sizeSp = sizeSp, maxLines = maxLines, center = true),
    )
}

@Composable
private fun AnastasiaStyledTitle(
    text: String,
    color: Color,
    modifier: Modifier,
    spec: TitleSpec,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = spec.sizeSp.sp,
        fontFamily = AnastasiaFonts.Roman,
        letterSpacing = (TITLE_TRACKING_FACTOR * spec.sizeSp).sp,
        textAlign = if (spec.center) TextAlign.Center else TextAlign.Start,
        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
        lineHeight = (spec.sizeSp * TITLE_LINE_HEIGHT_MULT).sp,
        maxLines = spec.maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun AnastasiaIcon(
    iconRes: Int,
    sizeDp: Int = 22,
    tint: Color = AnastasiaTheme.colors.ink,
    contentDesc: String? = null,
) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = contentDesc,
        modifier = Modifier.size(sizeDp.dp),
        tint = tint,
    )
}

@Composable
fun AnastasiaDivider(thicknessDp: Float = 0.7f) {
    HorizontalDivider(thickness = thicknessDp.dp, color = AnastasiaTheme.colors.line)
}

@Composable
fun AnastasiaEmptyState(
    title: String,
    body: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnastasiaCenteredTitle(text = title, sizeSp = 24, maxLines = 2)
        Spacer(modifier = Modifier.height(8.dp))
        AnastasiaLabel(
            text = body,
            color = AnastasiaTheme.colors.muted,
            style = AnastasiaLabelStyle(sizeSp = 14, maxLines = 4, center = true),
        )
    }
}

@Composable
fun AnastasiaBookJacket(
    bookKey: String,
    title: String,
    modifier: Modifier = Modifier,
    small: Boolean = false,
) {
    val colors = AnastasiaTheme.colors
    val shape = RoundedCornerShape(if (small) AnastasiaRadii.JacketSmall else AnastasiaRadii.Jacket)
    val palette = colors.jacketPalette
    val base = palette[abs(bookKey.hashCode()) % palette.size]
    Box(
        modifier =
            modifier
                .aspectRatio(JACKET_ASPECT_RATIO)
                .shadow(if (small) 3.dp else 7.dp, shape, spotColor = colors.night.copy(alpha = 0.36f))
                .clip(shape)
                .background(base),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(if (small) 5.dp else 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (small) {
                AnastasiaMark(widthDp = 19, color = colors.paper)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnastasiaMark(widthDp = 18, color = colors.paper)
                    Spacer(modifier = Modifier.height(9.dp))
                    AnastasiaCenteredTitle(text = title, sizeSp = 16, color = colors.paper, maxLines = 4)
                }
            }
        }
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to colors.night.copy(alpha = 0.25f),
                            SPINE_STOP_HIGHLIGHT to colors.paper.copy(alpha = 0.18f),
                            SPINE_STOP_CREASE to colors.night.copy(alpha = 0.18f),
                            SPINE_STOP_CLEAR to Color.Transparent,
                            EDGE_STOP_CLEAR to Color.Transparent,
                            1f to colors.night.copy(alpha = 0.14f),
                        ),
                    )
                    .border(0.6.dp, colors.paper.copy(alpha = 0.14f), shape),
        )
    }
}
