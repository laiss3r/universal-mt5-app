package com.universalm5.app.domain.model

enum class TerminalPlatform(val label: String, val subtitle: String) {
    WINDOWS("Windows", "MT5 Desktop — Primary"),
    MACOS("MacBook", "macOS Terminal (Experimental)"),
    VPS("VPS", "Remote MT5 Terminal")
}

enum class AccountType(val label: String) {
    DEMO("Demo"),
    LIVE("Live")
}

enum class ExecutionStatus {
    PENDING,
    SUCCESS,
    REJECTED,
    UNKNOWN
}

data class ConnectionState(
    val androidToCompanion: Boolean = false,
    val companionToTerminal: Boolean = false,
    val terminalToBroker: Boolean = false,
    val statusCode: String = "DISCONNECTED",
    val detail: String = "Not paired with a Windows companion agent."
)

data class AccountSummary(
    val balance: Double? = null,
    val equity: Double? = null,
    val freeMargin: Double? = null,
    val usedMargin: Double? = null,
    val marginLevel: Double? = null,
    val floatingPnl: Double? = null,
    val todayPnl: Double? = null,
    val openPositionsCount: Int = 0,
    val pendingOrdersCount: Int = 0,
    val broker: String? = null,
    val server: String? = null,
    val accountNumber: Long? = null,
    val leverage: Int? = null,
    val currency: String? = null
)

data class SavedTerminal(
    val id: String,
    val name: String,
    val platform: TerminalPlatform,
    val broker: String,
    val server: String,
    val accountNumber: Long,
    val accountType: AccountType,
    val isConnected: Boolean = false,
    val lastConnectedText: String = "Never"
)

data class ParsedCredentials(
    val broker: String = "",
    val server: String = "",
    val login: String = "",
    val password: String = "",
    val accountType: AccountType = AccountType.DEMO,
    val warnings: List<String> = emptyList()
)

data class BrokerEntry(
    val name: String,
    val exampleServers: List<String>
)
