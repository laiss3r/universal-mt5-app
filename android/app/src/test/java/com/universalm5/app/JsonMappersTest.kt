package com.universalm5.app

import com.universalm5.app.data.parse.JsonMappers
import com.universalm5.app.domain.model.RiskSettings
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonMappersTest {

    @Test
    fun `account summary maps normalised companion fields`() {
        val json = JSONObject(
            """
            {
              "connection": {"status_code": "CONNECTED", "terminal_to_broker": true},
              "account": {
                "login": 12345678,
                "server": "Broker-Live",
                "currency": "USD",
                "leverage": 500,
                "balance": 1000.5,
                "equity": 1012.25,
                "used_margin": 12.5,
                "free_margin": 999.75,
                "margin_level": 8100.0,
                "floating_pnl": 11.75
              },
              "open_positions_count": 3,
              "pending_orders_count": 1
            }
            """.trimIndent()
        )

        val summary = JsonMappers.accountSummary(json)
        assertEquals(1000.5, summary.balance!!, 0.0001)
        assertEquals(1012.25, summary.equity!!, 0.0001)
        assertEquals(999.75, summary.freeMargin!!, 0.0001)
        assertEquals(12.5, summary.usedMargin!!, 0.0001)
        assertEquals(11.75, summary.floatingPnl!!, 0.0001)
        assertEquals(12345678L, summary.accountNumber)
        assertEquals(500, summary.leverage)
        assertEquals("Broker-Live", summary.server)
        assertEquals(3, summary.openPositionsCount)
        assertEquals(1, summary.pendingOrdersCount)
    }

    @Test
    fun `missing account never invents balances`() {
        val summary = JsonMappers.accountSummary(JSONObject("""{"account": null}"""))
        assertNull(summary.balance)
        assertNull(summary.equity)
        assertNull(summary.freeMargin)
        assertEquals(0, summary.openPositionsCount)
    }

    @Test
    fun `positions map side volume and zero stop levels`() {
        val arr = JSONArray(
            """
            [
              {"ticket": 1, "symbol": "EURUSD", "type": 0, "volume": 0.5, "price_open": 1.1,
               "price_current": 1.105, "sl": 0.0, "tp": 1.12, "profit": 25.0},
              {"ticket": 2, "symbol": "XAUUSD", "type": 1, "volume": 0.2, "price_open": 2400.0,
               "price_current": 2395.0, "sl": 2410.0, "tp": 0.0, "profit": 10.0}
            ]
            """.trimIndent()
        )

        val positions = JsonMappers.positions(arr)
        assertEquals(2, positions.size)
        assertEquals("BUY", positions[0].side)
        assertNull(positions[0].stopLoss)
        assertEquals(1.12, positions[0].takeProfit!!, 0.0001)
        assertEquals("SELL", positions[1].side)
        assertEquals(2410.0, positions[1].stopLoss!!, 0.0001)
        assertNull(positions[1].takeProfit)
    }

    @Test
    fun `pending orders resolve readable order types`() {
        val arr = JSONArray(
            """
            [
              {"ticket": 10, "symbol": "EURUSD", "type": 2, "volume_current": 0.3, "price_open": 1.09},
              {"ticket": 11, "symbol": "GBPUSD", "type": 3, "volume_initial": 0.4, "price_open": 1.27}
            ]
            """.trimIndent()
        )
        val orders = JsonMappers.pendingOrders(arr)
        assertEquals("BUY LIMIT", orders[0].type)
        assertEquals("SELL LIMIT", orders[1].type)
        assertEquals(0.4, orders[1].volume, 0.0001)
    }

    @Test
    fun `candles skip malformed rows instead of fabricating prices`() {
        val arr = JSONArray(
            """
            [
              {"open": 1.1, "high": 1.2, "low": 1.05, "close": 1.15},
              {"open": 1.15, "high": null, "low": 1.1, "close": 1.12}
            ]
            """.trimIndent()
        )
        val candles = JsonMappers.candles(arr)
        assertEquals(1, candles.size)
        assertEquals(1.15f, candles[0].close, 0.0001f)
    }

    @Test
    fun `risk config round-trips through json`() {
        val risk = RiskSettings(
            automatedTradingEnabled = false,
            emergencyStopActive = true,
            maxOpenPositions = 7,
            maxLotSize = 2.5,
            maxDailyLoss = 150.0,
            maxDrawdownPct = 4.5,
            blockedSymbols = listOf("XAUUSD")
        )
        val roundTripped = JsonMappers.risk(JsonMappers.riskToJson(risk))
        assertEquals(risk, roundTripped)
    }

    @Test
    fun `execution outcome reports failure honestly`() {
        val rejected = JsonMappers.execution(
            JSONObject("""{"status": "rejected", "message": "No tick data available for symbol EURUSD."}""")
        )
        assertFalse(rejected.success)
        assertTrue(rejected.message.contains("No tick data"))

        val success = JsonMappers.execution(
            JSONObject("""{"status": "success", "message": "Executed", "order_ticket": 555}""")
        )
        assertTrue(success.success)
        assertEquals(555L, success.orderTicket)
    }

    @Test
    fun `symbols map bid ask digits`() {
        val arr = JSONArray(
            """[{"symbol": "EURUSD", "bid": 1.1, "ask": 1.1002, "digits": 5, "spread": 2, "visible": true}]"""
        )
        val symbols = JsonMappers.symbols(arr)
        assertEquals(1, symbols.size)
        assertEquals("EURUSD", symbols[0].symbol)
        assertEquals(5, symbols[0].digits)
        assertEquals(1.1002, symbols[0].ask!!, 0.00001)
    }

    @Test
    fun `terminals expose active terminal state`() {
        val arr = JSONArray(
            """
            [{"terminal_id": "t1", "name": "MT5 Desktop", "path": "C:\\\\MT5\\\\terminal64.exe",
              "platform": "windows", "broker": "Exness", "server": "Exness-Live", "account_login": 42,
              "is_running": true, "is_active": true}]
            """.trimIndent()
        )
        val terminals = JsonMappers.terminals(arr)
        assertEquals(1, terminals.size)
        assertTrue(terminals[0].isActive)
        assertEquals(42L, terminals[0].accountLogin)
    }
}
