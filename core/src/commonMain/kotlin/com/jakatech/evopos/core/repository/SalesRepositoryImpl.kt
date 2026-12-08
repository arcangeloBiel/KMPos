package com.jakatech.evopos.core.repository

import com.jakatech.evopos.core.database.SaleDao
import com.jakatech.evopos.core.mapper.toDomain
import com.jakatech.evopos.core.mapper.toEntity
import com.jakatech.evopos.domain.model.Sale
import com.jakatech.evopos.domain.model.SaleStatus
import com.jakatech.evopos.domain.repository.SalesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SalesRepositoryImpl(private val dao: SaleDao) : SalesRepository {
    override suspend fun save(sale: Sale) = dao.upsert(sale.toEntity())

    override suspend fun get(id: String): Sale? = dao.byId(id)?.toDomain()

    override suspend fun findByIdempotencyKey(key: String): Sale? = dao.byIdempotencyKey(key)?.toDomain()

    override fun observeHistory(): Flow<List<Sale>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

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
