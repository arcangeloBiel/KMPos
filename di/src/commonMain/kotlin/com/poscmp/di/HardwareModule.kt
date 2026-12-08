package com.poscmp.di

import com.poscmp.domain.gateway.PosTerminalGateway
import com.poscmp.domain.gateway.ReceiptPrinter
import com.poscmp.domain.gateway.Scanner
import com.poscmp.domain.usecase.TimeProvider
import com.poscmp.hardware.mock.FakePosTerminalGateway
import com.poscmp.hardware.mock.FakeReceiptPrinter
import com.poscmp.hardware.mock.FakeScanner
import com.poscmp.hardware.simulator.SimulatorController
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * O único lugar que sabe se a maquininha é simulada ou real.
 * Trocar de adquirente = mudar esta escolha; domínio e UI não mudam.
 */
fun hardwareModule(config: AppConfig) = module {
    single { SimulatorController() }
    single { FakeReceiptPrinter(get()) } bind ReceiptPrinter::class
    single { FakeScanner() } bind Scanner::class

    single<PosTerminalGateway> {
        when (config.hardwareMode) {
            HardwareMode.SIMULATOR -> FakePosTerminalGateway(get()) { get<TimeProvider>().nowMillis() }
            HardwareMode.ACQUIRER -> requireNotNull(acquirerTerminalGateway()) {
                "Esta plataforma não tem SDK de maquininha; use HardwareMode.SIMULATOR"
            }
        }
    }
}

/** SDK real da adquirente, se a plataforma tiver um (só Android). */
expect fun acquirerTerminalGateway(): PosTerminalGateway?
