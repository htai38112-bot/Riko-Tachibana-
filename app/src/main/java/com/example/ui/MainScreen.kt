package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.screens.CashierScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PrintTagsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.PrimaryBlue
import com.example.ui.viewmodel.InventoryViewModel
import com.example.ui.viewmodel.ScannerTarget

enum class AppTab(val title: String) {
    CASHIER("Kasir POS"),
    INVENTORY("Stok Barang"),
    PRINT_TAGS("Cetak Label"),
    REPORTS("Laporan"),
    SETTINGS("Pengaturan")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: InventoryViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val isScannerOpen by viewModel.isScannerOpen.collectAsStateWithLifecycle()
    val scannerTarget by viewModel.scannerTarget.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()
    val lowStockProducts by viewModel.lowStockProducts.collectAsStateWithLifecycle()
    val storeProfile by viewModel.storeProfile.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiMessage) {
        uiMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUiMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (selectedTab) {
                            0 -> "Kasir POS • ${storeProfile.storeName}"
                            1 -> "Inventaris Stok Barang"
                            2 -> "Cetak Label Harga & Barcode"
                            3 -> "Laporan & Riwayat Penjualan"
                            else -> "Pengaturan & Cadangan Data"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.openScanner(
                                if (selectedTab == 0) ScannerTarget.CASHIER
                                else ScannerTarget.INVENTORY_SEARCH
                            )
                        },
                        modifier = Modifier.testTag("topbar_scanner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Pindai Barcode",
                            tint = PrimaryBlue
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                // Tab 0: Kasir
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        if (cart.isNotEmpty()) {
                            BadgedBox(badge = { Badge(containerColor = PrimaryBlue) { Text("${cart.sumOf { it.quantity }}") } }) {
                                Icon(Icons.Default.ShoppingCartCheckout, contentDescription = "Kasir")
                            }
                        } else {
                            Icon(Icons.Default.PointOfSale, contentDescription = "Kasir")
                        }
                    },
                    label = { Text("Kasir", fontSize = 11.sp, fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.testTag("tab_cashier")
                )

                // Tab 1: Stok Barang
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        if (lowStockProducts.isNotEmpty()) {
                            BadgedBox(badge = { Badge(containerColor = AmberWarning) { Text("${lowStockProducts.size}") } }) {
                                Icon(Icons.Default.Inventory, contentDescription = "Stok")
                            }
                        } else {
                            Icon(Icons.Default.Inventory, contentDescription = "Stok")
                        }
                    },
                    label = { Text("Stok", fontSize = 11.sp, fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.testTag("tab_inventory")
                )

                // Tab 2: Cetak Label
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Print, contentDescription = "Cetak") },
                    label = { Text("Cetak", fontSize = 11.sp, fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.testTag("tab_print")
                )

                // Tab 3: Laporan
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "Laporan") },
                    label = { Text("Laporan", fontSize = 11.sp, fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.testTag("tab_reports")
                )

                // Tab 4: Pengaturan
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Pengaturan") },
                    label = { Text("Setelan", fontSize = 11.sp, fontWeight = if (selectedTab == 4) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.testTag("tab_settings")
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> CashierScreen(viewModel = viewModel)
                1 -> InventoryScreen(viewModel = viewModel)
                2 -> PrintTagsScreen(viewModel = viewModel)
                3 -> ReportsScreen(viewModel = viewModel)
                4 -> SettingsScreen(viewModel = viewModel)
            }
        }
    }

    // Global Real-time Camera Barcode Scanner Dialog
    if (isScannerOpen) {
        BarcodeScannerDialog(
            title = when (scannerTarget) {
                ScannerTarget.CASHIER -> "Pindai Barcode untuk Kasir"
                ScannerTarget.INVENTORY_SEARCH -> "Pindai untuk Cari Barang"
                ScannerTarget.PRODUCT_FORM -> "Pindai Barcode Produk Baru"
            },
            onBarcodeScanned = { code ->
                viewModel.onBarcodeScanned(code)
            },
            onDismiss = {
                viewModel.closeScanner()
            }
        )
    }
}
