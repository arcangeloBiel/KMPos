package com.jakatech.evopos.domain

import com.jakatech.evopos.domain.gateway.PrintResult
import com.jakatech.evopos.domain.model.Money
import com.jakatech.evopos.domain.model.PaymentError
import com.jakatech.evopos.domain.model.PaymentMethod
import com.jakatech.evopos.domain.model.PaymentRequest
import com.jakatech.evopos.domain.model.PaymentStep
import com.jakatech.evopos.domain.model.ReceiptCopy
import com.jakatech.evopos.domain.model.SaleStatus
import com.jakatech.evopos.domain.usecase.BuildReceiptUseCase
import com.jakatech.evopos.domain.usecase.CreateSaleUseCase
import com.jakatech.evopos.domain.usecase.ProcessPaymentUseCase
import com.jakatech.evopos.domain.usecase.ProcessPaymentUseCase.Event
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProcessPaymentUseCaseTest {
    private val sales = InMemorySales()
    private val printer = RecordingPrinter()
    private val gateway = ScriptedGateway { req ->
        listOf(PaymentStep.Connecting, PaymentStep.WaitingCard, PaymentStep.Processing, PaymentStep.Approved(approvedTx(req)))
    }
    private val useCase = ProcessPaymentUseCase(gateway, printer, sales, BuildReceiptUseCase("LOJA"))
    private var nextId = 0
    private val createSale = CreateSaleUseCase(sales, { "sale-${nextId++}" }, { 1_000L })

    private fun request(saleId: String, key: String = "key-1", amount: Money = Money(1800)) =
        PaymentRequest(saleId, amount, PaymentMethod.CREDIT, installments = 1, idempotencyKey = key)

    @Test
    fun approvedPaymentMarksSalePaidAndPrintsMerchantCopy() = runTest {
        val sale = createSale(cart())
        val events = useCase(request(sale.id)).toList()

        assertIs<PaymentStep.Approved>((events[3] as Event.Step).step)
        assertEquals(Event.Printed(PrintResult.PRINTED), events.last())
        val saved = sales.get(sale.id)!!
        assertEquals(SaleStatus.PAID, saved.status)
        assertEquals("123456", saved.payment!!.nsu)
        assertEquals(ReceiptCopy.MERCHANT, printer.printed.single().copy)
    }

    @Test
    fun sameIdempotencyKeyDoesNotChargeTwice() = runTest {
        val sale = createSale(cart())
        useCase(request(sale.id)).toList()
        val retry = useCase(request(sale.id)).toList()

        assertEquals(1, gateway.payCalls)
        assertIs<PaymentStep.Approved>((retry.single() as Event.Step).step)
    }

    @Test
    fun paidSaleRejectsANewKey() = runTest {
        val sale = createSale(cart())
        useCase(request(sale.id)).toList()
        val second = useCase(request(sale.id, key = "key-2")).toList()

        assertIs<Event.Rejected>(second.single())
        assertEquals(1, gateway.payCalls)
    }

    @Test
    fun declineReopensSale() = runTest {
        gateway.script = { listOf(PaymentStep.Connecting, PaymentStep.Declined("Saldo insuficiente", "51")) }
        val sale = createSale(cart())
        useCase(request(sale.id)).toList()

        assertEquals(SaleStatus.OPEN, sales.get(sale.id)!!.status)
        assertTrue(printer.printed.isEmpty())
    }

    @Test
    fun timeoutLeavesPaymentUnknown() = runTest {
        gateway.script = { listOf(PaymentStep.Processing, PaymentStep.Failed(PaymentError.TIMEOUT)) }
        val sale = createSale(cart())
        useCase(request(sale.id)).toList()

        assertEquals(SaleStatus.PAYMENT_UNKNOWN, sales.get(sale.id)!!.status)
    }

    @Test
    fun outOfPaperKeepsSalePaid() = runTest {
        printer.result = PrintResult.OUT_OF_PAPER
        val sale = createSale(cart())
        val events = useCase(request(sale.id)).toList()

        assertEquals(Event.Printed(PrintResult.OUT_OF_PAPER), events.last())
        assertEquals(SaleStatus.PAID, sales.get(sale.id)!!.status)
    }

    @Test
    fun amountMustMatchSaleTotal() = runTest {
        val sale = createSale(cart())
        val events = useCase(request(sale.id, amount = Money(100))).toList()

        assertIs<Event.Rejected>(events.single())
        assertEquals(0, gateway.payCalls)
    }

    @Test
    fun collectorCanceledMidPaymentMarksUnknown() = runTest {
        gateway.script = { listOf(PaymentStep.Connecting, PaymentStep.Processing) }
        gateway.hangAfterScript = true
        val sale = createSale(cart())

        val job = launch { useCase(request(sale.id)).collect {} }
        advanceUntilIdle()
        assertEquals(SaleStatus.PAYMENT_PENDING, sales.get(sale.id)!!.status)
        job.cancel()
        advanceUntilIdle()

        assertEquals(SaleStatus.PAYMENT_UNKNOWN, sales.observeHistory().first().single().status)
    }
}
