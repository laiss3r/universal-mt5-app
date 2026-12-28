package com.universalm5.app.data.repository

import com.universalm5.app.domain.model.BrokerEntry

object BrokerRegistry {
    val brokers: List<BrokerEntry> = listOf(
        BrokerEntry("Exness", listOf("Exness-MT5Trial", "Exness-MT5Real")),
        BrokerEntry("Deriv", listOf("Deriv-Demo", "Deriv-Server")),
        BrokerEntry("XM", listOf("XMGlobal-MT5", "XMGlobal-MT5 2")),
        BrokerEntry("IC Markets", listOf("ICMarketsSC-Demo", "ICMarketsSC-MT5")),
        BrokerEntry("Pepperstone", listOf("Pepperstone-Demo", "Pepperstone-MT5-Live01")),
        BrokerEntry("Other MT5 Broker", emptyList())
    )
}
