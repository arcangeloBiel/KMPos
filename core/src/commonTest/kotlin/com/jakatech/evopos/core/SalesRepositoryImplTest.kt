package com.jakatech.evopos.core

import com.jakatech.evopos.core.database.IdempotencyConflictException
import com.jakatech.evopos.core.database.InMemorySaleDao
import com.jakatech.evopos.core.repository.SalesRepositoryImpl
import com.jakatech.evopos.domain.model.CartItem
import com.jakatech.evopos.domain.model.Money
import com.jakatech.evopos.domain.model.PaymentMethod
import com.jakatech.evopos.domain.model.PaymentTransaction
import com.jakatech.evopos.domain.model.Product
import com.jakatech.evopos.domain.model.Sale
import com.jakatech.evopos.domain.model.SaleStatus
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
    fun interruptedPaymentsBecomeUnknown() = runTest {
        repo.save(sale("s1", SaleStatus.PAYMENT_PENDING, key = "k1"))
        repo.save(sale("s2"))
        assertEquals(1, repo.recoverInterruptedPayments())
        assertEquals(SaleStatus.PAYMENT_UNKNOWN, repo.get("s1")!!.status)
        assertEquals(SaleStatus.OPEN, repo.get("s2")!!.status)
    }
}
