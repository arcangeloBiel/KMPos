package com.jakatech.evopos.domain.model

import kotlin.jvm.JvmInline

/**
 * Valor monetário em centavos. Dinheiro nunca é Double/Float: 0.1 + 0.2 != 0.3.
 */
@JvmInline
value class Money(val cents: Long) : Comparable<Money> {
    operator fun plus(other: Money) = Money(cents + other.cents)
    operator fun minus(other: Money) = Money(cents - other.cents)
    operator fun times(quantity: Int) = Money(cents * quantity)
    override fun compareTo(other: Money) = cents.compareTo(other.cents)

    val isZero: Boolean get() = cents == 0L

    /** "R$ 1.234,56" sem depender de Locale de plataforma. */
    fun format(): String {
        val sign = if (cents < 0) "-" else ""
        val abs = kotlin.math.abs(cents)
        val reais = (abs / 100).toString().reversed().chunked(3).joinToString(".").reversed()
        val centavos = (abs % 100).toString().padStart(2, '0')
        return "${sign}R$ $reais,$centavos"
    }

    companion object {
        val ZERO = Money(0)
        fun reais(value: Int) = Money(value * 100L)
    }
}
