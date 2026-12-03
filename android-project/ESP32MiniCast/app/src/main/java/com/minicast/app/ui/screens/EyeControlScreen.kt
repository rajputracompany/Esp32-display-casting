package com.minicast.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.eye.ExpressionPreset
import com.minicast.app.ui.components.ExpressionLineIcon
import com.minicast.app.ui.components.NothingMicroLabel
import com.minicast.app.ui.components.NothingWidgetCard
import com.minicast.app.ui.components.OledEyePreview
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.MonoFontFamily
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens
import com.minicast.app.ui.theme.rememberHapticTick
import kotlin.math.roundToInt

@Composable
fun EyeControlScreen(
    presets: List<ExpressionPreset>,
    selectedExpression: EyeExpression,
    gazeDirection: Float,
    isSleeping: Boolean,
    isIdleEnabled: Boolean,
    blinkTrigger: Int,
    animationSpeed: Int,
    onSelectExpression: (EyeExpression) -> Unit,
    onLookLeft: () -> Unit,
    onLookCenter: () -> Unit,
    onLookRight: () -> Unit,
    onBlink: () -> Unit,
    onWake: () -> Unit,
    onSleep: () -> Unit,
    onToggleIdle: () -> Unit,
    onSpeedChanged: (Int) -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(4) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingMicroLabel("EYE CONTROL")
                NothingMicroLabel(
                    text = if (isSleeping) "SLEEP" else selectedExpression.label,
                    color = if (isSleeping) NothingRed else palette.textPrimary
                )
            }
        }

        item(span = { GridItemSpan(4) }) {
            OledEyePreview(
                expression = selectedExpression,
                gazeX = gazeDirection,
                isSleeping = isSleeping,
                blinkTrigger = blinkTrigger,
                animationSpeed = animationSpeed
            )
        }

        // Gaze Controls (LEFT, CENTER, RIGHT)
        item(span = { GridItemSpan(4) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    Triple("LEFT", gazeDirection < -0.5f, onLookLeft),
                    Triple("CENTER", gazeDirection in -0.5f..0.5f, onLookCenter),
                    Triple("RIGHT", gazeDirection > 0.5f, onLookRight)
                ).forEach { (label, active, action) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(NothingTokens.PillRadius))
                            .clickable {
                                tick()
                                action()
                            },
                        shape = RoundedCornerShape(NothingTokens.PillRadius),
                        color = if (active) palette.textPrimary else palette.surface,
                        border = BorderStroke(NothingTokens.BorderWidth, if (active) palette.textPrimary else palette.border),
                        shadowElevation = 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            NothingMicroLabel(
                                text = label,
                                color = if (active) palette.background else palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Action Mode Buttons (BLINK, WAKE, SLEEP, IDLE)
        item(span = { GridItemSpan(4) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("BLINK", false, onBlink),
                    Triple("WAKE", false, onWake),
                    Triple("SLEEP", isSleeping, onSleep),
                    Triple(if (isIdleEnabled) "IDLE ON" else "IDLE OFF", isIdleEnabled, onToggleIdle)
                ).forEach { (label, accent, action) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(NothingTokens.PillRadius))
                            .clickable {
                                tick()
                                action()
                            },
                        shape = RoundedCornerShape(NothingTokens.PillRadius),
                        color = palette.surface,
                        border = BorderStroke(NothingTokens.BorderWidth, if (accent) NothingRed else palette.border),
                        shadowElevation = 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            NothingMicroLabel(
                                text = label,
                                color = if (accent) NothingRed else palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // All 8 Existing Expressions in Outlined Circular Buttons
        items(presets) { preset ->
            val isActive = preset.expression == selectedExpression && !isSleeping
            val ringColor by animateColorAsState(
                targetValue = if (isActive) palette.textPrimary else palette.border,
                animationSpec = tween(NothingTokens.MotionFastMs),
                label = "exprBorder"
            )
            val fillColor by animateColorAsState(
                targetValue = if (isActive) palette.surfaceElevated else palette.surface,
                animationSpec = tween(NothingTokens.MotionFastMs),
                label = "exprFill"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .clickable {
                            tick()
                            onSelectExpression(preset.expression)
                        },
                    shape = CircleShape,
                    color = fillColor,
                    border = BorderStroke(if (isActive) 1.5.dp else NothingTokens.BorderWidth, ringColor),
                    shadowElevation = 0.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ExpressionLineIcon(
                            expression = preset.expression,
                            color = palette.textPrimary
                        )
                    }
                }
                Text(
                    text = preset.title,
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    letterSpacing = 1.2.sp,
                    color = if (isActive) palette.textPrimary else palette.textMuted,
                    maxLines = 1
                )
            }
        }

        // Speed slider card
        item(span = { GridItemSpan(4) }) {
            NothingWidgetCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NothingMicroLabel("ANIMATION SPEED")
                    NothingMicroLabel("$animationSpeed / 10", color = palette.textPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = animationSpeed.toFloat(),
                    onValueChange = { onSpeedChanged(it.roundToInt().coerceIn(1, 10)) },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = NothingRed,
                        activeTrackColor = palette.textPrimary
                    )
                )
            }
        }
    }
}
