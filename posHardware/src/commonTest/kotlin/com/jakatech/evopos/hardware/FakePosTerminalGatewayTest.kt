package com.jakatech.evopos.hardware

import com.jakatech.evopos.domain.gateway.RefundResult
import com.jakatech.evopos.domain.model.Money
import com.jakatech.evopos.domain.model.PaymentError
import com.jakatech.evopos.domain.model.PaymentMethod
import com.jakatech.evopos.domain.model.PaymentRequest
import com.jakatech.evopos.domain.model.PaymentStep
import com.jakatech.evopos.hardware.mock.FakePosTerminalGateway
import com.jakatech.evopos.hardware.simulator.SimulationScenario
import com.jakatech.evopos.hardware.simulator.SimulatorController
import com.jakatech.evopos.hardware.simulator.SimulatorDelays
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

@OptIn(ExperimentalCoroutinesApi::class)
class FakePosTerminalGatewayTest {
    private val simulator = SimulatorController(SimulatorDelays.INSTANT)
    private val gateway = FakePosTerminalGateway(simulator) { 0L }

    private fun req(method: PaymentMethod = PaymentMethod.CREDIT, key: String = "k1") =
        PaymentRequest("s1", Money(1000), method, idempotencyKey = key)

    @Test
    fun approveEmitsFullCardFlow() = runTest {
        val steps = gateway.pay(req()).toList()
        assertEquals(
            listOf(PaymentStep.Connecting, PaymentStep.WaitingCard, PaymentStep.PinEntry, PaymentStep.Processing),
            steps.dropLast(1),
        )
        assertIs<PaymentStep.Approved>(steps.last())
    }

    @Test
    fun eachScenarioEndsInExpectedTerminalStep() = runTest {
        val expected = mapOf(
            SimulationScenario.DECLINE_INSUFFICIENT_FUNDS to PaymentStep.Declined("Saldo insuficiente", "51"),
            SimulationScenario.TIMEOUT to PaymentStep.Failed(PaymentError.TIMEOUT),
            SimulationScenario.NETWORK_ERROR to PaymentStep.Failed(PaymentError.NETWORK),
            SimulationScenario.CARD_REMOVED to PaymentStep.Failed(PaymentError.CARD_REMOVED),
        )
        expected.entries.forEachIndexed { i, (scenario, step) ->
            simulator.setCardScenario(scenario)
            assertEquals(step, gateway.pay(req(key = "k$i")).last(), scenario.name)
        }
    }

    @Test
    fun timeoutStillRegistersTransactionOnAcquirer() = runTest {
        simulator.setCardScenario(SimulationScenario.TIMEOUT)
        gateway.pay(req()).toList()
        assertNotNull(gateway.findTransaction("k1"))
    }

    @Test
    fun pixPaidAndExpired() = runTest {
        val paid = gateway.pay(req(PaymentMethod.PIX)).toList()
        assertIs<PaymentStep.AwaitingPix>(paid[1])
        assertIs<PaymentStep.Approved>(paid.last())

        simulator.setPixScenario(SimulationScenario.PIX_EXPIRED)
        assertEquals(PaymentStep.Failed(PaymentError.PIX_EXPIRED), gateway.pay(req(PaymentMethod.PIX, "k2")).last())
    }

    @Test
    fun sameKeyReturnsSameTransaction() = runTest {
        val first = gateway.pay(req()).last() as PaymentStep.Approved
        val second = gateway.pay(req()).last() as PaymentStep.Approved
        assertEquals(first.transaction.nsu, second.transaction.nsu)
    }

    @Test
    fun refundOnlyOnce() = runTest {
        val tx = (gateway.pay(req()).last() as PaymentStep.Approved).transaction
        assertIs<RefundResult.Success>(gateway.refund(tx))
        assertIs<RefundResult.Failure>(gateway.refund(tx))
    }

    @Test
    fun abortWhileWaitingCardCancels() = runTest {
        simulator.setDelays(SimulatorDelays(100, 5_000, 100, 100, 100))
        val result = async { gateway.pay(req()).toList() }
        advanceTimeBy(500)
        gateway.abort()
        val steps = result.await()
        assertEquals(PaymentStep.Canceled, steps.last())
        assertEquals(null, gateway.findTransaction("k1"))
    }
}
