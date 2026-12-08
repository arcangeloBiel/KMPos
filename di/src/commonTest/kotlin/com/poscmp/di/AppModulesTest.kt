package com.poscmp.di

import com.poscmp.domain.gateway.PosTerminalGateway
import com.poscmp.domain.usecase.ProcessPaymentUseCase
import com.poscmp.hardware.mock.FakePosTerminalGateway
import com.poscmp.shared.presentation.checkout.CheckoutViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNotNull

@OptIn(ExperimentalCoroutinesApi::class)
class AppModulesTest {
    // ViewModels usam viewModelScope (Dispatchers.Main), que não existe num teste JVM puro.
    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    @Test
    fun simulatorGraphResolves() {
        val koin = startKoin { modules(appModules()) }.koin
        assertIs<FakePosTerminalGateway>(koin.get<PosTerminalGateway>())
        assertNotNull(koin.get<ProcessPaymentUseCase>())
        assertNotNull(koin.get<CheckoutViewModel>())
    }
}
