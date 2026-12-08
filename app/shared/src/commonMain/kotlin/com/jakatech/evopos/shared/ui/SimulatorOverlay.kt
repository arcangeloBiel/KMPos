package com.jakatech.evopos.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jakatech.evopos.core.repository.CatalogRepositoryImpl
import com.jakatech.evopos.hardware.mock.FakeScanner
import com.jakatech.evopos.hardware.mock.platformSimulatorDelays
import com.jakatech.evopos.hardware.simulator.SimulationScenario
import com.jakatech.evopos.hardware.simulator.SimulatorController
import com.jakatech.evopos.hardware.simulator.SimulatorDelays
import com.jakatech.evopos.domain.gateway.Scanner
import org.koin.compose.koinInject

private val cardScenarios = SimulationScenario.entries - SimulationScenario.PIX_PAID - SimulationScenario.PIX_EXPIRED
private val pixScenarios = listOf(SimulationScenario.PIX_PAID, SimulationScenario.PIX_EXPIRED)

/** Painel de debug: decide o próximo resultado da "maquininha" sem hardware. */
@Composable
fun SimulatorOverlay(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val simulator = koinInject<SimulatorController>()
    val scanner = koinInject<Scanner>()
    val state by simulator.state.collectAsState()

    Surface(modifier.width(320.dp), tonalElevation = 8.dp, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Simulador POS", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Fechar") }
            }
            Text("Cartão", style = MaterialTheme.typography.titleMedium)
            cardScenarios.forEach { s ->
                FilterChip(selected = state.cardScenario == s, onClick = { simulator.setCardScenario(s) }, label = { Text(s.label) })
            }
            Text("Pix", style = MaterialTheme.typography.titleMedium)
            pixScenarios.forEach { s ->
                FilterChip(selected = state.pixScenario == s, onClick = { simulator.setPixScenario(s) }, label = { Text(s.label) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Impressora sem papel", modifier = Modifier.weight(1f))
                Switch(checked = state.printerOutOfPaper, onCheckedChange = simulator::setPrinterOutOfPaper)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sem atrasos", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.delays == SimulatorDelays.INSTANT,
                    onCheckedChange = { instant -> simulator.setDelays(if (instant) SimulatorDelays.INSTANT else platformSimulatorDelays()) },
                )
            }
            (scanner as? FakeScanner)?.let { fake ->
                Text("Scanner", style = MaterialTheme.typography.titleMedium)
                CatalogRepositoryImpl.DEFAULT_SEED.take(3).forEach { product ->
                    OutlinedButton(onClick = { fake.emit(product.barcode!!) }) { Text("Ler ${product.name}") }
                }
                OutlinedButton(onClick = { fake.emit("0000000000000") }) { Text("Ler código inválido") }
            }
        }
    }
}
