package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CurrencyUtils {
    private val localeID = Locale("in", "ID")
    private val formatter = NumberFormat.getCurrencyInstance(localeID).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    fun formatRupiah(amount: Double): String {
        return try {
            formatter.format(amount).replace("Rp", "Rp ")
        } catch (e: Exception) {
            "Rp " + String.format(Locale.US, "%,.0f", amount).replace(',', '.')
        }
    }

    fun formatNumber(number: Int): String {
        return NumberFormat.getNumberInstance(localeID).format(number)
    }

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", localeID)
        return sdf.format(Date(timestamp))
    }

    fun formatDateOnly(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", localeID)
        return sdf.format(Date(timestamp))
    }

    fun generateInvoiceNumber(): String {
        val sdf = SimpleDateFormat("yyMMddHHmmss", Locale.US)
        val rand = (100..999).random()
        return "INV-${sdf.format(Date())}-$rand"
    }

    fun generateRandomBarcode(): String {
        val timestamp = System.currentTimeMillis().toString().takeLast(8)
        val rand = (1000..9999).random()
        return "899$timestamp$rand".take(13)
    }
}
