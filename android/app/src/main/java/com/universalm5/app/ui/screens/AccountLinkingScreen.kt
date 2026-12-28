package com.universalm5.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.universalm5.app.core.util.CredentialParser
import com.universalm5.app.data.repository.BrokerRegistry
import com.universalm5.app.domain.model.AccountType
import com.universalm5.app.domain.model.TerminalPlatform

@Composable
fun AccountLinkingScreen(
    onConnectClick: (broker: String, server: String, login: Long, password: String, type: AccountType) -> Unit
) {
    val clipboard = LocalClipboardManager.current

    var selectedPlatform by remember { mutableStateOf(TerminalPlatform.WINDOWS) }
    var broker by remember { mutableStateOf("") }
    var server by remember { mutableStateOf("") }
    var loginText by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf(AccountType.DEMO) }
    var showPassword by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Link MT5 Account",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Select your terminal environment and enter credentials",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Selectable Terminal Cards
        TerminalPlatform.entries.forEach { platform ->
            val selected = selectedPlatform == platform
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { selectedPlatform = platform },
                shape = RoundedCornerShape(14.dp),
                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(platform.label, fontWeight = FontWeight.SemiBold)
                    Text(
                        platform.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quick Paste button (explicit user tap only — never background)
        OutlinedButton(
            onClick = {
                val clip = clipboard.getText()?.text.orEmpty()
                if (clip.isBlank()) {
                    feedback = "Clipboard is empty."
                } else {
                    val parsed = CredentialParser.parse(clip)
                    if (parsed.broker.isNotBlank()) broker = parsed.broker
                    if (parsed.server.isNotBlank()) server = parsed.server
                    if (parsed.login.isNotBlank()) loginText = parsed.login
                    if (parsed.password.isNotBlank()) password = parsed.password
                    accountType = parsed.accountType
                    feedback = if (parsed.warnings.isEmpty()) {
                        "Credentials parsed from clipboard. Please review before connecting."
                    } else {
                        parsed.warnings.joinToString(" ")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Quick Paste Credentials from Clipboard")
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Broker quick chips
        Text("Popular Brokers", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrokerRegistry.brokers.take(3).forEach { entry ->
                FilterChip(
                    selected = broker.equals(entry.name, ignoreCase = true),
                    onClick = {
                        broker = entry.name
                        if (server.isBlank() && entry.exampleServers.isNotEmpty()) {
                            server = entry.exampleServers.first()
                        }
                    },
                    label = { Text(entry.name) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = broker,
            onValueChange = { broker = it },
            label = { Text("Broker") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = server,
            onValueChange = { server = it },
            label = { Text("Broker Server") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = loginText,
            onValueChange = { loginText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Account ID / Login") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { showPassword = !showPassword }) {
                    Text(if (showPassword) "Hide" else "Show")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccountType.entries.forEach { t ->
                FilterChip(
                    selected = accountType == t,
                    onClick = { accountType = t },
                    label = { Text(t.label) }
                )
            }
        }

        if (feedback != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = feedback!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    broker = ""
                    server = ""
                    loginText = ""
                    password = ""
                    feedback = null
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Clear")
            }
            Button(
                onClick = {
                    val login = loginText.toLongOrNull()
                    if (broker.isBlank() || server.isBlank() || login == null || password.isBlank()) {
                        feedback = "Please complete broker, server, numeric login ID, and password."
                    } else {
                        feedback = null
                        onConnectClick(broker.trim(), server.trim(), login, password, accountType)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Connect MT5")
            }
        }
    }
}
