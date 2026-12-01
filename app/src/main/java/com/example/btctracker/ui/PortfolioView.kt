package com.example.btctracker.ui

import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.viewpager2.widget.MarginPageTransformer
import androidx.viewpager2.widget.ViewPager2
import com.example.btctracker.R
import com.example.btctracker.repository.Portfolio
import com.google.android.material.color.MaterialColors
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class PortfolioView(
    root: View,
    onConfigure: () -> Unit,
    onClearFakePrice: () -> Unit
) {

    private val fakeBanner: View = root.findViewById(R.id.cardFakeBanner)
    private val fakeTitle: TextView = root.findViewById(R.id.txtFakeTitle)
    private val fakeSubtitle: TextView = root.findViewById(R.id.txtFakeSubtitle)
    private val fakeChangePill: View = root.findViewById(R.id.pillFakeChange)
    private val fakeChangeArrow: ImageView = root.findViewById(R.id.imgFakeArrow)
    private val fakeChangeText: TextView = root.findViewById(R.id.txtFakeChange)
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

    var marketUsd: Double? = null
        private set

    private var last: Portfolio? = null
    private var balancesHidden = false

    init {
        pager.adapter = adapter
        root.findViewById<View>(R.id.btnClearFake).setOnClickListener { onClearFakePrice() }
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
        marketUsd = portfolio.marketUsd

        fakeBanner.visibility = if (portfolio.fakePrice) View.VISIBLE else View.GONE
        fakeTitle.text = "Simulating BTC at ${Format.fiat(prices.btcUsd, "USD")}"
        fakeSubtitle.text = "vs market ${Format.fiat(portfolio.marketUsd, "USD")}"
        portfolio.fakeChangePct?.let(::renderFakeChange)

        priceUsd.text = Format.fiat(prices.btcUsd, "USD")
        priceEur.text = Format.fiat(prices.btcEur, "EUR")

        last = portfolio
        renderTotals(portfolio)

        val failed = portfolio.failedCount
        partial.text =
            if (failed == 1) "Excludes 1 source that failed to load"
            else "Excludes $failed sources that failed to load"
        partial.visibility = if (failed > 0) View.VISIBLE else View.GONE

        adapter.submit(portfolio.sources, prices)
        // Order can change between loads, so always start from the most relevant card.
        pager.setCurrentItem(0, false)
    }

    fun setBalancesHidden(hidden: Boolean) {
        balancesHidden = hidden
        last?.let(::renderTotals)
        adapter.balancesHidden = hidden
        pager.requestTransform()
    }

    private fun renderTotals(portfolio: Portfolio) {

        if (balancesHidden) {
            totalBtc.text = HIDDEN
            totalUsd.text = HIDDEN
            totalEur.text = HIDDEN
            return
        }

        val prices = portfolio.prices
        val total = portfolio.totalBtc

        totalBtc.text = Format.btc(total)
        totalUsd.text = Format.fiat(total * prices.btcUsd, "USD")
        totalEur.text = Format.fiat(total * prices.btcEur, "EUR")
    }

    private fun renderFakeChange(pct: Double) {

        val text = Format.percent(pct)
        val context = fakeChangePill.context

        val (color, arrow) = when {
            text == "0.00%" ->
                MaterialColors.getColor(fakeChangePill, com.google.android.material.R.attr.colorOnTertiaryContainer) to null
            pct > 0 ->
                ContextCompat.getColor(context, R.color.price_up) to R.drawable.baseline_arrow_upward_24
            else ->
                ContextCompat.getColor(context, R.color.price_down) to R.drawable.baseline_arrow_downward_24
        }

        fakeChangeText.text = text
        fakeChangeText.setTextColor(color)

        fakeChangeArrow.visibility = if (arrow == null) View.GONE else View.VISIBLE
        arrow?.let { fakeChangeArrow.setImageResource(it) }
        fakeChangeArrow.imageTintList = ColorStateList.valueOf(color)

        fakeChangePill.backgroundTintList =
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 0x26))
    }

    private companion object {
        const val HIDDEN = "****"
    }
}
