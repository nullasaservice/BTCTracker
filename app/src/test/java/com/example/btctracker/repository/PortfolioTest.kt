package com.example.btctracker.repository

import com.example.btctracker.network.PriceData
import org.junit.Assert.assertEquals
import org.junit.Test

class PortfolioTest {

    private val prices = PriceData(btcUsd = 100_000.0, btcEur = 90_000.0, usdToEur = 0.9)

    private fun source(status: SourceStatus) =
        SourceBalance(SourceKind.WALLET, "Wallet", null, status)

    @Test
    fun totalSumsOnlySuccessfulSources() {
        val portfolio = Portfolio(
            prices,
            fakePrice = false,
            sources = listOf(
                source(SourceStatus.Ok(0.5)),
                source(SourceStatus.Ok(0.25)),
                source(SourceStatus.Failed("HTTP 500")),
                source(SourceStatus.NotConfigured)
            )
        )

        assertEquals(0.75, portfolio.totalBtc, 1e-12)
        assertEquals(1, portfolio.failedCount)
    }

    @Test
    fun emptyPortfolioHasZeroTotal() {
        val portfolio = Portfolio(prices, fakePrice = false, sources = emptyList())

        assertEquals(0.0, portfolio.totalBtc, 0.0)
        assertEquals(0, portfolio.failedCount)
    }
}
