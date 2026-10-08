package com.example.btctracker.repository

import com.example.btctracker.network.PriceData

data class Portfolio(
    val prices: PriceData,
    val fakePrice: Boolean,
    val sources: List<SourceBalance>,
    val marketUsd: Double = prices.btcUsd
) {
    val totalBtc: Double
        get() = sources.sumOf { (it.status as? SourceStatus.Ok)?.btc ?: 0.0 }

    // How far the simulated price is from the market price, in percent. Null outside fake mode.
    val fakeChangePct: Double?
        get() = if (fakePrice) (prices.btcUsd - marketUsd) / marketUsd * 100 else null

    val failedCount: Int
        get() = sources.count { it.status is SourceStatus.Failed }
}

enum class SourceKind { WALLET, BINANCE, KRAKEN }

data class SourceBalance(
    val kind: SourceKind,
    val title: String,
    val subtitle: String?,
    val status: SourceStatus
)

sealed interface SourceStatus {
    data class Ok(val btc: Double) : SourceStatus
    data object NotConfigured : SourceStatus
    data class Failed(val message: String) : SourceStatus
}

// Funded sources first (largest balance first), then failures, then empty, then unconfigured.
fun List<SourceBalance>.sortedByRelevance(): List<SourceBalance> =
    sortedWith(
        compareBy<SourceBalance> { it.relevanceRank() }
            .thenByDescending { (it.status as? SourceStatus.Ok)?.btc ?: 0.0 }
    )

private fun SourceBalance.relevanceRank(): Int =
    when (val s = status) {
        is SourceStatus.Ok -> if (s.btc > 0.0) 0 else 2
        is SourceStatus.Failed -> 1
        SourceStatus.NotConfigured -> 3
    }
