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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.minicast.app.bluetooth.TextAlignment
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
fun DisplayStudioScreen(
    isConnected: Boolean,
    scrollSpeed: Int,
    transferState: TransferState,
    onSendText: (String, TextAlignment) -> Unit,
    onSendScroll: (String, Int) -> Unit,
    onClearScreen: () -> Unit,
    onSendBitmap: (ByteArray) -> Unit,
    onStartAnim: (String) -> Unit,
    onStopAnim: () -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    var selectedTab by remember { mutableIntStateOf(0) } // 0=TEXT, 1=IMAGE, 2=PIXEL, 3=ANIM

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
            NothingMicroLabel("DISPLAY STUDIO")
            NothingMicroLabel(
                text = if (isConnected) "ONLINE" else "OFFLINE",
                color = if (isConnected) palette.textPrimary else NothingRed
            )
        }

        // Monochrome Pill Switcher
        Surface(
            shape = RoundedCornerShape(NothingTokens.PillRadius),
            color = palette.surface,
            border = BorderStroke(NothingTokens.BorderWidth, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf("TEXT", "IMAGE", "PIXEL", "ANIM").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(NothingTokens.PillRadius))
                            .clickable {
                                tick()
                                selectedTab = idx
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
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                color = if (active) palette.background else palette.textMuted
                            )
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> TextStudioCard(isConnected, scrollSpeed, onSendText, onSendScroll, onClearScreen)
            1 -> ImageConverterCard(transferState, onSendBitmap)
            2 -> PixelArtCard(transferState, onSendBitmap)
            else -> BuiltinAnimCard(onStartAnim, onStopAnim)
        }
    }
}

@Composable
private fun TextStudioCard(
    isConnected: Boolean,
    scrollSpeed: Int,
    onSendText: (String, TextAlignment) -> Unit,
    onSendScroll: (String, Int) -> Unit,
    onClearScreen: () -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    var message by remember { mutableStateOf("MINICAST READY") }
    var align by remember { mutableStateOf(TextAlignment.CENTER) }
    var scrollMode by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NothingMicroLabel("OLED TEXT")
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
            placeholder = { Text("TYPE MESSAGE", color = palette.textMuted) },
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

        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextAlignment.entries.forEach { entry ->
                val active = align == entry && !scrollMode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(NothingTokens.PillRadius))
                        .clickable {
                            tick()
                            align = entry
                        },
                    shape = RoundedCornerShape(NothingTokens.PillRadius),
                    color = if (active) palette.textPrimary else palette.surface,
                    border = BorderStroke(NothingTokens.BorderWidth, if (active) palette.textPrimary else palette.border),
                    shadowElevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        NothingMicroLabel(entry.name, color = if (active) palette.background else palette.textPrimary)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NothingMicroLabel("SCROLL MODE", color = palette.textPrimary)
            Switch(
                checked = scrollMode,
                onCheckedChange = {
                    tick()
                    scrollMode = it
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccent,
                    checkedTrackColor = NothingRed
                )
            )
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                tick()
                if (!isConnected) {
                    feedback = "CONNECT FIRST"
                } else if (scrollMode) {
                    onSendScroll(message, scrollSpeed)
                    feedback = "SCROLL SENT"
                } else {
                    onSendText(message, align)
                    feedback = "TEXT SENT"
                }
            },
            shape = RoundedCornerShape(NothingTokens.PillRadius),
            colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = palette.onAccent),
            elevation = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            NothingMicroLabel(if (scrollMode) "SCROLL" else "SEND", color = palette.onAccent)
        }

        feedback?.let {
            Spacer(Modifier.height(12.dp))
            NothingMicroLabel(it, color = if (isConnected) palette.textPrimary else NothingRed)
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
    var invert by remember { mutableStateOf(false) }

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
        NothingMicroLabel("1-BIT IMAGE")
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
            val converted = remember(bmp, threshold, contrast, invert, dither) {
                ImageConverter.convertToOled1Bit(bmp, threshold = threshold, contrast = contrast, invert = invert, dither = dither)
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
                NothingMicroLabel("DITHER", color = palette.textPrimary)
                Switch(
                    checked = dither,
                    onCheckedChange = {
                        tick()
                        dither = it
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = NothingRed)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingMicroLabel("INVERT", color = palette.textPrimary)
                Switch(
                    checked = invert,
                    onCheckedChange = {
                        tick()
                        invert = it
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = NothingRed)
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
                NothingMicroLabel("CAST", color = palette.onAccent)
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
        NothingMicroLabel("PIXEL ART")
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    tick()
                    eraseMode = !eraseMode
                },
                shape = RoundedCornerShape(NothingTokens.PillRadius),
                border = BorderStroke(NothingTokens.BorderWidth, if (eraseMode) NothingRed else palette.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                NothingMicroLabel(if (eraseMode) "ERASE" else "DRAW", color = if (eraseMode) NothingRed else palette.textPrimary)
            }
            OutlinedButton(
                onClick = {
                    tick()
                    grid = BooleanArray(grid.size) { !grid[it] }
                },
                shape = RoundedCornerShape(NothingTokens.PillRadius),
                border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                NothingMicroLabel("INVERT", color = palette.textPrimary)
            }
            OutlinedButton(
                onClick = {
                    tick()
                    grid = BooleanArray(w * h)
                },
                shape = RoundedCornerShape(NothingTokens.PillRadius),
                border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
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
            NothingMicroLabel("CAST", color = palette.onAccent)
        }
    }
}

@Composable
private fun BuiltinAnimCard(
    onStartAnim: (String) -> Unit,
    onStopAnim: () -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    val anims = listOf(
        "ORB" to "ORBIT",
        "HEARTBEAT" to "PULSE",
        "AUDIO_BARS" to "BARS",
        "STARFIELD" to "STARS"
    )

    NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NothingMicroLabel("ANIMATIONS")
            OutlinedButton(
                onClick = {
                    tick()
                    onStopAnim()
                },
                shape = RoundedCornerShape(NothingTokens.PillRadius),
                border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                NothingMicroLabel("STOP", color = palette.textPrimary)
            }
        }

        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            anims.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (cmd, label) ->
                        OutlinedButton(
                            onClick = {
                                tick()
                                onStartAnim(cmd)
                            },
                            shape = RoundedCornerShape(NothingTokens.PillRadius),
                            border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            NothingMicroLabel(label, color = palette.textPrimary)
                        }
                    }
                }
            }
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
