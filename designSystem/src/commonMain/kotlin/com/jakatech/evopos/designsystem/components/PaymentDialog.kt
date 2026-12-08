package com.jakatech.evopos.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.jakatech.evopos.designsystem.theme.PosTouchTarget

data class DialogAction(val label: String, val onClick: () -> Unit)

/**
 * Modal de pagamento. Não fecha tocando fora: durante uma cobrança o operador só sai por uma
 * ação explícita.
 */
@Composable
fun PaymentDialog(
    title: String,
    message: String,
    amount: String,
    tone: StatusTone,
    inProgress: Boolean,
    primaryAction: DialogAction?,
    secondaryAction: DialogAction? = null,
    extraContent: @Composable () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(amount, style = MaterialTheme.typography.displayLarge)
                StatusBadge(message, tone)
                if (inProgress) LinearProgressIndicator(Modifier.fillMaxWidth())
                extraContent()
            }
        },
        confirmButton = {
            primaryAction?.let {
                Button(onClick = it.onClick, modifier = Modifier.heightIn(min = PosTouchTarget)) {
                    Text(it.label, textAlign = TextAlign.Center)
                }
            }
        },
        dismissButton = {
            secondaryAction?.let {
                OutlinedButton(onClick = it.onClick, modifier = Modifier.heightIn(min = PosTouchTarget)) {
                    Text(it.label)
                }
            }
        },
    )
}
