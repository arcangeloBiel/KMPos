package com.jakatech.evopos.shared.di

import com.jakatech.evopos.di.AppConfig
import com.jakatech.evopos.di.appModules
import com.jakatech.evopos.shared.presentation.checkout.CheckoutViewModel
import com.jakatech.evopos.shared.presentation.history.HistoryViewModel
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** ViewModels MVI. Fica no shared porque é aqui que os ViewModels vivem (ver di/AppModules.kt). */
val presentationModule = module {
    viewModel { CheckoutViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { HistoryViewModel(get(), get(), get(), get(), get()) }
}

/** Ponto único de inicialização do Koin para Android, Desktop e iOS. */
fun initKoin(config: AppConfig = AppConfig(), platform: KoinApplication.() -> Unit = {}): KoinApplication =
    startKoin {
        platform()
        modules(appModules(config, presentationModule))
    }
