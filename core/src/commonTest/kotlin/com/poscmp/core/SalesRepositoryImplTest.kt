package com.poscmp.core

import com.poscmp.core.database.IdempotencyConflictException
import com.poscmp.core.database.InMemorySaleDao
import com.poscmp.core.repository.SalesRepositoryImpl
import com.poscmp.domain.model.CartItem
import com.poscmp.domain.model.Money
import com.poscmp.domain.model.PaymentMethod
import com.poscmp.domain.model.PaymentTransaction
import com.poscmp.domain.model.Product
import com.poscmp.domain.model.Sale
import com.poscmp.domain.model.SaleStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SalesRepositoryImplTest {
    private val repo = SalesRepositoryImpl(InMemorySaleDao())

    private fun sale(id: String, status: SaleStatus = SaleStatus.OPEN, key: String? = null, at: Long = 0) = Sale(
        id = id,
        items = listOf(CartItem(Product("p1", "Café", Money(650), "789"), 3)),
        status = status,
        createdAtMillis = at,
        lastIdempotencyKey = key,
        payment = if (status == SaleStatus.PAID) PaymentTransaction(
            key!!, PaymentMethod.CREDIT, Money(1950), 3, "999", "A1", "SIM", "VISA", "**** 1", 5,
        ) else null,
    )

    @Test
    fun roundTripsThroughEntity() = runTest {
        val original = sale("s1", SaleStatus.PAID, key = "k1")
        repo.save(original)
        assertEquals(original, repo.get("s1"))
        assertEquals(original, repo.findByIdempotencyKey("k1"))
    }

    @Test
    fun idempotencyKeyIsUnique() = runTest {
        repo.save(sale("s1", key = "k1"))
        assertFailsWith<IdempotencyConflictException> { repo.save(sale("s2", key = "k1")) }
    }

    @Test
    fun historyIsNewestFirst() = runTest {
        repo.save(sale("old", at = 1))
        repo.save(sale("new", at = 2))
        assertEquals(listOf("new", "old"), repo.observeHistory().first().map { it.id })
    }

    @Test
    fun transitionOnlyWritesWhenStatusMatches() = runTest {
        repo.save(sale("s1"))
        val locked = repo.transition("s1", SaleStatus.OPEN) { it.copy(status = SaleStatus.PAYMENT_PENDING) }
        assertEquals(SaleStatus.PAYMENT_PENDING, locked?.status)

        // Segunda tentativa vê a venda já travada: não grava nada.
        val again = repo.transition("s1", SaleStatus.OPEN) { it.copy(status = SaleStatus.CANCELED) }
        assertEquals(null, again)
        assertEquals(SaleStatus.PAYMENT_PENDING, repo.get("s1")!!.status)
        assertEquals(null, repo.transition("missing", SaleStatus.OPEN) { it })
    }

    @Test
    fun interruptedPaymentsBecomeUnknown() = runTest {
        repo.save(sale("s1", SaleStatus.PAYMENT_PENDING, key = "k1"))
        repo.save(sale("s2"))
        assertEquals(1, repo.recoverInterruptedPayments())
        assertEquals(SaleStatus.PAYMENT_UNKNOWN, repo.get("s1")!!.status)
        assertEquals(SaleStatus.OPEN, repo.get("s2")!!.status)
    }
}
