package com.poscmp.di

import com.poscmp.domain.gateway.PosTerminalGateway
import com.poscmp.domain.usecase.ProcessPaymentUseCase
import com.poscmp.hardware.mock.FakePosTerminalGateway
import com.poscmp.shared.presentation.checkout.CheckoutViewModel
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class AppModulesTest {
    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun simulatorGraphResolves() {
        val koin = startKoin { modules(appModules()) }.koin
        assertIs<FakePosTerminalGateway>(koin.get<PosTerminalGateway>())
        assertNotNull(koin.get<ProcessPaymentUseCase>())
        assertNotNull(koin.get<CheckoutViewModel>())
    }
}
