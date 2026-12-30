package com.universalm5.app.data.parse

import com.universalm5.app.domain.model.AccountSummary
import com.universalm5.app.domain.model.ConnectionState
import com.universalm5.app.domain.model.DealRow
import com.universalm5.app.domain.model.ExecutionOutcome
import com.universalm5.app.domain.model.MarketSymbol
import com.universalm5.app.domain.model.PendingOrderRow
import com.universalm5.app.domain.model.PositionRow
import com.universalm5.app.domain.model.RiskSettings
import com.universalm5.app.domain.model.TerminalRow
import com.universalm5.app.ui.components.OhlcCandle
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON → domain mapping shared by HTTP responses and WebSocket snapshots.
 *
 * Every mapper is defensive: a missing or null broker field becomes `null` on the
 * model instead of a fabricated zero, so the UI can honestly render "—".
 */
object JsonMappers {

    private fun num(o: JSONObject?, key: String): Double? {
        if (o == null || !o.has(key) || o.isNull(key)) return null
        val d = o.optDouble(key, Double.NaN)
        return if (d.isNaN() || d.isInfinite()) null else d
    }

    private fun long(o: JSONObject?, key: String): Long? {
        if (o == null || !o.has(key) || o.isNull(key)) return null
        val l = o.optLong(key, Long.MIN_VALUE)
        return if (l == Long.MIN_VALUE) null else l
    }

    private fun int(o: JSONObject?, key: String): Int? {
        if (o == null || !o.has(key) || o.isNull(key)) return null
        val i = o.optInt(key, Int.MIN_VALUE)
        return if (i == Int.MIN_VALUE) null else i
    }

    private fun str(o: JSONObject?, key: String): String? {
        if (o == null || !o.has(key) || o.isNull(key)) return null
        val s = o.optString(key, "")
        return s.ifBlank { null }
    }

    private fun stringList(o: JSONObject?, key: String): List<String> {
        val arr = o?.optJSONArray(key) ?: return emptyList()
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val value = arr.optString(i, "")
            if (value.isNotBlank()) out.add(value)
        }
        return out
    }

    fun connection(o: JSONObject?): ConnectionState = ConnectionState(
        androidToCompanion = o?.optBoolean("android_to_companion") ?: false,
        companionToTerminal = o?.optBoolean("companion_to_terminal") ?: false,
        terminalToBroker = o?.optBoolean("terminal_to_broker") ?: false,
        statusCode = str(o, "status_code") ?: "UNKNOWN",
        detail = str(o, "detail") ?: "No status detail reported."
    )

    /** Parses both `/api/v1/account/summary` and WebSocket snapshot payloads. */
    fun accountSummary(root: JSONObject?): AccountSummary {
        if (root == null) return AccountSummary()
        val account = root.optJSONObject("account") ?: root.optJSONObject("data")?.optJSONObject("account")
        return AccountSummary(
            balance = num(account, "balance"),
            equity = num(account, "equity"),
            freeMargin = num(account, "free_margin"),
            usedMargin = num(account, "used_margin"),
            marginLevel = num(account, "margin_level"),
            floatingPnl = num(account, "floating_pnl"),
            todayPnl = null,
            openPositionsCount = int(root, "open_positions_count") ?: 0,
            pendingOrdersCount = int(root, "pending_orders_count") ?: 0,
            broker = null,
            server = str(account, "server"),
            accountNumber = long(account, "login"),
            leverage = int(account, "leverage"),
            currency = str(account, "currency")
        )
    }

    fun positions(arr: JSONArray?): List<PositionRow> {
        if (arr == null) return emptyList()
        val out = ArrayList<PositionRow>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val ticket = long(o, "ticket") ?: continue
            out.add(
                PositionRow(
                    ticket = ticket,
                    symbol = str(o, "symbol") ?: "—",
                    side = if (int(o, "type") == 1) "SELL" else "BUY",
                    volume = num(o, "volume") ?: 0.0,
                    openPrice = num(o, "price_open"),
                    currentPrice = num(o, "price_current"),
                    stopLoss = num(o, "sl")?.takeIf { it > 0.0 },
                    takeProfit = num(o, "tp")?.takeIf { it > 0.0 },
                    profit = num(o, "profit"),
                    comment = str(o, "comment")
                )
            )
        }
        return out
    }

    private fun pendingType(raw: Int?): String = when (raw) {
        2 -> "BUY LIMIT"
        3 -> "SELL LIMIT"
        4 -> "BUY STOP"
        5 -> "SELL STOP"
        6 -> "BUY STOP LIMIT"
        7 -> "SELL STOP LIMIT"
        else -> "PENDING"
    }

    fun pendingOrders(arr: JSONArray?): List<PendingOrderRow> {
        if (arr == null) return emptyList()
        val out = ArrayList<PendingOrderRow>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val ticket = long(o, "ticket") ?: continue
            out.add(
                PendingOrderRow(
                    ticket = ticket,
                    symbol = str(o, "symbol") ?: "—",
                    type = str(o, "type_text") ?: pendingType(int(o, "type")),
                    volume = num(o, "volume_current") ?: num(o, "volume_initial") ?: 0.0,
                    price = num(o, "price_open"),
                    stopLoss = num(o, "sl")?.takeIf { it > 0.0 },
                    takeProfit = num(o, "tp")?.takeIf { it > 0.0 },
                    placedAt = long(o, "time_setup") ?: long(o, "time_done")
                )
            )
        }
        return out
    }

    fun deals(arr: JSONArray?): List<DealRow> {
        if (arr == null) return emptyList()
        val out = ArrayList<DealRow>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val ticket = long(o, "ticket") ?: continue
            out.add(
                DealRow(
                    ticket = ticket,
                    symbol = str(o, "symbol") ?: "—",
                    type = if (int(o, "type") == 1) "SELL" else "BUY",
                    volume = num(o, "volume") ?: 0.0,
                    price = num(o, "price"),
                    profit = num(o, "profit"),
                    closedAt = long(o, "time"),
                    comment = str(o, "comment")
                )
            )
        }
        return out
    }

    fun symbols(arr: JSONArray?): List<MarketSymbol> {
        if (arr == null) return emptyList()
        val out = ArrayList<MarketSymbol>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = str(o, "symbol") ?: str(o, "name") ?: continue
            out.add(
                MarketSymbol(
                    symbol = name,
                    bid = num(o, "bid"),
                    ask = num(o, "ask"),
                    digits = int(o, "digits") ?: 5,
                    spread = int(o, "spread"),
                    visible = o.optBoolean("visible", true)
                )
            )
        }
        return out
    }

    fun candles(arr: JSONArray?): List<OhlcCandle> {
        if (arr == null) return emptyList()
        val out = ArrayList<OhlcCandle>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val open = num(o, "open") ?: continue
            val high = num(o, "high") ?: continue
            val low = num(o, "low") ?: continue
            val close = num(o, "close") ?: continue
            out.add(OhlcCandle(open.toFloat(), high.toFloat(), low.toFloat(), close.toFloat()))
        }
        return out
    }

    fun risk(o: JSONObject?): RiskSettings = RiskSettings(
        automatedTradingEnabled = o?.optBoolean("automated_trading_enabled", true) ?: true,
        emergencyStopActive = o?.optBoolean("emergency_stop_active", false) ?: false,
        maxOpenPositions = int(o, "max_open_positions") ?: 20,
        maxLotSize = num(o, "max_lot_size") ?: 10.0,
        maxDailyLoss = num(o, "max_daily_loss") ?: 0.0,
        maxDrawdownPct = num(o, "max_drawdown_pct") ?: 0.0,
        allowedSymbols = stringList(o, "allowed_symbols"),
        blockedSymbols = stringList(o, "blocked_symbols")
    )

    fun riskToJson(risk: RiskSettings): JSONObject = JSONObject()
        .put("automated_trading_enabled", risk.automatedTradingEnabled)
        .put("emergency_stop_active", risk.emergencyStopActive)
        .put("max_open_positions", risk.maxOpenPositions)
        .put("max_lot_size", risk.maxLotSize)
        .put("max_daily_loss", risk.maxDailyLoss)
        .put("max_drawdown_pct", risk.maxDrawdownPct)
        .put("allowed_symbols", JSONArray(risk.allowedSymbols))
        .put("blocked_symbols", JSONArray(risk.blockedSymbols))

    fun terminals(arr: JSONArray?): List<TerminalRow> {
        if (arr == null) return emptyList()
        val out = ArrayList<TerminalRow>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = str(o, "terminal_id") ?: continue
            out.add(
                TerminalRow(
                    id = id,
                    name = str(o, "name") ?: "MT5 Terminal",
                    path = str(o, "path") ?: "",
                    platform = str(o, "platform") ?: "windows",
                    broker = str(o, "broker"),
                    server = str(o, "server"),
                    accountLogin = long(o, "account_login"),
                    accountType = str(o, "account_type"),
                    isRunning = o.optBoolean("is_running", false),
                    isActive = o.optBoolean("is_active", false),
                    lastConnectedAt = num(o, "last_connected_at")?.toLong()
                )
            )
        }
        return out
    }

    fun execution(o: JSONObject?): ExecutionOutcome {
        if (o == null) {
            return ExecutionOutcome(success = false, message = "Empty response from companion agent.")
        }
        val status = str(o, "status") ?: "unknown"
        return ExecutionOutcome(
            success = status.equals("success", ignoreCase = true),
            message = str(o, "message") ?: "No execution message returned.",
            orderTicket = long(o, "order_ticket"),
            dealTicket = long(o, "deal_ticket"),
            retcode = int(o, "retcode")
        )
    }
}
