package com.jakatech.evopos.domain.usecase

import com.jakatech.evopos.domain.model.CartItem
import com.jakatech.evopos.domain.model.Money
import com.jakatech.evopos.domain.model.PaymentMethod

class CalculateTotalUseCase {
    operator fun invoke(items: List<CartItem>): Money =
        items.fold(Money.ZERO) { acc, item -> acc + item.subtotal }

    /**
     * Valor de cada parcela (parcelado lojista, sem juros). A diferença de centavos vai na
     * primeira parcela, como fazem as adquirentes: 100,00 em 3x = 33,34 + 33,33 + 33,33.
     */
    fun installments(total: Money, count: Int, method: PaymentMethod): List<Money> {
        require(count >= 1)
        require(method.allowsInstallments || count == 1)
        val base = total.cents / count
        val remainder = total.cents % count
        return List(count) { index -> Money(if (index == 0) base + remainder else base) }
    }
}
