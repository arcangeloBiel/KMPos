package com.poscmp.di

import com.poscmp.shared.presentation.checkout.CheckoutViewModel
import com.poscmp.shared.presentation.history.HistoryViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * ViewModels MVI (Caixa/Catálogo e Histórico). Os ViewModels vivem em :shared; por isso :di
 * depende de :shared, e :shared só conhece o Koin pela API de Compose (koinViewModel/koinInject).
 */
val presentationModule = module {
    viewModel { CheckoutViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { HistoryViewModel(get(), get(), get(), get(), get()) }
}
