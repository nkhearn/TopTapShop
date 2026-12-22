package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.pow

object CurrencyFormatter {

    fun currentLocale(): Locale = Locale.getDefault()

    fun currentCurrency(): Currency {
        return try {
            Currency.getInstance(currentLocale())
        } catch (_: IllegalArgumentException) {
            Currency.getInstance("USD")
        }
    }

    fun currencySymbol(): String {
        val currency = currentCurrency()
        return currency.getSymbol(currentLocale())
    }

    fun fractionDigits(): Int {
        val digits = currentCurrency().defaultFractionDigits
        return if (digits < 0) 2 else digits
    }

    private fun divisor(): BigDecimal = BigDecimal.TEN.pow(fractionDigits())

    fun formatMinor(minorUnits: Long): String {
        val locale = currentLocale()
        val format = NumberFormat.getCurrencyInstance(locale)
        val currency = currentCurrency()
        format.currency = currency
        val amount = BigDecimal.valueOf(minorUnits).divide(divisor(), fractionDigits(), RoundingMode.HALF_UP)
        return format.format(amount)
    }

    fun formatPlainInput(minorUnits: Long): String {
        val digits = fractionDigits()
        val amount = BigDecimal.valueOf(minorUnits).divide(divisor(), digits, RoundingMode.HALF_UP)
        return if (digits == 0) {
            amount.toPlainString()
        } else {
            amount.setScale(digits, RoundingMode.HALF_UP).toPlainString()
        }
    }

    /**
     * Parses a user-entered decimal string (supporting both '.' and ',' decimal separators)
     * into non-negative integer minor units, returning null if invalid or negative.
     */
    fun parseToMinor(rawInput: String): Long? {
        val cleaned = rawInput
            .trim()
            .replace(currencySymbol(), "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null

        val normalized = if (cleaned.contains(",") && !cleaned.contains(".")) {
            cleaned.replace(",", ".")
        } else {
            cleaned.replace(",", "")
        }

        return try {
            val decimal = BigDecimal(normalized)
            if (decimal < BigDecimal.ZERO) return null
            val scale = fractionDigits()
            decimal
                .setScale(scale, RoundingMode.HALF_UP)
                .multiply(divisor())
                .longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun minorUnitForMajor(majorUnits: Int): Long {
        return majorUnits.toLong() * 10.0.pow(fractionDigits()).toLong()
    }

    /**
     * Natural spoken phrase for TextToSpeech using device currency symbol & decimal text.
     */
    fun spokenPrice(minorUnits: Long): String = formatMinor(minorUnits)
}
