package com.jakatech.evopos.domain.usecase

import com.jakatech.evopos.domain.gateway.PosTerminalGateway
import com.jakatech.evopos.domain.model.SaleStatus
import com.jakatech.evopos.domain.repository.SalesRepository

/**
 * Venda em PAYMENT_UNKNOWN (timeout): pergunta ao terminal se a cobrança daquela chave existe.
 * Se existir, a venda vira PAID; se não, volta para OPEN e pode ser cobrada de novo com segurança.
 */
class ResolveUnknownPaymentUseCase(
    private val gateway: PosTerminalGateway,
    private val salesRepository: SalesRepository,
) {
    suspend operator fun invoke(saleId: String): SaleStatus? {
        val sale = salesRepository.get(saleId) ?: return null
        if (sale.status != SaleStatus.PAYMENT_UNKNOWN) return sale.status
        val key = sale.lastIdempotencyKey ?: return sale.status
        val found = gateway.findTransaction(key)
        val updated = if (found != null) sale.copy(status = SaleStatus.PAID, payment = found)
        else sale.copy(status = SaleStatus.OPEN)
        salesRepository.save(updated)
        return updated.status
    }
}
