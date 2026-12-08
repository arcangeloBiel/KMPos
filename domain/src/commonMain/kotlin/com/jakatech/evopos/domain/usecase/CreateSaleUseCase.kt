package com.jakatech.evopos.domain.usecase

import com.jakatech.evopos.domain.model.CartItem
import com.jakatech.evopos.domain.model.Sale
import com.jakatech.evopos.domain.model.SaleStatus
import com.jakatech.evopos.domain.repository.SalesRepository

class CreateSaleUseCase(
    private val salesRepository: SalesRepository,
    private val ids: IdGenerator,
    private val clock: TimeProvider,
) {
    suspend operator fun invoke(items: List<CartItem>): Sale {
        require(items.isNotEmpty()) { "Carrinho vazio" }
        val sale = Sale(id = ids.newId(), items = items, status = SaleStatus.OPEN, createdAtMillis = clock.nowMillis())
        salesRepository.save(sale)
        return sale
    }
}
