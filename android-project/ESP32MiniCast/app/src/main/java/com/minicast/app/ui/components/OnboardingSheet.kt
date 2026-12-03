package com.minicast.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.NothingTokens
import com.minicast.app.ui.theme.rememberHapticTick

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingSheet(onDismiss: () -> Unit) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    val steps = listOf(
        "01 / POWER" to "Turn on your ESP32-MiniCast + SSD1306 OLED unit.",
        "02 / PAIR" to "Pair 'ESP32-MiniCast' once in Android Bluetooth settings.",
        "03 / CONNECT" to "Tap the circular Connect button on Home.",
        "04 / CAST" to "Control robotic eyes or cast Text, Images, and Pixel Art."
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NothingMicroLabel("SETUP GUIDE")
            steps.forEach { (title, body) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NothingMicroLabel(title, color = palette.textPrimary)
                    Text(body, color = palette.textMuted)
                }
            }
            OutlinedButton(
                onClick = {
                    tick()
                    onDismiss()
                },
                shape = RoundedCornerShape(NothingTokens.PillRadius),
                border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(bottom = 8.dp)
            ) {
                NothingMicroLabel("CLOSE", color = palette.textPrimary)
            }
        }
    }
}
