package com.jakatech.evopos.hardware.mock

import com.jakatech.evopos.domain.gateway.Scanner
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** Scanner simulado: o painel de debug (ou um teste) "lê" um código chamando [emit]. */
class FakeScanner : Scanner {
    private val _scans = MutableSharedFlow<String>(extraBufferCapacity = 8)
    override val scans: SharedFlow<String> = _scans

    fun emit(barcode: String) {
        _scans.tryEmit(barcode)
    }
}
