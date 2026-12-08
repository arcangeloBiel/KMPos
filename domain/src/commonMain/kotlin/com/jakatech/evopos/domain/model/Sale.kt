package com.jakatech.evopos.domain.model

enum class SaleStatus {
    /** Venda aberta: pode editar itens, pagar ou cancelar. */
    OPEN,

    /** Terminal está processando. Persistido antes de chamar o terminal. */
    PAYMENT_PENDING,

    /** Timeout ou app morto no meio do pagamento: a cobrança PODE ter acontecido. */
    PAYMENT_UNKNOWN,
    PAID,
    CANCELED,
    REFUNDED,
}

data class Sale(
    val id: String,
    val items: List<CartItem>,
    val status: SaleStatus,
    val createdAtMillis: Long,
    val payment: PaymentTransaction? = null,
    /** Chave da última tentativa de pagamento; garante que um retry não gere outra cobrança. */
    val lastIdempotencyKey: String? = null,
) {
    val total: Money get() = items.fold(Money.ZERO) { acc, item -> acc + item.subtotal }
}
