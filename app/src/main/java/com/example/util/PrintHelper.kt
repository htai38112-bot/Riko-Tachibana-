package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.Product
import com.example.data.model.StoreProfile
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionRecord
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.ByteArrayOutputStream

object PrintHelper {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val transactionItemListType = Types.newParameterizedType(List::class.java, TransactionItem::class.java)
    private val jsonAdapter = moshi.adapter<List<TransactionItem>>(transactionItemListType)

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        val byteArray = outputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }

    /**
     * Cetak Label Harga / Barcode Tag (bisa menampilkan Modal dan Harga Jual sesuai permintaan)
     */
    fun printPriceTags(
        context: Context,
        products: List<Product>,
        storeName: String,
        showModal: Boolean = true
    ) {
        val webView = WebView(context)
        val htmlContent = buildPriceTagsHtml(products, storeName, showModal)

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val printAdapter = webView.createPrintDocumentAdapter("Label_Harga_${System.currentTimeMillis()}")
                val jobName = "Cetak Label Harga Barang"
                printManager?.print(jobName, printAdapter, PrintAttributes.Builder().build())
            }
        }

        webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
    }

    private fun buildPriceTagsHtml(
        products: List<Product>,
        storeName: String,
        showModal: Boolean
    ): String {
        val cardsHtml = StringBuilder()

        for (product in products) {
            val barcodeBmp = BarcodeGenerator.generateBarcodeBitmap(product.barcode, width = 360, height = 100)
            val barcodeBase64 = barcodeBmp?.let { bitmapToBase64(it) } ?: ""

            cardsHtml.append("""
                <div class="tag-card">
                    <div class="store-title">$storeName</div>
                    <div class="product-name">${product.name}</div>
                    <div class="sku-category">Kategori: ${product.category} | Satuan: ${product.unit}</div>
                    
                    <div class="barcode-container">
                        ${if (barcodeBase64.isNotEmpty()) """<img src="data:image/png;base64,$barcodeBase64" class="barcode-img" />""" else ""}
                        <div class="barcode-text">${product.barcode}</div>
                    </div>

                    <div class="price-container">
                        <div class="sell-price-box">
                            <span class="price-label">HARGA JUAL:</span>
                            <span class="sell-price">${CurrencyUtils.formatRupiah(product.sellPrice)}</span>
                        </div>
                        ${if (showModal) """
                        <div class="modal-box">
                            <span class="modal-label">Modal: ${CurrencyUtils.formatRupiah(product.buyPrice)}</span>
                            <span class="margin-label">Margin: ${String.format("%.1f", product.profitMarginPercent)}%</span>
                        </div>
                        """ else ""}
                    </div>
                </div>
            """)
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <style>
                    body {
                        font-family: Arial, sans-serif;
                        margin: 10px;
                        padding: 0;
                        background: #ffffff;
                        color: #111827;
                    }
                    .grid {
                        display: flex;
                        flex-wrap: wrap;
                        gap: 12px;
                        justify-content: flex-start;
                    }
                    .tag-card {
                        width: 46%;
                        border: 2px dashed #374151;
                        border-radius: 8px;
                        padding: 10px;
                        box-sizing: border-box;
                        page-break-inside: avoid;
                        margin-bottom: 12px;
                        background: #fafafa;
                    }
                    .store-title {
                        font-size: 10px;
                        text-transform: uppercase;
                        letter-spacing: 1px;
                        color: #6b7280;
                        font-weight: bold;
                        border-bottom: 1px solid #e5e7eb;
                        padding-bottom: 3px;
                        margin-bottom: 4px;
                    }
                    .product-name {
                        font-size: 14px;
                        font-weight: bold;
                        color: #111827;
                        margin-bottom: 2px;
                    }
                    .sku-category {
                        font-size: 9px;
                        color: #4b5563;
                        margin-bottom: 6px;
                    }
                    .barcode-container {
                        text-align: center;
                        margin: 6px 0;
                    }
                    .barcode-img {
                        max-width: 100%;
                        height: 40px;
                    }
                    .barcode-text {
                        font-family: monospace;
                        font-size: 11px;
                        letter-spacing: 2px;
                        margin-top: 2px;
                        font-weight: bold;
                    }
                    .price-container {
                        margin-top: 8px;
                        background: #ffffff;
                        border: 1px solid #d1d5db;
                        border-radius: 6px;
                        padding: 6px;
                    }
                    .sell-price-box {
                        display: flex;
                        justify-content: space-between;
                        align-items: baseline;
                    }
                    .price-label {
                        font-size: 10px;
                        font-weight: bold;
                        color: #1e40af;
                    }
                    .sell-price {
                        font-size: 16px;
                        font-weight: 900;
                        color: #1e40af;
                    }
                    .modal-box {
                        display: flex;
                        justify-content: space-between;
                        font-size: 9px;
                        color: #6b7280;
                        margin-top: 4px;
                        padding-top: 4px;
                        border-top: 1px dotted #e5e7eb;
                    }
                    .modal-label {
                        color: #dc2626;
                        font-weight: 600;
                    }
                    .margin-label {
                        color: #059669;
                        font-weight: 600;
                    }
                    @media print {
                        body { margin: 0; }
                        .tag-card { width: 48%; }
                    }
                </style>
            </head>
            <body>
                <div class="grid">
                    $cardsHtml
                </div>
            </body>
            </html>
        """
    }

    /**
     * Cetak Struk Kasir / POS Receipt
     */
    fun printReceipt(
        context: Context,
        transaction: TransactionRecord,
        storeProfile: StoreProfile
    ) {
        val webView = WebView(context)
        val htmlContent = buildReceiptHtml(transaction, storeProfile)

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val printAdapter = webView.createPrintDocumentAdapter("Struk_${transaction.invoiceNumber}")
                val jobName = "Cetak Struk ${transaction.invoiceNumber}"
                printManager?.print(jobName, printAdapter, PrintAttributes.Builder().build())
            }
        }

        webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
    }

    private fun buildReceiptHtml(
        transaction: TransactionRecord,
        storeProfile: StoreProfile
    ): String {
        val items: List<TransactionItem> = try {
            jsonAdapter.fromJson(transaction.itemsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        val qrBmp = BarcodeGenerator.generateQrCodeBitmap("STRUK:${transaction.invoiceNumber}:${transaction.totalAmount}", 200, 200)
        val qrBase64 = qrBmp?.let { bitmapToBase64(it) } ?: ""

        val itemsRows = StringBuilder()
        for (item in items) {
            itemsRows.append("""
                <tr>
                    <td colspan="3" style="font-weight: bold; padding-top: 6px;">${item.productName}</td>
                </tr>
                <tr style="border-bottom: 1px dashed #e5e7eb;">
                    <td style="color: #6b7280; font-size: 11px;">${item.quantity} x ${CurrencyUtils.formatRupiah(item.sellPrice)}</td>
                    <td></td>
                    <td style="text-align: right; font-weight: bold;">${CurrencyUtils.formatRupiah(item.subtotal)}</td>
                </tr>
            """)
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <style>
                    body {
                        font-family: 'Courier New', Courier, monospace;
                        width: 300px;
                        margin: 0 auto;
                        padding: 12px;
                        color: #000;
                        font-size: 12px;
                        background: #fff;
                    }
                    .text-center { text-align: center; }
                    .store-name { font-size: 16px; font-weight: bold; }
                    .store-desc { font-size: 10px; color: #444; margin-top: 2px; }
                    .divider { border-top: 1px dashed #000; margin: 8px 0; }
                    .meta-table, .items-table, .total-table { width: 100%; border-collapse: collapse; }
                    .meta-table td { font-size: 11px; padding: 2px 0; }
                    .items-table td { padding: 2px 0; font-size: 12px; }
                    .total-table td { padding: 3px 0; font-size: 13px; font-weight: bold; }
                    .grand-total { font-size: 15px; }
                    .qr-container { text-align: center; margin: 12px 0; }
                    .footer-msg { font-size: 10px; text-align: center; margin-top: 10px; white-space: pre-line; }
                </style>
            </head>
            <body>
                <div class="text-center">
                    <div class="store-name">${storeProfile.storeName}</div>
                    <div class="store-desc">${storeProfile.address}</div>
                    <div class="store-desc">Telp: ${storeProfile.phone}</div>
                </div>

                <div class="divider"></div>

                <table class="meta-table">
                    <tr>
                        <td>No. Faktur:</td>
                        <td style="text-align: right;">${transaction.invoiceNumber}</td>
                    </tr>
                    <tr>
                        <td>Waktu:</td>
                        <td style="text-align: right;">${CurrencyUtils.formatDateTime(transaction.timestamp)}</td>
                    </tr>
                    <tr>
                        <td>Pelanggan:</td>
                        <td style="text-align: right;">${transaction.customerName}</td>
                    </tr>
                    <tr>
                        <td>Metode:</td>
                        <td style="text-align: right;">${transaction.paymentMethod}</td>
                    </tr>
                </table>

                <div class="divider"></div>

                <table class="items-table">
                    $itemsRows
                </table>

                <div class="divider"></div>

                <table class="total-table">
                    <tr class="grand-total">
                        <td>TOTAL:</td>
                        <td style="text-align: right;">${CurrencyUtils.formatRupiah(transaction.totalAmount)}</td>
                    </tr>
                    <tr>
                        <td style="font-weight: normal; font-size: 11px;">Bayar Tunai:</td>
                        <td style="text-align: right; font-weight: normal; font-size: 11px;">${CurrencyUtils.formatRupiah(transaction.cashReceived)}</td>
                    </tr>
                    <tr>
                        <td style="font-weight: normal; font-size: 11px;">Kembalian:</td>
                        <td style="text-align: right; font-weight: normal; font-size: 11px;">${CurrencyUtils.formatRupiah(transaction.changeAmount)}</td>
                    </tr>
                </table>

                <div class="divider"></div>

                <div class="qr-container">
                    ${if (qrBase64.isNotEmpty()) """<img src="data:image/png;base64,$qrBase64" width="80" height="80" />""" else ""}
                </div>

                <div class="footer-msg">${storeProfile.receiptFooter}</div>
            </body>
            </html>
        """
    }

    /**
     * Share struk sebagai teks ke WhatsApp / Messenger / Email
     */
    fun shareReceiptText(
        context: Context,
        transaction: TransactionRecord,
        storeProfile: StoreProfile
    ) {
        val items: List<TransactionItem> = try {
            jsonAdapter.fromJson(transaction.itemsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        val sb = java.lang.StringBuilder()
        sb.append("🛒 *${storeProfile.storeName}*\n")
        sb.append("${storeProfile.address} | ${storeProfile.phone}\n")
        sb.append("--------------------------------\n")
        sb.append("No: *${transaction.invoiceNumber}*\n")
        sb.append("Tgl: ${CurrencyUtils.formatDateTime(transaction.timestamp)}\n")
        sb.append("Pelanggan: ${transaction.customerName}\n")
        sb.append("Metode: ${transaction.paymentMethod}\n")
        sb.append("--------------------------------\n")

        for (item in items) {
            sb.append("${item.productName}\n")
            sb.append("  ${item.quantity} x ${CurrencyUtils.formatRupiah(item.sellPrice)} = *${CurrencyUtils.formatRupiah(item.subtotal)}*\n")
        }

        sb.append("--------------------------------\n")
        sb.append("TOTAL: *${CurrencyUtils.formatRupiah(transaction.totalAmount)}*\n")
        sb.append("Bayar: ${CurrencyUtils.formatRupiah(transaction.cashReceived)}\n")
        sb.append("Kembali: ${CurrencyUtils.formatRupiah(transaction.changeAmount)}\n")
        sb.append("--------------------------------\n")
        sb.append("${storeProfile.receiptFooter}\n")

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, sb.toString())
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Bagikan Struk Penjualan")
        context.startActivity(shareIntent)
    }
}
