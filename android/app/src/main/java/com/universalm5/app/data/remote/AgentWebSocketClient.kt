package com.universalm5.app.data.remote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/** Pure exponential backoff policy so it can be unit-tested without a socket. */
object WsBackoff {
    const val MAX_DELAY_SECONDS: Long = 30L

    fun delaySecondsFor(attempt: Int): Long {
        if (attempt <= 0) return 0L
        val exponent = (attempt - 1).coerceAtMost(5)
        return minOf(MAX_DELAY_SECONDS, 1L shl exponent)
    }
}

sealed class WsStatus {
    data object Disconnected : WsStatus()
    data object Connecting : WsStatus()
    data object Connected : WsStatus()
    data class Reconnecting(val attempt: Int, val nextDelaySeconds: Long) : WsStatus()
    data class Error(val message: String) : WsStatus()
}

/**
 * Live WebSocket client with automatic reconnection and exponential backoff
 * connecting to windows-agent/networking/ws_manager.py.
 */
class AgentWebSocketClient(
    private val onStatusChange: (WsStatus) -> Unit,
    private val onMessage: (type: String, payload: JSONObject) -> Unit
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val running = AtomicBoolean(false)
    private val attempt = AtomicInteger(0)

    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var currentBaseUrl: String = ""
    private var currentToken: String? = null

    fun connect(baseUrl: String, bearerToken: String?) {
        val cleaned = baseUrl.trim().trimEnd('/')
        if (cleaned.isBlank()) {
            onStatusChange(WsStatus.Error("Companion URL is empty."))
            return
        }
        currentBaseUrl = cleaned
        currentToken = bearerToken
        running.set(true)
        attempt.set(0)
        reconnectJob?.cancel()
        openSocket()
    }

    fun disconnect() {
        running.set(false)
        reconnectJob?.cancel()
        reconnectJob = null
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
        onStatusChange(WsStatus.Disconnected)
    }

    private fun buildWsUrl(baseUrl: String, token: String?): String {
        val wsBase = when {
            baseUrl.startsWith("https://", ignoreCase = true) -> "wss://" + baseUrl.substring(8)
            baseUrl.startsWith("http://", ignoreCase = true) -> "ws://" + baseUrl.substring(7)
            baseUrl.startsWith("ws://", ignoreCase = true) || baseUrl.startsWith("wss://", ignoreCase = true) -> baseUrl
            else -> "ws://$baseUrl"
        }
        return if (!token.isNullOrBlank()) {
            "$wsBase/ws/live?token=$token"
        } else {
            "$wsBase/ws/live"
        }
    }

    private fun openSocket() {
        if (!running.get()) return
        onStatusChange(WsStatus.Connecting)
        val url = buildWsUrl(currentBaseUrl, currentToken)
        val reqBuilder = Request.Builder().url(url)
        currentToken?.takeIf { it.isNotBlank() }?.let {
            reqBuilder.addHeader("Authorization", "Bearer $it")
        }
        webSocket?.cancel()
        webSocket = client.newWebSocket(reqBuilder.build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                attempt.set(0)
                onStatusChange(WsStatus.Connected)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val json = JSONObject(text)
                    val type = json.optString("type", "event")
                    onMessage(type, json)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (running.get()) {
                    scheduleReconnect()
                } else {
                    onStatusChange(WsStatus.Disconnected)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (running.get()) {
                    scheduleReconnect()
                } else {
                    onStatusChange(WsStatus.Error(t.message ?: "WebSocket connection failed."))
                }
            }
        })
    }

    private fun scheduleReconnect() {
        val currentAttempt = attempt.incrementAndGet()
        val delaySec = WsBackoff.delaySecondsFor(currentAttempt)
        onStatusChange(WsStatus.Reconnecting(currentAttempt, delaySec))
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(delaySec * 1000L)
            if (running.get()) {
                openSocket()
            }
        }
    }
}
