package com.example.btctracker.ui

import java.util.Locale

object Format {

    fun btc(value: Double): String =
        String.format(Locale.US, "%.8f BTC", value)

    fun fiat(value: Double, symbol: String): String =
        String.format(Locale.US, "%,.2f %s", value, symbol)

    fun percent(value: Double): String {
        val text = String.format(Locale.US, "%+.2f%%", value)
        return if (text == "+0.00%" || text == "-0.00%") "0.00%" else text
    }

    fun shortAddress(address: String): String =
        if (address.length <= 14) address
        else "${address.take(6)}…${address.takeLast(6)}"
}
