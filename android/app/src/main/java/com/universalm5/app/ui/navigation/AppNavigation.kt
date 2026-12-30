package com.universalm5.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalm5.app.ui.screens.AccountLinkingScreen
import com.universalm5.app.ui.screens.DashboardScreen
import com.universalm5.app.ui.screens.PositionsScreen
import com.universalm5.app.ui.screens.SettingsScreen
import com.universalm5.app.ui.screens.TerminalsScreen
import com.universalm5.app.ui.screens.TradeScreen
import com.universalm5.app.ui.screens.TutorialScreen
import com.universalm5.app.ui.theme.UniversalTheme
import com.universalm5.app.ui.theme.UniversalTypography
import com.universalm5.app.ui.viewmodel.AppViewModel

enum class BottomTab(val label: String) {
    HOME("Home"),
    TRADE("Trade"),
    POSITIONS("Positions"),
    TERMINALS("Terminals"),
    SETTINGS("Settings")
}

@Composable
fun UniversalMT5Root(viewModel: AppViewModel) {
    val c = UniversalTheme.colors
    val state by viewModel.state.collectAsState()
    var selectedTab by remember { mutableStateOf(BottomTab.HOME) }
    var showLinking by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        val banner = state.banner
        if (banner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.glassElevated)
                    .border(0.8.dp, c.glassBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = banner,
                    style = UniversalTypography.footnote.copy(color = c.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.height(0.dp))
                BasicText(
                    text = "Dismiss",
                    style = UniversalTypography.caption.copy(
                        color = c.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier
                        .clickable { viewModel.clearBanner() }
                        .padding(start = 10.dp)
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (showGuide) {
                TutorialScreen(
                    paired = state.paired,
                    onOpenTerminals = {
                        showGuide = false
                        selectedTab = BottomTab.TERMINALS
                    },
                    onOpenLinking = {
                        showGuide = false
                        showLinking = true
                    },
                    onBack = { showGuide = false }
                )
            } else if (showLinking) {
                AccountLinkingScreen(
                    terminals = state.terminals,
                    initialBroker = "",
                    busy = state.busy,
                    onConnectClick = { broker, server, login, password, type, terminalPath ->
                        viewModel.connectAccount(
                            broker = broker,
                            server = server,
                            login = login,
                            password = password,
                            accountType = type,
                            terminalPath = terminalPath
                        )
                        showLinking = false
                        selectedTab = BottomTab.HOME
                    },
                    onCancel = { showLinking = false }
                )
            } else {
                when (selectedTab) {
                    BottomTab.HOME -> DashboardScreen(
                        connectionState = state.connection,
                        summary = state.summary,
                        wsStatus = state.wsStatus,
                        onRefresh = { viewModel.refreshAll() },
                        onLinkAccount = { showLinking = true },
                        onOpenTrade = { selectedTab = BottomTab.TRADE },
                        onOpenPositions = { selectedTab = BottomTab.POSITIONS },
                        onOpenTerminals = { selectedTab = BottomTab.TERMINALS },
                        onOpenGuide = { showGuide = true }
                    )

                    BottomTab.TRADE -> TradeScreen(
                        connectionState = state.connection,
                        symbols = state.symbols,
                        selectedSymbol = state.selectedSymbol,
                        timeframe = state.timeframe,
                        candles = state.candles,
                        busy = state.busy,
                        onSearchSymbols = { query -> viewModel.searchSymbols(query) },
                        onSelectSymbol = { symbol -> viewModel.selectSymbol(symbol) },
                        onSelectTimeframe = { timeframe -> viewModel.setTimeframe(timeframe) },
                        onPlaceOrder = { side, volume, sl, tp, confirmed ->
                            viewModel.placeOrder(side, volume, sl, tp, confirmed)
                        }
                    )

                    BottomTab.POSITIONS -> PositionsScreen(
                        connectionState = state.connection,
                        positions = state.positions,
                        pendingOrders = state.pendingOrders,
                        history = state.history,
                        busy = state.busy,
                        onRefresh = { viewModel.loadPositionsBundle() },
                        onModifyPosition = { ticket, sl, tp ->
                            viewModel.modifyPosition(ticket, sl, tp, confirmedLive = true)
                        },
                        onClosePosition = { ticket, volume ->
                            viewModel.closePosition(ticket, volume, confirmedLive = true)
                        }
                    )

                    BottomTab.TERMINALS -> TerminalsScreen(
                        companionUrl = state.companionUrl,
                        onCompanionUrlChange = { viewModel.setCompanionUrl(it) },
                        deviceName = state.deviceName,
                        onDeviceNameChange = { viewModel.setDeviceName(it) },
                        paired = state.paired,
                        busy = state.busy,
                        terminals = state.terminals,
                        onPair = { code, name -> viewModel.pair(code, name) },
                        onDiscover = { viewModel.discoverTerminals() },
                        onRegister = { name, path, platform -> viewModel.registerTerminal(name, path, platform) },
                        onActivate = { id -> viewModel.activateTerminal(id) },
                        onRename = { id, name -> viewModel.renameTerminal(id, name) },
                        onDelete = { id -> viewModel.deleteTerminal(id) },
                        onRevokeDevice = { viewModel.revokePairing() },
                        diagnostics = state.diagnostics,
                        diagnosing = state.diagnosing,
                        onRunDiagnostics = { viewModel.runDiagnostics() },
                        onOpenGuide = { showGuide = true }
                    )

                    BottomTab.SETTINGS -> SettingsScreen(
                        darkTheme = state.darkTheme,
                        onToggleTheme = { viewModel.toggleTheme() },
                        paired = state.paired,
                        connection = state.connection,
                        risk = state.risk,
                        busy = state.busy,
                        onSaveRisk = { risk -> viewModel.saveRisk(risk) },
                        onEmergencyStop = { viewModel.emergencyStop() },
                        onDisconnectAccount = { viewModel.disconnectAccount() },
                        onOpenLinking = { showLinking = true },
                        onOpenGuide = { showGuide = true },
                        onOpenAuthor = {
                            runCatching { uriHandler.openUri("https://github.com/laiss3r") }
                        }
                    )
                }
            }
        }

        // iOS 27 floating Liquid Glass tab bar — padded clear of the gesture navigation bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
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
                    val isSelected = !showLinking && !showGuide && selectedTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (isSelected) c.actionBg else c.glassSurface.copy(alpha = 0f))
                            .clickable {
                                showLinking = false
                                showGuide = false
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
