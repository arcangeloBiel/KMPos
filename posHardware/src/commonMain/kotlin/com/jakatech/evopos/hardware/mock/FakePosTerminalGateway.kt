package com.jakatech.evopos.hardware.mock

import com.jakatech.evopos.domain.gateway.PosTerminalGateway
import com.jakatech.evopos.domain.gateway.RefundResult
import com.jakatech.evopos.domain.model.PaymentError
import com.jakatech.evopos.domain.model.PaymentMethod
import com.jakatech.evopos.domain.model.PaymentRequest
import com.jakatech.evopos.domain.model.PaymentStep
import com.jakatech.evopos.domain.model.PaymentTransaction
import com.jakatech.evopos.hardware.simulator.SimulationScenario
import com.jakatech.evopos.hardware.simulator.SimulatorController
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Terminal simulado. Segue o roteiro do cenário escolhido no [SimulatorController] e guarda as
 * transações aprovadas, como a adquirente faria, para estorno e consulta por chave.
 */
class FakePosTerminalGateway(
    private val simulator: SimulatorController,
    private val clock: () -> Long,
) : PosTerminalGateway {

    private val approved = mutableMapOf<String, PaymentTransaction>()
    private val refunded = mutableSetOf<String>()
    private val lock = Mutex()
    private var nsuSequence = 1000L
    private var abortSignal: CompletableDeferred<Unit>? = null

    override fun pay(request: PaymentRequest): Flow<PaymentStep> = flow {
        val state = simulator.state.value
        val d = state.delays
        val abort = CompletableDeferred<Unit>().also { abortSignal = it }

        // Espera um passo; se o operador abortar no meio, devolve false.
        suspend fun wait(millis: Long): Boolean =
            if (millis <= 0) !abort.isCompleted
            else withTimeoutOrNull(millis) { abort.await() } == null

        emit(PaymentStep.Connecting)
        if (!wait(d.connectMillis)) return@flow emit(PaymentStep.Canceled)

        if (request.method == PaymentMethod.PIX) {
            val expiresAt = clock() + PIX_TTL_MILLIS
            emit(PaymentStep.AwaitingPix(qrCodePayload = fakePixPayload(request), expiresAtMillis = expiresAt))
            if (!wait(d.pixMillis)) return@flow emit(PaymentStep.Canceled)
            return@flow when (state.pixScenario) {
                SimulationScenario.PIX_EXPIRED -> emit(PaymentStep.Failed(PaymentError.PIX_EXPIRED))
                else -> emit(PaymentStep.Approved(approve(request)))
            }
        }

        if (state.cardScenario == SimulationScenario.NETWORK_ERROR) {
            return@flow emit(PaymentStep.Failed(PaymentError.NETWORK))
        }
        emit(PaymentStep.WaitingCard)
        if (!wait(d.cardMillis)) return@flow emit(PaymentStep.Canceled)
        if (state.cardScenario == SimulationScenario.CARD_REMOVED) {
            return@flow emit(PaymentStep.Failed(PaymentError.CARD_REMOVED))
        }
        emit(PaymentStep.PinEntry)
        if (!wait(d.pinMillis)) return@flow emit(PaymentStep.Canceled)
        emit(PaymentStep.Processing)
        // A partir daqui a autorização já foi enviada: abortar não desfaz.
        delay(d.processingMillis)

        when (state.cardScenario) {
            SimulationScenario.DECLINE_INSUFFICIENT_FUNDS -> emit(PaymentStep.Declined("Saldo insuficiente", "51"))
            SimulationScenario.TIMEOUT -> {
                // Caso clássico: a adquirente aprovou, mas a resposta não chegou ao app.
                approve(request)
                emit(PaymentStep.Failed(PaymentError.TIMEOUT))
            }
            else -> emit(PaymentStep.Approved(approve(request)))
        }
    }

    override suspend fun abort() {
        abortSignal?.complete(Unit)
    }

    override suspend fun refund(transaction: PaymentTransaction): RefundResult = lock.withLock {
        when {
            transaction.idempotencyKey !in approved -> RefundResult.Failure("Transação não encontrada")
            !refunded.add(transaction.idempotencyKey) -> RefundResult.Failure("Transação já estornada")
            else -> RefundResult.Success(refundNsu = (nsuSequence++).toString())
        }
    }

    override suspend fun findTransaction(idempotencyKey: String): PaymentTransaction? =
        lock.withLock { approved[idempotencyKey] }

    private suspend fun approve(request: PaymentRequest): PaymentTransaction = lock.withLock {
        approved.getOrPut(request.idempotencyKey) {
            val nsu = (nsuSequence++).toString()
            PaymentTransaction(
                idempotencyKey = request.idempotencyKey,
                method = request.method,
                amount = request.amount,
                installments = request.installments,
                nsu = nsu,
                authorizationCode = "A" + nsu.takeLast(5).padStart(5, '0'),
                acquirer = "SIMULADOR",
                cardBrand = if (request.method == PaymentMethod.PIX) null else "VISA",
                maskedPan = if (request.method == PaymentMethod.PIX) null else "**** **** **** 4242",
                timestampMillis = clock(),
            )
        }
    }

    private fun fakePixPayload(request: PaymentRequest) =
        "00020126SIMULADOR-PIX-${request.saleId}-${request.amount.cents}"

    companion object {
        const val PIX_TTL_MILLIS = 5 * 60 * 1000L
    }
}
