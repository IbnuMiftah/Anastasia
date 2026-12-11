package com.anastasia.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

private object GlassMetrics {
    val BorderWidth = 1.dp
    val ButtonHorizontal = 14.dp
    val ButtonVertical = 8.dp
    val BadgeHorizontal = 10.dp
    val BadgeVertical = 4.dp
}

@Composable
fun AnastasiaBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val gradient =
        Brush.verticalGradient(
            colors = listOf(colors.backdropGlowTop, colors.canvas, colors.backdropGlowBottom),
        )
    Box(
        modifier = modifier.fillMaxSize().background(brush = gradient).safeDrawingPadding(),
        content = content,
    )
}

@Composable
fun AnastasiaGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val shape = RoundedCornerShape(AnastasiaRadii.Card)
    val sheen = Brush.verticalGradient(listOf(colors.glassSheenTop, colors.glassSheenBottom))
    val borderBrush = Brush.verticalGradient(listOf(colors.borderLuminous, colors.borderHairline))

    Column(
        modifier =
            modifier
                .clip(shape)
                .background(colors.glassFill)
                .background(sheen)
                .border(width = GlassMetrics.BorderWidth, brush = borderBrush, shape = shape)
                .padding(AnastasiaSpacing.Screen),
        content = content,
    )
}

@Composable
fun AnastasiaGlassBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val shape = RoundedCornerShape(AnastasiaRadii.Card)
    val sheen = Brush.verticalGradient(listOf(colors.glassSheenTop, colors.glassSheenBottom))
    val borderBrush = Brush.verticalGradient(listOf(colors.borderLuminous, colors.borderHairline))

    Box(
        modifier =
            modifier
                .clip(shape)
                .background(colors.glassSheetFill)
                .background(sheen)
                .border(width = GlassMetrics.BorderWidth, brush = borderBrush, shape = shape)
                .padding(horizontal = AnastasiaSpacing.Medium, vertical = AnastasiaSpacing.Small),
        content = content,
    )
}

@Composable
fun AnastasiaGlassSheet(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val shape = RoundedCornerShape(AnastasiaRadii.Sheet)
    val sheen = Brush.verticalGradient(listOf(colors.glassSheenTop, colors.glassSheenBottom))
    val borderBrush = Brush.verticalGradient(listOf(colors.borderLuminous, colors.borderHairline))

    Column(
        modifier =
            modifier
                .clip(shape)
                .background(colors.glassSheetFill)
                .background(sheen)
                .border(width = GlassMetrics.BorderWidth, brush = borderBrush, shape = shape)
                .padding(AnastasiaSpacing.Large),
        content = content,
    )
}

@Composable
fun AnastasiaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AnastasiaTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(AnastasiaRadii.Button),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.primaryFill,
                contentColor = colors.primaryOnFill,
            ),
        contentPadding =
            PaddingValues(
                horizontal = GlassMetrics.ButtonHorizontal,
                vertical = GlassMetrics.ButtonVertical,
            ),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun AnastasiaGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AnastasiaTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(AnastasiaRadii.Button),
        border = BorderStroke(GlassMetrics.BorderWidth, colors.borderHairline),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = colors.glassFill,
                contentColor = colors.textPrimary,
            ),
        contentPadding =
            PaddingValues(
                horizontal = GlassMetrics.ButtonHorizontal,
                vertical = GlassMetrics.ButtonVertical,
            ),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun AnastasiaPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val colors = AnastasiaTheme.colors
    val shape = RoundedCornerShape(AnastasiaRadii.Pill)
    val fill = if (active) colors.primaryFill else colors.badgeFill
    val contentColor = if (active) colors.primaryOnFill else colors.badgeText

    Box(
        modifier =
            modifier
                .clip(shape)
                .background(fill)
                .border(GlassMetrics.BorderWidth, colors.borderHairline, shape)
                .padding(horizontal = GlassMetrics.BadgeHorizontal, vertical = GlassMetrics.BadgeVertical),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = contentColor)
    }
}

@Composable
fun AnastasiaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = AnastasiaTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(text = placeholder, color = colors.textMuted) },
        singleLine = true,
        shape = RoundedCornerShape(AnastasiaRadii.Input),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.glassFill,
                unfocusedContainerColor = colors.glassFill,
                focusedBorderColor = colors.textPrimary,
                unfocusedBorderColor = colors.borderHairline,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
            ),
        modifier = modifier,
    )
}

@Composable
fun ThemeToggleButton(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnastasiaGhostButton(
        text = if (isDark) "Light" else "Dark",
        onClick = onToggle,
        modifier = modifier,
    )
}
