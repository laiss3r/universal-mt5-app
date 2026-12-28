package com.universalm5.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalm5.app.domain.model.AccountSummary
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.ui.components.ConnectionStatusCard
import com.universalm5.app.ui.components.MetricTile

@Composable
fun DashboardScreen(
    connectionState: ConnectionState,
    summary: AccountSummary,
    onRefresh: () -> Unit,
    onLinkAccount: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "UNIVERSAL MT5",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Free, local-first MT5 remote terminal & trading",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        ConnectionStatusCard(state = connectionState)
        Spacer(modifier = Modifier.height(16.dp))

        val na = "—"
        fun fmt(v: Double?): String = if (v == null) na else String.format("%.2f", v)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile("Balance", fmt(summary.balance), Modifier.weight(1f))
            MetricTile("Equity", fmt(summary.equity), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile("Free Margin", fmt(summary.freeMargin), Modifier.weight(1f))
            MetricTile("Used Margin", fmt(summary.usedMargin), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile("Floating P/L", fmt(summary.floatingPnl), Modifier.weight(1f))
            MetricTile("Open Positions", summary.openPositionsCount.toString(), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onLinkAccount, modifier = Modifier.weight(1f)) {
                Text("Link MT5 Account")
            }
            OutlinedButton(onClick = onRefresh, modifier = Modifier.weight(1f)) {
                Text("Refresh")
            }
        }
    }
}
