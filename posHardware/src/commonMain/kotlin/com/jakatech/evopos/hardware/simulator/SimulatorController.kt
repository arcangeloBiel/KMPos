package com.jakatech.evopos.hardware.simulator

import com.jakatech.evopos.hardware.mock.platformSimulatorDelays
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SimulationScenario(val label: String) {
    APPROVE("Aprovar"),
    DECLINE_INSUFFICIENT_FUNDS("Recusar: saldo insuficiente"),
    TIMEOUT("Timeout"),
    NETWORK_ERROR("Erro de rede"),
    CARD_REMOVED("Cartão removido"),
    PIX_PAID("Pix pago"),
    PIX_EXPIRED("Pix expirado"),
}

/** Atrasos entre passos. O Desktop usa atrasos curtos; Android, algo próximo de uma POS real. */
data class SimulatorDelays(
    val connectMillis: Long,
    val cardMillis: Long,
    val pinMillis: Long,
    val processingMillis: Long,
    val pixMillis: Long,
) {
    companion object {
        val INSTANT = SimulatorDelays(0, 0, 0, 0, 0)
    }
}

data class SimulatorState(
    /** Cenário para cartão (crédito/débito). */
    val cardScenario: SimulationScenario = SimulationScenario.APPROVE,
    /** Cenário para Pix. */
    val pixScenario: SimulationScenario = SimulationScenario.PIX_PAID,
    val printerOutOfPaper: Boolean = false,
    val delays: SimulatorDelays,
)

/**
 * Estado compartilhado entre o terminal fake, a impressora fake e o painel de debug da UI.
 */
class SimulatorController(delays: SimulatorDelays = platformSimulatorDelays()) {
    private val _state = MutableStateFlow(SimulatorState(delays = delays))
    val state: StateFlow<SimulatorState> = _state.asStateFlow()

    fun setCardScenario(scenario: SimulationScenario) {
        require(scenario != SimulationScenario.PIX_PAID && scenario != SimulationScenario.PIX_EXPIRED)
        _state.update { it.copy(cardScenario = scenario) }
    }

    fun setPixScenario(scenario: SimulationScenario) {
        require(scenario == SimulationScenario.PIX_PAID || scenario == SimulationScenario.PIX_EXPIRED)
        _state.update { it.copy(pixScenario = scenario) }
    }

    fun setPrinterOutOfPaper(outOfPaper: Boolean) = _state.update { it.copy(printerOutOfPaper = outOfPaper) }

    fun setDelays(delays: SimulatorDelays) = _state.update { it.copy(delays = delays) }
}
