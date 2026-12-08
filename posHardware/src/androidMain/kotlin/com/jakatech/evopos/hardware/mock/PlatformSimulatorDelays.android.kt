package com.jakatech.evopos.hardware.mock

import com.jakatech.evopos.hardware.simulator.SimulatorDelays

/** No emulador/celular, imita o tempo de uma SmartPOS real para sentir a UX do caixa. */
actual fun platformSimulatorDelays() = SimulatorDelays(
    connectMillis = 600,
    cardMillis = 1_500,
    pinMillis = 1_200,
    processingMillis = 1_500,
    pixMillis = 4_000,
)
