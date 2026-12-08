package com.jakatech.evopos.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jakatech.evopos.core.platform.platformName
import com.jakatech.evopos.domain.gateway.PosTerminalGateway
import com.jakatech.evopos.hardware.mock.FakePosTerminalGateway
import org.koin.compose.koinInject

@Composable
fun SettingsScreen(onOpenSimulator: (() -> Unit)?) {
    val gateway = koinInject<PosTerminalGateway>()
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Configurações", style = MaterialTheme.typography.headlineMedium)
        Text("Plataforma: $platformName")
        Text("Terminal: ${if (gateway is FakePosTerminalGateway) "Simulador" else gateway::class.simpleName}")
        if (onOpenSimulator != null) {
            androidx.compose.material3.Button(onClick = onOpenSimulator) { Text("Abrir painel do simulador (F12)") }
        }
    }
}
