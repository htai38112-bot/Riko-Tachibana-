package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val barcode: String,
    val category: String = "Umum",
    val buyPrice: Double = 0.0,    // Modal / Harga Beli
    val sellPrice: Double = 0.0,   // Harga Jual
    val stock: Int = 0,            // Stok saat ini
    val minStockAlert: Int = 5,    // Batas minimum peringatan stok menipis
    val unit: String = "pcs",      // Satuan (pcs, box, kg, botol, dll)
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val profitPerUnit: Double
        get() = sellPrice - buyPrice

    val profitMarginPercent: Double
        get() = if (sellPrice > 0) ((sellPrice - buyPrice) / sellPrice) * 100 else 0.0

    val isLowStock: Boolean
        get() = stock <= minStockAlert

    val totalStockValueBuy: Double
        get() = stock * buyPrice

    val totalStockValueSell: Double
        get() = stock * sellPrice
}
