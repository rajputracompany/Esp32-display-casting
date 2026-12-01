package com.minicast.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minicast.app.bluetooth.DeviceStatus
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.eye.ExpressionManager
import com.minicast.app.settings.MiniCastSettings
import com.minicast.app.ui.theme.GraphiteBorder
import com.minicast.app.ui.theme.TextMuted
import com.minicast.app.ui.theme.TextPrimary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: MiniCastSettings,
    deviceStatus: DeviceStatus,
    onUpdateLocal: ((MiniCastSettings) -> MiniCastSettings) -> Unit,
    onUpdateAndSync: ((MiniCastSettings) -> MiniCastSettings) -> Unit,
    onSyncAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", color = TextPrimary, fontWeight = FontWeight.Bold)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Advanced Engineering Mode", color = TextPrimary, fontWeight = FontWeight.Medium)
                Text("Expose timing, dithering, and OLED hardware controls", color = TextMuted)
            }
            Switch(
                checked = settings.isAdvancedMode,
                onCheckedChange = { enabled -> onUpdateLocal { it.copy(isAdvancedMode = enabled) } }
            )
        }

        HorizontalDivider(color = GraphiteBorder)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Wake-up Animation", color = TextPrimary, fontWeight = FontWeight.Medium)
                Text("Play cheerful eye opening sequence on wake", color = TextMuted)
            }
            Switch(
                checked = settings.wakeAnimationEnabled,
                onCheckedChange = { enabled -> onUpdateAndSync { it.copy(wakeAnimationEnabled = enabled) } }
            )
        }

        Column {
            Text("Auto-Sleep Timeout: ${settings.sleepTimeoutSec}s", color = TextPrimary)
            Slider(
                value = settings.sleepTimeoutSec.toFloat(),
                onValueChange = { v -> onUpdateLocal { it.copy(sleepTimeoutSec = v.roundToInt().coerceIn(10, 180)) } },
                onValueChangeFinished = onSyncAll,
                valueRange = 10f..180f
            )
        }

        Column {
            Text("Animation Speed: ${settings.animationSpeed}/10", color = TextPrimary)
            Slider(
                value = settings.animationSpeed.toFloat(),
                onValueChange = { v -> onUpdateLocal { it.copy(animationSpeed = v.roundToInt().coerceIn(1, 10)) } },
                onValueChangeFinished = onSyncAll,
                valueRange = 1f..10f,
                steps = 8
            )
        }

        if (settings.isAdvancedMode) {
            Column {
                Text("Scrolling Text Speed: ${settings.scrollSpeed}/10", color = TextPrimary)
                Slider(
                    value = settings.scrollSpeed.toFloat(),
                    onValueChange = { v -> onUpdateLocal { it.copy(scrollSpeed = v.roundToInt().coerceIn(1, 10)) } },
                    onValueChangeFinished = onSyncAll,
                    valueRange = 1f..10f,
                    steps = 8
                )
            }

            Column {
                Text("Custom Display Return Timeout: ${settings.customDisplayTimeoutSec}s", color = TextPrimary)
                Slider(
                    value = settings.customDisplayTimeoutSec.toFloat(),
                    onValueChange = { v -> onUpdateLocal { it.copy(customDisplayTimeoutSec = v.roundToInt().coerceIn(5, 120)) } },
                    onValueChangeFinished = onSyncAll,
                    valueRange = 5f..120f
                )
            }

            Column {
                Text("OLED Brightness / Contrast (0x81): ${settings.displayContrast}/255", color = TextPrimary)
                Slider(
                    value = settings.displayContrast.toFloat(),
                    onValueChange = { v -> onUpdateLocal { it.copy(displayContrast = v.roundToInt().coerceIn(10, 255)) } },
                    onValueChangeFinished = onSyncAll,
                    valueRange = 10f..255f
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Default Eye Expression", color = TextPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(EyeExpression.NEUTRAL, EyeExpression.HAPPY, EyeExpression.CURIOUS).forEach { expr ->
                        val accent = ExpressionManager.colorFor(expr)
                        OutlinedButton(
                            onClick = { onUpdateAndSync { it.copy(defaultExpression = expr) } },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Text(
                                expr.label,
                                color = if (settings.defaultExpression == expr) accent else TextPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = GraphiteBorder)

        Text("About ライダ", color = TextPrimary, fontWeight = FontWeight.SemiBold)
        Text("Device Name: ${settings.deviceName}", color = TextMuted)
        Text("Firmware Version: v${deviceStatus.firmwareVersion}", color = TextMuted)
        Text("Hardware Target: ESP32-WROOM-32 · SSD1306 128x64 I2C (GPIO 21/22)", color = TextMuted)
    }
}
