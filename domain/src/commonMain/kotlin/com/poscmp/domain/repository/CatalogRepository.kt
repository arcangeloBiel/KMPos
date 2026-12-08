package com.poscmp.domain.repository

import com.poscmp.domain.model.Product
import kotlinx.coroutines.flow.Flow

interface CatalogRepository {
    fun observeProducts(): Flow<List<Product>>
    suspend fun findByBarcode(barcode: String): Product?
}
