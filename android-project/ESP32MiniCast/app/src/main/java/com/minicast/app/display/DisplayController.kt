package com.minicast.app.display

import com.minicast.app.bluetooth.BluetoothProtocol
import com.minicast.app.bluetooth.BluetoothService
import com.minicast.app.bluetooth.TextAlignment

class DisplayController(
    private val btService: BluetoothService,
    val bitmapTransfer: BitmapTransfer
) {
    suspend fun sendStaticText(text: String, align: TextAlignment): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdText(text, align))

    suspend fun sendScrollingText(text: String, speed: Int): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdScroll(text, speed))

    suspend fun clearScreen(): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdClear())

    suspend fun sendPackedBitmap(bytes: ByteArray): Boolean =
        bitmapTransfer.transmitFrame(bytes)

    suspend fun startBuiltinAnimation(animName: String): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdAnim(animName))

    suspend fun stopBuiltinAnimation(): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdAnimStop())
}
