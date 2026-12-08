package com.poscmp.di

import com.poscmp.domain.usecase.BuildReceiptUseCase
import com.poscmp.domain.usecase.CalculateTotalUseCase
import com.poscmp.domain.usecase.CancelSaleUseCase
import com.poscmp.domain.usecase.CreateSaleUseCase
import com.poscmp.domain.usecase.ProcessPaymentUseCase
import com.poscmp.domain.usecase.ResolveUnknownPaymentUseCase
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
