package com.jakatech.evopos.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jakatech.evopos.designsystem.components.StatusBadge
import com.jakatech.evopos.domain.model.Sale
import com.jakatech.evopos.domain.model.SaleStatus
import com.jakatech.evopos.shared.presentation.history.HistoryIntent
import com.jakatech.evopos.shared.presentation.history.HistoryState

@Composable
fun HistoryScreen(state: HistoryState, onIntent: (HistoryIntent) -> Unit) {
    if (state.sales.isEmpty()) {
        Text("Nenhuma venda ainda", Modifier.padding(24.dp), style = MaterialTheme.typography.titleLarge)
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.sales, key = { it.id }) { sale -> SaleRow(sale, onIntent) }
    }
}

@Composable
private fun SaleRow(sale: Sale, onIntent: (HistoryIntent) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sale.total.format(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                val (text, tone) = sale.status.label()
                StatusBadge(text, tone)
            }
            Text("${sale.items.sumOf { it.quantity }} itens · venda ${sale.id.take(8)}")
            sale.payment?.let { Text("${it.method.label} · NSU ${it.nsu} · ${it.acquirer}") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (sale.status) {
                    SaleStatus.PAID -> {
                        OutlinedButton(onClick = { onIntent(HistoryIntent.Reprint(sale.id)) }) { Text("Reimprimir") }
                        OutlinedButton(onClick = { onIntent(HistoryIntent.CancelOrRefund(sale.id)) }) { Text("Estornar") }
                    }
                    SaleStatus.OPEN ->
                        OutlinedButton(onClick = { onIntent(HistoryIntent.CancelOrRefund(sale.id)) }) { Text("Cancelar") }
                    SaleStatus.PAYMENT_UNKNOWN ->
                        OutlinedButton(onClick = { onIntent(HistoryIntent.Resolve(sale.id)) }) { Text("Consultar terminal") }
                    else -> Unit
                }
            }
        }
    }
}
