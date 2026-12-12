package com.anastasia.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private const val MARK_VIEWPORT_WIDTH = 214f
private const val MARK_VIEWPORT_HEIGHT = 166f

private const val MARK_PATH_DATA =
    "M0 166 L64 2 L78 9 L81 1 Q98 6 107 23 Q116 6 133 1 L136 9 L150 2 L214 166 " +
        "Q184 156 160 165 Q155 167 153 161 L133 111 L81 111 L61 161 Q59 167 54 165 " +
        "Q30 156 0 166 Z M84 102 L107 42 L130 102 Z M14 153 L69 13 L76 16 L25 145 " +
        "Q38 146 48 154 Q30 150 14 153 Z M30 142 L84 6 Q97 12 103 26 L54 153 " +
        "Q45 145 30 142 Z M200 153 L145 13 L138 16 L189 145 Q176 146 166 154 " +
        "Q184 150 200 153 Z M184 142 L130 6 Q117 12 111 26 L160 153 Q169 145 184 142 Z"

val AnastasiaMarkPath: Path =
    PathParser().parsePathString(MARK_PATH_DATA).toPath().apply {
        fillType = PathFillType.EvenOdd
    }

@Composable
fun AnastasiaMark(
    widthDp: Int,
    color: Color = AnastasiaTheme.colors.ink,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.width(widthDp.dp).aspectRatio(MARK_VIEWPORT_WIDTH / MARK_VIEWPORT_HEIGHT)) {
        scale(size.width / MARK_VIEWPORT_WIDTH, pivot = Offset.Zero) {
            drawPath(AnastasiaMarkPath, color)
        }
    }
}
