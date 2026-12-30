package com.universalm5.app.data.remote

import com.universalm5.app.domain.model.AccountType
import com.universalm5.app.domain.model.ConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Direct HTTP client communicating with the user's own Windows MT5 companion agent
 * over local Wi-Fi, Tailscale Personal, or self-hosted WireGuard.
 *
 * No third-party backend, no relay, no paid service is involved at any point.
 */
class AgentApiClient(
    baseUrl: String,
    private val bearerToken: String? = null
) {
    /** OkHttp requires an explicit scheme — a bare "192.168.1.50:8765" would throw otherwise. */
    private val baseUrl: String = normalizeBaseUrl(baseUrl)

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun normalizedBase(): String = baseUrl.trimEnd('/')

    companion object {
        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return ""
            return when {
                trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> trimmed
                trimmed.startsWith("ws://", true) -> "http://" + trimmed.substring(5)
                trimmed.startsWith("wss://", true) -> "https://" + trimmed.substring(6)
                else -> "http://$trimmed"
            }
        }
    }

    private fun authed(path: String): Request.Builder {
        val builder = Request.Builder().url("${normalizedBase()}$path")
        bearerToken?.takeIf { it.isNotBlank() }?.let { builder.addHeader("Authorization", "Bearer $it") }
        return builder
    }

    private fun requireToken(): String? = bearerToken?.takeIf { it.isNotBlank() }

    private suspend fun getObject(path: String): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(authed(path).get().build()).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) error(errorMessage(res.code, body))
                JSONObject(body)
            }
        }
    }

    private suspend fun getArray(path: String): Result<JSONArray> = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(authed(path).get().build()).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) error(errorMessage(res.code, body))
                JSONArray(body)
            }
        }
    }

    private suspend fun sendJson(
        path: String,
        payload: JSONObject,
        method: String = "POST"
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val body = payload.toString().toRequestBody(jsonMedia)
            val builder = authed(path)
            when (method) {
                "PUT" -> builder.put(body)
                "PATCH" -> builder.patch(body)
                "DELETE" -> builder.delete()
                else -> builder.post(body)
            }
            client.newCall(builder.build()).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) error(errorMessage(res.code, text))
                if (text.isBlank()) JSONObject() else JSONObject(text)
            }
        }
    }

    private suspend fun delete(path: String): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(authed(path).delete().build()).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) error(errorMessage(res.code, text))
                if (text.isBlank()) JSONObject() else JSONObject(text)
            }
        }
    }

    /** Surfaces the agent's own honest error detail (e.g. risk violations) instead of a bare status code. */
    private fun errorMessage(code: Int, body: String): String {
        val detail = runCatching { JSONObject(body).optString("detail") }.getOrNull()
        return when {
            !detail.isNullOrBlank() -> detail
            code == 401 -> "Device token rejected. Re-pair with your Windows companion."
            else -> "Companion responded with HTTP $code."
        }
    }

    // --- Health & pairing ---

    suspend fun checkHealth(): ConnectionState = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank()) {
            return@withContext ConnectionState(
                statusCode = "NOT_CONFIGURED",
                detail = "Enter your Windows companion IP or private network address."
            )
        }
        runCatching {
            client.newCall(Request.Builder().url("${normalizedBase()}/api/v1/health").get().build())
                .execute().use { res ->
                    if (!res.isSuccessful) {
                        return@withContext ConnectionState(
                            androidToCompanion = false,
                            statusCode = "HTTP_${res.code}",
                            detail = "Companion responded with HTTP ${res.code}."
                        )
                    }
                    val conn = JSONObject(res.body?.string().orEmpty()).optJSONObject("connection")
                    ConnectionState(
                        androidToCompanion = true,
                        companionToTerminal = conn?.optBoolean("companion_to_terminal") ?: false,
                        terminalToBroker = conn?.optBoolean("terminal_to_broker") ?: false,
                        statusCode = conn?.optString("status_code") ?: "UNKNOWN",
                        detail = conn?.optString("detail") ?: "Connected to companion."
                    )
                }
        }.getOrElse { err ->
            ConnectionState(
                androidToCompanion = false,
                statusCode = "AGENT_UNAVAILABLE",
                detail = err.message ?: "Unable to reach companion agent."
            )
        }
    }

    suspend fun pairDevice(pairingCode: String, deviceName: String): Result<String> = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("pairing_code", pairingCode.trim())
            .put("device_name", deviceName.trim())
            .put("device_platform", "android")
        runCatching {
            client.newCall(
                Request.Builder()
                    .url("${normalizedBase()}/api/v1/pairing/pair")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
            ).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val detail = runCatching { JSONObject(text).optString("detail") }.getOrNull()
                    error(detail?.takeIf { it.isNotBlank() } ?: "Pairing failed (HTTP ${res.code}).")
                }
                JSONObject(text).getString("device_token")
            }
        }
    }

    suspend fun listDevices(): Result<JSONArray> = getArray("/api/v1/devices")

    suspend fun revokeDevice(deviceId: String): Result<JSONObject> = delete("/api/v1/devices/$deviceId")

    // --- Account ---

    suspend fun connectAccount(
        broker: String,
        server: String,
        login: Long,
        password: String,
        accountType: AccountType,
        terminalPath: String? = null,
        saveCredentials: Boolean = true
    ): ConnectionState = withContext(Dispatchers.IO) {
        val token = requireToken() ?: return@withContext ConnectionState(
            androidToCompanion = false,
            statusCode = "UNPAIRED",
            detail = "Pair this device with your Windows companion first."
        )
        val payload = JSONObject()
            .put("broker", broker)
            .put("server", server)
            .put("login", login)
            .put("password", password)
            .put("account_type", accountType.name.lowercase())
            .put("save_credentials", saveCredentials)
        if (!terminalPath.isNullOrBlank()) payload.put("terminal_path", terminalPath)

        runCatching {
            client.newCall(
                Request.Builder()
                    .url("${normalizedBase()}/api/v1/account/connect")
                    .addHeader("Authorization", "Bearer $token")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
            ).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext ConnectionState(
                        androidToCompanion = true,
                        statusCode = "HTTP_${res.code}",
                        detail = errorMessage(res.code, text)
                    )
                }
                val conn = JSONObject(text)
                ConnectionState(
                    androidToCompanion = conn.optBoolean("android_to_companion", true),
                    companionToTerminal = conn.optBoolean("companion_to_terminal", false),
                    terminalToBroker = conn.optBoolean("terminal_to_broker", false),
                    statusCode = conn.optString("status_code", "UNKNOWN"),
                    detail = conn.optString("detail", "")
                )
            }
        }.getOrElse { err ->
            ConnectionState(
                androidToCompanion = false,
                statusCode = "AGENT_UNAVAILABLE",
                detail = err.message ?: "Network error contacting companion."
            )
        }
    }

    suspend fun disconnectAccount(): Result<JSONObject> = sendJson("/api/v1/account/disconnect", JSONObject())

    suspend fun fetchSnapshot(): Result<JSONObject> = getObject("/api/v1/snapshot")

    suspend fun fetchAccountSummary(): Result<JSONObject> = getObject("/api/v1/account/summary")

    // --- Market data ---

    suspend fun fetchSymbols(search: String? = null): Result<JSONArray> {
        val path = if (search.isNullOrBlank()) {
            "/api/v1/market/symbols"
        } else {
            "/api/v1/market/symbols?search=${java.net.URLEncoder.encode(search, "UTF-8")}"
        }
        return getArray(path)
    }

    suspend fun fetchRates(symbol: String, timeframe: String, count: Int = 120): Result<JSONArray> {
        val encoded = java.net.URLEncoder.encode(symbol, "UTF-8")
        return getArray("/api/v1/market/rates?symbol=$encoded&timeframe=$timeframe&count=$count")
    }

    // --- Positions, orders, history ---

    suspend fun fetchPositions(): Result<JSONArray> = getArray("/api/v1/positions")

    suspend fun fetchOrders(): Result<JSONArray> = getArray("/api/v1/orders")

    suspend fun fetchHistory(days: Int = 30): Result<JSONArray> = getArray("/api/v1/history/deals?days=$days")

    // --- Trading (always explicit about live confirmation) ---

    suspend fun placeMarketOrder(
        symbol: String,
        side: String,
        volume: Double,
        stopLoss: Double? = null,
        takeProfit: Double? = null,
        confirmLiveTrade: Boolean = false,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): Result<JSONObject> {
        val payload = JSONObject()
            .put("idempotency_key", idempotencyKey)
            .put("symbol", symbol)
            .put("side", side.uppercase())
            .put("volume", volume)
            .put("confirm_live_trade", confirmLiveTrade)
        stopLoss?.let { payload.put("sl", it) }
        takeProfit?.let { payload.put("tp", it) }
        return sendJson("/api/v1/trade/market", payload)
    }

    suspend fun modifyPosition(
        ticket: Long,
        stopLoss: Double?,
        takeProfit: Double?,
        confirmLiveTrade: Boolean = false,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): Result<JSONObject> {
        val payload = JSONObject()
            .put("idempotency_key", idempotencyKey)
            .put("ticket", ticket)
            .put("confirm_live_trade", confirmLiveTrade)
        stopLoss?.let { payload.put("sl", it) }
        takeProfit?.let { payload.put("tp", it) }
        return sendJson("/api/v1/positions/modify", payload)
    }

    suspend fun closePosition(
        ticket: Long,
        volume: Double? = null,
        confirmLiveTrade: Boolean = false,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): Result<JSONObject> {
        val payload = JSONObject()
            .put("idempotency_key", idempotencyKey)
            .put("ticket", ticket)
            .put("confirm_live_trade", confirmLiveTrade)
        volume?.let { payload.put("volume", it) }
        return sendJson("/api/v1/positions/close", payload)
    }

    // --- Terminals ---

    suspend fun fetchTerminals(): Result<JSONArray> = getArray("/api/v1/terminals")

    suspend fun discoverTerminals(): Result<JSONArray> = getArray("/api/v1/terminals/discover")

    suspend fun registerTerminal(name: String, path: String, platform: String): Result<JSONObject> {
        val payload = JSONObject()
            .put("name", name)
            .put("path", path)
            .put("platform", platform)
        return sendJson("/api/v1/terminals", payload)
    }

    suspend fun activateTerminal(terminalId: String): Result<JSONObject> =
        sendJson("/api/v1/terminals/$terminalId/activate", JSONObject())

    suspend fun renameTerminal(terminalId: String, name: String): Result<JSONObject> =
        sendJson("/api/v1/terminals/$terminalId", JSONObject().put("name", name), method = "PATCH")

    suspend fun deleteTerminal(terminalId: String): Result<JSONObject> = delete("/api/v1/terminals/$terminalId")

    // --- Risk ---

    suspend fun fetchRisk(): Result<JSONObject> = getObject("/api/v1/risk")

    suspend fun saveRisk(payload: JSONObject): Result<JSONObject> = sendJson("/api/v1/risk", payload, method = "PUT")

    suspend fun triggerEmergencyStop(): Result<JSONObject> =
        sendJson("/api/v1/risk/emergency-stop", JSONObject())

    // --- Audit ---

    suspend fun fetchAudit(limit: Int = 100): Result<JSONArray> = getArray("/api/v1/audit?limit=$limit")

    // --- Credentials ---

    suspend fun parseCredentials(rawText: String): Result<JSONObject> =
        sendJson("/api/v1/credentials/parse", JSONObject().put("raw_text", rawText))
}
