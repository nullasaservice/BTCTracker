package com.example.btctracker.repository

import com.example.btctracker.network.PriceData

data class Portfolio(
    val prices: PriceData,
    val fakePrice: Boolean,
    val sources: List<SourceBalance>
) {
    val totalBtc: Double
        get() = sources.sumOf { (it.status as? SourceStatus.Ok)?.btc ?: 0.0 }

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
