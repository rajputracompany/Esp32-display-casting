package com.minicast.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minicast.app.bluetooth.FaceMood
import com.minicast.app.eye.FaceButtonAction
import com.minicast.app.eye.FaceButtonSpec
import com.minicast.app.ui.components.MiniFaceLineIcon
import com.minicast.app.ui.components.NothingMicroLabel
import com.minicast.app.ui.components.OledEyePreview
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.MonoFontFamily
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens
import com.minicast.app.ui.theme.rememberHapticTick

@Composable
fun FaceScreen(
    buttons: List<FaceButtonSpec>,
    selectedFace: FaceMood,
    gazeDirection: Float,
    isSleeping: Boolean,
    isTalking: Boolean,
    blinkTrigger: Int,
    animationSpeed: Int,
    onAction: (FaceButtonAction) -> Unit,
    onToggleTalk: () -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(3) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingMicroLabel("ROBOT FACE")
                NothingMicroLabel(
                    text = if (isSleeping) "STATE SLEEP" else if (isTalking) "TALKING" else selectedFace.label.uppercase(),
                    color = if (isTalking) NothingRed else palette.textPrimary
                )
            }
        }

        item(span = { GridItemSpan(3) }) {
            OledEyePreview(
                face = selectedFace,
                gazeX = gazeDirection,
                isSleeping = isSleeping,
                isTalking = isTalking,
                blinkTrigger = blinkTrigger,
                animationSpeed = animationSpeed
            )
        }

        // 3x3 Grid of outlined circular eye buttons
        items(buttons) { spec ->
            val isActive = when (spec.action) {
                FaceButtonAction.LOOK_LEFT -> gazeDirection < -0.5f
                FaceButtonAction.LOOK_RIGHT -> gazeDirection > 0.5f
                FaceButtonAction.BLINK -> false
                else -> spec.mood == selectedFace && !isSleeping
            }

            val ringColor by animateColorAsState(
                targetValue = if (isActive) palette.textPrimary else palette.border,
                animationSpec = tween(NothingTokens.MotionFastMs),
                label = "circleBorder"
            )
            val surfaceColor by animateColorAsState(
                targetValue = if (isActive) palette.surfaceElevated else palette.surface,
                animationSpec = tween(NothingTokens.MotionFastMs),
                label = "circleFill"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .clickable {
                            tick()
                            onAction(spec.action)
                        },
                    shape = CircleShape,
                    color = surfaceColor,
                    border = BorderStroke(
                        width = if (isActive) 1.5.dp else NothingTokens.BorderWidth,
                        color = ringColor
                    ),
                    shadowElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        MiniFaceLineIcon(
                            action = spec.action,
                            color = palette.textPrimary
                        )
                    }
                }
                Text(
                    text = spec.label,
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp,
                    color = if (isActive) palette.textPrimary else palette.textMuted,
                    maxLines = 1
                )
            }
        }

        // TALK button: glows Nothing Red while the mouth moves
        item(span = { GridItemSpan(3) }) {
            val talkBg by animateColorAsState(
                targetValue = if (isTalking) NothingRed else palette.surface,
                animationSpec = tween(NothingTokens.MotionNormalMs),
                label = "talkBg"
            )
            val talkFg by animateColorAsState(
                targetValue = if (isTalking) palette.onAccent else palette.textPrimary,
                animationSpec = tween(NothingTokens.MotionNormalMs),
                label = "talkFg"
            )
            val talkBorder = if (isTalking) NothingRed else palette.border

            val waveTransition = rememberInfiniteTransition(label = "mouthBars")
            val wavePhase by waveTransition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 160, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "wave"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(NothingTokens.PillRadius))
                    .clickable {
                        tick()
                        onToggleTalk()
                    },
                shape = RoundedCornerShape(NothingTokens.PillRadius),
                color = talkBg,
                border = BorderStroke(NothingTokens.BorderWidth, talkBorder),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(modifier = Modifier.width(26.dp).height(18.dp)) {
                        val factors = if (isTalking) {
                            listOf(wavePhase, 1.15f - wavePhase * 0.6f, wavePhase * 0.9f, 1.0f - wavePhase * 0.5f)
                        } else {
                            listOf(0.2f, 0.2f, 0.2f, 0.2f)
                        }
                        val step = size.width / (factors.size + 1)
                        factors.forEachIndexed { idx, f ->
                            val x = step * (idx + 1)
                            val halfH = (size.height * 0.42f) * f.coerceIn(0.15f, 1f)
                            drawLine(
                                color = talkFg,
                                start = Offset(x, size.height / 2f - halfH),
                                end = Offset(x, size.height / 2f + halfH),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isTalking) "STOP TALK" else "TALK",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        letterSpacing = 1.8.sp,
                        color = talkFg
                    )
                }
            }
        }
    }
}
