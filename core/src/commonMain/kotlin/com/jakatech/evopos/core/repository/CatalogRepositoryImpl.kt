package com.jakatech.evopos.core.repository

import com.jakatech.evopos.domain.model.Money
import com.jakatech.evopos.domain.model.Product
import com.jakatech.evopos.domain.repository.CatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Catálogo local com seed fixo. Na Fase 4 é sincronizado da retaguarda. */
class CatalogRepositoryImpl(seed: List<Product> = DEFAULT_SEED) : CatalogRepository {
    private val products = MutableStateFlow(seed)

    override fun observeProducts(): Flow<List<Product>> = products

    override suspend fun findByBarcode(barcode: String): Product? = products.value.firstOrNull { it.barcode == barcode }

    companion object {
        val DEFAULT_SEED = listOf(
            Product("p1", "Café expresso", Money(650), "7890000000011"),
            Product("p2", "Pão de queijo", Money(500), "7890000000028"),
            Product("p3", "Suco de laranja", Money(990), "7890000000035"),
            Product("p4", "Água sem gás", Money(400), "7890000000042"),
            Product("p5", "Sanduíche natural", Money(1890), "7890000000059"),
            Product("p6", "Bolo de cenoura", Money(1200), "7890000000066"),
            Product("p7", "Cappuccino", Money(1150), "7890000000073"),
            Product("p8", "Combo almoço", Money(3990), "7890000000080"),
        )
    }
}
