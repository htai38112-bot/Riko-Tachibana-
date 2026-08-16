package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RemoveShoppingCart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Product
import com.example.ui.components.BarcodeCard
import com.example.ui.components.StatCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RoseExpense
import com.example.ui.viewmodel.InventoryViewModel
import com.example.ui.viewmodel.ScannerTarget
import com.example.util.CurrencyUtils
import com.example.util.PrintHelper

@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val products by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val lowStockProducts by viewModel.lowStockProducts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val storeProfile by viewModel.storeProfile.collectAsStateWithLifecycle()
    val formScannedBarcode by viewModel.formScannedBarcode.collectAsStateWithLifecycle()

    var showAddEditDialog by remember { mutableStateOf(false) }
    var productToEdit by remember { mutableStateOf<Product?>(null) }
    var showAdjustStockDialog by remember { mutableStateOf(false) }
    var productToAdjust by remember { mutableStateOf<Product?>(null) }
    var adjustType by remember { mutableStateOf("MASUK") }
    var showBarcodeDetailDialog by remember { mutableStateOf(false) }
    var selectedProductBarcode by remember { mutableStateOf<Product?>(null) }
    var productToDelete by remember { mutableStateOf<Product?>(null) }
    var filterOnlyLowStock by remember { mutableStateOf(false) }

    // Calculated metrics
    val totalAssetBuy = remember(allProducts) { allProducts.sumOf { it.totalStockValueBuy } }
    val totalAssetSell = remember(allProducts) { allProducts.sumOf { it.totalStockValueSell } }
    val estimatedTotalProfit = totalAssetSell - totalAssetBuy

    val displayedProducts = remember(products, filterOnlyLowStock) {
        if (filterOnlyLowStock) products.filter { it.isLowStock } else products
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 90.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Dashboard KPI Stat Cards
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Ringkasan Inventaris & Nilai Stok",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "Total Modal Aset",
                            value = CurrencyUtils.formatRupiah(totalAssetBuy),
                            subtitle = "${allProducts.size} item terdaftar",
                            icon = Icons.Default.Inventory,
                            accentColor = PrimaryBlue,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "Potensi Laba",
                            value = CurrencyUtils.formatRupiah(estimatedTotalProfit),
                            subtitle = "Nilai Jual: ${CurrencyUtils.formatRupiah(totalAssetSell)}",
                            icon = Icons.Default.TrendingUp,
                            accentColor = EmeraldProfit,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Low Stock Alert Banner
                    if (lowStockProducts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { filterOnlyLowStock = !filterOnlyLowStock }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${lowStockProducts.size} Barang Stok Menipis",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF92400E)
                                        )
                                        Text(
                                            text = if (filterOnlyLowStock) "Ketuk untuk melihat semua barang" else "Ketuk untuk filter barang menipis",
                                            fontSize = 11.sp,
                                            color = Color(0xFFB45309)
                                        )
                                    }
                                }

                                FilterChip(
                                    selected = filterOnlyLowStock,
                                    onClick = { filterOnlyLowStock = !filterOnlyLowStock },
                                    label = { Text(if (filterOnlyLowStock) "Aktif" else "Filter", fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }

            // Search Bar & Filter Section
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.searchQuery.value = it },
                                placeholder = { Text("Cari nama, SKU, atau kategori...", fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("inventory_search_input")
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            IconButton(
                                onClick = { viewModel.openScanner(ScannerTarget.INVENTORY_SEARCH) },
                                modifier = Modifier
                                    .background(PrimaryBlue.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                    .testTag("inventory_scan_search_button")
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Cari", tint = PrimaryBlue)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Category Pills
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null && !filterOnlyLowStock,
                                    onClick = {
                                        viewModel.selectedCategory.value = null
                                        filterOnlyLowStock = false
                                    },
                                    label = { Text("Semua (${allProducts.size})") }
                                )
                            }
                            items(categories) { cat ->
                                FilterChip(
                                    selected = selectedCategory.equals(cat, ignoreCase = true),
                                    onClick = {
                                        viewModel.selectedCategory.value = if (selectedCategory == cat) null else cat
                                    },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                }
            }

            // Products List
            if (displayedProducts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Inventory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Tidak ada data barang", fontWeight = FontWeight.Bold)
                            Text(
                                "Tambahkan barang baru dengan tombol + di bawah",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                items(displayedProducts, key = { it.id }) { product ->
                    ProductInventoryCard(
                        product = product,
                        onRestock = {
                            productToAdjust = product
                            adjustType = "MASUK"
                            showAdjustStockDialog = true
                        },
                        onAdjustOut = {
                            productToAdjust = product
                            adjustType = "KELUAR"
                            showAdjustStockDialog = true
                        },
                        onShowBarcode = {
                            selectedProductBarcode = product
                            showBarcodeDetailDialog = true
                        },
                        onEdit = {
                            productToEdit = product
                            showAddEditDialog = true
                        },
                        onDelete = {
                            productToDelete = product
                        },
                        onPrintTag = {
                            PrintHelper.printPriceTags(context, listOf(product), storeProfile.storeName, showModal = true)
                        }
                    )
                }
            }
        }

        // FAB: Add New Product
        FloatingActionButton(
            onClick = {
                productToEdit = null
                viewModel.clearFormScannedBarcode()
                showAddEditDialog = true
            },
            containerColor = PrimaryBlue,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_product_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Tambah Barang", modifier = Modifier.size(28.dp))
        }
    }

    // Add / Edit Product Modal Dialog
    if (showAddEditDialog) {
        AddEditProductDialog(
            initialProduct = productToEdit,
            scannedBarcode = formScannedBarcode,
            onOpenScanner = {
                viewModel.openScanner(ScannerTarget.PRODUCT_FORM)
            },
            onDismiss = {
                showAddEditDialog = false
                productToEdit = null
                viewModel.clearFormScannedBarcode()
            },
            onSave = { updatedProduct ->
                viewModel.saveProduct(updatedProduct) {
                    showAddEditDialog = false
                    productToEdit = null
                    viewModel.clearFormScannedBarcode()
                }
            }
        )
    }

    // Quick Stock In / Out Adjustment Dialog
    if (showAdjustStockDialog && productToAdjust != null) {
        StockAdjustmentDialog(
            product = productToAdjust!!,
            initialType = adjustType,
            onDismiss = {
                showAdjustStockDialog = false
                productToAdjust = null
            },
            onConfirm = { qtyChange, type, note ->
                viewModel.adjustStock(
                    productId = productToAdjust!!.id,
                    qtyChange = if (type == "MASUK") qtyChange else -qtyChange,
                    type = type,
                    note = note
                )
                showAdjustStockDialog = false
                productToAdjust = null
            }
        )
    }

    // Barcode Detail & Single Print Dialog
    if (showBarcodeDetailDialog && selectedProductBarcode != null) {
        Dialog(onDismissRequest = { showBarcodeDetailDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    BarcodeCard(
                        product = selectedProductBarcode!!,
                        onPrintTag = {
                            PrintHelper.printPriceTags(
                                context,
                                listOf(selectedProductBarcode!!),
                                storeProfile.storeName,
                                showModal = true
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    FilledTonalButton(
                        onClick = { showBarcodeDetailDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tutup")
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (productToDelete != null) {
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Hapus Barang?") },
            text = { Text("Apakah Anda yakin ingin menghapus '${productToDelete?.name}' dari daftar stok inventaris?") },
            confirmButton = {
                Button(
                    onClick = {
                        productToDelete?.let { viewModel.deleteProduct(it) }
                        productToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseExpense)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun ProductInventoryCard(
    product: Product,
    onRestock: () -> Unit,
    onAdjustOut: () -> Unit,
    onShowBarcode: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPrintTag: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Name, Category, More Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${product.category} • Satuan: ${product.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu Opsi")
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Lihat Barcode / QR") },
                            leadingIcon = { Icon(Icons.Default.QrCode, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShowBarcode()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Cetak Label Harga") },
                            leadingIcon = { Icon(Icons.Default.Print, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onPrintTag()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Produk") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Hapus", color = RoseExpense) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = RoseExpense) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Barcode text with QR Icon click
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                    .clickable { onShowBarcode() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = product.barcode,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("(Klik untuk lihat)", fontSize = 10.sp, color = PrimaryBlue)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Price & Profit Breakdown Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Modal / Beli", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        CurrencyUtils.formatRupiah(product.buyPrice),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFFDC2626)
                    )
                }

                Column {
                    Text("Harga Jual", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        CurrencyUtils.formatRupiah(product.sellPrice),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = PrimaryBlue
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Margin Laba", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "+${String.format("%.1f", product.profitMarginPercent)}%",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EmeraldProfit
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stock Status & Quick Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stock Badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(
                                if (product.stock == 0) RoseExpense.copy(alpha = 0.15f)
                                else if (product.isLowStock) Color(0xFFFEF3C7)
                                else Color(0xFFDCFCE7),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (product.stock == 0) "STOK HABIS" else "Stok: ${product.stock} ${product.unit}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (product.stock == 0) RoseExpense
                            else if (product.isLowStock) Color(0xFFD97706)
                            else Color(0xFF15803D)
                        )
                    }

                    if (product.isLowStock && product.stock > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("(Min: ${product.minStockAlert})", fontSize = 10.sp, color = AmberWarning)
                    }
                }

                // Quick Stock Adjustment Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = onRestock,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+ Stok", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onAdjustOut,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.RemoveShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("- Stok", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditProductDialog(
    initialProduct: Product?,
    scannedBarcode: String?,
    onOpenScanner: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var barcode by remember { mutableStateOf(initialProduct?.barcode ?: "") }
    var category by remember { mutableStateOf(initialProduct?.category ?: "Umum") }
    var buyPriceInput by remember { mutableStateOf(initialProduct?.buyPrice?.toInt()?.toString() ?: "") }
    var sellPriceInput by remember { mutableStateOf(initialProduct?.sellPrice?.toInt()?.toString() ?: "") }
    var stockInput by remember { mutableStateOf(initialProduct?.stock?.toString() ?: "10") }
    var minStockInput by remember { mutableStateOf(initialProduct?.minStockAlert?.toString() ?: "5") }
    var unit by remember { mutableStateOf(initialProduct?.unit ?: "pcs") }
    var notes by remember { mutableStateOf(initialProduct?.notes ?: "") }

    LaunchedEffect(scannedBarcode) {
        if (scannedBarcode != null) {
            barcode = scannedBarcode
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = if (initialProduct == null) "Tambah Barang Baru" else "Edit Data Barang",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Barang *") },
                        placeholder = { Text("Misal: Kopi Susu Aren") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Barcode with auto-generate & scan buttons
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = barcode,
                            onValueChange = { barcode = it },
                            label = { Text("Barcode / SKU *") },
                            placeholder = { Text("Scan atau ketik kode") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = onOpenScanner,
                            modifier = Modifier.background(PrimaryBlue.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Kamera", tint = PrimaryBlue)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { barcode = CurrencyUtils.generateRandomBarcode() },
                            modifier = Modifier.background(EmeraldProfit.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Auto Generate Barcode", tint = EmeraldProfit)
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text("Kategori") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Satuan") },
                            placeholder = { Text("pcs/box/kg") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Price Inputs: Modal (Buy) & Jual (Sell)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = buyPriceInput,
                            onValueChange = { buyPriceInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Modal (Beli) Rp *") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = sellPriceInput,
                            onValueChange = { sellPriceInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Harga Jual Rp *") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Stock & Alert Threshold
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = stockInput,
                            onValueChange = { stockInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Jumlah Stok *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = minStockInput,
                            onValueChange = { minStockInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Batas Menipis") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan / Keterangan") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Batal")
                        }

                        Button(
                            onClick = {
                                val buyPrice = buyPriceInput.toDoubleOrNull() ?: 0.0
                                val sellPrice = sellPriceInput.toDoubleOrNull() ?: 0.0
                                val stock = stockInput.toIntOrNull() ?: 0
                                val minStock = minStockInput.toIntOrNull() ?: 5

                                val product = Product(
                                    id = initialProduct?.id ?: 0L,
                                    name = name.trim(),
                                    barcode = barcode.trim().ifBlank { CurrencyUtils.generateRandomBarcode() },
                                    category = category.trim().ifBlank { "Umum" },
                                    buyPrice = buyPrice,
                                    sellPrice = sellPrice,
                                    stock = stock,
                                    minStockAlert = minStock,
                                    unit = unit.trim().ifBlank { "pcs" },
                                    notes = notes.trim()
                                )
                                onSave(product)
                            },
                            enabled = name.isNotBlank() && (buyPriceInput.isNotBlank() || sellPriceInput.isNotBlank()),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Simpan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StockAdjustmentDialog(
    product: Product,
    initialType: String,
    onDismiss: () -> Unit,
    onConfirm: (quantity: Int, type: String, note: String) -> Unit
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var qtyInput by remember { mutableStateOf("10") }
    var note by remember { mutableStateOf("") }

    val qty = qtyInput.toIntOrNull() ?: 0
    val resultingStock = if (selectedType == "MASUK") product.stock + qty else (product.stock - qty).coerceAtLeast(0)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Penyesuaian Stok",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PrimaryBlue,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == "MASUK",
                        onClick = { selectedType = "MASUK" },
                        label = { Text("+ Stok Masuk (Restock)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedType == "KELUAR",
                        onClick = { selectedType = "KELUAR" },
                        label = { Text("- Stok Keluar / Rusak") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Jumlah ${if (selectedType == "MASUK") "Masuk" else "Keluar"} (${product.unit})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Calculation preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Stok Sebelumnya: ${product.stock}", fontSize = 12.sp)
                        Text(
                            "Stok Baru: $resultingStock",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedType == "MASUK") EmeraldProfit else RoseExpense
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Keterangan (Misal: Dari Supplier X)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }

                    Button(
                        onClick = {
                            if (qty > 0) {
                                onConfirm(qty, selectedType, note.ifBlank { if (selectedType == "MASUK") "Restock manual" else "Penyesuaian stok keluar" })
                            }
                        },
                        enabled = qty > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedType == "MASUK") EmeraldProfit else RoseExpense
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Konfirmasi", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
