package com.universalm5.app

import com.universalm5.app.data.remote.AgentApiClient
import org.junit.Assert.assertEquals
import org.junit.Test

class AgentApiClientUrlTest {

    @Test
    fun `bare host and port get an http scheme so requests cannot throw`() {
        assertEquals("http://192.168.1.50:8765", AgentApiClient.normalizeBaseUrl("192.168.1.50:8765"))
        assertEquals("http://192.168.1.50:8765", AgentApiClient.normalizeBaseUrl(" 192.168.1.50:8765/ "))
    }

    @Test
    fun `existing schemes are preserved and websocket schemes downgraded to http`() {
        assertEquals("https://secure.example.com", AgentApiClient.normalizeBaseUrl("https://secure.example.com/"))
        assertEquals("http://100.64.1.2:8765", AgentApiClient.normalizeBaseUrl("ws://100.64.1.2:8765"))
        assertEquals("https://100.64.1.2:8765", AgentApiClient.normalizeBaseUrl("wss://100.64.1.2:8765"))
    }

    @Test
    fun `blank input stays blank`() {
        assertEquals("", AgentApiClient.normalizeBaseUrl("   "))
    }
}
