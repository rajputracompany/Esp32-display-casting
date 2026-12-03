package com.minicast.app.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minicast.app.bluetooth.BluetoothProtocol
import com.minicast.app.display.ImageConverter
import com.minicast.app.display.TransferState
import com.minicast.app.ui.components.DotGridLoader
import com.minicast.app.ui.components.NothingMicroLabel
import com.minicast.app.ui.components.NothingWidgetCard
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.MonoFontFamily
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens
import com.minicast.app.ui.theme.rememberHapticTick

@Composable
fun ImageStudioScreen(
    isConnected: Boolean,
    transferState: TransferState,
    onSendBitmap: (ByteArray) -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Image, 1 = Pixel Art

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NothingMicroLabel("128X64 CANVAS")
            NothingMicroLabel(if (isConnected) "READY" else "OFFLINE", color = if (isConnected) palette.textPrimary else NothingRed)
        }

        // Pill toggle between Image and Pixel Art
        Surface(
            shape = RoundedCornerShape(NothingTokens.PillRadius),
            color = palette.surface,
            border = BorderStroke(NothingTokens.BorderWidth, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf("IMAGE", "PIXEL ART").forEachIndexed { idx, label ->
                    val active = selectedMode == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(NothingTokens.PillRadius))
                            .clickable {
                                tick()
                                selectedMode = idx
                            },
                        shape = RoundedCornerShape(NothingTokens.PillRadius),
                        color = if (active) palette.textPrimary else Color.Transparent,
                        shadowElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                letterSpacing = 1.6.sp,
                                color = if (active) palette.background else palette.textMuted
                            )
                        }
                    }
                }
            }
        }

        if (selectedMode == 0) {
            ImageConverterCard(transferState = transferState, onSendBitmap = onSendBitmap)
        } else {
            PixelArtCard(transferState = transferState, onSendBitmap = onSendBitmap)
        }
    }
}

@Composable
private fun ImageConverterCard(
    transferState: TransferState,
    onSendBitmap: (ByteArray) -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    val context = LocalContext.current

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var threshold by remember { mutableIntStateOf(128) }
    var contrast by remember { mutableStateOf(1.1f) }
    var dither by remember { mutableStateOf(true) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            sourceBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it)) { decoder, _, _ ->
                    decoder.isMutableRequired = true
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            }
        }
    }

    NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
        NothingMicroLabel("1-BIT DITHER")
        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                tick()
                launcher.launch("image/*")
            },
            shape = RoundedCornerShape(NothingTokens.PillRadius),
            border = BorderStroke(NothingTokens.BorderWidth, palette.border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            NothingMicroLabel("PICK IMAGE", color = palette.textPrimary)
        }

        if (sourceBitmap == null) {
            Spacer(Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DotGridLoader(active = false, size = 32.dp)
                NothingMicroLabel("NO IMAGE", color = palette.textMuted)
            }
        } else {
            val bmp = sourceBitmap!!
            val converted = remember(bmp, threshold, contrast, dither) {
                ImageConverter.convertToOled1Bit(bmp, threshold = threshold, contrast = contrast, dither = dither)
            }
            Spacer(Modifier.height(14.dp))
            Image(
                bitmap = converted.previewBitmap.asImageBitmap(),
                contentDescription = "1-bit OLED Preview",
                contentScale = ContentScale.FillBounds,
                filterQuality = FilterQuality.None,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f)
                    .clip(RoundedCornerShape(18.dp))
                    .border(NothingTokens.BorderWidth, palette.border, RoundedCornerShape(18.dp))
            )

            Spacer(Modifier.height(14.dp))
            NothingMicroLabel("THRESHOLD $threshold")
            Slider(
                value = threshold.toFloat(),
                onValueChange = { threshold = it.toInt() },
                valueRange = 20f..235f,
                colors = SliderDefaults.colors(thumbColor = palette.textPrimary, activeTrackColor = palette.textPrimary)
            )

            NothingMicroLabel("CONTRAST ${"%.1f".format(contrast)}X")
            Slider(
                value = contrast,
                onValueChange = { contrast = it },
                valueRange = 0.5f..2.5f,
                colors = SliderDefaults.colors(thumbColor = palette.textPrimary, activeTrackColor = palette.textPrimary)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingMicroLabel("DITHERING", color = palette.textPrimary)
                Switch(
                    checked = dither,
                    onCheckedChange = {
                        tick()
                        dither = it
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = NothingRed
                    )
                )
            }

            Spacer(Modifier.height(10.dp))
            TransferStatusBar(transferState)
            Spacer(Modifier.height(10.dp))

            Button(
                onClick = {
                    tick()
                    onSendBitmap(converted.packedBytes)
                },
                shape = RoundedCornerShape(NothingTokens.PillRadius),
                colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = palette.onAccent),
                elevation = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                NothingMicroLabel("CAST IMAGE", color = palette.onAccent)
            }
        }
    }
}

@Composable
private fun PixelArtCard(
    transferState: TransferState,
    onSendBitmap: (ByteArray) -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    val w = BluetoothProtocol.OLED_WIDTH
    val h = BluetoothProtocol.OLED_HEIGHT
    var grid by remember { mutableStateOf(BooleanArray(w * h)) }
    var eraseMode by remember { mutableStateOf(false) }

    NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
        NothingMicroLabel("PIXEL EDITOR")
        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .border(NothingTokens.BorderWidth, palette.border, RoundedCornerShape(18.dp))
                .pointerInput(eraseMode) {
                    detectTapGestures { offset ->
                        val px = ((offset.x / size.width) * w).toInt().coerceIn(0, w - 1)
                        val py = ((offset.y / size.height) * h).toInt().coerceIn(0, h - 1)
                        val next = grid.copyOf()
                        next[py * w + px] = !eraseMode
                        grid = next
                    }
                }
                .pointerInput(eraseMode) {
                    detectDragGestures { change, _ ->
                        val px = ((change.position.x / size.width) * w).toInt().coerceIn(0, w - 1)
                        val py = ((change.position.y / size.height) * h).toInt().coerceIn(0, h - 1)
                        val next = grid.copyOf()
                        next[py * w + px] = !eraseMode
                        grid = next
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / w
                val cellH = size.height / h
                for (y in 0 until h) {
                    for (x in 0 until w) {
                        if (grid[y * w + x]) {
                            drawRect(
                                color = Color.White,
                                topLeft = Offset(x * cellW, y * cellH),
                                size = Size(cellW + 0.5f, cellH + 0.5f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    tick()
                    eraseMode = !eraseMode
                },
                shape = RoundedCornerShape(NothingTokens.PillRadius),
                border = BorderStroke(NothingTokens.BorderWidth, if (eraseMode) NothingRed else palette.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                NothingMicroLabel(if (eraseMode) "ERASE" else "DRAW", color = if (eraseMode) NothingRed else palette.textPrimary)
            }
            OutlinedButton(
                onClick = {
                    tick()
                    grid = BooleanArray(w * h)
                },
                shape = RoundedCornerShape(NothingTokens.PillRadius),
                border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                NothingMicroLabel("CLEAR", color = palette.textPrimary)
            }
        }

        Spacer(Modifier.height(10.dp))
        TransferStatusBar(transferState)
        Spacer(Modifier.height(10.dp))

        Button(
            onClick = {
                tick()
                onSendBitmap(ImageConverter.packBooleanGrid(grid))
            },
            shape = RoundedCornerShape(NothingTokens.PillRadius),
            colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = palette.onAccent),
            elevation = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            NothingMicroLabel("CAST ART", color = palette.onAccent)
        }
    }
}

@Composable
private fun TransferStatusBar(transferState: TransferState) {
    val palette = LocalNothingPalette.current
    when (transferState) {
        is TransferState.Sending -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DotGridLoader(active = true, size = 24.dp)
                NothingMicroLabel("CHUNK ${transferState.chunkIndex}/${transferState.totalChunks}", color = palette.textPrimary)
            }
        }
        is TransferState.Failed -> NothingMicroLabel(transferState.reason, color = NothingRed)
        is TransferState.Success -> NothingMicroLabel("CAST COMPLETE", color = palette.textPrimary)
        TransferState.Idle -> Unit
    }
}
