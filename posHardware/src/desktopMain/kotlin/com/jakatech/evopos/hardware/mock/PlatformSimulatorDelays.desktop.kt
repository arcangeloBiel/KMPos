package com.jakatech.evopos.hardware.mock

import com.jakatech.evopos.hardware.simulator.SimulatorDelays

/** No Desktop, o objetivo é testar fluxos de caixa rápido: atrasos curtos. */
actual fun platformSimulatorDelays() = SimulatorDelays(
    connectMillis = 150,
    cardMillis = 300,
    pinMillis = 300,
    processingMillis = 400,
    pixMillis = 1_000,
)
