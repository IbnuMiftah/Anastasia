package com.anastasia.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

@Composable
fun AnastasiaLabel(
    text: String,
    sizeSp: Int = 14,
    color: Color = AnastasiaTheme.colors.ink,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    trackingSp: Float = -0.2f,
    center: Boolean = false,
    lineHeightSp: Int = 0,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = sizeSp.sp,
        fontFamily = AnastasiaFonts.Sans,
        fontWeight = weight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        letterSpacing = trackingSp.sp,
        lineHeight = if (lineHeightSp > 0) lineHeightSp.sp else (sizeSp * 1.4f).sp,
    )
}

@Composable
fun AnastasiaTitle(
    text: String,
    sizeSp: Int = 30,
    color: Color = AnastasiaTheme.colors.ink,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    center: Boolean = false,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = sizeSp.sp,
        fontFamily = AnastasiaFonts.Roman,
        letterSpacing = (-0.035f * sizeSp).sp,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
        lineHeight = (sizeSp * 1.1f).sp,
        maxLines = maxLines,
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
fun AnastasiaCircleAction(
    iconRes: Int,
    contentDesc: String,
    filled: Boolean = false,
    sizeDp: Int = 44,
    glyphDp: Int = 21,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val pressModifier = Modifier.size(sizeDp.dp).anastasiaPress(contentDesc = contentDesc, onClick = onClick)
    if (filled) {
        Box(
            modifier = pressModifier.background(colors.ink, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaIcon(iconRes = iconRes, sizeDp = glyphDp, tint = colors.canvas)
        }
    } else {
        AnastasiaFrost(modifier = pressModifier) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AnastasiaIcon(iconRes = iconRes, sizeDp = glyphDp, tint = colors.ink)
            }
        }
    }
}

@Composable
fun AnastasiaThemeAction(onToggleTheme: () -> Unit) {
    val isDark = AnastasiaTheme.colors.isDark
    AnastasiaCircleAction(
        iconRes = if (isDark) AnastasiaIcons.Sun else AnastasiaIcons.Moon,
        contentDesc = "Switch theme",
        onClick = onToggleTheme,
    )
}

@Composable
fun AnastasiaCloseButton(onDismiss: () -> Unit) {
    val colors = AnastasiaTheme.colors
    Box(
        modifier =
            Modifier
                .size(38.dp)
                .anastasiaPress(contentDesc = "Close", onClick = onDismiss)
                .background(colors.ink.copy(alpha = 0.07f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AnastasiaIcon(iconRes = AnastasiaIcons.Close, sizeDp = 18, tint = colors.ink)
    }
}

@Composable
fun AnastasiaPillButton(
    text: String,
    iconRes: Int? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .anastasiaPress(enabled = enabled, onClick = onClick)
                .background(colors.ink.copy(alpha = if (enabled) 1f else 0.45f), CircleShape),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            AnastasiaIcon(iconRes = iconRes, sizeDp = 19, tint = colors.canvas)
            Spacer(modifier = Modifier.width(9.dp))
        }
        AnastasiaLabel(text = text, sizeSp = 15, color = colors.canvas, weight = FontWeight.SemiBold)
    }
}

@Composable
fun AnastasiaSearchField(
    value: String,
    hint: String,
    onValueChange: (String) -> Unit,
    onSearch: (() -> Unit)? = null,
    onSend: (() -> Unit)? = null,
    sendEnabled: Boolean = value.isNotBlank(),
) {
    val colors = AnastasiaTheme.colors
    val focus = LocalFocusManager.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(colors.soft, CircleShape)
                .border(0.7.dp, colors.line, CircleShape)
                .padding(start = 16.dp, end = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onSend == null) {
            AnastasiaIcon(iconRes = AnastasiaIcons.Search, sizeDp = 20, tint = colors.muted)
            Spacer(modifier = Modifier.width(10.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f).semantics { contentDescription = hint },
            singleLine = true,
            cursorBrush = SolidColor(colors.ink),
            textStyle =
                TextStyle(
                    color = colors.ink,
                    fontFamily = AnastasiaFonts.Sans,
                    fontSize = 15.sp,
                    letterSpacing = (-0.2).sp,
                ),
            keyboardOptions = KeyboardOptions(imeAction = if (onSend == null) ImeAction.Search else ImeAction.Send),
            keyboardActions =
                KeyboardActions(
                    onSearch = {
                        focus.clearFocus()
                        onSearch?.invoke()
                    },
                    onSend = {
                        if (sendEnabled) {
                            onSend?.invoke()
                        }
                    },
                ),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        AnastasiaLabel(text = hint, sizeSp = 15, color = colors.muted)
                    }
                    inner()
                }
            },
        )
        SearchFieldTrailingAction(
            value = value,
            onValueChange = onValueChange,
            onSend = onSend,
            sendEnabled = sendEnabled,
        )
    }
}

@Composable
private fun SearchFieldTrailingAction(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: (() -> Unit)?,
    sendEnabled: Boolean,
) {
    val colors = AnastasiaTheme.colors
    when {
        onSend != null -> {
            Box(
                modifier =
                    Modifier
                        .size(38.dp)
                        .anastasiaPress(contentDesc = "Send question", enabled = sendEnabled, onClick = onSend)
                        .background(colors.ink.copy(alpha = if (sendEnabled) 1f else 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AnastasiaIcon(iconRes = AnastasiaIcons.ArrowUp, sizeDp = 21, tint = colors.canvas)
            }
        }
        value.isNotEmpty() -> {
            Box(
                modifier =
                    Modifier
                        .size(38.dp)
                        .anastasiaPress(contentDesc = "Clear search") { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                AnastasiaIcon(iconRes = AnastasiaIcons.Close, sizeDp = 17, tint = colors.ink)
            }
        }
    }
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
        AnastasiaTitle(text = title, sizeSp = 24, maxLines = 2, center = true)
        Spacer(modifier = Modifier.height(8.dp))
        AnastasiaLabel(text = body, sizeSp = 14, color = AnastasiaTheme.colors.muted, maxLines = 4, center = true)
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
                .aspectRatio(0.66667f)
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
                    AnastasiaTitle(text = title, sizeSp = 16, color = colors.paper, maxLines = 4, center = true)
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
                            0.025f to colors.paper.copy(alpha = 0.18f),
                            0.049f to colors.night.copy(alpha = 0.18f),
                            0.073f to Color.Transparent,
                            0.975f to Color.Transparent,
                            1f to colors.night.copy(alpha = 0.14f),
                        ),
                    )
                    .border(0.6.dp, colors.paper.copy(alpha = 0.14f), shape),
        )
    }
}

@Composable
fun AnastasiaSheetHeader(
    title: String,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnastasiaTitle(
            text = title,
            sizeSp = 28,
            modifier = Modifier.weight(1f).offset(y = 2.dp),
        )
        AnastasiaCloseButton(onDismiss = onDismiss)
    }
}

@Composable
fun AnastasiaSheetOption(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .anastasiaPress(onClick = onClick)
                .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(47.dp).background(colors.ink.copy(alpha = 0.06f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaIcon(iconRes = iconRes, sizeDp = 22, tint = colors.ink)
        }
        Spacer(modifier = Modifier.width(15.dp))
        Column(modifier = Modifier.weight(1f)) {
            AnastasiaLabel(text = title, sizeSp = 15, weight = FontWeight.SemiBold, maxLines = 2)
            Spacer(modifier = Modifier.height(3.dp))
            AnastasiaLabel(text = subtitle, sizeSp = 13, color = colors.muted, maxLines = 2)
        }
        AnastasiaIcon(iconRes = AnastasiaIcons.ChevronRight, sizeDp = 18, tint = colors.muted)
    }
}

@Composable
fun BoxScope.AnastasiaSheetOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    lightScrim: Boolean = false,
    onSheetHeightChanged: (Int) -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val scrimAlpha =
        if (lightScrim) {
            0.13f
        } else if (colors.isDark) {
            0.56f
        } else {
            0.23f
        }
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(210)), exit = fadeOut(tween(190))) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(colors.night.copy(alpha = scrimAlpha))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
        )
    }
    AnimatedVisibility(
        visible = visible,
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .then(modifier)
                .padding(start = 9.dp, end = 9.dp, bottom = 8.dp),
        enter = slideInVertically(spring(0.82f, 430f)) { it } + fadeIn(tween(160)),
        exit = slideOutVertically(tween(220, easing = AnastasiaMotion.Ease)) { it } + fadeOut(tween(185)),
    ) {
        DraggableFrostSheet(
            onDismiss = onDismiss,
            onSheetHeightChanged = onSheetHeightChanged,
            content = content,
        )
    }
}

@Composable
private fun DraggableFrostSheet(
    onDismiss: () -> Unit,
    onSheetHeightChanged: (Int) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AnastasiaTheme.colors
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(dragOffset, spring(0.84f, 550f), label = "SheetDrag")
    val dismissThreshold = with(LocalDensity.current) { 74.dp.toPx() }
    BoxWithConstraints(modifier = Modifier.widthIn(max = 550.dp).fillMaxWidth()) {
        AnastasiaFrost(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight * 0.90f)
                    .onSizeChanged { onSheetHeightChanged(it.height) }
                    .offset { IntOffset(0, animatedOffset.toInt()) }
                    .pointerInput(Unit) { detectTapGestures {} },
            radiusDp = 32,
            isSheet = true,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (dragOffset > dismissThreshold) onDismiss()
                                        dragOffset = 0f
                                    },
                                    onDragCancel = { dragOffset = 0f },
                                ) { change, delta ->
                                    change.consume()
                                    dragOffset = maxOf(0f, dragOffset + delta)
                                }
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .background(colors.ink.copy(alpha = 0.17f), CircleShape),
                    )
                }
                content()
            }
        }
    }
}
