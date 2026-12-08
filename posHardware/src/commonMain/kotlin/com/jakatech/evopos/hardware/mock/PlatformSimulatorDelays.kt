package com.jakatech.evopos.hardware.mock

import com.jakatech.evopos.hardware.simulator.SimulatorDelays

/** Cada plataforma escolhe o ritmo do simulador (actual em androidMain/desktopMain/iosMain). */
expect fun platformSimulatorDelays(): SimulatorDelays
