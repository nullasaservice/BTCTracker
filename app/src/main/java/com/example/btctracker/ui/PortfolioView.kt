package com.example.btctracker.ui

import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.viewpager2.widget.MarginPageTransformer
import androidx.viewpager2.widget.ViewPager2
import com.example.btctracker.R
import com.example.btctracker.repository.Portfolio
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class PortfolioView(
    root: View,
    onConfigure: () -> Unit
) {

    private val fakeBanner: TextView = root.findViewById(R.id.txtFakeBanner)
    private val priceUsd: TextView = root.findViewById(R.id.txtPriceUsd)
    private val priceEur: TextView = root.findViewById(R.id.txtPriceEur)
    private val totalBtc: TextView = root.findViewById(R.id.txtTotalBtc)
    private val totalUsd: TextView = root.findViewById(R.id.txtTotalUsd)
    private val totalEur: TextView = root.findViewById(R.id.txtTotalEur)
    private val partial: TextView = root.findViewById(R.id.txtPartial)
    private val progress: ProgressBar = root.findViewById(R.id.progress)
    private val error: TextView = root.findViewById(R.id.txtError)
    private val pager: ViewPager2 = root.findViewById(R.id.pagerSources)
    private val dots: TabLayout = root.findViewById(R.id.tabDots)

    private val adapter = SourceCardAdapter(onConfigure)

    init {
        pager.adapter = adapter
        pager.offscreenPageLimit = 1
        pager.setPageTransformer(
            MarginPageTransformer(root.resources.getDimensionPixelSize(R.dimen.card_page_margin))
        )
        TabLayoutMediator(dots, pager) { _, _ -> }.attach()
    }

    fun showLoading() {
        progress.visibility = View.VISIBLE
        error.visibility = View.GONE
    }

    fun showError(message: String) {
        progress.visibility = View.GONE
        error.text = "Error: $message"
        error.visibility = View.VISIBLE
    }

    fun render(portfolio: Portfolio) {

        progress.visibility = View.GONE
        error.visibility = View.GONE

        val prices = portfolio.prices
        val total = portfolio.totalBtc

        fakeBanner.visibility = if (portfolio.fakePrice) View.VISIBLE else View.GONE

        priceUsd.text = Format.fiat(prices.btcUsd, "USD")
        priceEur.text = Format.fiat(prices.btcEur, "EUR")

        totalBtc.text = Format.btc(total)
        totalUsd.text = Format.fiat(total * prices.btcUsd, "USD")
        totalEur.text = Format.fiat(total * prices.btcEur, "EUR")

        val failed = portfolio.failedCount
        partial.text =
            if (failed == 1) "Excludes 1 source that failed to load"
            else "Excludes $failed sources that failed to load"
        partial.visibility = if (failed > 0) View.VISIBLE else View.GONE

        adapter.submit(portfolio.sources, prices)
        // Order can change between loads, so always start from the most relevant card.
        pager.setCurrentItem(0, false)
    }
}
