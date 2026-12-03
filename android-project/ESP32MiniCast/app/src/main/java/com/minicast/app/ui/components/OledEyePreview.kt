package com.minicast.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.minicast.app.bluetooth.FaceMood
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens

/**
 * Monochrome OLED Robot Face Preview (pure black canvas + crisp white line eyes & animated talk mouth).
 */
@Composable
fun OledEyePreview(
    face: FaceMood,
    gazeX: Float = 0f,
    isSleeping: Boolean = false,
    isTalking: Boolean = false,
    blinkTrigger: Int = 0,
    animationSpeed: Int = 6,
    modifier: Modifier = Modifier
) {
    val palette = LocalNothingPalette.current
    val speedFactor = (11 - animationSpeed.coerceIn(1, 10)) / 5f
    val animDuration = (170 * speedFactor).toInt().coerceIn(140, 240)

    val topLidTarget = when {
        isSleeping -> 0.94f
        face == FaceMood.SLEEPY -> 0.62f
        face == FaceMood.SAD || face == FaceMood.ANGRY -> 0.22f
        else -> 0.0f
    }
    val bottomLidTarget = when {
        isSleeping -> 0.10f
        face == FaceMood.HAPPY -> 0.44f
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

    val talkTransition = rememberInfiniteTransition(label = "talkMouth")
    val talkPulse by talkTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 170, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "talkPulse"
    )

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
            val cy = size.height * 0.42f
            val eyeW = size.width * 0.22f
            val eyeH = size.height * 0.52f * (if (face == FaceMood.SURPRISED) 1.16f else 1.0f)
            val gazeShiftX = animGaze * size.width * 0.055f

            val effTop = (topLid + blinkAnim.value * (1f - topLid)).coerceIn(0f, 1f)
            val effBot = (bottomLid + blinkAnim.value * 0.15f).coerceIn(0f, 1f)

            listOf(size.width * 0.30f + gazeShiftX, size.width * 0.70f + gazeShiftX).forEachIndexed { idx, cx ->
                val isRight = idx == 1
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
                } else if (face == FaceMood.LOVE && !isSleeping) {
                    val s = eyeH * 0.44f
                    val heart = Path().apply {
                        moveTo(cx, cy + s * 0.85f)
                        cubicTo(cx - s * 1.45f, cy + s * 0.1f, cx - s * 1.15f, cy - s * 1.0f, cx, cy - s * 0.35f)
                        cubicTo(cx + s * 1.15f, cy - s * 1.0f, cx + s * 1.45f, cy + s * 0.1f, cx, cy + s * 0.85f)
                    }
                    drawPath(heart, lineWhite, style = stroke)
                } else {
                    drawRoundRect(
                        color = lineWhite,
                        topLeft = Offset(x0, y0),
                        size = Size(eyeW, eyeH),
                        cornerRadius = CornerRadius(eyeH * 0.42f, eyeH * 0.42f),
                        style = stroke
                    )
                    val px = cx + animGaze * eyeW * 0.24f
                    val pRadius = if (face == FaceMood.SURPRISED) eyeH * 0.11f else eyeH * 0.18f
                    drawCircle(color = lineWhite, radius = pRadius, center = Offset(px, cy))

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
                    if (face == FaceMood.ANGRY) {
                        val startY = if (isRight) browY + eyeH * 0.24f else browY - eyeH * 0.08f
                        val endY = if (isRight) browY - eyeH * 0.08f else browY + eyeH * 0.24f
                        drawLine(lineWhite, Offset(x0 - 2f, startY), Offset(x0 + eyeW + 2f, endY), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    } else if (face == FaceMood.SAD) {
                        val startY = if (isRight) browY - eyeH * 0.08f else browY + eyeH * 0.24f
                        val endY = if (isRight) browY + eyeH * 0.24f else browY - eyeH * 0.08f
                        drawLine(lineWhite, Offset(x0 - 2f, startY), Offset(x0 + eyeW + 2f, endY), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    }
                }
            }

            // Animated robot mouth at bottom center when TALK is active
            val mouthY = size.height * 0.84f
            val mouthW = size.width * 0.24f
            if (isTalking && !isSleeping) {
                val mh = (4.dp.toPx() + 10.dp.toPx() * talkPulse)
                drawRoundRect(
                    color = NothingRed,
                    topLeft = Offset(size.width / 2f - mouthW / 2f, mouthY - mh / 2f),
                    size = Size(mouthW, mh),
                    cornerRadius = CornerRadius(mh / 2f, mh / 2f),
                    style = Stroke(width = 2.dp.toPx())
                )
            } else {
                drawLine(
                    color = Color(0xFF3A3A3C),
                    start = Offset(size.width / 2f - mouthW * 0.45f, mouthY),
                    end = Offset(size.width / 2f + mouthW * 0.45f, mouthY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Single status dot top-right inside OLED bezel
            drawCircle(
                color = if (isTalking) NothingRed else if (isSleeping) Color(0xFF3A3A3C) else Color.White,
                radius = 3.dp.toPx(),
                center = Offset(size.width - 8.dp.toPx(), 8.dp.toPx())
            )
        }
    }
}
