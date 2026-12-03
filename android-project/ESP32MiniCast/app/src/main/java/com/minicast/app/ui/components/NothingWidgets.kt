package com.minicast.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.MonoFontFamily
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens
import kotlin.math.abs

@Composable
fun NothingWidgetCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalNothingPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(NothingTokens.CardRadius),
        color = palette.surface,
        border = BorderStroke(NothingTokens.BorderWidth, borderColor ?: palette.border),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun NothingMicroLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null
) {
    val palette = LocalNothingPalette.current
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = color ?: palette.textMuted,
        fontFamily = MonoFontFamily,
        fontSize = 11.sp,
        letterSpacing = 1.8.sp,
        maxLines = 1
    )
}

/**
 * 5x5 dot-matrix status grid (lit when connected, dim when disconnected, single Nothing Red status dot).
 */
@Composable
fun DotGrid5x5(
    isConnected: Boolean,
    isConnecting: Boolean = false,
    hasError: Boolean = false,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalNothingPalette.current
    val transition = rememberInfiniteTransition(label = "dotLoader")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    Canvas(modifier = modifier.size(size)) {
        val step = this.size.minDimension / 5f
        val radius = step * 0.28f
        for (row in 0 until 5) {
            for (col in 0 until 5) {
                val center = Offset(col * step + step / 2f, row * step + step / 2f)
                val isCornerAccent = row == 0 && col == 4
                val color = when {
                    isConnecting -> {
                        val diag = (row + col).toFloat()
                        val dist = abs(diag - sweep)
                        if (dist < 1.1f) NothingRed else if (dist < 2.2f) palette.dotLit else palette.dotDim
                    }
                    hasError && isCornerAccent -> NothingRed
                    isConnected && isCornerAccent -> NothingRed
                    isConnected -> palette.dotLit
                    else -> palette.dotDim
                }
                drawCircle(color = color, radius = radius, center = center)
            }
        }
    }
}

/**
 * Compact 5x5 animated dot-matrix loader / empty-state indicator.
 */
@Composable
fun DotGridLoader(
    active: Boolean,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    DotGrid5x5(
        isConnected = false,
        isConnecting = active,
        hasError = false,
        size = size,
        modifier = modifier
    )
}

/**
 * Thin monochrome line-art icons for the 8 existing robotic eye expressions.
 */
@Composable
fun ExpressionLineIcon(
    expression: EyeExpression,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(30.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val lx = w * 0.30f
        val rx = w * 0.70f
        val cy = h * 0.50f
        val eyeR = w * 0.13f

        when (expression) {
            EyeExpression.NEUTRAL -> {
                listOf(lx, rx).forEach { cx ->
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cx - eyeR, cy - eyeR),
                        size = Size(eyeR * 2f, eyeR * 2f),
                        cornerRadius = CornerRadius(eyeR * 0.6f, eyeR * 0.6f),
                        style = stroke
                    )
                    drawCircle(color, radius = eyeR * 0.35f, center = Offset(cx, cy))
                }
            }
            EyeExpression.HAPPY -> {
                listOf(lx, rx).forEach { cx ->
                    val p = Path().apply {
                        moveTo(cx - eyeR, cy + eyeR * 0.35f)
                        quadraticTo(cx, cy - eyeR * 0.9f, cx + eyeR, cy + eyeR * 0.35f)
                    }
                    drawPath(p, color, style = stroke)
                }
            }
            EyeExpression.EXCITED -> {
                listOf(lx, rx).forEach { cx ->
                    drawCircle(color, radius = eyeR * 1.15f, center = Offset(cx, cy), style = stroke)
                    drawCircle(color, radius = eyeR * 0.52f, center = Offset(cx, cy))
                }
            }
            EyeExpression.CURIOUS -> {
                drawCircle(color, radius = eyeR * 0.9f, center = Offset(lx, cy), style = stroke)
                drawCircle(color, radius = eyeR * 0.35f, center = Offset(lx + eyeR * 0.25f, cy - eyeR * 0.15f))
                drawCircle(color, radius = eyeR * 1.2f, center = Offset(rx, cy - 1.dp.toPx()), style = stroke)
                drawCircle(color, radius = eyeR * 0.42f, center = Offset(rx + eyeR * 0.25f, cy - eyeR * 0.2f))
            }
            EyeExpression.SLEEPY -> {
                listOf(lx, rx).forEach { cx ->
                    val p = Path().apply {
                        moveTo(cx - eyeR, cy - eyeR * 0.15f)
                        quadraticTo(cx, cy + eyeR * 0.65f, cx + eyeR, cy - eyeR * 0.15f)
                    }
                    drawPath(p, color, style = stroke)
                }
            }
            EyeExpression.SURPRISED -> {
                listOf(lx, rx).forEach { cx ->
                    drawCircle(color, radius = eyeR * 1.2f, center = Offset(cx, cy), style = stroke)
                    drawCircle(color, radius = eyeR * 0.28f, center = Offset(cx, cy))
                }
            }
            EyeExpression.SAD -> {
                drawLine(color, Offset(lx - eyeR, cy + eyeR * 0.45f), Offset(lx + eyeR, cy - eyeR * 0.35f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(rx - eyeR, cy - eyeR * 0.35f), Offset(rx + eyeR, cy + eyeR * 0.45f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(color, radius = eyeR * 0.34f, center = Offset(lx, cy + eyeR * 0.45f))
                drawCircle(color, radius = eyeR * 0.34f, center = Offset(rx, cy + eyeR * 0.45f))
            }
            EyeExpression.ANGRY -> {
                drawLine(color, Offset(lx - eyeR, cy - eyeR * 0.45f), Offset(lx + eyeR, cy + eyeR * 0.35f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(rx - eyeR, cy + eyeR * 0.35f), Offset(rx + eyeR, cy - eyeR * 0.45f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(color, radius = eyeR * 0.34f, center = Offset(lx, cy + eyeR * 0.45f))
                drawCircle(color, radius = eyeR * 0.34f, center = Offset(rx, cy + eyeR * 0.45f))
            }
        }
    }
}
