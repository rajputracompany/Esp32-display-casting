package com.minicast.app.display

import com.minicast.app.bluetooth.BluetoothProtocol
import com.minicast.app.bluetooth.BluetoothService

class DisplayController(
    private val btService: BluetoothService,
    val bitmapTransfer: BitmapTransfer
) {
    suspend fun sendStaticText(text: String): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdText(text))

    suspend fun sendScrollingText(text: String): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdScroll(text))

    suspend fun clearScreen(): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdClear())

    suspend fun sendPackedBitmap(bytes: ByteArray): Boolean =
        bitmapTransfer.transmitFrame(bytes)
}
