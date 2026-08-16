package com.example.data.model

data class CartItem(
    val product: Product,
    val quantity: Int
) {
    val subtotal: Double
        get() = product.sellPrice * quantity

    val subtotalCost: Double
        get() = product.buyPrice * quantity

    val subtotalProfit: Double
        get() = subtotal - subtotalCost
}
