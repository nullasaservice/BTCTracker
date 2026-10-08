package com.example.btctracker

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.btctracker.data.Storage
import com.example.btctracker.ui.controller.SettingsScreenController
import com.google.android.material.appbar.MaterialToolbar

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener {
            finish()
        }

        val storage = Storage(this)

        val controller = SettingsScreenController(
            storage,
            findViewById(R.id.etBinanceKey),
            findViewById(R.id.etBinanceSecret),
            findViewById(R.id.etKrakenKey),
            findViewById(R.id.etKrakenSecret),
            findViewById(R.id.etAddresses),
            findViewById(R.id.etCgKey),
            findViewById(R.id.btnSave)
        ) {
            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
            finish()
        }

        controller.init()
    }
}