package com.minicast.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minicast.app.ui.components.DotGrid5x5
import com.minicast.app.ui.components.NothingMicroLabel
import com.minicast.app.ui.components.NothingWidgetCard
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.MonoFontFamily
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens
import com.minicast.app.ui.theme.rememberHapticTick

@Composable
fun TextScreen(
    isConnected: Boolean,
    onSendText: (String) -> Unit,
    onSendScroll: (String) -> Unit,
    onClearScreen: () -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    var message by remember { mutableStateOf("HELLO MINICAST") }
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NothingMicroLabel("OLED TEXT")
            DotGrid5x5(isConnected = isConnected, size = 24.dp)
        }

        NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingMicroLabel("MESSAGE")
                OutlinedButton(
                    onClick = {
                        tick()
                        onClearScreen()
                        feedback = if (isConnected) "CLEARED" else "OFFLINE"
                    },
                    shape = RoundedCornerShape(NothingTokens.PillRadius),
                    border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    NothingMicroLabel("CLEAR", color = palette.textPrimary)
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = message,
                onValueChange = {
                    message = it
                    feedback = null
                },
                placeholder = { Text("TYPE FOR OLED", color = palette.textMuted) },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.textPrimary,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = NothingRed
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        tick()
                        if (isConnected) {
                            onSendText(message)
                            feedback = "TEXT SENT"
                        } else {
                            feedback = "CONNECT FIRST"
                        }
                    },
                    shape = RoundedCornerShape(NothingTokens.PillRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NothingRed,
                        contentColor = palette.onAccent
                    ),
                    elevation = null,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "SEND",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        letterSpacing = 1.6.sp
                    )
                }

                OutlinedButton(
                    onClick = {
                        tick()
                        if (isConnected) {
                            onSendScroll(message)
                            feedback = "SCROLL SENT"
                        } else {
                            feedback = "CONNECT FIRST"
                        }
                    },
                    shape = RoundedCornerShape(NothingTokens.PillRadius),
                    border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "SCROLL",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        letterSpacing = 1.6.sp
                    )
                }
            }

            feedback?.let { note ->
                Spacer(Modifier.height(14.dp))
                NothingMicroLabel(
                    text = note,
                    color = if (isConnected) palette.textPrimary else NothingRed
                )
            }
        }
    }
}
