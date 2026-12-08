package com.jakatech.evopos.domain.model

data class CartItem(
    val product: Product,
    val quantity: Int,
) {
    init {
        require(quantity > 0) { "Quantidade deve ser positiva" }
    }

    val subtotal: Money get() = product.price * quantity
}
