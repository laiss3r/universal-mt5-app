package com.universalm5.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.universalm5.app.data.remote.AgentApiClient
import com.universalm5.app.domain.model.AccountSummary
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.ui.screens.AccountLinkingScreen
import com.universalm5.app.ui.screens.DashboardScreen
import com.universalm5.app.ui.screens.PositionsScreen
import com.universalm5.app.ui.screens.SettingsScreen
import com.universalm5.app.ui.screens.TerminalsScreen
import com.universalm5.app.ui.screens.TradeScreen
import kotlinx.coroutines.launch

enum class BottomTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    TRADE("Trade", Icons.Default.CandlestickChart),
    POSITIONS("Positions", Icons.Default.AccountBalanceWallet),
    TERMINALS("Terminals", Icons.Default.Computer),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
fun UniversalMT5Root(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(BottomTab.HOME) }
    var showLinking by remember { mutableStateOf(false) }

    var companionUrl by remember { mutableStateOf("http://192.168.1.50:8765") }
    var deviceToken by remember { mutableStateOf<String?>(null) }
    var connectionState by remember { mutableStateOf(ConnectionState()) }
    val summary by remember { mutableStateOf(AccountSummary()) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                BottomTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = !showLinking && selectedTab == tab,
                        onClick = {
                            showLinking = false
                            selectedTab = tab
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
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
                        onRefresh = {
                            scope.launch {
                                connectionState = AgentApiClient(companionUrl, deviceToken).checkHealth()
                            }
                        },
                        onLinkAccount = { showLinking = true }
                    )
                    BottomTab.TRADE -> TradeScreen(connectionState)
                    BottomTab.POSITIONS -> PositionsScreen(connectionState)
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
                                }.onFailure { err ->
                                    connectionState = ConnectionState(
                                        statusCode = "PAIRING_FAILED",
                                        detail = err.message ?: "Pairing failed."
                                    )
                                }
                            }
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
    }
}
