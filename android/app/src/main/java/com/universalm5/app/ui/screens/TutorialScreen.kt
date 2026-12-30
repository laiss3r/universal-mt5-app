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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalm5.app.ui.components.AppOutlineButton
import com.universalm5.app.ui.components.AppPrimaryButton
import com.universalm5.app.ui.components.IosDivider
import com.universalm5.app.ui.components.IosGroupedSection
import com.universalm5.app.ui.components.IosLargeHeader
import com.universalm5.app.ui.components.liquidGlassSurface
import com.universalm5.app.ui.theme.UniversalTheme
import com.universalm5.app.ui.theme.UniversalTypography

private data class TutorialStep(
    val number: String,
    val title: String,
    val body: String
)

private val STEPS = listOf(
    TutorialStep(
        "1",
        "Download the free Windows companion",
        "On your Windows PC open github.com/laiss3r/universal-mt5-app/releases and get " +
            "UniversalMT5Companion.exe. Nothing else is required — no subscription, no VPS, no paid " +
            "API, no relay server. If SmartScreen warns about an unknown publisher, choose " +
            "\"More info\" then \"Run anyway\" (the build is open source and unsigned)."
    ),
    TutorialStep(
        "2",
        "Start it in LAN mode and allow the firewall",
        "Open PowerShell in the folder that contains the file and run:\n" +
            ".\u005CUniversalMT5Companion.exe --lan\n" +
            "Windows Firewall may ask for permission — allow private networks. If you use Tailscale or " +
            "WireGuard instead, keep --lan and use the VPN address the companion prints."
    ),
    TutorialStep(
        "3",
        "Copy the address and the one-time code",
        "The companion prints exactly what you need:\n" +
            "Phone can use:  http://192.168.1.50:8765\n" +
            "One-time pairing code:  AGB8-8WVV\n" +
            "The code is single use and expires after 5 minutes. Run the companion again for a new one."
    ),
    TutorialStep(
        "4",
        "Pair this phone",
        "Open the Terminals tab, paste the companion address, paste the one-time code, then tap " +
            "\"Pair with Windows Companion\". The pairing token is stored encrypted with Android Keystore, " +
            "so you only do this once per phone."
    ),
    TutorialStep(
        "5",
        "Verify every hop",
        "Still on the Terminals tab, tap \"Run End-to-End Test\". Ten checks run for real: companion " +
            "address, phone → companion, companion → MT5 terminal, terminal → broker, pairing token, " +
            "authenticated snapshot, WebSocket stream, Market Watch, chart data and risk policy. " +
            "Each line shows OK, WARN or FAIL with the honest reason."
    ),
    TutorialStep(
        "6",
        "Sign in to MT5 on the PC",
        "MT5 Desktop must be open and logged in on the PC before trading works. The companion binds to " +
            "your existing terminal session — it never asks for your broker password over the network " +
            "unless you choose to connect it here."
    ),
    TutorialStep(
        "7",
        "Link the account",
        "Return to Home and tap \"Link MT5 Account\". Choose Windows, MacBook (experimental) or VPS, pick " +
            "the broker, then paste your credentials or use Quick Paste. Demo and Live are separated so a " +
            "live order always needs an explicit confirmation sheet."
    ),
    TutorialStep(
        "8",
        "Trade with guardrails on",
        "The Trade tab streams real candles from your terminal. Before you send anything, set the risk " +
            "limits in Settings — max lot size, max open positions, max daily loss, max drawdown and the " +
            "emergency stop. Those limits are enforced on the PC, not just displayed here."
    )
)

private val TROUBLESHOOTING = listOf(
    "Phone cannot reach the PC → the app can normally only see your LAN, so join the same Wi-Fi, " +
        "or use Tailscale/WireGuard. Check the companion was started with --lan.",
    "Windows Firewall blocking port 8765 → run in an administrator PowerShell: " +
        "New-NetFirewallRule -DisplayName \"Universal MT5\" -Direction Inbound -LocalPort 8765 " +
        "-Protocol TCP -Action Allow",
    "Pairing code rejected → codes are single use and expire in 5 minutes; restart the companion for a fresh one.",
    "\"MT5 package unavailable\" → the companion must run on Windows with MT5 Desktop installed; " +
        "Linux and macOS honestly report that they cannot reach a terminal.",
    "Terminal → broker shows WARN → log in to your broker account inside MT5 Desktop, then re-run the test.",
    "Nothing needs a paid service: no broker API key, no cloud relay, no hosted backend. " +
        "If someone asks you to pay for Universal MT5, it is not this project."
)

@Composable
fun TutorialScreen(
    paired: Boolean,
    onOpenTerminals: () -> Unit,
    onOpenLinking: () -> Unit,
    onBack: () -> Unit
) {
    val c = UniversalTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        IosLargeHeader(
            eyebrow = "Free Setup Guide",
            title = "Connect in 8 steps",
            subtitle = "Everything below costs nothing: your phone talks straight to your own Windows PC."
        )

        IosGroupedSection(header = "Before you start") {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                BasicText(
                    text = "What you need",
                    style = UniversalTypography.headline.copy(color = c.textPrimary)
                )
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = "• A Windows PC with MetaTrader 5 installed and logged in\n" +
                        "• This Android phone on the same Wi-Fi (or a free Tailscale/WireGuard tunnel)\n" +
                        "• UniversalMT5Companion.exe from the GitHub releases page",
                    style = UniversalTypography.footnote.copy(color = c.textSecondary, lineHeight = 18.sp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                BasicText(
                    text = "Total cost: 0. No subscription, no paid API, no mandatory VPS, no cloud relay.",
                    style = UniversalTypography.footnote.copy(
                        color = c.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        BasicText(
            text = "STEPS",
            style = UniversalTypography.caption.copy(color = c.textTertiary),
            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
        )

        STEPS.forEach { step ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .liquidGlassSurface(cornerRadius = 20.dp)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .liquidGlassSurface(cornerRadius = 12.dp, elevated = true)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        BasicText(
                            text = step.number,
                            style = UniversalTypography.subheadline.copy(
                                color = c.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    BasicText(
                        text = step.title,
                        style = UniversalTypography.headline.copy(color = c.textPrimary)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                BasicText(
                    text = step.body,
                    style = UniversalTypography.footnote.copy(color = c.textSecondary, lineHeight = 18.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        IosGroupedSection(header = "Troubleshooting") {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                TROUBLESHOOTING.forEachIndexed { index, item ->
                    if (index > 0) IosDivider()
                    BasicText(
                        text = item,
                        style = UniversalTypography.footnote.copy(color = c.textSecondary, lineHeight = 18.sp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppOutlineButton(
                text = "Terminals",
                onClick = onOpenTerminals,
                modifier = Modifier.weight(1f)
            )
            AppPrimaryButton(
                text = if (paired) "Link Account" else "Pair First",
                onClick = if (paired) onOpenLinking else onOpenTerminals,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        AppOutlineButton(
            text = "Back",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))
        BasicText(
            text = "Developed with love by Laiser (@laiss3r)",
            style = UniversalTypography.footnote.copy(
                color = c.textSecondary,
                fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
        )
        BasicText(
            text = "Universal MT5 is free and open source. Contributions, issues and ideas are welcome on GitHub.",
            style = UniversalTypography.caption.copy(color = c.textTertiary, lineHeight = 16.sp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
