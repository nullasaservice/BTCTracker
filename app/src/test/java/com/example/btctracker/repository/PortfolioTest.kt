package com.example.btctracker.repository

import com.example.btctracker.network.PriceData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun sortedByRelevancePutsFundedSourcesFirst() {
        fun src(title: String, status: SourceStatus) =
            SourceBalance(SourceKind.WALLET, title, null, status)

        val sorted = listOf(
            src("wallet-small", SourceStatus.Ok(0.1)),
            src("binance-unconfigured", SourceStatus.NotConfigured),
            src("empty", SourceStatus.Ok(0.0)),
            src("failed", SourceStatus.Failed("HTTP 500")),
            src("kraken-big", SourceStatus.Ok(2.0))
        ).sortedByRelevance()

        assertEquals(
            listOf("kraken-big", "wallet-small", "failed", "empty", "binance-unconfigured"),
            sorted.map { it.title }
        )
    }

    @Test
    fun fakeChangePctComparesFakeToMarketPrice() {
        val up = Portfolio(prices.copy(btcUsd = 150_000.0), fakePrice = true, sources = emptyList(), marketUsd = 100_000.0)
        val down = Portfolio(prices.copy(btcUsd = 80_000.0), fakePrice = true, sources = emptyList(), marketUsd = 100_000.0)
        val off = Portfolio(prices, fakePrice = false, sources = emptyList())

        assertEquals(50.0, up.fakeChangePct!!, 1e-9)
        assertEquals(-20.0, down.fakeChangePct!!, 1e-9)
        assertNull(off.fakeChangePct)
    }
}
