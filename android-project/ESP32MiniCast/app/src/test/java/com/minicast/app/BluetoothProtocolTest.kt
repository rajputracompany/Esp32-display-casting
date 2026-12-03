package com.minicast.app

import com.minicast.app.bluetooth.BluetoothProtocol
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.bluetooth.TextAlignment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BluetoothProtocolTest {

    @Test
    fun textAndScrollCommandsSanitizeDelimiters() {
        assertEquals("TEXT|CENTER|Hello World Line2", BluetoothProtocol.cmdText("Hello|World\nLine2", TextAlignment.CENTER))
        assertEquals("SCROLL|5|Hello MiniCast", BluetoothProtocol.cmdScroll("Hello|MiniCast", 5))
        assertEquals("CLEAR", BluetoothProtocol.cmdClear())
        assertEquals("STATUS", BluetoothProtocol.cmdStatus())
    }

    @Test
    fun eyeCommandsAndStatusParsingMatchProtocol() {
        assertEquals("EYE|NEUTRAL", BluetoothProtocol.cmdEyeExpression(EyeExpression.NEUTRAL))
        assertEquals("EYE|CURIOUS", BluetoothProtocol.cmdEyeExpression(EyeExpression.CURIOUS))
        assertEquals("EYE|BLINK", BluetoothProtocol.cmdEyeBlink())
        assertEquals("EYE|WAKE", BluetoothProtocol.cmdEyeWake())
        assertEquals("EYE|SLEEP", BluetoothProtocol.cmdEyeSleep())
        assertEquals("EYE|IDLE", BluetoothProtocol.cmdEyeIdle())
        assertEquals("EYE|LOOK_LEFT", BluetoothProtocol.cmdLookLeft())
        assertEquals("EYE|LOOK_RIGHT", BluetoothProtocol.cmdLookRight())

        val status = BluetoothProtocol.parseStatusLine(
            "STATUS|STATE=IDLE_EYE|EXPR=CURIOUS|MODE=EYE|BATT=84|VOLT=3980|FW=1.2.0|UPTIME=142"
        )
        assertNotNull(status)
        assertEquals(EyeExpression.CURIOUS, status?.expression)
        assertEquals(84, status?.batteryPercent)
        assertEquals("1.2.0", status?.firmwareVersion)
        assertNull(BluetoothProtocol.parseStatusLine("OK|CLEAR"))
    }
}
