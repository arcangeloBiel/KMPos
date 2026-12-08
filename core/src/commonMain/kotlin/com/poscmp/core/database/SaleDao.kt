package com.poscmp.core.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

interface SaleDao {
    suspend fun upsert(entity: SaleEntity)
    suspend fun byId(id: String): SaleEntity?
    suspend fun byIdempotencyKey(key: String): SaleEntity?
    suspend fun byStatus(status: String): List<SaleEntity>
    fun observeAll(): Flow<List<SaleEntity>>

    /**
     * Grava [entity] só se a linha ainda estiver em [expectedStatus]; devolve se gravou.
     * SQL: `UPDATE sales SET ... WHERE id = :id AND status = :expectedStatus` (rowsAffected == 1).
     */
    suspend fun updateIfStatus(expectedStatus: String, entity: SaleEntity): Boolean
}

class IdempotencyConflictException(key: String) :
    IllegalStateException("Chave de idempotência $key já pertence a outra venda")

/**
 * DAO em memória que se comporta como uma tabela com índice único em idempotency_key.
 */
class InMemorySaleDao : SaleDao {
    private val rows = MutableStateFlow<Map<String, SaleEntity>>(emptyMap())

    override suspend fun upsert(entity: SaleEntity) {
        rows.update { current -> current.withRow(entity) }
    }

    override suspend fun updateIfStatus(expectedStatus: String, entity: SaleEntity): Boolean {
        var written = false
        rows.update { current ->
            written = current[entity.id]?.status == expectedStatus
            if (written) current.withRow(entity) else current
        }
        return written
    }

    private fun Map<String, SaleEntity>.withRow(entity: SaleEntity): Map<String, SaleEntity> {
        val key = entity.idempotencyKey
        if (key != null && values.any { it.idempotencyKey == key && it.id != entity.id }) {
            throw IdempotencyConflictException(key)
        }
        return this + (entity.id to entity)
    }

    override suspend fun byId(id: String) = rows.value[id]

    override suspend fun byIdempotencyKey(key: String) = rows.value.values.firstOrNull { it.idempotencyKey == key }

    override suspend fun byStatus(status: String) = rows.value.values.filter { it.status == status }

    override fun observeAll(): Flow<List<SaleEntity>> =
        rows.map { it.values.sortedByDescending(SaleEntity::createdAtMillis) }
}
