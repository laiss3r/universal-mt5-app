package com.universalm5.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.domain.model.DealRow
import com.universalm5.app.domain.model.MarketSymbol
import com.universalm5.app.domain.model.PendingOrderRow
import com.universalm5.app.domain.model.PositionRow
import com.universalm5.app.domain.model.RiskSettings
import com.universalm5.app.domain.model.TerminalRow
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
import com.universalm5.app.ui.viewmodel.DiagnosticState
import com.universalm5.app.ui.viewmodel.DiagnosticStep

private val TIMEFRAMES = listOf("M1", "M5", "M15", "M30", "H1", "H4", "D1", "W1", "MN1")

private fun fmt(value: Double?, digits: Int = 2): String =
    if (value == null) "—" else String.format("%.${digits}f", value)

@Composable
fun TradeScreen(
    connectionState: ConnectionState,
    symbols: List<MarketSymbol>,
    selectedSymbol: String,
    timeframe: String,
    candles: List<OhlcCandle>,
    busy: Boolean,
    onSearchSymbols: (String) -> Unit,
    onSelectSymbol: (String) -> Unit,
    onSelectTimeframe: (String) -> Unit,
    onPlaceOrder: (side: String, volume: Double, stopLoss: Double?, takeProfit: Double?, confirmedLive: Boolean) -> Unit
) {
    val c = UniversalTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var orderSide by remember { mutableIntStateOf(0) }
    var volume by remember { mutableStateOf("0.01") }
    var stopLoss by remember { mutableStateOf("") }
    var takeProfit by remember { mutableStateOf("") }
    var showConfirmSheet by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val timeframeIndex = TIMEFRAMES.indexOf(timeframe).coerceAtLeast(4)
    var localTimeframeIndex by remember(timeframe) { mutableIntStateOf(timeframeIndex) }
    val activeSymbol = symbols.firstOrNull { it.symbol == selectedSymbol }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = if (connectionState.terminalToBroker) "Live Market Watch" else "Awaiting Terminal",
            title = "Trade",
            subtitle = when {
                !connectionState.terminalToBroker -> "Connect an MT5 terminal to stream real quotes and OHLC candles."
                selectedSymbol.isBlank() -> "Loading symbols from your terminal…"
                else -> "$selectedSymbol · $timeframe · bid ${fmt(activeSymbol?.bid, 5)} · ask ${fmt(activeSymbol?.ask, 5)}"
            }
        )

        AppTextField(
            label = "Market Watch Search",
            value = searchQuery,
            onValueChange = {
                searchQuery = it.uppercase()
                onSearchSymbols(it)
            },
            placeholder = "Filter symbol (e.g. EURUSD, XAUUSD)"
        )

        Spacer(modifier = Modifier.height(10.dp))
        if (symbols.isEmpty()) {
            BasicText(
                text = if (connectionState.terminalToBroker) {
                    "No symbols returned by the terminal yet."
                } else {
                    "Symbols appear here once an MT5 terminal is connected."
                },
                style = UniversalTypography.footnote.copy(color = c.textSecondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 14.dp)
                    .padding(12.dp)
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                symbols.take(24).forEach { entry ->
                    AppChip(
                        text = entry.symbol,
                        selected = selectedSymbol == entry.symbol,
                        onClick = { onSelectSymbol(entry.symbol) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        IosSegmentedControl(
            options = listOf("M1", "M5", "M15", "M30", "H1", "H4", "D1", "W1", "MN1"),
            selectedIndex = localTimeframeIndex,
            onSelect = { idx ->
                localTimeframeIndex = idx
                onSelectTimeframe(TIMEFRAMES[idx])
            }
        )

        Spacer(modifier = Modifier.height(12.dp))
        IosCandlestickChart(candles = candles)

        Spacer(modifier = Modifier.height(14.dp))
        IosGroupedSection(header = "Order Ticket · ${selectedSymbol.ifBlank { "No Symbol" }}") {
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
                    text = if (busy) "Sending…" else "Review ${if (orderSide == 0) "BUY" else "SELL"} Order",
                    onClick = {
                        val parsedVolume = volume.toDoubleOrNull()
                        when {
                            !connectionState.terminalToBroker ->
                                feedback = "Order blocked: no live MT5 terminal connected. Universal MT5 never simulates executions."
                            selectedSymbol.isBlank() -> feedback = "Select a symbol from Market Watch first."
                            parsedVolume == null || parsedVolume <= 0.0 ->
                                feedback = "Enter a lot size greater than zero."
                            else -> {
                                feedback = null
                                showConfirmSheet = true
                            }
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
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = "This sends a real order to your connected MT5 terminal.",
                    style = UniversalTypography.footnote.copy(color = c.textTertiary)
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
                            onPlaceOrder(
                                if (orderSide == 0) "BUY" else "SELL",
                                volume.toDoubleOrNull() ?: 0.0,
                                stopLoss.toDoubleOrNull(),
                                takeProfit.toDoubleOrNull(),
                                true
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val message = feedback
        if (message != null) {
            Spacer(modifier = Modifier.height(10.dp))
            BasicText(
                text = message,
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
fun PositionsScreen(
    connectionState: ConnectionState,
    positions: List<PositionRow>,
    pendingOrders: List<PendingOrderRow>,
    history: List<DealRow>,
    busy: Boolean,
    onRefresh: () -> Unit,
    onModifyPosition: (ticket: Long, stopLoss: Double?, takeProfit: Double?) -> Unit,
    onClosePosition: (ticket: Long, volume: Double?) -> Unit
) {
    val c = UniversalTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingTicket by remember { mutableStateOf<Long?>(null) }
    var editSl by remember { mutableStateOf("") }
    var editTp by remember { mutableStateOf("") }
    var closingTicket by remember { mutableStateOf<Long?>(null) }
    var closeVolume by remember { mutableStateOf("") }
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
            subtitle = when {
                !connectionState.terminalToBroker -> "Awaiting MT5 terminal connection."
                else -> "${positions.size} open · ${pendingOrders.size} pending · ${history.size} deals"
            }
        )

        IosSegmentedControl(
            options = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it }
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppOutlineButton(
                text = "Refresh",
                onClick = onRefresh,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedTab == 0) {
            if (positions.isEmpty()) {
                EmptyState(
                    title = if (connectionState.terminalToBroker) "No Open Positions" else "Awaiting MT5 Terminal Connection",
                    body = "Open positions are loaded live from your connected MT5 terminal."
                )
            } else {
                positions.forEach { position ->
                    IosPressCard(modifier = Modifier.padding(vertical = 4.dp)) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = "${position.side} ${position.symbol}",
                                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                                    )
                                    BasicText(
                                        text = "Ticket ${position.ticket} · ${position.volume} lots",
                                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                                    )
                                }
                                BasicText(
                                    text = fmt(position.profit),
                                    style = UniversalTypography.headline.copy(
                                        color = c.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            BasicText(
                                text = "Open ${fmt(position.openPrice, 5)} · Now ${fmt(position.currentPrice, 5)} · " +
                                    "SL ${fmt(position.stopLoss, 5)} · TP ${fmt(position.takeProfit, 5)}",
                                style = UniversalTypography.caption.copy(color = c.textTertiary)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppChip(
                                    text = "Modify SL/TP",
                                    selected = editingTicket == position.ticket,
                                    onClick = {
                                        editingTicket = if (editingTicket == position.ticket) null else position.ticket
                                        editSl = position.stopLoss?.toString().orEmpty()
                                        editTp = position.takeProfit?.toString().orEmpty()
                                    }
                                )
                                AppChip(
                                    text = "Close",
                                    selected = closingTicket == position.ticket,
                                    onClick = {
                                        closingTicket = if (closingTicket == position.ticket) null else position.ticket
                                        closeVolume = ""
                                    }
                                )
                            }

                            if (editingTicket == position.ticket) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppTextField(
                                        label = "New SL",
                                        value = editSl,
                                        onValueChange = { editSl = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                        placeholder = "0 = none",
                                        modifier = Modifier.weight(1f)
                                    )
                                    AppTextField(
                                        label = "New TP",
                                        value = editTp,
                                        onValueChange = { editTp = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                        placeholder = "0 = none",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                AppPrimaryButton(
                                    text = if (busy) "Saving…" else "Save SL/TP",
                                    onClick = {
                                        editingTicket = null
                                        onModifyPosition(
                                            position.ticket,
                                            editSl.toDoubleOrNull()?.takeIf { it > 0.0 },
                                            editTp.toDoubleOrNull()?.takeIf { it > 0.0 }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (closingTicket == position.ticket) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AppTextField(
                                    label = "Volume to close (blank = full position)",
                                    value = closeVolume,
                                    onValueChange = { closeVolume = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    placeholder = "Full close"
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppOutlineButton(
                                        text = "Cancel",
                                        onClick = { closingTicket = null },
                                        modifier = Modifier.weight(1f)
                                    )
                                    AppPrimaryButton(
                                        text = if (busy) "Closing…" else "Confirm Close",
                                        onClick = {
                                            closingTicket = null
                                            onClosePosition(position.ticket, closeVolume.toDoubleOrNull())
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (selectedTab == 1) {
            if (pendingOrders.isEmpty()) {
                EmptyState(
                    title = if (connectionState.terminalToBroker) "No Pending Orders" else "Awaiting MT5 Terminal Connection",
                    body = "Pending limit/stop orders appear here straight from the terminal."
                )
            } else {
                pendingOrders.forEach { order ->
                    IosPressCard(modifier = Modifier.padding(vertical = 4.dp)) {
                        Column {
                            BasicText(
                                text = "${order.type} ${order.symbol}",
                                style = UniversalTypography.headline.copy(color = c.textPrimary)
                            )
                            BasicText(
                                text = "Ticket ${order.ticket} · ${order.volume} lots @ ${fmt(order.price, 5)}",
                                style = UniversalTypography.footnote.copy(color = c.textSecondary)
                            )
                            BasicText(
                                text = "SL ${fmt(order.stopLoss, 5)} · TP ${fmt(order.takeProfit, 5)}",
                                style = UniversalTypography.caption.copy(color = c.textTertiary)
                            )
                        }
                    }
                }
            }
        } else {
            if (history.isEmpty()) {
                EmptyState(
                    title = if (connectionState.terminalToBroker) "No Deal History" else "Awaiting MT5 Terminal Connection",
                    body = "Closed deals from the last 30 days are loaded from the terminal."
                )
            } else {
                history.take(100).forEach { deal ->
                    IosPressCard(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = "${deal.type} ${deal.symbol}",
                                    style = UniversalTypography.body.copy(color = c.textPrimary)
                                )
                                BasicText(
                                    text = "Deal ${deal.ticket} · ${deal.volume} lots @ ${fmt(deal.price, 5)}",
                                    style = UniversalTypography.footnote.copy(color = c.textSecondary)
                                )
                            }
                            BasicText(
                                text = fmt(deal.profit),
                                style = UniversalTypography.body.copy(color = c.textPrimary)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, body: String) {
    val c = UniversalTheme.colors
    IosGroupedSection(header = null) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            BasicText(text = title, style = UniversalTypography.headline.copy(color = c.textPrimary))
            Spacer(modifier = Modifier.height(6.dp))
            BasicText(text = body, style = UniversalTypography.footnote.copy(color = c.textSecondary))
        }
    }
}

@Composable
fun TerminalsScreen(
    companionUrl: String,
    onCompanionUrlChange: (String) -> Unit,
    deviceName: String,
    onDeviceNameChange: (String) -> Unit,
    paired: Boolean,
    busy: Boolean,
    terminals: List<TerminalRow>,
    onPair: (pairingCode: String, deviceName: String) -> Unit,
    onDiscover: () -> Unit,
    onRegister: (name: String, path: String, platform: String) -> Unit,
    onActivate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onRevokeDevice: () -> Unit,
    diagnostics: List<DiagnosticStep> = emptyList(),
    diagnosing: Boolean = false,
    onRunDiagnostics: () -> Unit = {},
    onOpenGuide: () -> Unit = {}
) {
    val c = UniversalTheme.colors
    var pairingCode by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var newPath by remember { mutableStateOf("") }
    var renamingId by remember { mutableStateOf<String?>(null) }
    var renameValue by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = "Pairing & Network",
            title = "Terminals",
            subtitle = if (paired) "Paired · LAN, Tailscale or WireGuard." else "Not paired with a Windows companion yet."
        )

        IosGroupedSection(header = "Windows Companion") {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                AppTextField(
                    label = "Companion URL (LAN / Tailscale / WireGuard)",
                    value = companionUrl,
                    onValueChange = onCompanionUrlChange,
                    placeholder = "http://192.168.1.50:8765"
                )
                Spacer(modifier = Modifier.height(10.dp))
                AppTextField(
                    label = "This Device Name",
                    value = deviceName,
                    onValueChange = onDeviceNameChange,
                    placeholder = "Android Phone"
                )
                if (!paired) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(
                        label = "One-Time Pairing Code (XXXX-XXXX)",
                        value = pairingCode,
                        onValueChange = { pairingCode = it.uppercase() },
                        placeholder = "A7K9-P2M4"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AppPrimaryButton(
                        text = if (busy) "Pairing…" else "Pair with Windows Companion",
                        onClick = { onPair(pairingCode, deviceName) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AppOutlineButton(
                        text = "Open the free setup guide",
                        onClick = onOpenGuide,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    AppOutlineButton(
                        text = "Unpair This Device",
                        onClick = onRevokeDevice,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (!paired) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 16.dp)
                    .padding(14.dp)
            ) {
                BasicText(
                    text = "How to get a pairing code",
                    style = UniversalTypography.subheadline.copy(color = c.textPrimary)
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicText(
                    text = "1. Start UniversalMT5Companion.exe on the Windows PC with " +
                        "UNIVERSAL_MT5_HOST=0.0.0.0\n" +
                        "2. On that PC run:  curl -X POST http://127.0.0.1:8765/api/v1/pairing/code\n" +
                        "3. Paste the returned one-time code above and tap Pair.",
                    style = UniversalTypography.footnote.copy(color = c.textSecondary, lineHeight = 17.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        IosGroupedSection(header = "Connection Diagnostics") {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                if (diagnostics.isEmpty()) {
                    BasicText(
                        text = "Run an end-to-end test to check every hop: phone → companion → MT5 terminal → broker, " +
                            "plus the live stream, market data and risk policy.",
                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                    )
                } else {
                    diagnostics.forEachIndexed { index, step ->
                        if (index > 0) IosDivider()
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText(
                                    text = step.label,
                                    style = UniversalTypography.body.copy(color = c.textPrimary)
                                )
                                BasicText(
                                    text = when (step.state) {
                                        DiagnosticState.OK -> "OK"
                                        DiagnosticState.WARN -> "WARN"
                                        DiagnosticState.FAIL -> "FAIL"
                                        DiagnosticState.SKIP -> "SKIP"
                                    },
                                    style = UniversalTypography.caption.copy(
                                        color = when (step.state) {
                                            DiagnosticState.OK -> c.textPrimary
                                            DiagnosticState.WARN -> c.textSecondary
                                            DiagnosticState.FAIL -> c.textSecondary
                                            DiagnosticState.SKIP -> c.textTertiary
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            BasicText(
                                text = step.detail,
                                style = UniversalTypography.footnote.copy(color = c.textSecondary)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                AppPrimaryButton(
                    text = if (diagnosing) "Testing…" else "Run End-to-End Test",
                    onClick = onRunDiagnostics,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        IosGroupedSection(header = "Registered Terminals") {
            Column {
                if (terminals.isEmpty()) {
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        BasicText(
                            text = "No Terminals Registered",
                            style = UniversalTypography.headline.copy(color = c.textPrimary)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        BasicText(
                            text = "Register the MT5 terminal executable on your Windows machine, or run discovery.",
                            style = UniversalTypography.footnote.copy(color = c.textSecondary)
                        )
                    }
                } else {
                    terminals.forEachIndexed { index, terminal ->
                        if (index > 0) IosDivider()
                        Column(modifier = Modifier.padding(vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = terminal.name,
                                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                                    )
                                    BasicText(
                                        text = listOfNotNull(
                                            terminal.broker,
                                            terminal.server,
                                            terminal.accountLogin?.toString()
                                        ).joinToString(" · ").ifBlank { terminal.path.ifBlank { terminal.platform } },
                                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                                    )
                                    BasicText(
                                        text = if (terminal.isActive) "Active terminal" else if (terminal.isRunning) "Running" else "Registered",
                                        style = UniversalTypography.caption.copy(
                                            color = if (terminal.isActive) c.textPrimary else c.textTertiary,
                                            fontWeight = if (terminal.isActive) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    )
                                }
                                AppChip(
                                    text = if (terminal.isActive) "Active" else "Activate",
                                    selected = terminal.isActive,
                                    onClick = { onActivate(terminal.id) }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppChip(
                                    text = "Rename",
                                    selected = renamingId == terminal.id,
                                    onClick = {
                                        renamingId = if (renamingId == terminal.id) null else terminal.id
                                        renameValue = terminal.name
                                    }
                                )
                                AppChip(
                                    text = "Remove",
                                    selected = false,
                                    onClick = { onDelete(terminal.id) }
                                )
                            }
                            if (renamingId == terminal.id) {
                                Spacer(modifier = Modifier.height(8.dp))
                                AppTextField(
                                    label = "New Terminal Name",
                                    value = renameValue,
                                    onValueChange = { renameValue = it }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                AppPrimaryButton(
                                    text = "Save Name",
                                    onClick = {
                                        renamingId = null
                                        onRename(terminal.id, renameValue)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppOutlineButton(
                text = "Discover Terminals",
                onClick = onDiscover,
                modifier = Modifier.weight(1f)
            )
        }

        if (paired) {
            Spacer(modifier = Modifier.height(14.dp))
            IosGroupedSection(header = "Register a Terminal Path") {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    AppTextField(
                        label = "Display Name",
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = "MT5 Desktop"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(
                        label = "Executable Path (on Windows)",
                        value = newPath,
                        onValueChange = { newPath = it },
                        placeholder = "C:\\Program Files\\MetaTrader 5\\terminal64.exe"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AppPrimaryButton(
                        text = "Register Terminal",
                        onClick = {
                            onRegister(newName, newPath, "windows")
                            newName = ""
                            newPath = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    paired: Boolean,
    connection: ConnectionState,
    risk: RiskSettings,
    busy: Boolean,
    onSaveRisk: (RiskSettings) -> Unit,
    onEmergencyStop: () -> Unit,
    onDisconnectAccount: () -> Unit,
    onOpenLinking: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onOpenAuthor: () -> Unit = {}
) {
    val c = UniversalTheme.colors
    var maxLot by remember(risk.maxLotSize) { mutableStateOf(risk.maxLotSize.toString()) }
    var maxPositions by remember(risk.maxOpenPositions) { mutableStateOf(risk.maxOpenPositions.toString()) }
    var maxDailyLoss by remember(risk.maxDailyLoss) { mutableStateOf(risk.maxDailyLoss.toString()) }
    var maxDrawdown by remember(risk.maxDrawdownPct) { mutableStateOf(risk.maxDrawdownPct.toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = "Preferences",
            title = "Settings",
            subtitle = "Appearance, risk management, and security controls."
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
                            text = if (risk.emergencyStopActive) {
                                "ACTIVE — new orders are blocked on the companion"
                            } else {
                                "Halts all new order execution immediately"
                            },
                            style = UniversalTypography.footnote.copy(color = c.textSecondary)
                        )
                    }
                    IosAnimatedSwitch(
                        checked = risk.emergencyStopActive,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                onEmergencyStop()
                            } else {
                                onSaveRisk(risk.copy(emergencyStopActive = false, automatedTradingEnabled = true))
                            }
                        }
                    )
                }
                IosDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(
                        label = "Max Lot Size",
                        value = maxLot,
                        onValueChange = { maxLot = it.filter { ch -> ch.isDigit() || ch == '.' } },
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
                        value = maxDrawdown,
                        onValueChange = { maxDrawdown = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                AppPrimaryButton(
                    text = if (busy) "Saving…" else "Save Risk Settings",
                    onClick = {
                        onSaveRisk(
                            risk.copy(
                                maxLotSize = maxLot.toDoubleOrNull() ?: risk.maxLotSize,
                                maxOpenPositions = maxPositions.toIntOrNull() ?: risk.maxOpenPositions,
                                maxDailyLoss = maxDailyLoss.toDoubleOrNull() ?: risk.maxDailyLoss,
                                maxDrawdownPct = maxDrawdown.toDoubleOrNull() ?: risk.maxDrawdownPct
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicText(
                    text = if (paired) {
                        "Risk limits are enforced on your Windows companion for every order."
                    } else {
                        "Pair a companion to edit risk limits — changes are stored on the companion, not on this phone."
                    },
                    style = UniversalTypography.caption.copy(color = c.textTertiary)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        IosGroupedSection(header = "Connection") {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                BasicText(
                    text = if (connection.terminalToBroker) "MT5 terminal connected" else "No active MT5 terminal",
                    style = UniversalTypography.body.copy(color = c.textPrimary)
                )
                BasicText(
                    text = connection.detail,
                    style = UniversalTypography.footnote.copy(color = c.textSecondary)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppOutlineButton(
                        text = "Link Account",
                        onClick = onOpenLinking,
                        modifier = Modifier.weight(1f)
                    )
                    AppOutlineButton(
                        text = "Disconnect",
                        onClick = onDisconnectAccount,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        IosPressCard(onClick = onOpenGuide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = "Connect for free — setup guide",
                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicText(
                        text = "8 steps from download to your first trade",
                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                    )
                }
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
                    text = "Universal MT5 v1.5.1",
                    style = UniversalTypography.headline.copy(color = c.textPrimary)
                )
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = "100% free and open source. Zero Google Material dependencies. Local-first: " +
                        "no paid APIs, no relay servers, no mandatory VPS.",
                    style = UniversalTypography.footnote.copy(color = c.textSecondary)
                )
                Spacer(modifier = Modifier.height(12.dp))
                IosDivider()
                Spacer(modifier = Modifier.height(12.dp))
                BasicText(
                    text = "Developed with love by Laiser",
                    style = UniversalTypography.body.copy(
                        color = c.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                BasicText(
                    text = "github.com/laiss3r",
                    style = UniversalTypography.footnote.copy(
                        color = c.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.clickable { onOpenAuthor() }
                )
            }
        }
    }
}
