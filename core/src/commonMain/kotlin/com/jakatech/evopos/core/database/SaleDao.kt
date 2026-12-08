package com.jakatech.evopos.core.database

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
}

class IdempotencyConflictException(key: String) :
    IllegalStateException("Chave de idempotência $key já pertence a outra venda")

/**
 * DAO em memória que se comporta como uma tabela com índice único em idempotency_key.
 */
class InMemorySaleDao : SaleDao {
    private val rows = MutableStateFlow<Map<String, SaleEntity>>(emptyMap())

    override suspend fun upsert(entity: SaleEntity) {
        rows.update { current ->
            val key = entity.idempotencyKey
            if (key != null && current.values.any { it.idempotencyKey == key && it.id != entity.id }) {
                throw IdempotencyConflictException(key)
            }
            current + (entity.id to entity)
        }
    }

    override suspend fun byId(id: String) = rows.value[id]

    override suspend fun byIdempotencyKey(key: String) = rows.value.values.firstOrNull { it.idempotencyKey == key }

    override suspend fun byStatus(status: String) = rows.value.values.filter { it.status == status }

    override fun observeAll(): Flow<List<SaleEntity>> =
        rows.map { it.values.sortedByDescending(SaleEntity::createdAtMillis) }
}
