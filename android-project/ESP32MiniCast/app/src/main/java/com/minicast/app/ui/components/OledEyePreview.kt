package com.minicast.app.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.eye.ExpressionManager
import com.minicast.app.ui.theme.GraphiteBorder

@Composable
fun OledEyePreview(
    expression: EyeExpression,
    gazeX: Float = 0f,
    isSleeping: Boolean = false,
    blinkTrigger: Int = 0,
    wakeTrigger: Int = 0,
    animationSpeed: Int = 6,
    modifier: Modifier = Modifier
) {
    val speedFactor = (11 - animationSpeed.coerceIn(1, 10)) / 5f
    val animDuration = (220 * speedFactor).toInt().coerceIn(90, 420)

    val topLidTarget = when {
        isSleeping -> 0.94f
        expression == EyeExpression.SLEEPY -> 0.56f
        expression == EyeExpression.SAD -> 0.20f
        expression == EyeExpression.ANGRY -> 0.22f
        expression == EyeExpression.CURIOUS -> 0.08f
        else -> 0.04f
    }
    val bottomLidTarget = when {
        isSleeping -> 0.14f
        expression == EyeExpression.HAPPY -> 0.44f
        expression == EyeExpression.EXCITED -> 0.24f
        else -> 0.02f
    }
    val heightScaleTarget = when (expression) {
        EyeExpression.SURPRISED -> 1.18f
        EyeExpression.EXCITED -> 1.08f
        EyeExpression.SLEEPY -> 0.80f
        else -> 1.0f
    }
    val rightEyeScaleTarget = if (expression == EyeExpression.CURIOUS && !isSleeping) 1.16f else 1.0f
    val defaultGazeOffset = when (expression) {
        EyeExpression.CURIOUS -> 0.35f
        EyeExpression.SAD -> -0.15f
        else -> 0f
    }

    val topLid by animateFloatAsState(topLidTarget, tween(animDuration), label = "topLid")
    val bottomLid by animateFloatAsState(bottomLidTarget, tween(animDuration), label = "bottomLid")
    val heightScale by animateFloatAsState(heightScaleTarget, tween(animDuration), label = "heightScale")
    val rightScale by animateFloatAsState(rightEyeScaleTarget, tween(animDuration), label = "rightScale")
    val animGaze by animateFloatAsState((gazeX + defaultGazeOffset).coerceIn(-1f, 1f), tween(animDuration), label = "gaze")
    val eyeColor by animateColorAsState(ExpressionManager.colorFor(expression), tween(240), label = "eyeColor")

    val blinkAnim = remember { Animatable(0f) }
    LaunchedEffect(blinkTrigger) {
        if (blinkTrigger > 0) {
            val half = (animDuration / 2).coerceIn(55, 160)
            blinkAnim.snapTo(0f)
            blinkAnim.animateTo(1f, tween(half))
            blinkAnim.animateTo(0f, tween(half))
        }
    }

    val wakeCloseAnim = remember { Animatable(0f) }
    LaunchedEffect(wakeTrigger) {
        if (wakeTrigger > 0) {
            wakeCloseAnim.snapTo(1f)
            wakeCloseAnim.animateTo(0f, tween((animDuration * 2).coerceIn(220, 700)))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2f) // Exact 128:64 OLED ratio
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF04060A))
            .border(1.dp, GraphiteBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gazeShiftX = animGaze * size.width * 0.045f
            val cy = size.height / 2f
            val baseEyeW = size.width * 0.30f
            val baseEyeH = size.height * 0.62f * heightScale
            val centers = listOf(
                Pair(size.width * 0.28f + gazeShiftX, 1.0f),
                Pair(size.width * 0.72f + gazeShiftX, rightScale)
            )

            val effTop = (topLid + blinkAnim.value * (1f - topLid) + wakeCloseAnim.value * (1f - topLid))
                .coerceIn(0f, 1f)
            val effBot = (bottomLid + blinkAnim.value * 0.15f).coerceIn(0f, 1f)

            centers.forEachIndexed { index, (cx, scale) ->
                val isRightEye = index == 1
                val eyeW = baseEyeW * scale
                val eyeH = baseEyeH * scale
                val x0 = cx - eyeW / 2f
                val y0 = cy - eyeH / 2f
                val radius = eyeH * 0.34f

                drawRoundRect(
                    color = eyeColor,
                    topLeft = Offset(x0, y0),
                    size = Size(eyeW, eyeH),
                    cornerRadius = CornerRadius(radius, radius)
                )

                // Pupil + optional Curious iris ring
                val pupilRadius = when (expression) {
                    EyeExpression.SURPRISED -> eyeH * 0.13f
                    EyeExpression.EXCITED -> eyeH * 0.24f
                    else -> eyeH * 0.20f
                }
                val px = cx + animGaze * eyeW * 0.18f
                val py = cy + if (expression == EyeExpression.CURIOUS) -eyeH * 0.08f else 0f

                if (expression == EyeExpression.CURIOUS) {
                    drawCircle(
                        color = Color(0xFF04060A),
                        radius = pupilRadius * 1.45f,
                        center = Offset(px, py),
                        style = Stroke(width = 3f)
                    )
                }

                drawCircle(
                    color = Color(0xFF04060A),
                    radius = pupilRadius,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color(0xFFF8FAFC),
                    radius = pupilRadius * 0.32f,
                    center = Offset(px - pupilRadius * 0.3f, py - pupilRadius * 0.3f)
                )

                // Eyelids
                if (effTop > 0f) {
                    drawRect(
                        color = Color(0xFF04060A),
                        topLeft = Offset(x0 - 4f, y0 - 4f),
                        size = Size(eyeW + 8f, eyeH * effTop + 4f)
                    )
                }
                if (effBot > 0f) {
                    val bh = eyeH * effBot
                    drawRect(
                        color = Color(0xFF04060A),
                        topLeft = Offset(x0 - 4f, y0 + eyeH - bh),
                        size = Size(eyeW + 8f, bh + 4f)
                    )
                }

                // Twin-eye brow slants
                val topLineY = y0 + eyeH * effTop
                if (expression == EyeExpression.ANGRY) {
                    val path = Path().apply {
                        if (isRightEye) {
                            moveTo(x0 - 2f, topLineY - 2f)
                            lineTo(x0 - 2f, topLineY + eyeH * 0.26f)
                            lineTo(x0 + eyeW + 2f, topLineY - 2f)
                        } else {
                            moveTo(x0 - 2f, topLineY - 2f)
                            lineTo(x0 + eyeW + 2f, topLineY + eyeH * 0.26f)
                            lineTo(x0 + eyeW + 2f, topLineY - 2f)
                        }
                        close()
                    }
                    drawPath(path, Color(0xFF04060A))
                } else if (expression == EyeExpression.SAD || (expression == EyeExpression.CURIOUS && !isRightEye)) {
                    val drop = if (expression == EyeExpression.CURIOUS) eyeH * 0.14f else eyeH * 0.25f
                    val path = Path().apply {
                        if (!isRightEye) {
                            moveTo(x0 - 2f, topLineY - 2f)
                            lineTo(x0 - 2f, topLineY + drop)
                            lineTo(x0 + eyeW + 2f, topLineY - 2f)
                        } else {
                            moveTo(x0 - 2f, topLineY - 2f)
                            lineTo(x0 + eyeW + 2f, topLineY + drop)
                            lineTo(x0 + eyeW + 2f, topLineY - 2f)
                        }
                        close()
                    }
                    drawPath(path, Color(0xFF04060A))
                }

                if (effTop + effBot >= 0.92f) {
                    drawLine(
                        color = eyeColor,
                        start = Offset(x0 + 8f, cy),
                        end = Offset(x0 + eyeW - 8f, cy),
                        strokeWidth = 5f
                    )
                }
            }
        }
    }
}
