package com.jakatech.evopos.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jakatech.evopos.designsystem.components.ProductCard
import com.jakatech.evopos.designsystem.theme.PosTouchTarget
import com.jakatech.evopos.domain.model.CartItem
import com.jakatech.evopos.shared.presentation.checkout.CheckoutIntent
import com.jakatech.evopos.shared.presentation.checkout.CheckoutState

@Composable
fun CheckoutScreen(state: CheckoutState, onIntent: (CheckoutIntent) -> Unit, compact: Boolean) {
    val catalog = @Composable { modifier: Modifier ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.products, key = { it.id }) { product ->
                ProductCard(product.name, product.price.format(), onClick = { onIntent(CheckoutIntent.AddProduct(product)) })
            }
        }
    }
    if (compact) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            catalog(Modifier.weight(1f))
            CartPanel(state, onIntent, Modifier.fillMaxWidth().weight(1f))
        }
    } else {
        Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            catalog(Modifier.weight(3f))
            CartPanel(state, onIntent, Modifier.weight(2f).fillMaxHeight())
        }
    }
}

@Composable
private fun CartPanel(state: CheckoutState, onIntent: (CheckoutIntent) -> Unit, modifier: Modifier) {
    Surface(modifier, color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Carrinho", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (state.cart.isNotEmpty()) TextButton(onClick = { onIntent(CheckoutIntent.ClearCart) }) { Text("Limpar") }
            }
            LazyColumn(Modifier.weight(1f)) {
                items(state.cart, key = { it.product.id }) { item -> CartRow(item, onIntent) }
            }
            HorizontalDivider()
            Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Total", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(state.total.format(), style = MaterialTheme.typography.headlineMedium)
            }
            Button(
                onClick = { onIntent(CheckoutIntent.OpenPaymentOptions) },
                enabled = state.cart.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = PosTouchTarget),
            ) { Text("PAGAR (F2)") }
        }
    }
}

@Composable
private fun CartRow(item: CartItem, onIntent: (CheckoutIntent) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(item.product.name, style = MaterialTheme.typography.bodyLarge)
            Text("${item.quantity} × ${item.product.price.format()}", style = MaterialTheme.typography.bodyMedium)
        }
        Text(item.subtotal.format(), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.padding(4.dp))
        OutlinedButton(onClick = { onIntent(CheckoutIntent.RemoveOne(item.product.id)) }) { Text("−") }
    }
}
