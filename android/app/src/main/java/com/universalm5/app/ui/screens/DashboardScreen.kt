package com.universalm5.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalm5.app.data.remote.WsStatus
import com.universalm5.app.domain.model.AccountSummary
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.ui.components.IosDivider
import com.universalm5.app.ui.components.IosGroupedSection
import com.universalm5.app.ui.components.IosLargeHeader
import com.universalm5.app.ui.components.IosPressCard
import com.universalm5.app.ui.components.iosPressScale
import com.universalm5.app.ui.components.liquidGlassSurface
import com.universalm5.app.ui.theme.UniversalTheme
import com.universalm5.app.ui.theme.UniversalTypography

@Composable
fun DashboardScreen(
    connectionState: ConnectionState,
    summary: AccountSummary,
    wsStatus: WsStatus,
    onRefresh: () -> Unit,
    onLinkAccount: () -> Unit,
    onOpenTrade: () -> Unit = {},
    onOpenPositions: () -> Unit = {},
    onOpenTerminals: () -> Unit = {},
    onOpenGuide: () -> Unit = {}
) {
    val c = UniversalTheme.colors
    val na = "—"
    fun fmt(v: Double?): String = if (v == null) na else String.format("%.2f", v)

    val wsLabel = when (wsStatus) {
        WsStatus.Disconnected -> "Stream Offline"
        WsStatus.Connecting -> "Stream Connecting…"
        WsStatus.Connected -> "Live Stream Active"
        is WsStatus.Reconnecting -> "Reconnecting (#${wsStatus.attempt} in ${wsStatus.nextDelaySeconds}s)"
        is WsStatus.Error -> "Stream Error"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = "Local-First Remote MT5",
            title = "Universal MT5",
            subtitle = wsLabel
        )

        // 3-layer Connection Status card using Liquid Glass primitives
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(cornerRadius = 24.dp, elevated = connectionState.terminalToBroker)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "Connection Layers",
                    style = UniversalTypography.headline.copy(color = c.textPrimary)
                )
                BasicText(
                    text = connectionState.statusCode,
                    style = UniversalTypography.caption.copy(
                        color = c.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            ConnectionLayerRow("Android → Companion Agent", connectionState.androidToCompanion)
            IosDivider()
            ConnectionLayerRow("Companion → MT5 Terminal", connectionState.companionToTerminal)
            IosDivider()
            ConnectionLayerRow("MT5 Terminal → Broker", connectionState.terminalToBroker)
            Spacer(modifier = Modifier.height(10.dp))
            BasicText(
                text = connectionState.detail,
                style = UniversalTypography.footnote.copy(color = c.textSecondary)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grouped Balance / Equity / Margin tiles
        IosGroupedSection(header = "Account Summary") {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricCell("Balance", fmt(summary.balance), Modifier.weight(1f))
                    MetricCell("Equity", fmt(summary.equity), Modifier.weight(1f))
                }
                IosDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricCell("Free Margin", fmt(summary.freeMargin), Modifier.weight(1f))
                    MetricCell("Used Margin", fmt(summary.usedMargin), Modifier.weight(1f))
                }
                IosDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricCell("Floating P/L", fmt(summary.floatingPnl), Modifier.weight(1f))
                    MetricCell("Open Positions", summary.openPositionsCount.toString(), Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Actions with spring press animations
        BasicText(
            text = "QUICK ACTIONS",
            style = UniversalTypography.caption.copy(color = c.textTertiary),
            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IosPressCard(
                modifier = Modifier.weight(1f),
                selected = true,
                onClick = onLinkAccount
            ) {
                Column {
                    BasicText(
                        text = "Link MT5",
                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicText(
                        text = "Add account",
                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                    )
                }
            }
            IosPressCard(
                modifier = Modifier.weight(1f),
                onClick = onOpenTrade
            ) {
                Column {
                    BasicText(
                        text = "Trade",
                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicText(
                        text = "Market Watch",
                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        IosPressCard(onClick = onOpenGuide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    BasicText(
                        text = "Setup Guide — connect for free",
                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicText(
                        text = "8 steps · PC + phone · no paid services",
                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                    )
                }
                BasicText(
                    text = "→",
                    style = UniversalTypography.headline.copy(color = c.textSecondary)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IosPressCard(
                modifier = Modifier.weight(1f),
                onClick = onOpenPositions
            ) {
                Column {
                    BasicText(
                        text = "Positions",
                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicText(
                        text = "${summary.openPositionsCount} open",
                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                    )
                }
            }
            IosPressCard(
                modifier = Modifier.weight(1f),
                onClick = onOpenTerminals
            ) {
                Column {
                    BasicText(
                        text = "Terminals",
                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicText(
                        text = "Pair & manage",
                        style = UniversalTypography.footnote.copy(color = c.textSecondary)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        val refreshInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .iosPressScale(refreshInteraction)
                .clip(RoundedCornerShape(24.dp))
                .background(c.actionBg)
                .clickable(interactionSource = refreshInteraction, indication = null) { onRefresh() },
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "Refresh Status",
                style = UniversalTypography.headline.copy(color = c.actionFg)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        BasicText(
            text = "Developed with love by Laiser (@laiss3r)",
            style = UniversalTypography.caption.copy(color = c.textTertiary),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        )
    }
}

@Composable
private fun ConnectionLayerRow(label: String, connected: Boolean) {
    val c = UniversalTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (connected) c.textPrimary else c.glassElevated)
                    .border(BorderStroke(1.dp, if (connected) c.textPrimary else c.textTertiary), CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            BasicText(
                text = label,
                style = UniversalTypography.body.copy(color = c.textPrimary)
            )
        }
        BasicText(
            text = if (connected) "Connected" else "Offline",
            style = UniversalTypography.subheadline.copy(
                color = if (connected) c.textPrimary else c.textTertiary,
                fontWeight = if (connected) FontWeight.SemiBold else FontWeight.Normal
            )
        )
    }
}

@Composable
private fun MetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    val c = UniversalTheme.colors
    Column(modifier = modifier) {
        BasicText(
            text = label,
            style = UniversalTypography.caption.copy(color = c.textSecondary)
        )
        Spacer(modifier = Modifier.height(4.dp))
        BasicText(
            text = value,
            style = UniversalTypography.title2.copy(color = c.textPrimary)
        )
    }
}
