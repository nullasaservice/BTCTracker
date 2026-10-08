package com.example.btctracker.ui.controller

import android.widget.Button
import com.example.btctracker.state.AppState
import com.example.btctracker.ui.FakePriceDialog

class FakePriceController(
    private val button: Button,
    private val currentPriceUsd: () -> Double?,
    private val onChanged: () -> Unit
) {

    fun bind() {
        render()
    }

    fun render() {

        button.text =
            if (AppState.fakePriceUsd == null) "Add fake price"
            else "Edit fake price"

        button.setOnClickListener {
            FakePriceDialog.show(button.context, currentPriceUsd(), AppState.fakePriceUsd) { value ->
                AppState.fakePriceUsd = value
                render()
                onChanged()
            }
        }
    }

    fun clear() {
        AppState.fakePriceUsd = null
        render()
        onChanged()
    }
}