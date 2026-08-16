package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stock_movements")
data class StockMovement(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val productId: Long,
    val productName: String,
    val barcode: String,
    val type: String, // "MASUK" (Restock), "KELUAR" (Penyesuaian/Rusak), "KASIR" (Penjualan)
    val quantityChange: Int,
    val prevStock: Int,
    val newStock: Int,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
