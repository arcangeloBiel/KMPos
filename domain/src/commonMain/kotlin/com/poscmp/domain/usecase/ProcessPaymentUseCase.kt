package com.poscmp.domain.usecase

import com.poscmp.domain.gateway.PosTerminalGateway
import com.poscmp.domain.gateway.PrintResult
import com.poscmp.domain.gateway.ReceiptPrinter
import com.poscmp.domain.model.PaymentError
import com.poscmp.domain.model.PaymentRequest
import com.poscmp.domain.model.PaymentStep
import com.poscmp.domain.model.ReceiptCopy
import com.poscmp.domain.model.SaleStatus
import com.poscmp.domain.repository.SalesRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

/**
 * Orquestra uma cobrança:
 * 1. Idempotência: se essa chave já foi aprovada, devolve o resultado sem chamar o terminal.
 * 2. Persiste PAYMENT_PENDING ANTES de chamar o terminal (sobrevive ao app morrer).
 * 3. Repassa cada passo para a UI e grava o resultado final.
 * 4. Imprime a via do estabelecimento; falta de papel não desfaz a venda.
 */
class ProcessPaymentUseCase(
    private val gateway: PosTerminalGateway,
    private val printer: ReceiptPrinter,
    private val salesRepository: SalesRepository,
    private val buildReceipt: BuildReceiptUseCase,
) {
    sealed interface Event {
        data class Step(val step: PaymentStep) : Event
        data class Printed(val result: PrintResult) : Event
        data class Rejected(val reason: String) : Event
    }

    operator fun invoke(request: PaymentRequest): Flow<Event> = flow {
        salesRepository.findByIdempotencyKey(request.idempotencyKey)
            ?.takeIf { it.status == SaleStatus.PAID && it.payment != null }
            ?.let { alreadyPaid ->
                emit(Event.Step(PaymentStep.Approved(alreadyPaid.payment!!)))
                return@flow
            }

        val sale = salesRepository.get(request.saleId)
        if (sale == null) {
            emit(Event.Rejected("Venda não encontrada"))
            return@flow
        }
        if (sale.status != SaleStatus.OPEN) {
            emit(Event.Rejected("Venda em ${sale.status}: não pode ser cobrada"))
            return@flow
        }
        if (sale.total != request.amount) {
            emit(Event.Rejected("Valor da cobrança diferente do total da venda"))
            return@flow
        }

        // Atômico: entre o get() acima e aqui, outra cobrança pode ter travado a venda.
        val pending = salesRepository.transition(request.saleId, expected = SaleStatus.OPEN) {
            it.copy(status = SaleStatus.PAYMENT_PENDING, lastIdempotencyKey = request.idempotencyKey)
        }
        if (pending == null) {
            emit(Event.Rejected("Venda já está sendo cobrada"))
            return@flow
        }

        var finished = false
        try {
            gateway.pay(request).collect { step ->
                if (step is PaymentStep.Terminal) {
                    finished = true
                    val updated = when (step) {
                        is PaymentStep.Approved -> pending.copy(status = SaleStatus.PAID, payment = step.transaction)
                        is PaymentStep.Failed ->
                            if (step.error == PaymentError.TIMEOUT) pending.copy(status = SaleStatus.PAYMENT_UNKNOWN)
                            else pending.copy(status = SaleStatus.OPEN)
                        is PaymentStep.Declined, PaymentStep.Canceled -> pending.copy(status = SaleStatus.OPEN)
                    }
                    salesRepository.save(updated)
                    emit(Event.Step(step))
                    if (step is PaymentStep.Approved) {
                        emit(Event.Printed(printer.print(buildReceipt(updated, ReceiptCopy.MERCHANT))))
                    }
                } else {
                    emit(Event.Step(step))
                }
            }
        } finally {
            // Flow cancelado/terminado sem resposta final: não sabemos se cobrou.
            if (!finished) withContext(NonCancellable) {
                salesRepository.save(pending.copy(status = SaleStatus.PAYMENT_UNKNOWN))
            }
        }
    }
}
