package com.jakatech.evopos.core.database

import kotlinx.serialization.Serializable

/**
 * Linha da tabela de vendas, no formato que um banco guardaria (colunas planas, itens em JSON).
 * Na Fase 3 vira uma tabela SQLDelight com índice único em idempotency_key.
 */
data class SaleEntity(
    val id: String,
    val status: String,
    val createdAtMillis: Long,
    val itemsJson: String,
    val totalCents: Long,
    val idempotencyKey: String?,
    val paymentJson: String?,
    /** Fila de sincronização com a retaguarda. */
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

enum class SyncStatus { PENDING, SYNCED }

@Serializable
data class SaleItemRecord(
    val productId: String,
    val productName: String,
    val unitPriceCents: Long,
    val barcode: String? = null,
    val quantity: Int,
)

@Serializable
data class PaymentRecord(
    val idempotencyKey: String,
    val method: String,
    val amountCents: Long,
    val installments: Int,
    val nsu: String,
    val authorizationCode: String,
    val acquirer: String,
    val cardBrand: String? = null,
    val maskedPan: String? = null,
    val timestampMillis: Long,
)
