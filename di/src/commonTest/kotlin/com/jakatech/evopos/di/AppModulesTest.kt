package com.jakatech.evopos.di

import com.jakatech.evopos.domain.gateway.PosTerminalGateway
import com.jakatech.evopos.domain.usecase.ProcessPaymentUseCase
import com.jakatech.evopos.hardware.mock.FakePosTerminalGateway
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
    }
}
