package com.poscmp.domain.repository

import com.poscmp.domain.model.Sale
import com.poscmp.domain.model.SaleStatus
import kotlinx.coroutines.flow.Flow

interface SalesRepository {
    suspend fun save(sale: Sale)
    suspend fun get(id: String): Sale?
    suspend fun findByIdempotencyKey(key: String): Sale?
    /** Mais recentes primeiro. */
    fun observeHistory(): Flow<List<Sale>>

    /**
     * Compare-and-set: aplica [transform] e grava só se a venda ainda estiver em [expected].
     * Devolve a venda gravada, ou null se ela não existe ou já mudou de status.
     * Num banco vira `UPDATE sales SET ... WHERE id = ? AND status = ?`.
     * É o que impede duas cobranças simultâneas da mesma venda (toque duplo, duas telas).
     */
    suspend fun transition(id: String, expected: SaleStatus, transform: (Sale) -> Sale): Sale?
}
