package com.jakatech.evopos.di

import com.jakatech.evopos.core.database.InMemorySaleDao
import com.jakatech.evopos.core.database.SaleDao
import com.jakatech.evopos.core.network.BackofficeApi
import com.jakatech.evopos.core.network.PixChargeApi
import com.jakatech.evopos.core.network.createHttpClient
import com.jakatech.evopos.core.platform.SystemTimeProvider
import com.jakatech.evopos.core.platform.UuidGenerator
import com.jakatech.evopos.core.platform.createBeeper
import com.jakatech.evopos.core.repository.CatalogRepositoryImpl
import com.jakatech.evopos.core.repository.SalesRepositoryImpl
import com.jakatech.evopos.domain.repository.CatalogRepository
import com.jakatech.evopos.domain.repository.SalesRepository
import com.jakatech.evopos.domain.usecase.IdGenerator
import com.jakatech.evopos.domain.usecase.TimeProvider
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
