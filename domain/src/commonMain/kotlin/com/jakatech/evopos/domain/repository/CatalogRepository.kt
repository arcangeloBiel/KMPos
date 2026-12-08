package com.jakatech.evopos.domain.repository

import com.jakatech.evopos.domain.model.Product
import kotlinx.coroutines.flow.Flow

interface CatalogRepository {
    fun observeProducts(): Flow<List<Product>>
    suspend fun findByBarcode(barcode: String): Product?
}
