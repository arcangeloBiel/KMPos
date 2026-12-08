package com.jakatech.evopos.hardware.mock

import com.jakatech.evopos.domain.gateway.PrintResult
import com.jakatech.evopos.domain.gateway.ReceiptPrinter
import com.jakatech.evopos.domain.model.Receipt
import com.jakatech.evopos.hardware.simulator.SimulatorController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Impressora simulada: guarda o que foi impresso para a UI/testes mostrarem o comprovante. */
class FakeReceiptPrinter(private val simulator: SimulatorController) : ReceiptPrinter {
    private val _printed = MutableStateFlow<List<Receipt>>(emptyList())
    val printed: StateFlow<List<Receipt>> = _printed.asStateFlow()

    override suspend fun print(receipt: Receipt): PrintResult {
        if (simulator.state.value.printerOutOfPaper) return PrintResult.OUT_OF_PAPER
        _printed.update { it + receipt }
        return PrintResult.PRINTED
    }
}
