package com.jakatech.evopos.domain.gateway

import com.jakatech.evopos.domain.model.PaymentRequest
import com.jakatech.evopos.domain.model.PaymentStep
import com.jakatech.evopos.domain.model.PaymentTransaction
import kotlinx.coroutines.flow.Flow

/**
 * Contrato da maquininha. O domínio não sabe se do outro lado está um simulador ou o SDK
 * da Stone/PagBank/Mercado Pago: cada adquirente é só uma implementação desta interface.
 */
interface PosTerminalGateway {
    /** Emite os passos até um [PaymentStep.Terminal] e termina. */
    fun pay(request: PaymentRequest): Flow<PaymentStep>

    /** Aborta a operação em andamento (botão "cancelar" antes de passar o cartão). */
    suspend fun abort()

    /** Cancela/estorna uma transação aprovada, usando o NSU. */
    suspend fun refund(transaction: PaymentTransaction): RefundResult

    /** Consulta o resultado de uma cobrança com resultado desconhecido (timeout). */
    suspend fun findTransaction(idempotencyKey: String): PaymentTransaction?
}

sealed interface RefundResult {
    data class Success(val refundNsu: String) : RefundResult
    data class Failure(val reason: String) : RefundResult
}
