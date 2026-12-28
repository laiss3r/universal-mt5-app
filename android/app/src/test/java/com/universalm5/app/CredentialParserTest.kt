package com.universalm5.app

import com.universalm5.app.core.util.CredentialParser
import com.universalm5.app.domain.model.AccountType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CredentialParserTest {
    @Test
    fun parsesStandardBrokerMessage() {
        val raw = """
            Broker: Exness
            Login: 12345678
            Password: TestPassword123
            Server: Exness-MT5Trial7
        """.trimIndent()
        val res = CredentialParser.parse(raw)
        assertEquals("Exness", res.broker)
        assertEquals("12345678", res.login)
        assertEquals("TestPassword123", res.password)
        assertEquals("Exness-MT5Trial7", res.server)
        assertEquals(AccountType.DEMO, res.accountType)
        assertTrue(res.warnings.isEmpty())
    }

    @Test
    fun reportsWarningsWhenMissingFields() {
        val res = CredentialParser.parse("hello world")
        assertEquals(3, res.warnings.size)
    }
}
