package com.anastasia.core.ui

import android.annotation.TargetApi
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

private const val LENS_AGSL_SHADER =
    """
uniform shader source;
uniform float2 bounds;
uniform float r;
uniform float bevel;
half4 main(float2 p) {
    float2 a = p - bounds * 0.5;
    float2 q = abs(a) - bounds * 0.5 + r;
    float2 edge = max(q, float2(0.0));
    float dist = length(edge) + min(max(q.x, q.y), 0.0) - r;
    float m = smoothstep(-bevel, 0.0, dist);
    float2 n = sign(a) * (edge + 0.001) / (length(edge + 0.001));
    return source.eval(p - n * m * m * bevel * 0.53);
}
"""

class AnastasiaHaptics(private val view: View) {
    fun tick() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun longPress() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    fun confirm() {
        val constant =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
        view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberAnastasiaHaptics(): AnastasiaHaptics {
    val view = LocalView.current
    return remember(view) { AnastasiaHaptics(view) }
}

fun Modifier.anastasiaPress(
    contentDesc: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier =
    composed {
        val source = remember { MutableInteractionSource() }
        val held by source.collectIsPressedAsState()
        val squeeze by
            animateFloatAsState(
                targetValue = if (held) 0.945f else 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
                label = "Press",
            )
        val view = LocalView.current
        this
            .graphicsLayer {
                scaleX = squeeze
                scaleY = squeeze
            }
            .semantics {
                if (contentDesc != null) {
                    contentDescription = contentDesc
                }
            }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
    }

@TargetApi(Build.VERSION_CODES.S)
private fun buildRefractionEffect(
    widthPx: Float,
    heightPx: Float,
    radiusPx: Float,
    density: Float,
): RenderEffect {
    val blur =
        android.graphics.RenderEffect.createBlurEffect(
            11f * density,
            11f * density,
            android.graphics.Shader.TileMode.CLAMP,
        )
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return blur.asComposeRenderEffect()
    }
    return runCatching {
        val shader = android.graphics.RuntimeShader(LENS_AGSL_SHADER)
        shader.setFloatUniform("bounds", widthPx, heightPx)
        shader.setFloatUniform("r", radiusPx)
        shader.setFloatUniform("bevel", 12f * density)
        val bend = android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "source")
        android.graphics.RenderEffect.createChainEffect(bend, blur).asComposeRenderEffect()
    }.getOrElse { blur.asComposeRenderEffect() }
}

@Composable
fun AnastasiaFrost(
    modifier: Modifier = Modifier,
    radiusDp: Int = 100,
    isSheet: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val page = LocalGlassBackdrop.current
    val live = page != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !LocalStillPreview.current
    val shape = RoundedCornerShape(radiusDp.dp)
    var pos by remember { mutableStateOf(Offset.Zero) }
    val shade =
        if (!live) {
            0.994f
        } else if (isSheet) {
            0.915f
        } else {
            0.73f
        }
    val edge =
        Brush.linearGradient(
            listOf(
                colors.paper.copy(alpha = if (colors.isDark) 0.46f else 1f),
                if (colors.isDark) colors.paper.copy(alpha = 0.11f) else colors.night.copy(alpha = 0.14f),
                colors.paper.copy(alpha = if (colors.isDark) 0.28f else 0.92f),
            ),
        )
    Box(
        modifier =
            modifier
                .onGloballyPositioned { pos = it.positionInRoot() }
                .shadow(
                    elevation = if (isSheet) 22.dp else 11.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = colors.night.copy(alpha = 0.32f),
                    spotColor = colors.night.copy(alpha = 0.30f),
                )
                .clip(shape),
    ) {
        if (live && page != null) {
            RefractiveGlassBackdrop(page = page, pos = pos, radiusDp = radiusDp)
        }
        GlassSurfaceWash(wash = colors.glassWash, shade = shade, isDark = colors.isDark)
        content()
        Box(modifier = Modifier.matchParentSize().border(1.dp, edge, shape))
    }
}

@Composable
private fun BoxScope.RefractiveGlassBackdrop(
    page: GraphicsLayer,
    pos: Offset,
    radiusDp: Int,
) {
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current.density
    val effect =
        remember(bounds, density, radiusDp) {
            if (bounds.width > 0 && bounds.height > 0) {
                buildRefractionEffect(
                    widthPx = bounds.width.toFloat(),
                    heightPx = bounds.height.toFloat(),
                    radiusPx = minOf(radiusDp * density, bounds.height / 2f),
                    density = density,
                )
            } else {
                null
            }
        }
    Box(
        modifier =
            Modifier
                .matchParentSize()
                .onSizeChanged { bounds = it }
                .graphicsLayer {
                    renderEffect = effect
                    clip = true
                }
                .drawBehind {
                    translate(-pos.x, -pos.y) {
                        drawLayer(page)
                    }
                },
    )
}

@Composable
private fun BoxScope.GlassSurfaceWash(
    wash: Color,
    shade: Float,
    isDark: Boolean,
) {
    val colors = AnastasiaTheme.colors
    Box(
        modifier =
            Modifier
                .matchParentSize()
                .background(wash.copy(alpha = shade))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.paper.copy(alpha = if (isDark) 0.055f else 0.55f),
                            Color.Transparent,
                            if (isDark) colors.night.copy(alpha = 0.06f) else colors.paper.copy(alpha = 0.14f),
                        ),
                    ),
                ),
    )
}
