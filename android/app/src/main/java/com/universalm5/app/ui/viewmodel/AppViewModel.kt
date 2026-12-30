package com.universalm5.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.universalm5.app.core.util.CompanionUrlValidator
import com.universalm5.app.data.local.AppPreferences
import com.universalm5.app.data.parse.JsonMappers
import com.universalm5.app.data.remote.AgentApiClient
import com.universalm5.app.data.remote.AgentWebSocketClient
import com.universalm5.app.data.remote.WsStatus
import com.universalm5.app.domain.model.AccountSummary
import com.universalm5.app.domain.model.AccountType
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.domain.model.DealRow
import com.universalm5.app.domain.model.ExecutionOutcome
import com.universalm5.app.domain.model.MarketSymbol
import com.universalm5.app.domain.model.PendingOrderRow
import com.universalm5.app.domain.model.PositionRow
import com.universalm5.app.domain.model.RiskSettings
import com.universalm5.app.domain.model.TerminalRow
import com.universalm5.app.ui.components.OhlcCandle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Status of one end-to-end connection check. */
enum class DiagnosticState { OK, WARN, FAIL, SKIP }

data class DiagnosticStep(
    val label: String,
    val state: DiagnosticState,
    val detail: String
)

/** Single immutable snapshot of everything the UI renders. */
data class AppUiState(
    val darkTheme: Boolean = true,
    val companionUrl: String = "",
    val deviceName: String = "Android Phone",
    val paired: Boolean = false,
    val connection: ConnectionState = ConnectionState(),
    val summary: AccountSummary = AccountSummary(),
    val wsStatus: WsStatus = WsStatus.Disconnected,
    val symbols: List<MarketSymbol> = emptyList(),
    val candles: List<OhlcCandle> = emptyList(),
    val selectedSymbol: String = "",
    val timeframe: String = "H1",
    val positions: List<PositionRow> = emptyList(),
    val pendingOrders: List<PendingOrderRow> = emptyList(),
    val history: List<DealRow> = emptyList(),
    val terminals: List<TerminalRow> = emptyList(),
    val risk: RiskSettings = RiskSettings(),
    val busy: Boolean = false,
    val banner: String? = null,
    val execution: ExecutionOutcome? = null,
    val lastSyncMillis: Long? = null,
    val diagnostics: List<DiagnosticStep> = emptyList(),
    val diagnosing: Boolean = false
)

/**
 * Owns all app state, talks to the Windows companion over HTTP + WebSocket, and keeps
 * the UI honest: no fabricated balances, prices, or execution confirmations.
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)

    private val _state = MutableStateFlow(
        AppUiState(
            darkTheme = prefs.darkTheme,
            companionUrl = prefs.companionUrl,
            deviceName = prefs.deviceName,
            paired = prefs.isPaired,
            selectedSymbol = prefs.selectedSymbol,
            timeframe = prefs.timeframe
        )
    )
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private var wsClient: AgentWebSocketClient? = null
    private var pollJob: Job? = null
    private var symbolSearchJob: Job? = null

    private var cachedApi: AgentApiClient? = null
    private var cachedKey: Pair<String, String?>? = null

    private fun api(): AgentApiClient {
        val url = _state.value.companionUrl
        val token = prefs.deviceToken
        val key = url to token
        val existing = cachedApi
        if (existing != null && cachedKey == key) return existing
        val created = AgentApiClient(url, token)
        cachedApi = created
        cachedKey = key
        return created
    }

    private fun invalidateApi() {
        cachedApi = null
        cachedKey = null
    }

    init {
        viewModelScope.launch {
            val health = api().checkHealth()
            _state.update { it.copy(connection = health) }
            if (prefs.isPaired) {
                refreshAll()
                startLiveStream()
            }
        }
    }

    // --- Preferences / appearance ---

    fun toggleTheme() {
        val next = !_state.value.darkTheme
        prefs.darkTheme = next
        _state.update { it.copy(darkTheme = next) }
    }

    /**
     * Stores the companion address in a canonical `http(s)://host:port` form so a typed
     * "192.168.1.50:8765" can never fail later with a missing-scheme network error.
     */
    fun setCompanionUrl(url: String) {
        invalidateApi()
        if (url.isBlank()) {
            _state.update { it.copy(companionUrl = "") }
            return
        }
        val validation = CompanionUrlValidator.validate(url)
        val normalized = CompanionUrlValidator.normalize(url)
        prefs.companionUrl = normalized
        val warning = when (validation) {
            is CompanionUrlValidator.Result.Invalid -> validation.message
            is CompanionUrlValidator.Result.Warning -> validation.message
            is CompanionUrlValidator.Result.Valid -> null
        }
        _state.update { it.copy(companionUrl = normalized, banner = warning) }
    }

    fun setDeviceName(name: String) {
        prefs.deviceName = name
        _state.update { it.copy(deviceName = name) }
    }

    fun clearBanner() = _state.update { it.copy(banner = null) }

    fun clearExecution() = _state.update { it.copy(execution = null) }

    // --- Pairing ---

    fun pair(pairingCode: String, deviceName: String) {
        if (pairingCode.isBlank()) {
            _state.update { it.copy(banner = "Enter the one-time pairing code shown on your Windows companion.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, banner = null) }
            api().pairDevice(pairingCode, deviceName).fold(
                onSuccess = { token ->
                    prefs.deviceToken = token
                    prefs.deviceName = deviceName
                    invalidateApi()
                    _state.update {
                        it.copy(paired = true, deviceName = deviceName, busy = false, banner = "Paired with Windows companion.")
                    }
                    refreshAll()
                    startLiveStream()
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, banner = err.message ?: "Pairing failed.") }
                }
            )
        }
    }

    fun revokePairing() {
        stopLiveStream()
        prefs.clearPairing()
        invalidateApi()
        _state.update {
            it.copy(
                paired = false,
                wsStatus = WsStatus.Disconnected,
                connection = ConnectionState(statusCode = "REVOKED", detail = "Device token removed from this phone."),
                banner = "Device unpaired locally. Re-pair on the Windows companion to reconnect."
            )
        }
    }

    // --- Account connection ---

    fun connectAccount(
        broker: String,
        server: String,
        login: Long,
        password: String,
        accountType: AccountType,
        terminalPath: String? = null
    ) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, banner = null) }
            val result = api().connectAccount(
                broker = broker,
                server = server,
                login = login,
                password = password,
                accountType = accountType,
                terminalPath = terminalPath
            )
            prefs.lastBroker = broker
            _state.update {
                it.copy(
                    busy = false,
                    connection = result,
                    banner = if (result.terminalToBroker) "Connected to $server as $login." else result.detail
                )
            }
            if (result.terminalToBroker) {
                startLiveStream()
                refreshAll()
            }
        }
    }

    fun disconnectAccount() {
        viewModelScope.launch {
            api().disconnectAccount().onFailure { err ->
                _state.update { it.copy(banner = err.message ?: "Disconnect failed.") }
            }
            val health = api().checkHealth()
            _state.update {
                it.copy(connection = health, banner = "Disconnected from broker session.")
            }
        }
    }

    // --- Live stream + polling ---

    private fun startLiveStream() {
        stopLiveStream()
        val url = _state.value.companionUrl
        val token = prefs.deviceToken ?: return
        val client = AgentWebSocketClient(
            onStatusChange = { status -> _state.update { it.copy(wsStatus = status) } },
            onMessage = { type, payload -> handleWsMessage(type, payload) }
        )
        wsClient = client
        client.connect(url, token)

        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(POLL_INTERVAL_MS)
                if (prefs.isPaired) refreshSnapshotQuietly()
            }
        }
    }

    private fun stopLiveStream() {
        wsClient?.disconnect()
        wsClient = null
        pollJob?.cancel()
        pollJob = null
    }

    private fun handleWsMessage(type: String, payload: JSONObject) {
        when (type) {
            "snapshot" -> {
                val data = payload.optJSONObject("data") ?: return
                applySnapshot(data)
            }
            "connection" -> {
                val data = payload.optJSONObject("data") ?: return
                _state.update { it.copy(connection = JsonMappers.connection(data)) }
            }
            "pong" -> {
                payload.optJSONObject("connection")?.let { conn ->
                    _state.update { it.copy(connection = JsonMappers.connection(conn)) }
                }
            }
        }
    }

    /** Applies a `/api/v1/snapshot` or WebSocket snapshot payload. */
    private fun applySnapshot(data: JSONObject) {
        val connection = JsonMappers.connection(data.optJSONObject("connection"))
        val summary = JsonMappers.accountSummary(data)
        val positions = JsonMappers.positions(data.optJSONArray("positions"))
        val risk = data.optJSONObject("risk")?.let { JsonMappers.risk(it) }
        _state.update { current ->
            current.copy(
                connection = connection,
                summary = summary,
                positions = positions,
                risk = risk ?: current.risk,
                lastSyncMillis = System.currentTimeMillis()
            )
        }
    }

    private suspend fun refreshSnapshotQuietly() {
        api().fetchSnapshot().onSuccess { snap ->
            snap.optJSONObject("data")?.let { applySnapshot(it) }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val health = api().checkHealth()
            _state.update { it.copy(connection = health, busy = false, lastSyncMillis = System.currentTimeMillis()) }
            if (!prefs.isPaired) return@launch

            refreshSnapshotQuietly()
            loadRisk()
            loadTerminals()
            loadSymbols(_state.value.symbols.isEmpty())
            loadPositionsBundle()
            if (_state.value.selectedSymbol.isNotBlank()) loadCandles(_state.value.selectedSymbol, _state.value.timeframe)
        }
    }

    fun refreshConnection() {
        viewModelScope.launch {
            val health = api().checkHealth()
            _state.update { it.copy(connection = health) }
        }
    }

    // --- Market data ---

    fun loadSymbols(force: Boolean = false) {
        if (!prefs.isPaired) return
        viewModelScope.launch {
            api().fetchSymbols().onSuccess { arr ->
                val symbols = JsonMappers.symbols(arr)
                val current = _state.value.selectedSymbol
                val chosen = when {
                    current.isNotBlank() && symbols.any { it.symbol == current } -> current
                    else -> symbols.firstOrNull()?.symbol ?: current
                }
                _state.update { it.copy(symbols = symbols, selectedSymbol = chosen) }
                if (force && chosen.isNotBlank()) loadCandles(chosen, _state.value.timeframe)
            }.onFailure { err ->
                _state.update { it.copy(banner = err.message ?: "Could not load Market Watch symbols.") }
            }
        }
    }

    /** Debounced Market Watch search: typing never bursts the companion rate limiter. */
    fun searchSymbols(query: String) {
        if (!prefs.isPaired) return
        symbolSearchJob?.cancel()
        symbolSearchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            api().fetchSymbols(query.takeIf { it.isNotBlank() }).onSuccess { arr ->
                _state.update { it.copy(symbols = JsonMappers.symbols(arr)) }
            }
        }
    }

    fun selectSymbol(symbol: String) {
        prefs.selectedSymbol = symbol
        _state.update { it.copy(selectedSymbol = symbol) }
        loadCandles(symbol, _state.value.timeframe)
    }

    fun setTimeframe(timeframe: String) {
        prefs.timeframe = timeframe
        _state.update { it.copy(timeframe = timeframe) }
        val symbol = _state.value.selectedSymbol
        if (symbol.isNotBlank()) loadCandles(symbol, timeframe)
    }

    fun loadCandles(symbol: String, timeframe: String) {
        if (!prefs.isPaired) return
        viewModelScope.launch {
            api().fetchRates(symbol, timeframe).onSuccess { arr ->
                _state.update { it.copy(candles = JsonMappers.candles(arr)) }
            }.onFailure { err ->
                _state.update { it.copy(candles = emptyList(), banner = err.message ?: "Could not load chart data.") }
            }
        }
    }

    // --- Trading ---

    fun placeOrder(
        side: String,
        volume: Double,
        stopLoss: Double?,
        takeProfit: Double?,
        confirmedLive: Boolean
    ) {
        val current = _state.value
        if (!current.connection.terminalToBroker) {
            _state.update {
                it.copy(banner = "Order blocked: no live MT5 terminal connected. Universal MT5 never simulates executions.")
            }
            return
        }
        if (current.selectedSymbol.isBlank()) {
            _state.update { it.copy(banner = "Select a symbol from Market Watch first.") }
            return
        }
        if (volume <= 0.0) {
            _state.update { it.copy(banner = "Enter a valid lot size greater than zero.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, banner = null) }
            api().placeMarketOrder(
                symbol = current.selectedSymbol,
                side = side,
                volume = volume,
                stopLoss = stopLoss,
                takeProfit = takeProfit,
                confirmLiveTrade = confirmedLive
            ).fold(
                onSuccess = { obj ->
                    val outcome = JsonMappers.execution(obj)
                    _state.update {
                        it.copy(busy = false, execution = outcome, banner = outcome.message)
                    }
                    refreshSnapshotQuietly()
                    loadPositionsBundle()
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, banner = err.message ?: "Order failed.") }
                }
            )
        }
    }

    fun modifyPosition(ticket: Long, stopLoss: Double?, takeProfit: Double?, confirmedLive: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, banner = null) }
            api().modifyPosition(ticket, stopLoss, takeProfit, confirmedLive).fold(
                onSuccess = { obj ->
                    val outcome = JsonMappers.execution(obj)
                    _state.update { it.copy(busy = false, execution = outcome, banner = outcome.message) }
                    loadPositionsBundle()
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, banner = err.message ?: "Modify failed.") }
                }
            )
        }
    }

    fun closePosition(ticket: Long, volume: Double?, confirmedLive: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, banner = null) }
            api().closePosition(ticket, volume, confirmedLive).fold(
                onSuccess = { obj ->
                    val outcome = JsonMappers.execution(obj)
                    _state.update { it.copy(busy = false, execution = outcome, banner = outcome.message) }
                    refreshSnapshotQuietly()
                    loadPositionsBundle()
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, banner = err.message ?: "Close failed.") }
                }
            )
        }
    }

    fun loadPositionsBundle() {
        if (!prefs.isPaired) return
        viewModelScope.launch {
            api().fetchPositions().onSuccess { arr ->
                _state.update { it.copy(positions = JsonMappers.positions(arr)) }
            }
            api().fetchOrders().onSuccess { arr ->
                _state.update { it.copy(pendingOrders = JsonMappers.pendingOrders(arr)) }
            }
            api().fetchHistory().onSuccess { arr ->
                _state.update { it.copy(history = JsonMappers.deals(arr)) }
            }
        }
    }

    // --- Terminals ---

    fun loadTerminals() {
        if (!prefs.isPaired) return
        viewModelScope.launch {
            api().fetchTerminals().onSuccess { arr ->
                _state.update { it.copy(terminals = JsonMappers.terminals(arr)) }
            }
        }
    }

    fun discoverTerminals() {
        viewModelScope.launch {
            api().discoverTerminals().onSuccess { arr ->
                val discovered = JsonMappers.terminals(arr)
                _state.update { current ->
                    val known = current.terminals.map { it.id }.toSet()
                    current.copy(terminals = current.terminals + discovered.filter { it.id !in known })
                }
                if (discovered.isEmpty()) {
                    _state.update { it.copy(banner = "No local MT5 installations discovered on the companion machine.") }
                }
            }.onFailure { err ->
                _state.update { it.copy(banner = err.message ?: "Discovery failed.") }
            }
        }
    }

    fun registerTerminal(name: String, path: String, platform: String) {
        if (name.isBlank() || path.isBlank()) {
            _state.update { it.copy(banner = "Terminal name and executable path are both required.") }
            return
        }
        viewModelScope.launch {
            api().registerTerminal(name, path, platform).fold(
                onSuccess = { loadTerminals() },
                onFailure = { err -> _state.update { it.copy(banner = err.message ?: "Register terminal failed.") } }
            )
        }
    }

    fun activateTerminal(terminalId: String) {
        viewModelScope.launch {
            api().activateTerminal(terminalId).fold(
                onSuccess = {
                    loadTerminals()
                    _state.update { it.copy(banner = "Active terminal switched.") }
                },
                onFailure = { err -> _state.update { it.copy(banner = err.message ?: "Activate failed.") } }
            )
        }
    }

    fun renameTerminal(terminalId: String, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            api().renameTerminal(terminalId, name).fold(
                onSuccess = { loadTerminals() },
                onFailure = { err -> _state.update { it.copy(banner = err.message ?: "Rename failed.") } }
            )
        }
    }

    fun deleteTerminal(terminalId: String) {
        viewModelScope.launch {
            api().deleteTerminal(terminalId).fold(
                onSuccess = {
                    loadTerminals()
                    _state.update { it.copy(banner = "Terminal removed.") }
                },
                onFailure = { err -> _state.update { it.copy(banner = err.message ?: "Remove failed.") } }
            )
        }
    }

    // --- Risk ---

    fun loadRisk() {
        if (!prefs.isPaired) return
        viewModelScope.launch {
            api().fetchRisk().onSuccess { obj ->
                _state.update { it.copy(risk = JsonMappers.risk(obj)) }
            }
        }
    }

    fun saveRisk(updated: RiskSettings) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            api().saveRisk(JsonMappers.riskToJson(updated)).fold(
                onSuccess = { obj ->
                    _state.update {
                        it.copy(busy = false, risk = JsonMappers.risk(obj), banner = "Risk settings saved on the companion.")
                    }
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, banner = err.message ?: "Could not save risk settings.") }
                }
            )
        }
    }

    fun emergencyStop() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            api().triggerEmergencyStop().fold(
                onSuccess = { obj ->
                    _state.update {
                        it.copy(
                            busy = false,
                            risk = JsonMappers.risk(obj),
                            banner = "Emergency stop ACTIVE — all new orders are blocked."
                        )
                    }
                },
                onFailure = { err ->
                    _state.update { it.copy(busy = false, banner = err.message ?: "Emergency stop failed.") }
                }
            )
        }
    }

    // --- End-to-end connection diagnostics ---

    /**
     * Walks the whole chain — address → phone↔companion → pairing token → companion↔terminal →
     * terminal↔broker → WebSocket → market data → chart data → risk policy — and reports the real
     * result of every hop. Nothing is assumed or faked: each step reflects an actual HTTP/WS call.
     */
    fun runDiagnostics() {
        if (_state.value.diagnosing) return
        viewModelScope.launch {
            val steps = mutableListOf<DiagnosticStep>()

            fun push(state: DiagnosticState, label: String, detail: String) {
                steps.add(DiagnosticStep(label, state, detail))
                _state.update { it.copy(diagnostics = steps.toList()) }
            }

            _state.update { it.copy(diagnosing = true, diagnostics = emptyList()) }

            val rawUrl = _state.value.companionUrl
            when (val validated = CompanionUrlValidator.validate(rawUrl)) {
                is CompanionUrlValidator.Result.Invalid ->
                    push(DiagnosticState.FAIL, "Companion address", validated.message)
                is CompanionUrlValidator.Result.Warning ->
                    push(DiagnosticState.WARN, "Companion address", validated.message)
                is CompanionUrlValidator.Result.Valid ->
                    push(DiagnosticState.OK, "Companion address", validated.normalized)
            }
            if (steps.any { it.state == DiagnosticState.FAIL }) {
                _state.update { it.copy(diagnosing = false) }
                return@launch
            }

            val health = api().checkHealth()
            _state.update { it.copy(connection = health) }
            if (health.androidToCompanion) {
                push(DiagnosticState.OK, "Phone → companion", "Companion reachable (${health.statusCode}).")
            } else {
                push(
                    DiagnosticState.FAIL,
                    "Phone → companion",
                    "${health.detail} Check that the companion is running and bound to 0.0.0.0."
                )
            }

            push(
                if (health.companionToTerminal) DiagnosticState.OK else DiagnosticState.FAIL,
                "Companion → MT5 terminal",
                if (health.companionToTerminal) "MT5 terminal attached." else "No MT5 terminal attached on the PC yet."
            )
            push(
                if (health.terminalToBroker) DiagnosticState.OK else DiagnosticState.WARN,
                "Terminal → broker",
                if (health.terminalToBroker) "Broker session authorized." else "Sign in to the broker on the MT5 terminal."
            )

            if (!prefs.isPaired) {
                push(
                    DiagnosticState.FAIL,
                    "Pairing token",
                    "Not paired. Generate a one-time code on the PC, then pair in the Terminals tab."
                )
                _state.update { it.copy(diagnosing = false) }
                return@launch
            }
            push(DiagnosticState.OK, "Pairing token", "Stored encrypted with Android Keystore.")

            val snapshot = api().fetchSnapshot()
            snapshot.fold(
                onSuccess = { snap ->
                    val data = snap.optJSONObject("data")
                    val account = data?.optJSONObject("account")
                    push(
                        if (account != null) DiagnosticState.OK else DiagnosticState.WARN,
                        "Authenticated snapshot",
                        if (account != null) {
                            "Balance ${account.optDouble("balance")} ${account.optString("currency")}"
                        } else {
                            "Authorized, but no account is connected yet."
                        }
                    )
                },
                onFailure = { err ->
                    push(DiagnosticState.FAIL, "Authenticated snapshot", err.message ?: "Request failed.")
                }
            )

            push(
                when (val ws = _state.value.wsStatus) {
                    is WsStatus.Connected -> DiagnosticState.OK
                    is WsStatus.Connecting, is WsStatus.Reconnecting -> DiagnosticState.WARN
                    else -> DiagnosticState.FAIL
                },
                "Live WebSocket stream",
                when (val ws = _state.value.wsStatus) {
                    is WsStatus.Connected -> "Connected to /ws/live."
                    is WsStatus.Connecting -> "Still connecting…"
                    is WsStatus.Reconnecting -> "Reconnecting (attempt ${ws.attempt}, next retry in ${ws.nextDelaySeconds}s)."
                    is WsStatus.Error -> ws.message
                    WsStatus.Disconnected -> "Disconnected — pull to refresh or re-pair."
                }
            )

            api().fetchSymbols().fold(
                onSuccess = { arr ->
                    push(
                        if (arr.length() > 0) DiagnosticState.OK else DiagnosticState.WARN,
                        "Market Watch",
                        "${arr.length()} symbols returned by the terminal."
                    )
                },
                onFailure = { err -> push(DiagnosticState.FAIL, "Market Watch", err.message ?: "Symbols request failed.") }
            )

            val symbol = _state.value.selectedSymbol
            if (symbol.isBlank()) {
                push(DiagnosticState.SKIP, "Chart data", "No symbol selected yet.")
            } else {
                api().fetchRates(symbol, _state.value.timeframe).fold(
                    onSuccess = { arr ->
                        push(
                            if (arr.length() > 0) DiagnosticState.OK else DiagnosticState.WARN,
                            "Chart data",
                            "${arr.length()} ${_state.value.timeframe} candles for $symbol."
                        )
                    },
                    onFailure = { err -> push(DiagnosticState.FAIL, "Chart data", err.message ?: "Rates request failed.") }
                )
            }

            api().fetchRisk().fold(
                onSuccess = { obj ->
                    val risk = JsonMappers.risk(obj)
                    push(
                        if (risk.emergencyStopActive) DiagnosticState.WARN else DiagnosticState.OK,
                        "Risk policy",
                        if (risk.emergencyStopActive) {
                            "EMERGENCY STOP is active — new orders are blocked."
                        } else {
                            "Max ${risk.maxLotSize} lots · ${risk.maxOpenPositions} positions."
                        }
                    )
                },
                onFailure = { err -> push(DiagnosticState.FAIL, "Risk policy", err.message ?: "Risk request failed.") }
            )

            _state.update { it.copy(diagnosing = false) }
        }
    }

    override fun onCleared() {
        stopLiveStream()
        super.onCleared()
    }

    companion object {
        private const val POLL_INTERVAL_MS = 4_000L
        private const val SEARCH_DEBOUNCE_MS = 350L
    }
}
