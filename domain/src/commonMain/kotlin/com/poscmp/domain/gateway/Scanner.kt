package com.poscmp.domain.gateway

import kotlinx.coroutines.flow.Flow

/** Leitor de código de barras (câmera, leitor USB/Bluetooth ou o scanner embutido da SmartPOS). */
interface Scanner {
    val scans: Flow<String>
}
