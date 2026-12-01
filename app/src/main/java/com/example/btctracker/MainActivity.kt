package com.example.btctracker

import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import com.example.btctracker.data.Storage
import com.example.btctracker.repository.PortfolioRepository
import com.example.btctracker.ui.PortfolioView
import com.example.btctracker.ui.controller.BalanceVisibilityController
import com.example.btctracker.ui.controller.FakePriceController
import com.example.btctracker.ui.controller.MainScreenController

class MainActivity : AppCompatActivity() {

    private lateinit var controller: MainScreenController

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val refresh = findViewById<ImageButton>(R.id.btnRefresh)
        val settings = findViewById<ImageButton>(R.id.btnSettings)
        val fakeBtn = findViewById<Button>(R.id.btnFakePrice)
        val toggleBalances = findViewById<ImageButton>(R.id.btnToggleBalances)

        val storage = Storage(this)
        val repo = PortfolioRepository(storage)

        val portfolioView = PortfolioView(
            findViewById(android.R.id.content),
            onConfigure = { controller.openSettings() },
            onClearFakePrice = { controller.clearFakePrice() }
        )

        val fakeController = FakePriceController(fakeBtn, { portfolioView.marketUsd }) {
            controller.load()
        }

        val balanceController = BalanceVisibilityController(toggleBalances, storage, portfolioView)

        controller = MainScreenController(
            this,
            portfolioView,
            refresh,
            settings,
            fakeController,
            balanceController,
            repo
        )

        controller.init()
    }

    // Coming back from Settings: pick up newly entered keys/addresses.
    override fun onRestart() {
        super.onRestart()
        controller.load()
    }
}
