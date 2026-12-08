package com.jakatech.evopos.domain

import com.jakatech.evopos.domain.model.Money
import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyTest {
    @Test
    fun formatsBrazilianCurrency() {
        assertEquals("R$ 0,05", Money(5).format())
        assertEquals("R$ 18,00", Money(1800).format())
        assertEquals("R$ 1.234.567,89", Money(123456789).format())
        assertEquals("-R$ 10,50", Money(-1050).format())
    }

    @Test
    fun arithmeticStaysExact() {
        // Com Double, 0.1 + 0.2 = 0.30000000000000004.
        assertEquals(Money(30), Money(10) + Money(20))
        assertEquals(Money(1950), Money(650) * 3)
    }
}
