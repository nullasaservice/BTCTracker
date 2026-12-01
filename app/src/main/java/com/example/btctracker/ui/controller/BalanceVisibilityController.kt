package com.example.btctracker.ui.controller

import android.widget.ImageButton
import com.example.btctracker.R
import com.example.btctracker.data.Storage
import com.example.btctracker.ui.PortfolioView

class BalanceVisibilityController(
    private val button: ImageButton,
    private val storage: Storage,
    private val portfolioView: PortfolioView
) {

    fun bind() {

        button.setOnClickListener {
            storage.setBalancesHidden(!storage.getBalancesHidden())
            render()
        }

        render()
    }

    private fun render() {

        val hidden = storage.getBalancesHidden()

        button.setImageResource(
            if (hidden) R.drawable.baseline_visibility_off_24
            else R.drawable.baseline_visibility_24
        )
        button.contentDescription = if (hidden) "Show balances" else "Hide balances"

        portfolioView.setBalancesHidden(hidden)
    }
}
