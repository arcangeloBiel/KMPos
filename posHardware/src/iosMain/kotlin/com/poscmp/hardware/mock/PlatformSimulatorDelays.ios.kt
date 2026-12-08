package com.poscmp.hardware.mock

import com.poscmp.hardware.simulator.SimulatorDelays

/** iOS não tem SmartPOS; serve para gestão/consulta. Mesmos atrasos do Desktop. */
actual fun platformSimulatorDelays() = SimulatorDelays(
    connectMillis = 150,
    cardMillis = 300,
    pinMillis = 300,
    processingMillis = 400,
    pixMillis = 1_000,
)
