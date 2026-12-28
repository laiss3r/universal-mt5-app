package com.universalm5.app.data.remote

import com.universalm5.app.domain.model.ConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Direct HTTP client communicating with the user's own Windows MT5 companion agent
 * over local Wi-Fi, Tailscale Personal, or self-hosted WireGuard.
 */
class AgentApiClient(
    private val baseUrl: String,
    private val bearerToken: String? = null
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun normalizedBase(): String = baseUrl.trimEnd('/')

    suspend fun checkHealth(): ConnectionState = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank()) {
            return@withContext ConnectionState(
                statusCode = "NOT_CONFIGURED",
                detail = "Enter your Windows companion IP or private network address."
            )
        }
        val req = Request.Builder()
            .url("${normalizedBase()}/api/v1/health")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext ConnectionState(
                        androidToCompanion = false,
                        statusCode = "HTTP_${res.code}",
                        detail = "Companion responded with HTTP ${res.code}."
                    )
                }
                val body = JSONObject(res.body?.string().orEmpty())
                val conn = body.optJSONObject("connection")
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
        val req = Request.Builder()
            .url("${normalizedBase()}/api/v1/pairing/pair")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    error("Pairing failed (HTTP ${res.code}): check the one-time code.")
                }
                JSONObject(res.body?.string().orEmpty()).getString("device_token")
            }
        }
    }

    suspend fun connectAccount(
        broker: String,
        server: String,
        login: Long,
        password: String,
        accountType: String
    ): ConnectionState = withContext(Dispatchers.IO) {
        val token = bearerToken ?: return@withContext ConnectionState(
            statusCode = "UNPAIRED",
            detail = "Pair this device with your Windows companion first."
        )
        val payload = JSONObject()
            .put("broker", broker)
            .put("server", server)
            .put("login", login)
            .put("password", password)
            .put("account_type", accountType)
        val req = Request.Builder()
            .url("${normalizedBase()}/api/v1/account/connect")
            .addHeader("Authorization", "Bearer $token")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext ConnectionState(
                        androidToCompanion = true,
                        statusCode = "HTTP_${res.code}",
                        detail = "Connection request rejected (HTTP ${res.code})."
                    )
                }
                val conn = JSONObject(res.body?.string().orEmpty())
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

    suspend fun fetchAccountSummary(): Result<JSONObject> = withContext(Dispatchers.IO) {
        val token = bearerToken ?: return@withContext Result.failure(IllegalStateException("Device not paired."))
        val req = Request.Builder()
            .url("${normalizedBase()}/api/v1/account/summary")
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code} loading account summary.")
                JSONObject(res.body?.string().orEmpty())
            }
        }
    }

    suspend fun fetchRates(symbol: String, timeframe: String, count: Int = 60): Result<String> = withContext(Dispatchers.IO) {
        val token = bearerToken ?: return@withContext Result.failure(IllegalStateException("Device not paired."))
        val req = Request.Builder()
            .url("${normalizedBase()}/api/v1/market/rates?symbol=$symbol&timeframe=$timeframe&count=$count")
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code} loading market rates.")
                res.body?.string().orEmpty()
            }
        }
    }

    suspend fun placeMarketOrder(
        symbol: String,
        side: String,
        volume: Double,
        sl: Double? = null,
        tp: Double? = null,
        idempotencyKey: String = java.util.UUID.randomUUID().toString()
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val token = bearerToken ?: return@withContext Result.failure(IllegalStateException("Device not paired."))
        val payload = JSONObject()
            .put("symbol", symbol)
            .put("side", side.lowercase())
            .put("volume", volume)
            .put("idempotency_key", idempotencyKey)
        if (sl != null) payload.put("sl", sl)
        if (tp != null) payload.put("tp", tp)
        val req = Request.Builder()
            .url("${normalizedBase()}/api/v1/trade/market")
            .addHeader("Authorization", "Bearer $token")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Order rejected (HTTP ${res.code}).")
                JSONObject(res.body?.string().orEmpty())
            }
        }
    }

    suspend fun triggerEmergencyStop(): Result<JSONObject> = withContext(Dispatchers.IO) {
        val token = bearerToken ?: return@withContext Result.failure(IllegalStateException("Device not paired."))
        val req = Request.Builder()
            .url("${normalizedBase()}/api/v1/risk/emergency-stop")
            .addHeader("Authorization", "Bearer $token")
            .post("{}".toRequestBody(jsonMedia))
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Emergency stop failed (HTTP ${res.code}).")
                JSONObject(res.body?.string().orEmpty())
            }
        }
    }
}
