package com.example.data.repository

import com.example.data.db.ProductDao
import com.example.data.db.StockMovementDao
import com.example.data.db.TransactionDao
import com.example.data.model.CartItem
import com.example.data.model.Product
import com.example.data.model.StockMovement
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionRecord
import com.example.util.CurrencyUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class InventoryRepository(
    private val productDao: ProductDao,
    private val transactionDao: TransactionDao,
    private val stockMovementDao: StockMovementDao
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val transactionItemListType = Types.newParameterizedType(List::class.java, TransactionItem::class.java)
    private val itemsJsonAdapter = moshi.adapter<List<TransactionItem>>(transactionItemListType)
    private val backupAdapter = moshi.adapter(BackupData::class.java)

    // Flow streams
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val lowStockProducts: Flow<List<Product>> = productDao.getLowStockProducts()
    val allCategories: Flow<List<String>> = productDao.getAllCategories()
    val allTransactions: Flow<List<TransactionRecord>> = transactionDao.getAllTransactions()
    val recentTransactions: Flow<List<TransactionRecord>> = transactionDao.getRecentTransactions(50)
    val allMovements: Flow<List<StockMovement>> = stockMovementDao.getAllMovements()

    fun searchProducts(query: String): Flow<List<Product>> = productDao.searchProducts(query)

    suspend fun getProductById(id: Long): Product? = withContext(Dispatchers.IO) {
        productDao.getProductById(id)
    }

    suspend fun getProductByBarcode(barcode: String): Product? = withContext(Dispatchers.IO) {
        productDao.getProductByBarcode(barcode.trim())
    }

    suspend fun saveProduct(product: Product): Long = withContext(Dispatchers.IO) {
        if (product.id == 0L) {
            val id = productDao.insertProduct(product)
            // Log initial stock movement
            if (product.stock > 0) {
                stockMovementDao.insertMovement(
                    StockMovement(
                        productId = id,
                        productName = product.name,
                        barcode = product.barcode,
                        type = "AWAL",
                        quantityChange = product.stock,
                        prevStock = 0,
                        newStock = product.stock,
                        note = "Stok awal saat pendaftaran barang"
                    )
                )
            }
            id
        } else {
            val old = productDao.getProductById(product.id)
            productDao.updateProduct(product.copy(updatedAt = System.currentTimeMillis()))
            if (old != null && old.stock != product.stock) {
                val diff = product.stock - old.stock
                stockMovementDao.insertMovement(
                    StockMovement(
                        productId = product.id,
                        productName = product.name,
                        barcode = product.barcode,
                        type = if (diff > 0) "MASUK" else "KELUAR",
                        quantityChange = diff,
                        prevStock = old.stock,
                        newStock = product.stock,
                        note = "Penyesuaian stok saat edit data"
                    )
                )
            }
            product.id
        }
    }

    suspend fun adjustStock(
        productId: Long,
        quantityChange: Int,
        type: String, // "MASUK", "KELUAR"
        note: String
    ): Boolean = withContext(Dispatchers.IO) {
        val product = productDao.getProductById(productId) ?: return@withContext false
        val newStock = (product.stock + quantityChange).coerceAtLeast(0)
        productDao.updateStock(productId, newStock)
        stockMovementDao.insertMovement(
            StockMovement(
                productId = productId,
                productName = product.name,
                barcode = product.barcode,
                type = type,
                quantityChange = quantityChange,
                prevStock = product.stock,
                newStock = newStock,
                note = note
            )
        )
        true
    }

    suspend fun deleteProduct(product: Product) = withContext(Dispatchers.IO) {
        productDao.deleteProduct(product)
    }

    /**
     * Checkout Kasir (POS) - Sinkronisasi otomatis stok barang
     */
    suspend fun processCheckout(
        cartItems: List<CartItem>,
        customerName: String,
        paymentMethod: String,
        cashReceived: Double
    ): Result<TransactionRecord> = withContext(Dispatchers.IO) {
        if (cartItems.isEmpty()) {
            return@withContext Result.failure(Exception("Keranjang belanja kosong"))
        }

        // Validate stock availability
        for (item in cartItems) {
            val product = productDao.getProductById(item.product.id)
                ?: return@withContext Result.failure(Exception("Barang '${item.product.name}' tidak ditemukan"))
            if (product.stock < item.quantity) {
                return@withContext Result.failure(
                    Exception("Stok '${product.name}' tidak mencukupi (Sisa: ${product.stock}, Diminta: ${item.quantity})")
                )
            }
        }

        val totalAmount = cartItems.sumOf { it.subtotal }
        val totalCost = cartItems.sumOf { it.subtotalCost }
        val totalProfit = totalAmount - totalCost
        val changeAmount = (cashReceived - totalAmount).coerceAtLeast(0.0)
        val invoiceNumber = CurrencyUtils.generateInvoiceNumber()

        val transactionItems = cartItems.map {
            TransactionItem(
                productId = it.product.id,
                productName = it.product.name,
                barcode = it.product.barcode,
                buyPrice = it.product.buyPrice,
                sellPrice = it.product.sellPrice,
                quantity = it.quantity,
                subtotal = it.subtotal,
                unit = it.product.unit
            )
        }

        val itemsJson = itemsJsonAdapter.toJson(transactionItems)

        val record = TransactionRecord(
            invoiceNumber = invoiceNumber,
            customerName = if (customerName.isBlank()) "Pelanggan Umum" else customerName,
            timestamp = System.currentTimeMillis(),
            totalAmount = totalAmount,
            totalCost = totalCost,
            totalProfit = totalProfit,
            cashReceived = if (paymentMethod == "TUNAI") cashReceived else totalAmount,
            changeAmount = if (paymentMethod == "TUNAI") changeAmount else 0.0,
            paymentMethod = paymentMethod,
            itemsJson = itemsJson
        )

        val transactionId = transactionDao.insertTransaction(record)

        // Deduct inventory stock and write movement audit log for each item
        for (item in cartItems) {
            val currentProduct = productDao.getProductById(item.product.id) ?: continue
            val updatedStock = (currentProduct.stock - item.quantity).coerceAtLeast(0)
            productDao.updateStock(item.product.id, updatedStock)

            stockMovementDao.insertMovement(
                StockMovement(
                    productId = item.product.id,
                    productName = item.product.name,
                    barcode = item.product.barcode,
                    type = "KASIR",
                    quantityChange = -item.quantity,
                    prevStock = currentProduct.stock,
                    newStock = updatedStock,
                    note = "Penjualan Faktur #$invoiceNumber"
                )
            )
        }

        Result.success(record.copy(id = transactionId))
    }

    suspend fun getProductCount(): Int = withContext(Dispatchers.IO) {
        productDao.getProductCount()
    }

    /**
     * Inisialisasi Data Sampel Retail & Toko
     */
    suspend fun populateInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        if (productDao.getProductCount() == 0) {
            val sampleProducts = listOf(
                Product(
                    name = "Kopi Susu Gula Aren 250ml",
                    barcode = "8992753110015",
                    category = "Minuman",
                    buyPrice = 7500.0,
                    sellPrice = 12000.0,
                    stock = 35,
                    minStockAlert = 5,
                    unit = "botol",
                    notes = "Varian Best Seller"
                ),
                Product(
                    name = "Teh Melati Celup Kotak",
                    barcode = "8999999002231",
                    category = "Minuman",
                    buyPrice = 5000.0,
                    sellPrice = 8500.0,
                    stock = 24,
                    minStockAlert = 5,
                    unit = "box",
                    notes = "Isi 25 kantung teh"
                ),
                Product(
                    name = "Minyak Goreng Sawit 1 Liter",
                    barcode = "8991389220014",
                    category = "Sembako",
                    buyPrice = 14500.0,
                    sellPrice = 18500.0,
                    stock = 4, // Menipis
                    minStockAlert = 5,
                    unit = "pouch",
                    notes = "Kualitas super jernih"
                ),
                Product(
                    name = "Beras Pandan Wangi 5 Kg",
                    barcode = "8998866112233",
                    category = "Sembako",
                    buyPrice = 65000.0,
                    sellPrice = 78000.0,
                    stock = 15,
                    minStockAlert = 3,
                    unit = "karung",
                    notes = "Beras pulen harum"
                ),
                Product(
                    name = "Biskuit Cokelat Sandwich",
                    barcode = "8993175102021",
                    category = "Makanan",
                    buyPrice = 6000.0,
                    sellPrice = 9500.0,
                    stock = 40,
                    minStockAlert = 8,
                    unit = "bungkus",
                    notes = "Rasa cokelat lezat"
                ),
                Product(
                    name = "Mie Instan Goreng Spesial",
                    barcode = "8998866200192",
                    category = "Makanan",
                    buyPrice = 2800.0,
                    sellPrice = 3500.0,
                    stock = 60,
                    minStockAlert = 10,
                    unit = "pcs",
                    notes = "Favorit pelanggan"
                ),
                Product(
                    name = "Sabun Mandi Cair Refill 450ml",
                    barcode = "8992695300188",
                    category = "Kebutuhan Rumah",
                    buyPrice = 18000.0,
                    sellPrice = 24500.0,
                    stock = 3, // Menipis
                    minStockAlert = 5,
                    unit = "pouch",
                    notes = "Aroma Lavender"
                ),
                Product(
                    name = "Buku Tulis Bergaris 38 Lembar",
                    barcode = "8994455667788",
                    category = "ATK",
                    buyPrice = 3000.0,
                    sellPrice = 5000.0,
                    stock = 50,
                    minStockAlert = 10,
                    unit = "buku",
                    notes = "Kertas tebal halus"
                )
            )
            productDao.insertProducts(sampleProducts)
        }
    }

    /**
     * Backup Data to JSON format for local storage or Google Drive
     */
    suspend fun exportBackupJson(currentProducts: List<Product>, currentTransactions: List<TransactionRecord>): String = withContext(Dispatchers.IO) {
        val backup = BackupData(
            version = 1,
            exportTimestamp = System.currentTimeMillis(),
            products = currentProducts,
            transactions = currentTransactions
        )
        backupAdapter.toJson(backup)
    }

    /**
     * Restore Data from JSON
     */
    suspend fun importBackupJson(jsonString: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val backup = backupAdapter.fromJson(jsonString)
                ?: return@withContext Result.failure(Exception("Format cadangan tidak valid"))
            
            if (backup.products.isNotEmpty()) {
                productDao.insertProducts(backup.products)
            }
            if (backup.transactions.isNotEmpty()) {
                transactionDao.insertTransactions(backup.transactions)
            }
            Result.success(backup.products.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Export Products to CSV format
     */
    fun exportProductsCsv(products: List<Product>): String {
        val sb = StringBuilder()
        sb.append("Barcode,Nama Barang,Kategori,Modal (Harga Beli),Harga Jual,Stok,Satuan,Status Stok\n")
        for (p in products) {
            val status = if (p.isLowStock) "MENIPIS" else "AMAN"
            sb.append("\"${p.barcode}\",\"${p.name}\",\"${p.category}\",${p.buyPrice},${p.sellPrice},${p.stock},\"${p.unit}\",\"$status\"\n")
        }
        return sb.toString()
    }
}

data class BackupData(
    val version: Int = 1,
    val exportTimestamp: Long = System.currentTimeMillis(),
    val products: List<Product> = emptyList(),
    val transactions: List<TransactionRecord> = emptyList()
)
