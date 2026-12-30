package com.universalm5.app

import com.universalm5.app.core.util.CompanionUrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionUrlValidatorTest {

    @Test
    fun `normalises bare hosts and websocket schemes`() {
        assertEquals("http://192.168.1.50:8765", CompanionUrlValidator.normalize("192.168.1.50:8765"))
        assertEquals("http://192.168.1.50:8765", CompanionUrlValidator.normalize("  http://192.168.1.50:8765/  "))
        assertEquals("http://host:8765", CompanionUrlValidator.normalize("ws://host:8765"))
        assertEquals("https://host:8765", CompanionUrlValidator.normalize("wss://host:8765"))
        assertEquals("", CompanionUrlValidator.normalize("   "))
    }

    @Test
    fun `private and loopback hosts are recognised`() {
        listOf(
            "localhost",
            "127.0.0.1",
            "10.0.0.5",
            "192.168.1.50",
            "172.16.4.2",
            "172.31.255.1",
            "169.254.10.10",
            "100.101.102.103",
            "my-pc.local",
            "server.tailnet-name.ts.net"
        ).forEach { host ->
            assertTrue("expected private: $host", CompanionUrlValidator.isPrivateHost(host))
        }
    }

    @Test
    fun `public hosts are not private`() {
        listOf("8.8.8.8", "example.com", "172.32.0.1", "203.0.113.9").forEach { host ->
            assertTrue("expected public: $host", !CompanionUrlValidator.isPrivateHost(host))
        }
    }

    @Test
    fun `validation accepts private http and https but warns for public http`() {
        val lan = CompanionUrlValidator.validate("http://192.168.1.50:8765")
        assertTrue(lan is CompanionUrlValidator.Result.Valid)

        val secure = CompanionUrlValidator.validate("https://companion.example.com")
        assertTrue(secure is CompanionUrlValidator.Result.Valid)

        val publicPlain = CompanionUrlValidator.validate("http://companion.example.com:8765")
        assertTrue(publicPlain is CompanionUrlValidator.Result.Warning)
    }

    @Test
    fun `empty input is rejected`() {
        assertTrue(CompanionUrlValidator.validate("   ") is CompanionUrlValidator.Result.Invalid)
    }
}
