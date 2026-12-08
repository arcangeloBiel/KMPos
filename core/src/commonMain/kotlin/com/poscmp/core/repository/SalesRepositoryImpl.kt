package com.poscmp.core.repository

import com.poscmp.core.database.SaleDao
import com.poscmp.core.mapper.toDomain
import com.poscmp.core.mapper.toEntity
import com.poscmp.domain.model.Sale
import com.poscmp.domain.model.SaleStatus
import com.poscmp.domain.repository.SalesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SalesRepositoryImpl(private val dao: SaleDao) : SalesRepository {
    override suspend fun save(sale: Sale) = dao.upsert(sale.toEntity())

    override suspend fun get(id: String): Sale? = dao.byId(id)?.toDomain()

    override suspend fun findByIdempotencyKey(key: String): Sale? = dao.byIdempotencyKey(key)?.toDomain()

    override fun observeHistory(): Flow<List<Sale>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun transition(id: String, expected: SaleStatus, transform: (Sale) -> Sale): Sale? {
        val current = get(id)?.takeIf { it.status == expected } ?: return null
        val updated = transform(current)
        return updated.takeIf { dao.updateIfStatus(expected.name, it.toEntity()) }
    }

    /**
     * Ao abrir o app: uma venda que ficou PAYMENT_PENDING significa que o app morreu no meio da
     * cobrança. Não dá para saber se cobrou, então vira PAYMENT_UNKNOWN.
     */
    suspend fun recoverInterruptedPayments(): Int {
        val orphans = dao.byStatus(SaleStatus.PAYMENT_PENDING.name)
        orphans.forEach { dao.upsert(it.copy(status = SaleStatus.PAYMENT_UNKNOWN.name)) }
        return orphans.size
    }
}
