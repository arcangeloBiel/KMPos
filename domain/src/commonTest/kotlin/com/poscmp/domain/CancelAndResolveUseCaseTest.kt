package com.poscmp.domain

import com.poscmp.domain.model.Money
import com.poscmp.domain.model.PaymentError
import com.poscmp.domain.model.PaymentMethod
import com.poscmp.domain.model.PaymentRequest
import com.poscmp.domain.model.PaymentStep
import com.poscmp.domain.model.SaleStatus
import com.poscmp.domain.usecase.BuildReceiptUseCase
import com.poscmp.domain.usecase.CancelSaleUseCase
import com.poscmp.domain.usecase.CreateSaleUseCase
import com.poscmp.domain.usecase.ProcessPaymentUseCase
import com.poscmp.domain.usecase.ResolveUnknownPaymentUseCase
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CancelAndResolveUseCaseTest {
    private val sales = InMemorySales()
    private val gateway = ScriptedGateway { req -> listOf(PaymentStep.Approved(approvedTx(req))) }
    private val pay = ProcessPaymentUseCase(gateway, RecordingPrinter(), sales, BuildReceiptUseCase("LOJA"))
    private val cancel = CancelSaleUseCase(gateway, sales)
    private val resolve = ResolveUnknownPaymentUseCase(gateway, sales)
    private val createSale = CreateSaleUseCase(sales, { "sale-1" }, { 0L })

    private fun req(key: String = "k1") = PaymentRequest("sale-1", Money(1800), PaymentMethod.DEBIT, idempotencyKey = key)

    @Test
    fun openSaleIsCanceledLocally() = runTest {
        createSale(cart())
        assertEquals(CancelSaleUseCase.Result.Canceled, cancel("sale-1"))
        assertEquals(SaleStatus.CANCELED, sales.get("sale-1")!!.status)
        assertEquals(0, gateway.refunds.size)
    }

    @Test
    fun paidSaleIsRefundedOnTerminal() = runTest {
        createSale(cart())
        pay(req()).toList()
        assertIs<CancelSaleUseCase.Result.Refunded>(cancel("sale-1"))
        assertEquals(SaleStatus.REFUNDED, sales.get("sale-1")!!.status)
        assertEquals("123456", gateway.refunds.single().nsu)
    }

    @Test
    fun unknownSaleCannotBeCanceledBeforeResolving() = runTest {
        gateway.script = { listOf(PaymentStep.Failed(PaymentError.TIMEOUT)) }
        createSale(cart())
        pay(req()).toList()
        assertIs<CancelSaleUseCase.Result.Failure>(cancel("sale-1"))
    }

    @Test
    fun resolveFindsTransactionApprovedDuringTimeout() = runTest {
        gateway.script = { r -> gateway.known[r.idempotencyKey] = approvedTx(r); listOf(PaymentStep.Failed(PaymentError.TIMEOUT)) }
        createSale(cart())
        pay(req()).toList()

        assertEquals(SaleStatus.PAID, resolve("sale-1"))
        assertEquals("123456", sales.get("sale-1")!!.payment!!.nsu)
    }

    @Test
    fun resolveReopensWhenTerminalHasNoRecord() = runTest {
        gateway.script = { listOf(PaymentStep.Failed(PaymentError.TIMEOUT)) }
        createSale(cart())
        pay(req()).toList()

        assertEquals(SaleStatus.OPEN, resolve("sale-1"))
    }
}
