package com.jakatech.evopos.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jakatech.evopos.designsystem.components.DialogAction
import com.jakatech.evopos.designsystem.components.PaymentDialog
import com.jakatech.evopos.designsystem.theme.PosTouchTarget
import com.jakatech.evopos.domain.gateway.PrintResult
import com.jakatech.evopos.domain.model.Money
import com.jakatech.evopos.domain.model.PaymentMethod
import com.jakatech.evopos.domain.model.PaymentStep
import com.jakatech.evopos.domain.usecase.CalculateTotalUseCase
import com.jakatech.evopos.shared.presentation.checkout.CheckoutIntent
import com.jakatech.evopos.shared.presentation.checkout.PaymentUiState
import com.jakatech.evopos.designsystem.components.StatusTone

/** Escolha do meio de pagamento e parcelas. */
@Composable
fun PaymentOptionsDialog(total: Money, onIntent: (CheckoutIntent) -> Unit) {
    var installments by remember { mutableIntStateOf(1) }
    val perInstallment = CalculateTotalUseCase().installments(total, installments, PaymentMethod.CREDIT).first()
    AlertDialog(
        onDismissRequest = { onIntent(CheckoutIntent.ClosePaymentOptions) },
        title = { Text("Cobrar ${total.format()}", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Parcelas no crédito: ${installments}x de ${perInstallment.format()}")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 6, 12).forEach { n ->
                        FilterChip(selected = installments == n, onClick = { installments = n }, label = { Text("${n}x") })
                    }
                }
                PaymentMethod.entries.forEach { method ->
                    Button(
                        onClick = {
                            val count = if (method.allowsInstallments) installments else 1
                            onIntent(CheckoutIntent.Pay(method, count))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = PosTouchTarget),
                    ) {
                        Text(if (method.allowsInstallments && installments > 1) "${method.label} ${installments}x" else method.label)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { onIntent(CheckoutIntent.ClosePaymentOptions) }) { Text("Voltar") } },
    )
}

/** Acompanha a cobrança em andamento, passo a passo, como na tela da maquininha. */
@Composable
fun PaymentScreen(payment: PaymentUiState, onIntent: (CheckoutIntent) -> Unit) {
    val (message, tone) = when {
        payment.rejection != null -> payment.rejection to StatusTone.DANGER
        payment.resolving -> "Consultando o terminal…" to StatusTone.INFO
        else -> payment.step.label()
    }
    val title = "${payment.method.label}${if (payment.installments > 1) " ${payment.installments}x" else ""}"
    val primary = when {
        payment.unknownResult -> DialogAction("Consultar terminal") { onIntent(CheckoutIntent.ResolveUnknownPayment) }
        payment.approved -> DialogAction("Nova venda") { onIntent(CheckoutIntent.DismissPayment) }
        payment.finished -> DialogAction("Voltar ao carrinho") { onIntent(CheckoutIntent.DismissPayment) }
        else -> null
    }
    val secondary = when {
        payment.approved -> DialogAction("Via do cliente") { onIntent(CheckoutIntent.PrintCustomerCopy) }
        // Depois de "Processando" a autorização já saiu: não oferecer cancelar.
        !payment.finished && payment.step != PaymentStep.Processing ->
            DialogAction("Cancelar") { onIntent(CheckoutIntent.AbortPayment) }
        else -> null
    }
    PaymentDialog(
        title = title,
        message = message,
        amount = payment.amount.format(),
        tone = tone,
        inProgress = !payment.finished || payment.resolving,
        primaryAction = primary,
        secondaryAction = secondary,
    ) {
        val step = payment.step
        if (step is PaymentStep.AwaitingPix) {
            Text("Pix copia e cola:", style = MaterialTheme.typography.titleMedium)
            Text(step.qrCodePayload, style = MaterialTheme.typography.bodyMedium)
        }
        if (step is PaymentStep.Approved) {
            val tx = step.transaction
            Text("NSU ${tx.nsu} · AUT ${tx.authorizationCode}")
            tx.cardBrand?.let { Text("$it ${tx.maskedPan.orEmpty()}") }
        }
        when (payment.printResult) {
            PrintResult.OUT_OF_PAPER -> Text("Impressora sem papel: o pagamento está aprovado. Reponha e reimprima.", color = MaterialTheme.colorScheme.error)
            PrintResult.UNAVAILABLE -> Text("Impressora indisponível", color = MaterialTheme.colorScheme.error)
            PrintResult.PRINTED, null -> Unit
        }
        if (payment.unknownResult) {
            Text(
                "Não cobre de novo sem consultar: a cobrança pode ter sido aprovada.",
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
