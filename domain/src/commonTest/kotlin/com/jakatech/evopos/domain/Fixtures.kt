package com.jakatech.evopos.domain

import com.jakatech.evopos.domain.gateway.PosTerminalGateway
import com.jakatech.evopos.domain.gateway.PrintResult
import com.jakatech.evopos.domain.gateway.ReceiptPrinter
import com.jakatech.evopos.domain.gateway.RefundResult
import com.jakatech.evopos.domain.model.CartItem
import com.jakatech.evopos.domain.model.Money
import com.jakatech.evopos.domain.model.PaymentRequest
import com.jakatech.evopos.domain.model.PaymentStep
import com.jakatech.evopos.domain.model.PaymentTransaction
import com.jakatech.evopos.domain.model.Product
import com.jakatech.evopos.domain.model.Receipt
import com.jakatech.evopos.domain.model.Sale
import com.jakatech.evopos.domain.repository.SalesRepository
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

val coffee = Product("p1", "Café", Money(650))
val bread = Product("p2", "Pão de queijo", Money(500))

fun approvedTx(request: PaymentRequest) = PaymentTransaction(
    idempotencyKey = request.idempotencyKey,
    method = request.method,
    amount = request.amount,
    installments = request.installments,
    nsu = "123456",
    authorizationCode = "A00001",
    acquirer = "TESTE",
    cardBrand = "VISA",
    maskedPan = "**** 4242",
    timestampMillis = 0,
)

/** Terminal roteirizado: devolve os passos que o teste mandar. */
class ScriptedGateway(var script: (PaymentRequest) -> List<PaymentStep>) : PosTerminalGateway {
    var payCalls = 0
    var refunds = mutableListOf<PaymentTransaction>()
    var hangAfterScript = false
    val known = mutableMapOf<String, PaymentTransaction>()

    override fun pay(request: PaymentRequest): Flow<PaymentStep> = flow {
        payCalls++
        script(request).forEach { emit(it) }
        if (hangAfterScript) awaitCancellation()
    }

    override suspend fun abort() = Unit

    override suspend fun refund(transaction: PaymentTransaction): RefundResult {
        refunds += transaction
        return RefundResult.Success("R1")
    }

    override suspend fun findTransaction(idempotencyKey: String) = known[idempotencyKey]
}

class RecordingPrinter(var result: PrintResult = PrintResult.PRINTED) : ReceiptPrinter {
    val printed = mutableListOf<Receipt>()
    override suspend fun print(receipt: Receipt): PrintResult {
        if (result == PrintResult.PRINTED) printed += receipt
        return result
    }
}

class InMemorySales : SalesRepository {
    private val sales = MutableStateFlow<Map<String, Sale>>(emptyMap())
    override suspend fun save(sale: Sale) { sales.value = sales.value + (sale.id to sale) }
    override suspend fun get(id: String) = sales.value[id]
    override suspend fun findByIdempotencyKey(key: String) = sales.value.values.firstOrNull { it.lastIdempotencyKey == key }
    override fun observeHistory() = sales.map { it.values.sortedByDescending(Sale::createdAtMillis) }
}

fun cart() = listOf(CartItem(coffee, 2), CartItem(bread, 1))
