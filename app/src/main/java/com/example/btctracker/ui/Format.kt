package com.example.btctracker.ui

import java.util.Locale

object Format {

    fun btc(value: Double): String =
        String.format(Locale.US, "%.8f BTC", value)

    fun fiat(value: Double, symbol: String): String =
        String.format(Locale.US, "%,.2f %s", value, symbol)

    fun shortAddress(address: String): String =
        if (address.length <= 14) address
        else "${address.take(6)}…${address.takeLast(6)}"
}
