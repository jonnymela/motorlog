package com.motorlog.app.utils

import android.content.Context
import java.util.Currency
import java.util.Locale

object UserPreferencesManager {
    private const val PREFS_NAME = "motorlog_user_preferences"
    private const val KEY_DEFAULT_CURRENCY = "default_currency_code"

    val COMMON_CURRENCIES = listOf("EUR", "USD", "GBP", "INR", "MXN", "JPY", "CAD", "AUD", "BRL", "CHF")

    fun getDefaultCurrencyCode(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_DEFAULT_CURRENCY, null)
        if (!saved.isNullOrBlank()) {
            return saved.trim().uppercase()
        }

        val detected = try {
            Currency.getInstance(Locale.getDefault())?.currencyCode ?: "EUR"
        } catch (e: Exception) {
            "EUR"
        }
        return detected.uppercase()
    }

    fun setDefaultCurrencyCode(context: Context, code: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_DEFAULT_CURRENCY, code.trim().uppercase()).apply()
    }

    fun isValidCurrencyCode(code: String?): Boolean {
        if (code.isNullOrBlank() || code.trim().length != 3) return false
        return try {
            Currency.getInstance(code.trim().uppercase()) != null
        } catch (e: Exception) {
            false
        }
    }
}
