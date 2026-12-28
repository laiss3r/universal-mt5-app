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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalm5.app.core.util.CredentialParser
import com.universalm5.app.data.repository.BrokerRegistry
import com.universalm5.app.domain.model.AccountType
import com.universalm5.app.domain.model.TerminalPlatform
import com.universalm5.app.ui.components.AppCard
import com.universalm5.app.ui.components.AppChip
import com.universalm5.app.ui.components.AppOutlineButton
import com.universalm5.app.ui.components.AppPrimaryButton
import com.universalm5.app.ui.components.AppText
import com.universalm5.app.ui.components.AppTextField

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
        AppText(text = "Link MT5 Account", size = 22.sp, weight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        AppText(text = "Select your terminal environment and enter credentials", size = 12.sp, secondary = true)
        Spacer(modifier = Modifier.height(14.dp))

        TerminalPlatform.entries.forEach { platform ->
            AppCard(
                selected = selectedPlatform == platform,
                onClick = { selectedPlatform = platform },
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Column {
                    AppText(text = platform.label, size = 14.sp, weight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(2.dp))
                    AppText(text = platform.subtitle, size = 12.sp, secondary = true)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        AppOutlineButton(
            text = "Quick Paste Credentials from Clipboard",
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
        )

        Spacer(modifier = Modifier.height(14.dp))
        AppText(text = "Popular Brokers", size = 12.sp, weight = FontWeight.SemiBold, secondary = true)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrokerRegistry.brokers.take(3).forEach { entry ->
                AppChip(
                    text = entry.name,
                    selected = broker.equals(entry.name, ignoreCase = true),
                    onClick = {
                        broker = entry.name
                        if (server.isBlank() && entry.exampleServers.isNotEmpty()) {
                            server = entry.exampleServers.first()
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        AppTextField(label = "Broker", value = broker, onValueChange = { broker = it }, placeholder = "e.g. Exness")
        Spacer(modifier = Modifier.height(10.dp))
        AppTextField(label = "Broker Server", value = server, onValueChange = { server = it }, placeholder = "e.g. Exness-MT5Trial")
        Spacer(modifier = Modifier.height(10.dp))
        AppTextField(
            label = "Account ID / Login",
            value = loginText,
            onValueChange = { loginText = it.filter { ch -> ch.isDigit() } },
            placeholder = "Numeric login ID"
        )
        Spacer(modifier = Modifier.height(10.dp))
        AppTextField(
            label = "Password",
            value = password,
            onValueChange = { password = it },
            placeholder = "Account password",
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingActionText = if (showPassword) "Hide" else "Show",
            onTrailingAction = { showPassword = !showPassword }
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccountType.entries.forEach { t ->
                AppChip(text = t.label, selected = accountType == t, onClick = { accountType = t })
            }
        }

        if (feedback != null) {
            Spacer(modifier = Modifier.height(10.dp))
            AppText(text = feedback!!, size = 12.sp, secondary = true)
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppOutlineButton(
                text = "Clear",
                onClick = {
                    broker = ""
                    server = ""
                    loginText = ""
                    password = ""
                    feedback = null
                },
                modifier = Modifier.weight(1f)
            )
            AppPrimaryButton(
                text = "Connect MT5",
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
            )
        }
    }
}
