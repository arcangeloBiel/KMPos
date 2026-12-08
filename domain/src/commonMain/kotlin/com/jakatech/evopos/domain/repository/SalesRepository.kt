package com.jakatech.evopos.domain.repository

import com.jakatech.evopos.domain.model.Sale
import kotlinx.coroutines.flow.Flow

interface SalesRepository {
    suspend fun save(sale: Sale)
    suspend fun get(id: String): Sale?
    suspend fun findByIdempotencyKey(key: String): Sale?
    /** Mais recentes primeiro. */
    fun observeHistory(): Flow<List<Sale>>
}
