package com.jakatech.evopos.domain.model

enum class ReceiptCopy(val label: String) {
    MERCHANT("VIA ESTABELECIMENTO"),
    CUSTOMER("VIA CLIENTE"),
}

data class Receipt(
    val saleId: String,
    val copy: ReceiptCopy,
    val lines: List<String>,
)
