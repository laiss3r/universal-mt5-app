package com.universalm5.app.core.util

import com.universalm5.app.domain.model.AccountType
import com.universalm5.app.domain.model.ParsedCredentials

/**
 * On-device Quick Paste parser. Only invoked when the user explicitly taps "Paste".
 * Never reads the clipboard in the background and never uploads clipboard contents.
 */
object CredentialParser {
    private val knownBrokers = listOf(
        "Exness", "Deriv", "XM", "IC Markets", "Pepperstone",
        "OANDA", "FxPro", "FP Markets", "FBS", "OctaFX", "Tickmill", "HFM", "Vantage"
    )

    private val loginRegex = Regex("""(?i)(?:login|account(?:\s*(?:id|number|no|#))?|mt5\s*id|id)\s*[:=\-]\s*(\d{4,15})""")
    private val serverRegex = Regex("""(?i)(?:server|trade\s*server|mt5\s*server|broker\s*server)\s*[:=\-]\s*([A-Za-z0-9._\-]+)""")
    private val passwordRegex = Regex("""(?i)(?:password|pass|pwd|master\s*password|trader\s*password)\s*[:=\-]\s*(\S+)""")
    private val brokerRegex = Regex("""(?i)(?:broker|company)\s*[:=\-]\s*([^\r\n;|]+)""")

    fun parse(rawText: String): ParsedCredentials {
        val text = rawText.trim()
        val warnings = mutableListOf<String>()

        val login = loginRegex.find(text)?.groupValues?.getOrNull(1) ?: ""
        val server = serverRegex.find(text)?.groupValues?.getOrNull(1)?.trim() ?: ""
        val password = passwordRegex.find(text)?.groupValues?.getOrNull(1)?.trim() ?: ""
        var broker = brokerRegex.find(text)?.groupValues?.getOrNull(1)?.trim() ?: ""

        if (broker.isEmpty()) {
            broker = knownBrokers.firstOrNull {
                text.contains(it, ignoreCase = true) ||
                    server.replace(" ", "").contains(it.replace(" ", ""), ignoreCase = true)
            } ?: ""
        }

        val combined = "$text $server".lowercase()
        val accountType = when {
            combined.contains("real") || combined.contains("live") -> AccountType.LIVE
            else -> AccountType.DEMO
        }

        if (login.isEmpty()) warnings.add("Login ID not detected.")
        if (server.isEmpty()) warnings.add("Broker server not detected.")
        if (password.isEmpty()) warnings.add("Password not detected.")

        return ParsedCredentials(
            broker = broker,
            server = server,
            login = login,
            password = password,
            accountType = accountType,
            warnings = warnings
        )
    }
}
