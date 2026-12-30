package com.universalm5.app.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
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
import com.universalm5.app.domain.model.TerminalRow
import com.universalm5.app.ui.components.AppChip
import com.universalm5.app.ui.components.AppOutlineButton
import com.universalm5.app.ui.components.AppPrimaryButton
import com.universalm5.app.ui.components.AppTextField
import com.universalm5.app.ui.components.IosDivider
import com.universalm5.app.ui.components.IosGroupedSection
import com.universalm5.app.ui.components.IosLargeHeader
import com.universalm5.app.ui.components.IosPressCard
import com.universalm5.app.ui.components.IosSegmentedControl
import com.universalm5.app.ui.components.iosPressScale
import com.universalm5.app.ui.components.liquidGlassSurface
import com.universalm5.app.ui.theme.UniversalTheme
import com.universalm5.app.ui.theme.UniversalTypography

@Composable
fun AccountLinkingScreen(
    terminals: List<TerminalRow> = emptyList(),
    initialBroker: String = "",
    busy: Boolean = false,
    onConnectClick: (broker: String, server: String, login: Long, password: String, type: AccountType, terminalPath: String?) -> Unit,
    onCancel: () -> Unit
) {
    val c = UniversalTheme.colors
    val clipboard = LocalClipboardManager.current

    var selectedPlatform by remember { mutableStateOf(TerminalPlatform.WINDOWS) }
    var selectedTerminalPath by remember { mutableStateOf<String?>(null) }
    var broker by remember { mutableStateOf(initialBroker) }
    var server by remember { mutableStateOf("") }
    var loginText by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf(AccountType.DEMO) }
    var showPassword by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val matchingTerminals = remember(terminals, selectedPlatform) {
        terminals.filter { terminal ->
            when (selectedPlatform) {
                TerminalPlatform.WINDOWS -> terminal.platform.lowercase().contains("windows")
                TerminalPlatform.MACOS -> terminal.platform.lowercase().contains("mac")
                TerminalPlatform.VPS -> true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = "Terminal Setup",
            title = "Link MT5 Account",
            subtitle = "Pick your terminal environment, then paste or enter broker credentials."
        )

        BasicText(
            text = "TERMINAL PLATFORM",
            style = UniversalTypography.caption.copy(color = c.textTertiary),
            modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
        )
        TerminalPlatform.entries.forEach { platform ->
            IosPressCard(
                selected = selectedPlatform == platform,
                onClick = {
                    selectedPlatform = platform
                    selectedTerminalPath = null
                },
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = platform.label,
                            style = UniversalTypography.headline.copy(color = c.textPrimary)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        BasicText(
                            text = platform.subtitle,
                            style = UniversalTypography.footnote.copy(color = c.textSecondary)
                        )
                    }
                    if (selectedPlatform == platform) {
                        BasicText(
                            text = "Selected",
                            style = UniversalTypography.caption.copy(
                                color = c.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }

        if (matchingTerminals.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            IosGroupedSection(header = "Registered Terminals") {
                Column {
                    matchingTerminals.forEachIndexed { index, terminal ->
                        if (index > 0) IosDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = terminal.name,
                                    style = UniversalTypography.body.copy(color = c.textPrimary)
                                )
                                BasicText(
                                    text = terminal.path.ifBlank { "Path not reported" },
                                    style = UniversalTypography.footnote.copy(color = c.textSecondary)
                                )
                            }
                            AppChip(
                                text = if (selectedTerminalPath == terminal.path) "Attached" else "Use",
                                selected = selectedTerminalPath == terminal.path,
                                onClick = {
                                    selectedTerminalPath =
                                        if (selectedTerminalPath == terminal.path) null else terminal.path
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        val pasteInteraction = remember { MutableInteractionSource() }
        AppOutlineButton(
            text = "Quick Paste Credentials from Clipboard",
            onClick = {
                val clip = clipboard.getText()?.text.orEmpty()
                if (clip.isBlank()) {
                    feedback = "Clipboard is empty. Copy your MT5 broker message or email first."
                } else {
                    val parsed = CredentialParser.parse(clip)
                    if (parsed.broker.isNotBlank()) broker = parsed.broker
                    if (parsed.server.isNotBlank()) server = parsed.server
                    if (parsed.login.isNotBlank()) loginText = parsed.login
                    if (parsed.password.isNotBlank()) password = parsed.password
                    accountType = parsed.accountType
                    feedback = if (parsed.warnings.isEmpty()) {
                        "Credentials parsed from clipboard. Review every field before connecting."
                    } else {
                        parsed.warnings.joinToString(" ")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .iosPressScale(pasteInteraction)
        )

        Spacer(modifier = Modifier.height(14.dp))
        BasicText(
            text = "POPULAR BROKERS",
            style = UniversalTypography.caption.copy(color = c.textTertiary),
            modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
        )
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

        Spacer(modifier = Modifier.height(14.dp))
        BasicText(
            text = "ACCOUNT TYPE",
            style = UniversalTypography.caption.copy(color = c.textTertiary),
            modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
        )
        val accountTypes = AccountType.entries
        IosSegmentedControl(
            options = accountTypes.map { it.label },
            selectedIndex = accountTypes.indexOf(accountType),
            onSelect = { idx -> accountType = accountTypes[idx] }
        )

        Spacer(modifier = Modifier.height(14.dp))
        IosGroupedSection(header = "Broker Credentials") {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                AppTextField(
                    label = "Broker",
                    value = broker,
                    onValueChange = { broker = it },
                    placeholder = "e.g. Exness"
                )
                Spacer(modifier = Modifier.height(10.dp))
                AppTextField(
                    label = "Broker Server",
                    value = server,
                    onValueChange = { server = it },
                    placeholder = "e.g. Exness-MT5Trial"
                )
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
            }
        }

        val message = feedback
        if (message != null) {
            Spacer(modifier = Modifier.height(12.dp))
            BasicText(
                text = message,
                style = UniversalTypography.footnote.copy(color = c.textSecondary, lineHeight = 16.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 14.dp)
                    .padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppOutlineButton(
                text = "Back",
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            )
            AppPrimaryButton(
                text = if (busy) "Connecting…" else "Connect MT5",
                onClick = {
                    val login = loginText.toLongOrNull()
                    if (broker.isBlank() || server.isBlank() || login == null || password.isBlank()) {
                        feedback = "Complete broker, server, numeric login ID, and password before connecting."
                    } else {
                        feedback = null
                        onConnectClick(broker.trim(), server.trim(), login, password, accountType, selectedTerminalPath)
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
