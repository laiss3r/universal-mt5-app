package com.universalm5.app.core.util

/**
 * Validates the Windows companion address typed by the user.
 *
 * The app talks plain HTTP only across private networks (LAN, Tailscale, WireGuard) or
 * to loopback, because that is the only zero-cost transport this project supports.
 * Public hosts must use HTTPS so credentials and bearer tokens are never sent in clear
 * text across the internet.
 */
object CompanionUrlValidator {

    sealed class Result {
        data class Valid(val normalized: String) : Result()
        data class Warning(val normalized: String, val message: String) : Result()
        data class Invalid(val message: String) : Result()
    }

    fun normalize(input: String): String {
        val trimmed = input.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return when {
            trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> trimmed
            trimmed.startsWith("ws://", true) -> "http://" + trimmed.substring(5)
            trimmed.startsWith("wss://", true) -> "https://" + trimmed.substring(6)
            else -> "http://$trimmed"
        }
    }

    fun validate(input: String): Result {
        val normalized = normalize(input)
        if (normalized.isEmpty()) {
            return Result.Invalid("Enter your Windows companion address, e.g. http://192.168.1.50:8765")
        }
        val host = hostOf(normalized) ?: return Result.Invalid("That address is missing a host name.")
        if (host.isBlank()) return Result.Invalid("That address is missing a host name.")

        val secure = normalized.startsWith("https://", ignoreCase = true)
        return when {
            secure -> Result.Valid(normalized)
            isPrivateHost(host) -> Result.Valid(normalized)
            else -> Result.Warning(
                normalized,
                "Plain HTTP to a public address is not private. Use HTTPS or a LAN/Tailscale/WireGuard address."
            )
        }
    }

    internal fun hostOf(url: String): String? {
        val withoutScheme = url.substringAfter("://", url)
        val hostPort = withoutScheme.substringBefore('/')
        val host = when {
            hostPort.startsWith("[") -> hostPort.substringAfter('[').substringBefore(']')
            else -> hostPort.substringBefore(':')
        }
        return host.trim().lowercase().ifBlank { null }
    }

    /** Loopback, RFC1918 LAN ranges, CGNAT (Tailscale), link-local, and private DNS suffixes. */
    fun isPrivateHost(host: String): Boolean {
        val h = host.trim().lowercase()
        if (h.isEmpty()) return false
        if (h == "localhost" || h.endsWith(".local") || h.endsWith(".ts.net") || h.endsWith(".internal")) return true

        val parts = h.split('.')
        if (parts.size == 4 && parts.all { it.toIntOrNull()?.let { n -> n in 0..255 } == true }) {
            val a = parts[0].toInt()
            val b = parts[1].toInt()
            return when {
                a == 127 -> true
                a == 10 -> true
                a == 192 && b == 168 -> true
                a == 172 && b in 16..31 -> true
                a == 169 && b == 254 -> true
                a == 100 && b in 64..127 -> true // Tailscale CGNAT range
                else -> false
            }
        }
        return false
    }
}
