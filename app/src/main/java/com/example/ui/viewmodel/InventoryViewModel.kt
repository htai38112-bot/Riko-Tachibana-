package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.CartItem
import com.example.data.model.Product
import com.example.data.model.StockMovement
import com.example.data.model.StoreProfile
import com.example.data.model.TransactionRecord
import com.example.data.repository.InventoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ScannerTarget {
    CASHIER,
    INVENTORY_SEARCH,
    PRODUCT_FORM
}

class InventoryViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = InventoryRepository(
        db.productDao(),
        db.transactionDao(),
        db.stockMovementDao()
    )

    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<Product>> = repository.lowStockProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<String>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionRecord>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockMovements: StateFlow<List<StockMovement>> = repository.allMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search and filter states
    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow<String?>(null)

    // Filtered products flow
    val filteredProducts: StateFlow<List<Product>> = combine(
        allProducts,
        searchQuery,
        selectedCategory
    ) { list, query, category ->
        list.filter { product ->
            val matchQuery = query.isBlank() ||
                    product.name.contains(query, ignoreCase = true) ||
                    product.barcode.contains(query, ignoreCase = true) ||
                    product.category.contains(query, ignoreCase = true)
            val matchCategory = category == null || product.category.equals(category, ignoreCase = true)
            matchQuery && matchCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Cashier Cart state
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    // Store profile
    private val _storeProfile = MutableStateFlow(StoreProfile())
    val storeProfile: StateFlow<StoreProfile> = _storeProfile.asStateFlow()

    // Scanner UI state
    private val _isScannerOpen = MutableStateFlow(false)
    val isScannerOpen: StateFlow<Boolean> = _isScannerOpen.asStateFlow()

    private val _scannerTarget = MutableStateFlow(ScannerTarget.CASHIER)
    val scannerTarget: StateFlow<ScannerTarget> = _scannerTarget.asStateFlow()

    // Scanned code callback for product form
    private val _formScannedBarcode = MutableStateFlow<String?>(null)
    val formScannedBarcode: StateFlow<String?> = _formScannedBarcode.asStateFlow()

    // UI Message & Dialog state
    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val _lastTransaction = MutableStateFlow<TransactionRecord?>(null)
    val lastTransaction: StateFlow<TransactionRecord?> = _lastTransaction.asStateFlow()

    init {
        viewModelScope.launch {
            repository.populateInitialDataIfEmpty()
        }
    }

    fun openScanner(target: ScannerTarget) {
        _scannerTarget.value = target
        _isScannerOpen.value = true
    }

    fun closeScanner() {
        _isScannerOpen.value = false
    }

    fun clearFormScannedBarcode() {
        _formScannedBarcode.value = null
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun clearLastTransaction() {
        _lastTransaction.value = null
    }

    /**
     * Dispatcher ketika barcode berhasil discan dari kamera
     */
    fun onBarcodeScanned(code: String) {
        val cleanCode = code.trim()
        when (_scannerTarget.value) {
            ScannerTarget.CASHIER -> {
                viewModelScope.launch {
                    val product = repository.getProductByBarcode(cleanCode)
                    if (product != null) {
                        if (product.stock > 0) {
                            addToCart(product)
                            _uiMessage.value = "Ditambahkan ke keranjang: ${product.name}"
                        } else {
                            _uiMessage.value = "Peringatan: Stok '${product.name}' habis!"
                        }
                    } else {
                        _uiMessage.value = "Barang dengan barcode '$cleanCode' belum terdaftar"
                    }
                }
            }
            ScannerTarget.INVENTORY_SEARCH -> {
                searchQuery.value = cleanCode
                _uiMessage.value = "Mencari barcode: $cleanCode"
            }
            ScannerTarget.PRODUCT_FORM -> {
                _formScannedBarcode.value = cleanCode
                _uiMessage.value = "Barcode terdeteksi: $cleanCode"
            }
        }
    }

    // POS / Cashier Cart operations
    fun addToCart(product: Product, quantity: Int = 1) {
        val current = _cart.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == product.id }
        if (index >= 0) {
            val existing = current[index]
            val newQty = existing.quantity + quantity
            if (newQty <= product.stock) {
                current[index] = existing.copy(quantity = newQty)
                _cart.value = current
            } else {
                _uiMessage.value = "Jumlah melebihi sisa stok (${product.stock})"
            }
        } else {
            if (product.stock >= quantity) {
                current.add(CartItem(product = product, quantity = quantity))
                _cart.value = current
            } else {
                _uiMessage.value = "Stok tidak mencukupi"
            }
        }
    }

    fun updateCartQuantity(productId: Long, newQuantity: Int) {
        if (newQuantity <= 0) {
            removeFromCart(productId)
            return
        }
        val current = _cart.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == productId }
        if (index >= 0) {
            val item = current[index]
            if (newQuantity <= item.product.stock) {
                current[index] = item.copy(quantity = newQuantity)
                _cart.value = current
            } else {
                _uiMessage.value = "Maksimal stok tersedia: ${item.product.stock}"
            }
        }
    }

    fun removeFromCart(productId: Long) {
        _cart.value = _cart.value.filter { it.product.id != productId }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    /**
     * Checkout POS - Sinkronisasi otomatis pengurangan stok di Room DB
     */
    fun processCheckout(
        customerName: String,
        paymentMethod: String,
        cashReceived: Double,
        onSuccess: (TransactionRecord) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.processCheckout(
                cartItems = _cart.value,
                customerName = customerName,
                paymentMethod = paymentMethod,
                cashReceived = cashReceived
            )
            result.onSuccess { transaction ->
                _lastTransaction.value = transaction
                clearCart()
                _uiMessage.value = "Transaksi berhasil! Stok otomatis disinkronkan."
                onSuccess(transaction)
            }.onFailure { error ->
                _uiMessage.value = "Gagal checkout: ${error.message}"
            }
        }
    }

    // Inventory operations
    fun saveProduct(product: Product, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            if (product.name.isBlank()) {
                _uiMessage.value = "Nama barang tidak boleh kosong"
                return@launch
            }
            if (product.barcode.isBlank()) {
                _uiMessage.value = "Barcode tidak boleh kosong"
                return@launch
            }
            repository.saveProduct(product)
            _uiMessage.value = "Barang '${product.name}' berhasil disimpan"
            onSuccess()
        }
    }

    fun adjustStock(productId: Long, qtyChange: Int, type: String, note: String) {
        viewModelScope.launch {
            val success = repository.adjustStock(productId, qtyChange, type, note)
            if (success) {
                _uiMessage.value = "Stok berhasil diperbarui ($type: $qtyChange)"
            }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            _uiMessage.value = "Barang '${product.name}' berhasil dihapus"
        }
    }

    fun updateStoreProfile(profile: StoreProfile) {
        _storeProfile.value = profile
        _uiMessage.value = "Profil toko berhasil diperbarui"
    }

    // Backup & Restore operations
    suspend fun getBackupJson(): String {
        return repository.exportBackupJson(allProducts.value, transactions.value)
    }

    fun restoreBackupJson(jsonString: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(jsonString)
            result.onSuccess { count ->
                _uiMessage.value = "Berhasil memulihkan $count data barang dari cadangan!"
            }.onFailure {
                _uiMessage.value = "Gagal memulihkan cadangan: ${it.message}"
            }
        }
    }

    fun getProductsCsv(): String {
        return repository.exportProductsCsv(allProducts.value)
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            repository.populateInitialDataIfEmpty()
            _uiMessage.value = "Data contoh berhasil dimuat"
        }
    }
}
