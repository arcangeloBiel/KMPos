package com.poscmp.di

import com.poscmp.core.database.InMemorySaleDao
import com.poscmp.core.database.SaleDao
import com.poscmp.core.network.BackofficeApi
import com.poscmp.core.network.PixChargeApi
import com.poscmp.core.network.createHttpClient
import com.poscmp.core.platform.SystemTimeProvider
import com.poscmp.core.platform.UuidGenerator
import com.poscmp.core.platform.createBeeper
import com.poscmp.core.repository.CatalogRepositoryImpl
import com.poscmp.core.repository.SalesRepositoryImpl
import com.poscmp.domain.repository.CatalogRepository
import com.poscmp.domain.repository.SalesRepository
import com.poscmp.domain.usecase.IdGenerator
import com.poscmp.domain.usecase.TimeProvider
import org.koin.dsl.bind
import org.koin.dsl.module

/** Ktor, banco local e repositórios. */
fun coreModule(config: AppConfig) = module {
    single<TimeProvider> { SystemTimeProvider() }
    single<IdGenerator> { UuidGenerator() }
    single { createBeeper() }

    single { createHttpClient(config.backofficeBaseUrl) }
    single { BackofficeApi(get()) }
    single { PixChargeApi(get()) }

    single<SaleDao> { InMemorySaleDao() }
    single { SalesRepositoryImpl(get()) } bind SalesRepository::class
    single<CatalogRepository> { CatalogRepositoryImpl() }
}
