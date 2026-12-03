package com.minicast.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens

/**
 * Monochrome SSD1306 128x64 Robotic Twin-Eye Preview (pure black canvas + crisp white line eyes).
 * Preserves all 8 existing expressions, gaze direction, blink, wake, sleep, and Curious iris ring.
 */
@Composable
fun OledEyePreview(
    expression: EyeExpression,
    gazeX: Float = 0f,
    isSleeping: Boolean = false,
    blinkTrigger: Int = 0,
    animationSpeed: Int = 6,
    modifier: Modifier = Modifier
) {
    val palette = LocalNothingPalette.current
    val speedFactor = (11 - animationSpeed.coerceIn(1, 10)) / 5f
    val animDuration = (170 * speedFactor).toInt().coerceIn(140, 240)

    val topLidTarget = when {
        isSleeping -> 0.94f
        expression == EyeExpression.SLEEPY -> 0.60f
        expression == EyeExpression.SAD || expression == EyeExpression.ANGRY -> 0.22f
        expression == EyeExpression.CURIOUS -> 0.08f
        else -> 0.0f
    }
    val bottomLidTarget = when {
        isSleeping -> 0.10f
        expression == EyeExpression.HAPPY -> 0.44f
        expression == EyeExpression.EXCITED -> 0.22f
        else -> 0.0f
    }

    val topLid by animateFloatAsState(topLidTarget, tween(animDuration), label = "topLid")
    val bottomLid by animateFloatAsState(bottomLidTarget, tween(animDuration), label = "bottomLid")
    val animGaze by animateFloatAsState(gazeX.coerceIn(-1f, 1f), tween(animDuration), label = "gaze")

    val blinkAnim = remember { Animatable(0f) }
    LaunchedEffect(blinkTrigger) {
        if (blinkTrigger > 0) {
            blinkAnim.snapTo(0f)
            blinkAnim.animateTo(1f, tween(85))
            blinkAnim.animateTo(0f, tween(95))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2.2f)
            .clip(RoundedCornerShape(NothingTokens.CardRadius))
            .background(Color.Black)
            .border(NothingTokens.BorderWidth, palette.border, RoundedCornerShape(NothingTokens.CardRadius))
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineWhite = Color.White
            val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            val cy = size.height * 0.50f
            val baseEyeW = size.width * 0.23f
            val baseEyeH = size.height * 0.62f * when (expression) {
                EyeExpression.SURPRISED -> 1.18f
                EyeExpression.EXCITED -> 1.10f
                else -> 1.0f
            }
            val gazeShiftX = animGaze * size.width * 0.055f

            val effTop = (topLid + blinkAnim.value * (1f - topLid)).coerceIn(0f, 1f)
            val effBot = (bottomLid + blinkAnim.value * 0.15f).coerceIn(0f, 1f)

            listOf(size.width * 0.30f + gazeShiftX, size.width * 0.70f + gazeShiftX).forEachIndexed { idx, cx ->
                val isRight = idx == 1
                val scale = if (isRight && expression == EyeExpression.CURIOUS) 1.14f else 1.0f
                val eyeW = baseEyeW * scale
                val eyeH = baseEyeH * scale
                val x0 = cx - eyeW / 2f
                val y0 = cy - eyeH / 2f

                if (effTop + effBot >= 0.90f) {
                    drawLine(
                        color = lineWhite,
                        start = Offset(x0, cy),
                        end = Offset(x0 + eyeW, cy),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                } else {
                    drawRoundRect(
                        color = lineWhite,
                        topLeft = Offset(x0, y0),
                        size = Size(eyeW, eyeH),
                        cornerRadius = CornerRadius(eyeH * 0.36f, eyeH * 0.36f),
                        style = stroke
                    )
                    val px = cx + animGaze * eyeW * 0.22f
                    val py = cy + if (expression == EyeExpression.CURIOUS) -eyeH * 0.08f else 0f
                    val pRadius = when (expression) {
                        EyeExpression.SURPRISED -> eyeH * 0.11f
                        EyeExpression.EXCITED -> eyeH * 0.22f
                        else -> eyeH * 0.17f
                    }
                    if (expression == EyeExpression.CURIOUS) {
                        drawCircle(
                            color = lineWhite,
                            radius = pRadius + 4.dp.toPx(),
                            center = Offset(px, py),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                    drawCircle(color = lineWhite, radius = pRadius, center = Offset(px, py))

                    if (effTop > 0.01f) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(x0 - 4f, y0 - 4f),
                            size = Size(eyeW + 8f, eyeH * effTop + 4f)
                        )
                    }
                    if (effBot > 0.01f) {
                        val bh = eyeH * effBot
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(x0 - 4f, y0 + eyeH - bh),
                            size = Size(eyeW + 8f, bh + 4f)
                        )
                    }

                    val browY = y0 + eyeH * effTop
                    if (expression == EyeExpression.ANGRY) {
                        val startY = if (isRight) browY + eyeH * 0.24f else browY - eyeH * 0.08f
                        val endY = if (isRight) browY - eyeH * 0.08f else browY + eyeH * 0.24f
                        drawLine(lineWhite, Offset(x0 - 2f, startY), Offset(x0 + eyeW + 2f, endY), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    } else if (expression == EyeExpression.SAD) {
                        val startY = if (isRight) browY - eyeH * 0.08f else browY + eyeH * 0.24f
                        val endY = if (isRight) browY + eyeH * 0.24f else browY - eyeH * 0.08f
                        drawLine(lineWhite, Offset(x0 - 2f, startY), Offset(x0 + eyeW + 2f, endY), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    }
                }
            }

            // Single status dot top-right inside OLED bezel
            drawCircle(
                color = if (isSleeping) NothingRed else Color.White,
                radius = 3.dp.toPx(),
                center = Offset(size.width - 8.dp.toPx(), 8.dp.toPx())
            )
        }
    }
}
