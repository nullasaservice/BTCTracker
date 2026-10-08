package com.example.btctracker.repository

import com.example.btctracker.data.Storage
import com.example.btctracker.network.*
import com.example.btctracker.state.AppState
import com.example.btctracker.ui.Format
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class PortfolioRepository(private val storage: Storage) {

    suspend fun loadPortfolio(): Portfolio = coroutineScope {

        val fakeUsd = AppState.fakePriceUsd

        val marketPricesDeferred = async {
            PriceApi.fetchBTCPrice(storage.getCoinGeckoApiKey())
        }

        val addresses = storage.getAddresses()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val walletSources =
            if (addresses.isEmpty()) {
                listOf(async {
                    SourceBalance(SourceKind.WALLET, "Wallet", null, SourceStatus.NotConfigured)
                })
            } else {
                addresses.map { address ->
                    async {
                        SourceBalance(
                            SourceKind.WALLET,
                            "Wallet",
                            Format.shortAddress(address),
                            fetch { BlockchainApi.getBalance(address) }
                        )
                    }
                }
            }

        val binance = async {
            SourceBalance(
                SourceKind.BINANCE,
                "Binance",
                null,
                fetchWithKeys(storage.getBinanceKey(), storage.getBinanceSecret(), BinanceApi::getBTC)
            )
        }

        val kraken = async {
            SourceBalance(
                SourceKind.KRAKEN,
                "Kraken",
                null,
                fetchWithKeys(storage.getKrakenKey(), storage.getKrakenSecret(), KrakenApi::getBTC)
            )
        }

        val marketPrices = marketPricesDeferred.await()

        val prices =
            if (fakeUsd != null) {
                PriceData(
                    btcUsd = fakeUsd,
                    btcEur = fakeUsd * marketPrices.usdToEur,
                    usdToEur = marketPrices.usdToEur
                )
            } else {
                marketPrices
            }

        Portfolio(
            prices = prices,
            fakePrice = fakeUsd != null,
            sources = (walletSources + binance + kraken).awaitAll().sortedByRelevance(),
            marketUsd = marketPrices.btcUsd
        )
    }

    private suspend fun fetchWithKeys(
        key: String,
        secret: String,
        getter: suspend (String, String) -> Double
    ): SourceStatus =
        if (key.isBlank() || secret.isBlank()) SourceStatus.NotConfigured
        else fetch { getter(key, secret) }

    // Isolates a single source's failure so it doesn't take down the whole portfolio.
    private suspend fun fetch(block: suspend () -> Double): SourceStatus =
        try {
            SourceStatus.Ok(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SourceStatus.Failed(e.message ?: e.javaClass.simpleName)
        }
}
