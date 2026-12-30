package com.universalm5.app

import com.universalm5.app.data.remote.WsBackoff
import org.junit.Assert.assertEquals
import org.junit.Test

class WsBackoffTest {

    @Test
    fun `backoff doubles until it caps at thirty seconds`() {
        assertEquals(0L, WsBackoff.delaySecondsFor(0))
        assertEquals(1L, WsBackoff.delaySecondsFor(1))
        assertEquals(2L, WsBackoff.delaySecondsFor(2))
        assertEquals(4L, WsBackoff.delaySecondsFor(3))
        assertEquals(8L, WsBackoff.delaySecondsFor(4))
        assertEquals(16L, WsBackoff.delaySecondsFor(5))
        assertEquals(30L, WsBackoff.delaySecondsFor(6))
        assertEquals(30L, WsBackoff.delaySecondsFor(50))
    }
}
