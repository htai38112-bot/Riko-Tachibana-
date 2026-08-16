package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceNumber: String,
    val customerName: String = "Pelanggan Umum",
    val timestamp: Long = System.currentTimeMillis(),
    val totalAmount: Double = 0.0,     // Total Nilai Penjualan (Harga Jual)
    val totalCost: Double = 0.0,       // Total Modal
    val totalProfit: Double = 0.0,     // Keuntungan Bersih (totalAmount - totalCost)
    val cashReceived: Double = 0.0,    // Uang Diterima dari Pembeli
    val changeAmount: Double = 0.0,    // Kembalian
    val paymentMethod: String = "TUNAI", // TUNAI, QRIS, TRANSFER
    val itemsJson: String = "[]"       // Serialized list of purchased items
)

data class TransactionItem(
    val productId: Long,
    val productName: String,
    val barcode: String,
    val buyPrice: Double,
    val sellPrice: Double,
    val quantity: Int,
    val subtotal: Double,
    val unit: String
)
