package com.anastasia.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val DISABLED_ALPHA = 0.45f
private const val INPUT_LETTER_SPACING_SP = -0.2f

@Composable
fun AnastasiaCircleAction(
    iconRes: Int,
    contentDesc: String,
    filled: Boolean = false,
    glyphDp: Int = 21,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val pressModifier = Modifier.size(44.dp).anastasiaPress(contentDesc = contentDesc, onClick = onClick)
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
                .background(colors.ink.copy(alpha = if (enabled) 1f else DISABLED_ALPHA), CircleShape),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            AnastasiaIcon(iconRes = iconRes, sizeDp = 19, tint = colors.canvas)
            Spacer(modifier = Modifier.width(9.dp))
        }
        AnastasiaLabel(
            text = text,
            color = colors.canvas,
            style = AnastasiaLabelStyle(sizeSp = 15, weight = FontWeight.SemiBold),
        )
    }
}

@Composable
fun AnastasiaSearchField(
    value: String,
    hint: String,
    onValueChange: (String) -> Unit,
    action: SearchFieldAction = SearchFieldAction.Search(),
) {
    val colors = AnastasiaTheme.colors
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
        if (action is SearchFieldAction.Search) {
            AnastasiaIcon(iconRes = AnastasiaIcons.Search, sizeDp = 20, tint = colors.muted)
            Spacer(modifier = Modifier.width(10.dp))
        }
        SearchFieldTextInput(value = value, hint = hint, onValueChange = onValueChange, action = action)
        SearchFieldTrailingAction(value = value, onValueChange = onValueChange, action = action)
    }
}

@Composable
private fun RowScope.SearchFieldTextInput(
    value: String,
    hint: String,
    onValueChange: (String) -> Unit,
    action: SearchFieldAction,
) {
    val colors = AnastasiaTheme.colors
    val focus = LocalFocusManager.current
    val imeAction = if (action is SearchFieldAction.Send) ImeAction.Send else ImeAction.Search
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
                letterSpacing = INPUT_LETTER_SPACING_SP.sp,
            ),
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions =
            KeyboardActions(
                onSearch = {
                    focus.clearFocus()
                    (action as? SearchFieldAction.Search)?.onSubmit?.invoke()
                },
                onSend = {
                    val send = action as? SearchFieldAction.Send
                    if (send != null && send.enabled) {
                        send.onSend()
                    }
                },
            ),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    AnastasiaLabel(text = hint, color = colors.muted, style = AnastasiaLabelStyle(sizeSp = 15))
                }
                inner()
            }
        },
    )
}

@Composable
private fun SearchFieldTrailingAction(
    value: String,
    onValueChange: (String) -> Unit,
    action: SearchFieldAction,
) {
    val colors = AnastasiaTheme.colors
    when {
        action is SearchFieldAction.Send -> {
            Box(
                modifier =
                    Modifier
                        .size(38.dp)
                        .anastasiaPress(
                            contentDesc = "Send question",
                            enabled = action.enabled,
                            onClick = action.onSend,
                        )
                        .background(colors.ink.copy(alpha = if (action.enabled) 1f else DISABLED_ALPHA), CircleShape),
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
