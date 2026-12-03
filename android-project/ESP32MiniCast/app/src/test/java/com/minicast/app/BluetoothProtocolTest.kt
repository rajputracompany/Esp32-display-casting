package com.minicast.app

import com.minicast.app.bluetooth.BluetoothProtocol
import com.minicast.app.bluetooth.DeviceStatus
import com.minicast.app.bluetooth.FaceMood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BluetoothProtocolTest {

    @Test
    fun textAndScrollCommandsSanitizeDelimiters() {
        assertEquals("TEXT|Hello World Line2", BluetoothProtocol.cmdText("Hello|World\nLine2"))
        assertEquals("SCROLL|Hello MiniCast", BluetoothProtocol.cmdScroll("Hello|MiniCast"))
        assertEquals("CLEAR", BluetoothProtocol.cmdClear())
        assertEquals("STATUS", BluetoothProtocol.cmdStatus())
    }

    @Test
    fun faceLookBlinkTalkShowtimeMatchContract() {
        assertEquals("FACE|happy", BluetoothProtocol.cmdFace(FaceMood.HAPPY))
        assertEquals("FACE|sad", BluetoothProtocol.cmdFace(FaceMood.SAD))
        assertEquals("FACE|angry", BluetoothProtocol.cmdFace(FaceMood.ANGRY))
        assertEquals("FACE|sleepy", BluetoothProtocol.cmdFace(FaceMood.SLEEPY))
        assertEquals("FACE|surprised", BluetoothProtocol.cmdFace(FaceMood.SURPRISED))
        assertEquals("FACE|love", BluetoothProtocol.cmdFace(FaceMood.LOVE))
        assertEquals("LOOK|left", BluetoothProtocol.cmdLookLeft())
        assertEquals("LOOK|right", BluetoothProtocol.cmdLookRight())
        assertEquals("BLINK", BluetoothProtocol.cmdBlink())
        assertEquals("TALK|start", BluetoothProtocol.cmdTalk(true))
        assertEquals("TALK|stop", BluetoothProtocol.cmdTalk(false))
        assertEquals("SHOWTIME", BluetoothProtocol.cmdShowtime())
    }

    @Test
    fun incomingTelemetryUpdatesTimeTempStateAndStatus() {
        var status = DeviceStatus()
        status = BluetoothProtocol.applyIncomingLine("TIME|14:32", status)!!
        assertEquals("14:32", status.deviceTime)

        status = BluetoothProtocol.applyIncomingLine("TEMP|27", status)!!
        assertEquals("27", status.temperatureC)

        status = BluetoothProtocol.applyIncomingLine("STATE|sleep", status)!!
        assertTrue(status.isSleeping)

        status = BluetoothProtocol.applyIncomingLine("STATE|awake", status)!!
        assertFalse(status.isSleeping)

        val full = BluetoothProtocol.applyIncomingLine(
            "STATUS|STATE=IDLE_EYE|EXPR=LOVE|MODE=FACE|BATT=84|VOLT=3980|FW=2.0.0|UPTIME=142",
            status
        )
        assertNotNull(full)
        assertEquals(FaceMood.LOVE, full?.face)
        assertEquals(84, full?.batteryPercent)
    }
}
