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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.ui.components.AppCard
import com.universalm5.app.ui.components.AppOutlineButton
import com.universalm5.app.ui.components.AppPrimaryButton
import com.universalm5.app.ui.components.AppText
import com.universalm5.app.ui.components.AppTextField
import com.universalm5.app.ui.components.AppToggle

@Composable
fun TradeScreen(connectionState: ConnectionState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        AppText(text = "Market Watch & Trade", size = 22.sp, weight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(14.dp))
        AppCard {
            Column {
                AppText(
                    text = if (connectionState.terminalToBroker) "Live prices active" else "No MT5 Terminal Connected",
                    size = 15.sp,
                    weight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                AppText(
                    text = "Universal MT5 never shows invented prices or fake execution confirmations. " +
                        "Pair with your Windows MT5 companion to stream live Bid/Ask quotes, charts (M1–MN1), and place orders.",
                    size = 12.sp,
                    secondary = true
                )
            }
        }
    }
}

@Composable
fun PositionsScreen(connectionState: ConnectionState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        AppText(text = "Positions & History", size = 22.sp, weight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(14.dp))
        AppCard {
            Column {
                AppText(
                    text = if (connectionState.terminalToBroker) "No open positions" else "Awaiting terminal connection",
                    size = 15.sp,
                    weight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                AppText(
                    text = "Open positions, pending orders, and closed deal history are loaded directly from your connected MT5 terminal.",
                    size = 12.sp,
                    secondary = true
                )
            }
        }
    }
}

@Composable
fun TerminalsScreen(
    companionUrl: String,
    onCompanionUrlChange: (String) -> Unit,
    onPair: (pairingCode: String, deviceName: String) -> Unit
) {
    var pairingCode by remember { mutableStateOf("") }
    var deviceName by remember { mutableStateOf("Android Phone") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        AppText(text = "Terminals & Pairing", size = 22.sp, weight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(14.dp))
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
        Spacer(modifier = Modifier.height(16.dp))
        AppPrimaryButton(
            text = "Pair with Windows Companion",
            onClick = { onPair(pairingCode, deviceName) },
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        AppText(text = "Settings", size = 22.sp, weight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(14.dp))
        AppCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppText(text = "Dark Theme", size = 14.sp, weight = FontWeight.Medium)
                AppToggle(checked = darkTheme, onCheckedChange = { onToggleTheme() })
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        AppOutlineButton(
            text = "Open Account Linking",
            onClick = onOpenLinking,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(18.dp))
        AppText(text = "About Universal MT5", size = 15.sp, weight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(4.dp))
        AppText(
            text = "Version 1.0.0 — 100% Free & Open Source. Custom monochrome UI with zero Google Material dependencies.",
            size = 12.sp,
            secondary = true
        )
    }
}
