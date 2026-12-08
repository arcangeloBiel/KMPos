package com.jakatech.evopos.core.network

import com.jakatech.evopos.core.database.PaymentRecord
import com.jakatech.evopos.core.database.SaleItemRecord
import kotlinx.serialization.Serializable

@Serializable
data class SaleDto(
    val id: String,
    val status: String,
    val totalCents: Long,
    val createdAtMillis: Long,
    val items: List<SaleItemRecord>,
    val payment: PaymentRecord? = null,
)

@Serializable
data class PixChargeRequestDto(val saleId: String, val amountCents: Long)

@Serializable
data class PixChargeDto(
    val id: String,
    val qrCodePayload: String,
    /** PENDING, PAID, EXPIRED */
    val status: String,
    val expiresAtMillis: Long,
)
