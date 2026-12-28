package com.universalm5.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalm5.app.data.remote.AgentApiClient
import com.universalm5.app.data.remote.AgentWebSocketClient
import com.universalm5.app.data.remote.WsStatus
import com.universalm5.app.domain.model.AccountSummary
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.domain.model.SavedTerminal
import com.universalm5.app.ui.screens.AccountLinkingScreen
import com.universalm5.app.ui.screens.DashboardScreen
import com.universalm5.app.ui.screens.PositionsScreen
import com.universalm5.app.ui.screens.SettingsScreen
import com.universalm5.app.ui.screens.TerminalsScreen
import com.universalm5.app.ui.screens.TradeScreen
import com.universalm5.app.ui.theme.UniversalTheme
import kotlinx.coroutines.launch

enum class BottomTab(val label: String) {
    HOME("Home"),
    TRADE("Trade"),
    POSITIONS("Positions"),
    TERMINALS("Terminals"),
    SETTINGS("Settings")
}

@Composable
fun UniversalMT5Root(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val c = UniversalTheme.colors
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(BottomTab.HOME) }
    var showLinking by remember { mutableStateOf(false) }

    var companionUrl by remember { mutableStateOf("http://192.168.1.50:8765") }
    var deviceToken by remember { mutableStateOf<String?>(null) }
    var connectionState by remember { mutableStateOf(ConnectionState()) }
    var summary by remember { mutableStateOf(AccountSummary()) }
    var wsStatus by remember { mutableStateOf<WsStatus>(WsStatus.Disconnected) }
    val savedTerminals = remember { mutableListOf<SavedTerminal>() }

    val wsClient = remember {
        AgentWebSocketClient(
            onStatusChange = { status -> wsStatus = status },
            onMessage = { type, payload ->
                if (type == "account_summary") {
                    val data = payload.optJSONObject("data") ?: return@AgentWebSocketClient
                    summary = summary.copy(
                        balance = data.optDouble("balance").takeIf { !it.isNaN() },
                        equity = data.optDouble("equity").takeIf { !it.isNaN() },
                        freeMargin = data.optDouble("free_margin").takeIf { !it.isNaN() },
                        usedMargin = data.optDouble("used_margin").takeIf { !it.isNaN() },
                        floatingPnl = data.optDouble("floating_pnl").takeIf { !it.isNaN() },
                        openPositionsCount = data.optInt("open_positions_count", summary.openPositionsCount)
                    )
                }
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose { wsClient.disconnect() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (showLinking) {
                AccountLinkingScreen(
                    onConnectClick = { broker, server, login, password, type ->
                        scope.launch {
                            val client = AgentApiClient(companionUrl, deviceToken)
                            connectionState = client.connectAccount(
                                broker = broker,
                                server = server,
                                login = login,
                                password = password,
                                accountType = type.name.lowercase()
                            )
                            if (connectionState.terminalToBroker) {
                                wsClient.connect(companionUrl, deviceToken)
                            }
                            showLinking = false
                            selectedTab = BottomTab.HOME
                        }
                    }
                )
            } else {
                when (selectedTab) {
                    BottomTab.HOME -> DashboardScreen(
                        connectionState = connectionState,
                        summary = summary,
                        wsStatus = wsStatus,
                        onRefresh = {
                            scope.launch {
                                connectionState = AgentApiClient(companionUrl, deviceToken).checkHealth()
                                if (connectionState.androidToCompanion && deviceToken != null) {
                                    wsClient.connect(companionUrl, deviceToken)
                                }
                            }
                        },
                        onLinkAccount = { showLinking = true },
                        onOpenTrade = { selectedTab = BottomTab.TRADE },
                        onOpenPositions = { selectedTab = BottomTab.POSITIONS },
                        onOpenTerminals = { selectedTab = BottomTab.TERMINALS }
                    )
                    BottomTab.TRADE -> TradeScreen(connectionState = connectionState)
                    BottomTab.POSITIONS -> PositionsScreen(connectionState = connectionState)
                    BottomTab.TERMINALS -> TerminalsScreen(
                        companionUrl = companionUrl,
                        onCompanionUrlChange = { companionUrl = it },
                        onPair = { code, name ->
                            scope.launch {
                                val client = AgentApiClient(companionUrl, deviceToken)
                                val result = client.pairDevice(code, name)
                                result.onSuccess { token ->
                                    deviceToken = token
                                    connectionState = client.checkHealth()
                                    wsClient.connect(companionUrl, token)
                                }.onFailure { err ->
                                    connectionState = ConnectionState(
                                        statusCode = "PAIRING_FAILED",
                                        detail = err.message ?: "Pairing failed."
                                    )
                                }
                            }
                        },
                        savedTerminals = savedTerminals,
                        onRevokeDevice = {
                            wsClient.disconnect()
                            deviceToken = null
                            connectionState = ConnectionState(
                                statusCode = "REVOKED",
                                detail = "Device token cleared locally."
                            )
                        }
                    )
                    BottomTab.SETTINGS -> SettingsScreen(
                        darkTheme = darkTheme,
                        onToggleTheme = onToggleTheme,
                        onOpenLinking = { showLinking = true }
                    )
                }
            }
        }

        // iOS 27 floating Liquid Glass tab bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(c.glassSurface)
                    .border(width = 0.8.dp, color = c.glassBorder, shape = RoundedCornerShape(30.dp))
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomTab.entries.forEach { tab ->
                    val isSelected = !showLinking && selectedTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (isSelected) c.actionBg else c.glassSurface.copy(alpha = 0f))
                            .clickable {
                                showLinking = false
                                selectedTab = tab
                            }
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = tab.label,
                            style = TextStyle(
                                color = if (isSelected) c.actionFg else c.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.1.sp
                            )
                        )
                    }
                }
            }
        }
    }
}
