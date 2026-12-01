package com.example.btctracker.ui.controller

import android.content.Intent
import android.widget.ImageButton
import com.example.btctracker.MainActivity
import com.example.btctracker.SettingsActivity
import com.example.btctracker.repository.PortfolioRepository
import com.example.btctracker.ui.PortfolioView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainScreenController(
    private val activity: MainActivity,
    private val portfolioView: PortfolioView,
    private val refreshBtn: ImageButton,
    private val settingsBtn: ImageButton,
    private val fakeController: FakePriceController,
    private val balanceController: BalanceVisibilityController,
    private val repo: PortfolioRepository
) {

    fun init() {

        fakeController.bind()
        // Before load(), so hidden balances never flash on screen.
        balanceController.bind()

        refreshBtn.setOnClickListener {
            load()
        }

        settingsBtn.setOnClickListener {
            openSettings()
        }

        load()
    }

    fun openSettings() {
        activity.startActivity(
            Intent(activity, SettingsActivity::class.java)
        )
    }

    fun clearFakePrice() {
        fakeController.clear()
    }

    fun load() {

        CoroutineScope(Dispatchers.Main).launch {
            portfolioView.showLoading()

            try {

                portfolioView.render(repo.loadPortfolio())

            } catch (e: Exception) {

                portfolioView.showError(e.message ?: e.javaClass.simpleName)
            }
        }

    }
}
