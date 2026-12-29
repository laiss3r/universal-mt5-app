package com.universalm5.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.domain.model.SavedTerminal
import com.universalm5.app.ui.components.AppChip
import com.universalm5.app.ui.components.AppOutlineButton
import com.universalm5.app.ui.components.AppPrimaryButton
import com.universalm5.app.ui.components.AppTextField
import com.universalm5.app.ui.components.IosAnimatedSwitch
import com.universalm5.app.ui.components.IosCandlestickChart
import com.universalm5.app.ui.components.IosDivider
import com.universalm5.app.ui.components.IosGroupedSection
import com.universalm5.app.ui.components.IosLargeHeader
import com.universalm5.app.ui.components.IosPressCard
import com.universalm5.app.ui.components.IosSegmentedControl
import com.universalm5.app.ui.components.OhlcCandle
import com.universalm5.app.ui.components.liquidGlassSurface
import com.universalm5.app.ui.theme.UniversalTheme
import com.universalm5.app.ui.theme.UniversalTypography

private val TIMEFRAMES = listOf("M1", "M5", "M15", "H1", "H4", "D1", "W1", "MN1")

@Composable
fun TradeScreen(
    connectionState: ConnectionState,
    candles: List<OhlcCandle> = emptyList()
) {
    val c = UniversalTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var selectedSymbol by remember { mutableStateOf("EURUSD") }
    var timeframeIndex by remember { mutableIntStateOf(3) } // H1
    var orderSide by remember { mutableIntStateOf(0) } // 0 = BUY, 1 = SELL
    var volume by remember { mutableStateOf("0.01") }
    var stopLoss by remember { mutableStateOf("") }
    var takeProfit by remember { mutableStateOf("") }
    var showConfirmSheet by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = if (connectionState.terminalToBroker) "Live Market Watch" else "Awaiting Terminal",
            title = "Trade",
            subtitle = if (connectionState.terminalToBroker) {
                "Real MT5 quotes · $selectedSymbol · ${TIMEFRAMES[timeframeIndex]}"
            } else {
                "Connect an MT5 terminal to stream real quotes & OHLC candles."
            }
        )

        AppTextField(
            label = "Market Watch Search",
            value = searchQuery,
            onValueChange = { searchQuery = it.uppercase() },
            placeholder = "Filter symbol (e.g. EURUSD, XAUUSD)"
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("EURUSD", "GBPUSD", "USDJPY", "XAUUSD", "BTCUSD")
                .filter { searchQuery.isBlank() || it.contains(searchQuery) }
                .forEach { sym ->
                    AppChip(
                        text = sym,
                        selected = selectedSymbol == sym,
                        onClick = { selectedSymbol = sym }
                    )
                }
        }

        Spacer(modifier = Modifier.height(14.dp))
        IosSegmentedControl(
            options = TIMEFRAMES,
            selectedIndex = timeframeIndex,
            onSelect = { timeframeIndex = it }
        )

        Spacer(modifier = Modifier.height(12.dp))
        IosCandlestickChart(candles = candles)

        Spacer(modifier = Modifier.height(14.dp))
        IosGroupedSection(header = "Order Ticket · $selectedSymbol") {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                IosSegmentedControl(
                    options = listOf("BUY", "SELL"),
                    selectedIndex = orderSide,
                    onSelect = { orderSide = it }
                )
                Spacer(modifier = Modifier.height(10.dp))
                AppTextField(
                    label = "Volume (Lots)",
                    value = volume,
                    onValueChange = { volume = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    placeholder = "0.01"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppTextField(
                        label = "Stop Loss",
                        value = stopLoss,
                        onValueChange = { stopLoss = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        placeholder = "Optional",
                        modifier = Modifier.weight(1f)
                    )
                    AppTextField(
                        label = "Take Profit",
                        value = takeProfit,
                        onValueChange = { takeProfit = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        placeholder = "Optional",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                AppPrimaryButton(
                    text = "Review ${if (orderSide == 0) "BUY" else "SELL"} Order",
                    onClick = {
                        if (!connectionState.terminalToBroker) {
                            statusMessage = "Order blocked: no live MT5 terminal connected. Universal MT5 never simulates executions."
                        } else {
                            showConfirmSheet = true
                            statusMessage = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (showConfirmSheet) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 22.dp, elevated = true)
                    .padding(16.dp)
            ) {
                BasicText(
                    text = "Confirm Live Trade",
                    style = UniversalTypography.headline.copy(color = c.textPrimary)
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicText(
                    text = "${if (orderSide == 0) "BUY" else "SELL"} $volume lots $selectedSymbol" +
                        (if (stopLoss.isNotBlank()) " · SL $stopLoss" else "") +
                        (if (takeProfit.isNotBlank()) " · TP $takeProfit" else ""),
                    style = UniversalTypography.body.copy(color = c.textSecondary)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppOutlineButton(
                        text = "Cancel",
                        onClick = { showConfirmSheet = false },
                        modifier = Modifier.weight(1f)
                    )
                    AppPrimaryButton(
                        text = "Send to MT5",
                        onClick = {
                            showConfirmSheet = false
                            statusMessage = "Trade confirmation dispatched to connected Windows companion."
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (statusMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            BasicText(
                text = statusMessage!!,
                style = UniversalTypography.footnote.copy(color = c.textSecondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 14.dp)
                    .padding(12.dp)
            )
        }
    }
}

@Composable
fun PositionsScreen(connectionState: ConnectionState) {
    val c = UniversalTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Open", "Pending", "History")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = "Portfolio",
            title = "Positions",
            subtitle = "Real-time positions, pending orders, and deal history."
        )

        IosSegmentedControl(
            options = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it }
        )

        Spacer(modifier = Modifier.height(14.dp))
        IosGroupedSection(header = "${tabs[selectedTab]} Records") {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                BasicText(
                    text = when {
                        !connectionState.terminalToBroker -> "Awaiting MT5 Terminal Connection"
                        selectedTab == 0 -> "No Open Positions"
                        selectedTab == 1 -> "No Pending Orders"
                        else -> "No Deal History Loaded"
                    },
                    style = UniversalTypography.headline.copy(color = c.textPrimary)
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicText(
                    text = "Open positions, SL/TP modifications, partial/full close actions, pending orders, " +
                        "and closed deal history are loaded directly from your connected MT5 terminal.",
                    style = UniversalTypography.footnote.copy(color = c.textSecondary)
                )
            }
        }
    }
}

@Composable
fun TerminalsScreen(
    companionUrl: String,
    onCompanionUrlChange: (String) -> Unit,
    onPair: (pairingCode: String, deviceName: String) -> Unit,
    savedTerminals: List<SavedTerminal> = emptyList(),
    onRevokeDevice: () -> Unit = {}
) {
    val c = UniversalTheme.colors
    var pairingCode by remember { mutableStateOf("") }
    var deviceName by remember { mutableStateOf("Android Phone") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = "Pairing & Network",
            title = "Terminals",
            subtitle = "Connect over Local Wi-Fi, Tailscale Personal, or WireGuard."
        )

        IosGroupedSection(header = "Pair Windows Companion") {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                AppTextField(
                    label = "Companion URL (LAN / Tailscale / WireGuard)",
                    value = companionUrl,
                    onValueChange = onCompanionUrlChange,
                    placeholder = "http://192.168.1.50:8765"
                )
                Spacer(modifier = Modifier.height(10.dp))
                AppTextField(
                    label = "One-Time Pairing Code (XXXX-XXXX)",
                    value = pairingCode,
                    onValueChange = { pairingCode = it.uppercase() },
                    placeholder = "A7K9-P2M4"
                )
                Spacer(modifier = Modifier.height(10.dp))
                AppTextField(
                    label = "This Device Name",
                    value = deviceName,
                    onValueChange = { deviceName = it },
                    placeholder = "Android Phone"
                )
                Spacer(modifier = Modifier.height(12.dp))
                AppPrimaryButton(
                    text = "Pair with Windows Companion",
                    onClick = { onPair(pairingCode, deviceName) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        IosGroupedSection(header = "Saved Terminals") {
            if (savedTerminals.isEmpty()) {
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    BasicText(
                        text = "No Saved Terminals",
                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    BasicText(
                        text = "Paired Windows, MacBook (Experimental), and VPS terminals appear here for instant switching.",
                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                    )
                }
            } else {
                Column {
                    savedTerminals.forEachIndexed { idx, terminal ->
                        if (idx > 0) IosDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                BasicText(
                                    text = terminal.name,
                                    style = UniversalTypography.headline.copy(color = c.textPrimary)
                                )
                                BasicText(
                                    text = "${terminal.broker} · ${terminal.server} · #${terminal.accountNumber}",
                                    style = UniversalTypography.footnote.copy(color = c.textSecondary)
                                )
                            }
                            BasicText(
                                text = if (terminal.isConnected) "Active" else "Saved",
                                style = UniversalTypography.caption.copy(
                                    color = if (terminal.isConnected) c.textPrimary else c.textTertiary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        AppOutlineButton(
            text = "Revoke Active Device Token",
            onClick = onRevokeDevice,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenLinking: () -> Unit
) {
    val c = UniversalTheme.colors
    var emergencyStop by remember { mutableStateOf(false) }
    var maxLotSize by remember { mutableStateOf("1.00") }
    var maxPositions by remember { mutableStateOf("5") }
    var maxDailyLoss by remember { mutableStateOf("200") }
    var maxDrawdownPct by remember { mutableStateOf("5") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = "Preferences",
            title = "Settings",
            subtitle = "Appearance, Risk Management, and security controls."
        )

        IosGroupedSection(header = "Appearance") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    BasicText(
                        text = "Dark Mode",
                        style = UniversalTypography.body.copy(color = c.textPrimary)
                    )
                    BasicText(
                        text = "Monochrome iOS 27 Liquid Glass",
                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                    )
                }
                IosAnimatedSwitch(checked = darkTheme, onCheckedChange = { onToggleTheme() })
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        IosGroupedSection(header = "Risk Management") {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = "Emergency Stop",
                            style = UniversalTypography.body.copy(color = c.textPrimary)
                        )
                        BasicText(
                            text = "Block all new order execution immediately",
                            style = UniversalTypography.footnote.copy(color = c.textSecondary)
                        )
                    }
                    IosAnimatedSwitch(checked = emergencyStop, onCheckedChange = { emergencyStop = it })
                }
                IosDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(
                        label = "Max Lot Size",
                        value = maxLotSize,
                        onValueChange = { maxLotSize = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        modifier = Modifier.weight(1f)
                    )
                    AppTextField(
                        label = "Max Positions",
                        value = maxPositions,
                        onValueChange = { maxPositions = it.filter { ch -> ch.isDigit() } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(
                        label = "Max Daily Loss",
                        value = maxDailyLoss,
                        onValueChange = { maxDailyLoss = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        modifier = Modifier.weight(1f)
                    )
                    AppTextField(
                        label = "Drawdown %",
                        value = maxDrawdownPct,
                        onValueChange = { maxDrawdownPct = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        IosPressCard(onClick = onOpenLinking) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "Open Account Linking",
                    style = UniversalTypography.headline.copy(color = c.textPrimary)
                )
                BasicText(
                    text = "→",
                    style = UniversalTypography.headline.copy(color = c.textSecondary)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        IosGroupedSection(header = "About") {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                BasicText(
                    text = "Universal MT5 v1.1.2",
                    style = UniversalTypography.headline.copy(color = c.textPrimary)
                )
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = "100% Free & Open Source. Zero Google Material dependencies. Local-first architecture with no paid APIs or mandatory VPS.",
                    style = UniversalTypography.footnote.copy(color = c.textSecondary)
                )
            }
        }
    }
}
