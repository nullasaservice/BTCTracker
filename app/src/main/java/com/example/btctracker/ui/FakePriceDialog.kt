package com.example.btctracker.ui

import android.content.Context
import android.content.DialogInterface
import android.view.LayoutInflater
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import androidx.core.widget.doAfterTextChanged
import com.example.btctracker.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Locale

object FakePriceDialog {

    fun show(
        context: Context,
        currentUsd: Double?,
        initialUsd: Double?,
        onSet: (Double) -> Unit
    ) {

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_fake_price, null)
        val inputLayout = view.findViewById<TextInputLayout>(R.id.tilFakePrice)
        val input = view.findViewById<TextInputEditText>(R.id.etFakePrice)

        if (currentUsd != null) {
            inputLayout.helperText = "Market price: ${Format.fiat(currentUsd, "USD")}"
            inputLayout.placeholderText = String.format(Locale.US, "%.0f", currentUsd)
        }

        if (initialUsd != null) {
            input.setText(String.format(Locale.US, "%.2f", initialUsd).removeSuffix(".00"))
            input.selectAll()
        }

        fun parsedValue(): Double? =
            input.text?.toString()?.toDoubleOrNull()?.takeIf { it > 0.0 }

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(if (initialUsd == null) "Set fake BTC price" else "Edit fake BTC price")
            .setView(view)
            .setPositiveButton("Set") { _, _ ->
                parsedValue()?.let(onSet)
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)

        dialog.setOnShowListener {
            val setButton = dialog.getButton(DialogInterface.BUTTON_POSITIVE)
            setButton.isEnabled = parsedValue() != null

            input.doAfterTextChanged {
                setButton.isEnabled = parsedValue() != null
            }

            input.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE && setButton.isEnabled) {
                    setButton.performClick()
                    true
                } else {
                    false
                }
            }

            input.requestFocus()
        }

        dialog.show()
    }
}
