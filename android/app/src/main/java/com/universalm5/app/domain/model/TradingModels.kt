package com.universalm5.app.domain.model

/** A single tradable instrument as reported by the connected MT5 terminal. */
data class MarketSymbol(
    val symbol: String,
    val bid: Double? = null,
    val ask: Double? = null,
    val digits: Int = 5,
    val spread: Int? = null,
    val visible: Boolean = true
)

/** A live open position returned by MT5 positions_get(). */
data class PositionRow(
    val ticket: Long,
    val symbol: String,
    val side: String,
    val volume: Double,
    val openPrice: Double?,
    val currentPrice: Double?,
    val stopLoss: Double?,
    val takeProfit: Double?,
    val profit: Double?,
    val comment: String? = null
)

/** A pending order returned by MT5 orders_get(). */
data class PendingOrderRow(
    val ticket: Long,
    val symbol: String,
    val type: String,
    val volume: Double,
    val price: Double?,
    val stopLoss: Double?,
    val takeProfit: Double?,
    val placedAt: Long?
)

/** A closed deal from MT5 history_deals_get(). */
data class DealRow(
    val ticket: Long,
    val symbol: String,
    val type: String,
    val volume: Double,
    val price: Double?,
    val profit: Double?,
    val closedAt: Long?,
    val comment: String? = null
)

/** Result returned by the companion agent for any execution request. */
data class ExecutionOutcome(
    val success: Boolean,
    val message: String,
    val orderTicket: Long? = null,
    val dealTicket: Long? = null,
    val retcode: Int? = null
)

/** Risk policy stored on the Windows companion agent. */
data class RiskSettings(
    val automatedTradingEnabled: Boolean = true,
    val emergencyStopActive: Boolean = false,
    val maxOpenPositions: Int = 20,
    val maxLotSize: Double = 10.0,
    val maxDailyLoss: Double = 0.0,
    val maxDrawdownPct: Double = 0.0,
    val allowedSymbols: List<String> = emptyList(),
    val blockedSymbols: List<String> = emptyList()
)

/** A terminal registered on the Windows companion agent. */
data class TerminalRow(
    val id: String,
    val name: String,
    val path: String,
    val platform: String,
    val broker: String?,
    val server: String?,
    val accountLogin: Long?,
    val accountType: String?,
    val isRunning: Boolean,
    val isActive: Boolean,
    val lastConnectedAt: Long?
)
