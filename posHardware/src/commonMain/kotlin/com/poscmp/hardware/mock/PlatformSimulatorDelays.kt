package com.poscmp.hardware.mock

import com.poscmp.hardware.simulator.SimulatorDelays

/** Cada plataforma escolhe o ritmo do simulador (actual em androidMain/desktopMain/iosMain). */
expect fun platformSimulatorDelays(): SimulatorDelays
