package com.minicast.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.eye.ExpressionMeta
import com.minicast.app.ui.components.OledEyePreview
import com.minicast.app.ui.theme.ElectricCyan
import com.minicast.app.ui.theme.GraphiteBorder
import com.minicast.app.ui.theme.GraphiteSurface
import com.minicast.app.ui.theme.TextMuted
import com.minicast.app.ui.theme.TextPrimary
import kotlin.math.roundToInt

@Composable
fun EyeControlScreen(
    expressions: List<ExpressionMeta>,
    selectedExpression: EyeExpression,
    gazeDirection: Float,
    isSleeping: Boolean,
    blinkTrigger: Int,
    wakeTrigger: Int,
    isAdvancedMode: Boolean,
    animationSpeed: Int,
    sleepTimeoutSec: Int,
    onSelectExpression: (EyeExpression) -> Unit,
    onBlink: () -> Unit,
    onLookLeft: () -> Unit,
    onLookCenter: () -> Unit,
    onLookRight: () -> Unit,
    onSleep: () -> Unit,
    onWake: () -> Unit,
    onIdle: () -> Unit,
    onSpeedPreview: (Int) -> Unit,
    onSpeedCommit: () -> Unit,
    onSleepTimeoutPreview: (Int) -> Unit,
    onSleepTimeoutCommit: () -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(2) }) {
            OledEyePreview(
                expression = selectedExpression,
                gazeX = gazeDirection,
                isSleeping = isSleeping,
                blinkTrigger = blinkTrigger,
                wakeTrigger = wakeTrigger,
                animationSpeed = animationSpeed
            )
        }

        // Gaze direction row (all 3 buttons clearly visible & evenly spaced)
        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onLookLeft,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Text("Left", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onLookCenter,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Text("Center", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onLookRight,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Text("Right", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Action mode controls in a clean 2x2 layout so Blink / Wake Up / Sleep / Idle never clip or overlap
        item(span = { GridItemSpan(2) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onBlink,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text("Blink", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onWake,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text("Wake Up", maxLines = 1, softWrap = false)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSleep,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        colors = if (isSleeping) {
                            ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                        } else {
                            ButtonDefaults.outlinedButtonColors()
                        }
                    ) {
                        Text("Sleep", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onIdle,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text("Idle", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // Animation Speed and Sleep Timing controls
        if (isAdvancedMode) {
            item(span = { GridItemSpan(2) }) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Animation Speed ($animationSpeed/10)", color = TextMuted)
                    Slider(
                        value = animationSpeed.toFloat(),
                        onValueChange = { onSpeedPreview(it.roundToInt().coerceIn(1, 10)) },
                        onValueChangeFinished = onSpeedCommit,
                        valueRange = 1f..10f,
                        steps = 8
                    )
                    Text("Sleep Timeout (${sleepTimeoutSec}s)", color = TextMuted)
                    Slider(
                        value = sleepTimeoutSec.toFloat(),
                        onValueChange = { onSleepTimeoutPreview(it.roundToInt().coerceIn(10, 180)) },
                        onValueChangeFinished = onSleepTimeoutCommit,
                        valueRange = 10f..180f
                    )
                }
            }
        }

        item(span = { GridItemSpan(2) }) {
            Text(
                "Emotional Expressions",
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(expressions) { meta ->
            val isSelected = meta.expression == selectedExpression
            val activeAccent = meta.accentColor
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectExpression(meta.expression) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) activeAccent.copy(alpha = 0.12f) else GraphiteSurface
                ),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = when {
                        isSelected -> activeAccent
                        meta.expression == EyeExpression.CURIOUS -> activeAccent.copy(alpha = 0.35f)
                        else -> GraphiteBorder
                    }
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        meta.title,
                        color = if (isSelected) activeAccent else TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(meta.subtitle, color = TextMuted)
                }
            }
        }
    }
}
