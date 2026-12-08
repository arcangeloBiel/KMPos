package com.jakatech.evopos.di

import com.jakatech.evopos.domain.usecase.BuildReceiptUseCase
import com.jakatech.evopos.domain.usecase.CalculateTotalUseCase
import com.jakatech.evopos.domain.usecase.CancelSaleUseCase
import com.jakatech.evopos.domain.usecase.CreateSaleUseCase
import com.jakatech.evopos.domain.usecase.ProcessPaymentUseCase
import com.jakatech.evopos.domain.usecase.ResolveUnknownPaymentUseCase
import org.koin.dsl.module

/** Use cases: sem estado, então factory. */
fun domainModule(config: AppConfig) = module {
    factory { CalculateTotalUseCase() }
    factory { BuildReceiptUseCase(config.merchantName) }
    factory { CreateSaleUseCase(get(), get(), get()) }
    factory { ProcessPaymentUseCase(get(), get(), get(), get()) }
    factory { CancelSaleUseCase(get(), get()) }
    factory { ResolveUnknownPaymentUseCase(get(), get()) }
}
