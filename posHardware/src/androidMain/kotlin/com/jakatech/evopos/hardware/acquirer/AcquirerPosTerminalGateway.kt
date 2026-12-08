package com.jakatech.evopos.hardware.acquirer

import com.jakatech.evopos.domain.gateway.PosTerminalGateway
import com.jakatech.evopos.domain.gateway.RefundResult
import com.jakatech.evopos.domain.model.PaymentError
import com.jakatech.evopos.domain.model.PaymentRequest
import com.jakatech.evopos.domain.model.PaymentStep
import com.jakatech.evopos.domain.model.PaymentTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Ponto de encaixe do SDK real da adquirente (Fase 5 da spec: docs/spec-mvp-pos.md).
 *
 * Como implementar com um SDK de callback (Stone, PagBank/PlugPag, Mercado Pago Point...):
 *
 * ```
 * override fun pay(request: PaymentRequest) = callbackFlow {
 *     val listener = object : SdkPaymentListener {
 *         override fun onMessage(msg: SdkMessage) { trySend(msg.toPaymentStep()) }   // "INSIRA O CARTÃO"...
 *         override fun onSuccess(result: SdkResult) { trySend(PaymentStep.Approved(result.toTransaction(request))); close() }
 *         override fun onError(code: Int, msg: String) { trySend(mapError(code, msg)); close() }
 *     }
 *     sdk.startPayment(request.toSdkData(), listener)       // valor em centavos, parcelas, tipo
 *     awaitClose { /* soltar o listener; não abortar uma autorização já enviada */ }
 * }.flowOn(Dispatchers.IO)
 * ```
 *
 * Regras: nunca logar dados do cartão; mapear códigos de retorno do SDK para
 * [PaymentStep.Declined] (recusa do emissor) × [PaymentStep.Failed] (erro técnico); timeout
 * do SDK vira [PaymentError.TIMEOUT] para a venda cair em PAYMENT_UNKNOWN.
 *
 * Até lá, esta classe responde "não configurado", para o app nunca fingir uma aprovação.
 */
class AcquirerPosTerminalGateway : PosTerminalGateway {
    override fun pay(request: PaymentRequest): Flow<PaymentStep> =
        flowOf(PaymentStep.Failed(PaymentError.NOT_CONFIGURED))

    override suspend fun abort() = Unit

    override suspend fun refund(transaction: PaymentTransaction): RefundResult =
        RefundResult.Failure(PaymentError.NOT_CONFIGURED.message)

    override suspend fun findTransaction(idempotencyKey: String): PaymentTransaction? = null
}
