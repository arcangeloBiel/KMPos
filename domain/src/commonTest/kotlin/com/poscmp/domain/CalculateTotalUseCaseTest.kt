package com.poscmp.domain

import com.poscmp.domain.model.Money
import com.poscmp.domain.model.PaymentMethod
import com.poscmp.domain.usecase.CalculateTotalUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CalculateTotalUseCaseTest {
    private val useCase = CalculateTotalUseCase()

    @Test
    fun sumsSubtotals() {
        assertEquals(Money(1800), useCase(cart()))
        assertEquals(Money.ZERO, useCase(emptyList()))
    }

    @Test
    fun installmentsPutRemainderOnFirst() {
        val parts = useCase.installments(Money(10000), 3, PaymentMethod.CREDIT)
        assertEquals(listOf(Money(3334), Money(3333), Money(3333)), parts)
        assertEquals(Money(10000), parts.reduce(Money::plus))
    }

    @Test
    fun debitCannotBeSplit() {
        assertFailsWith<IllegalArgumentException> { useCase.installments(Money(10000), 2, PaymentMethod.DEBIT) }
    }
}
