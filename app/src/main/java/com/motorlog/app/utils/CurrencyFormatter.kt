package com.motorlog.app.utils

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object CurrencyFormatter {
    fun format(amount: Double, currencyCode: String?): String {
        val code = currencyCode?.trim()?.uppercase()
        val locale = Locale.getDefault()
        val formatter = NumberFormat.getCurrencyInstance(locale)
        if (!code.isNullOrBlank()) {
            try {
                val currency = Currency.getInstance(code)
                formatter.currency = currency
            } catch (_: Exception) {
                // Safe fallback if currency code is not recognized by Java Currency
            }
        }
        return formatter.format(amount)
    }
}
