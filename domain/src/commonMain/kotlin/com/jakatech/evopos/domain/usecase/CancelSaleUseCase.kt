package com.jakatech.evopos.domain.usecase

import com.jakatech.evopos.domain.gateway.PosTerminalGateway
import com.jakatech.evopos.domain.gateway.RefundResult
import com.jakatech.evopos.domain.model.SaleStatus
import com.jakatech.evopos.domain.repository.SalesRepository

/**
 * Cancelar uma venda não paga é local. Desfazer uma venda paga exige estorno no terminal
 * (pelo NSU), e só depois a venda vira REFUNDED.
 */
class CancelSaleUseCase(
    private val gateway: PosTerminalGateway,
    private val salesRepository: SalesRepository,
) {
    sealed interface Result {
        data object Canceled : Result
        data class Refunded(val refundNsu: String) : Result
        data class Failure(val reason: String) : Result
    }

    suspend operator fun invoke(saleId: String): Result {
        val sale = salesRepository.get(saleId) ?: return Result.Failure("Venda não encontrada")
        return when (sale.status) {
            SaleStatus.OPEN -> {
                salesRepository.save(sale.copy(status = SaleStatus.CANCELED))
                Result.Canceled
            }
            SaleStatus.PAID -> when (val refund = gateway.refund(requireNotNull(sale.payment))) {
                is RefundResult.Success -> {
                    salesRepository.save(sale.copy(status = SaleStatus.REFUNDED))
                    Result.Refunded(refund.refundNsu)
                }
                is RefundResult.Failure -> Result.Failure(refund.reason)
            }
            SaleStatus.PAYMENT_PENDING, SaleStatus.PAYMENT_UNKNOWN ->
                Result.Failure("Confirme o pagamento no terminal antes de cancelar")
            SaleStatus.CANCELED, SaleStatus.REFUNDED -> Result.Failure("Venda já encerrada")
        }
    }
}
