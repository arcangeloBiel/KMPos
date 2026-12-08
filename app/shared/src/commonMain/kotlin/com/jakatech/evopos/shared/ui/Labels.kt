package com.jakatech.evopos.shared.ui

import com.jakatech.evopos.designsystem.components.StatusTone
import com.jakatech.evopos.domain.model.PaymentStep
import com.jakatech.evopos.domain.model.SaleStatus

/** Tradução de estados do domínio para texto/tom da UI. */
internal fun PaymentStep?.label(): Pair<String, StatusTone> = when (this) {
    null, PaymentStep.Connecting -> "Conectando ao terminal…" to StatusTone.INFO
    PaymentStep.WaitingCard -> "Insira ou aproxime o cartão" to StatusTone.INFO
    PaymentStep.PinEntry -> "Cliente digitando a senha" to StatusTone.INFO
    PaymentStep.Processing -> "Processando… não retire o cartão" to StatusTone.WARNING
    is PaymentStep.AwaitingPix -> "Aguardando pagamento Pix" to StatusTone.INFO
    is PaymentStep.Approved -> "Aprovado" to StatusTone.SUCCESS
    is PaymentStep.Declined -> "Recusado: $reason (código $code)" to StatusTone.DANGER
    is PaymentStep.Failed -> error.message to StatusTone.DANGER
    PaymentStep.Canceled -> "Operação cancelada" to StatusTone.NEUTRAL
}

internal fun SaleStatus.label(): Pair<String, StatusTone> = when (this) {
    SaleStatus.OPEN -> "Aberta" to StatusTone.NEUTRAL
    SaleStatus.PAYMENT_PENDING -> "Processando" to StatusTone.INFO
    SaleStatus.PAYMENT_UNKNOWN -> "A confirmar" to StatusTone.WARNING
    SaleStatus.PAID -> "Paga" to StatusTone.SUCCESS
    SaleStatus.CANCELED -> "Cancelada" to StatusTone.NEUTRAL
    SaleStatus.REFUNDED -> "Estornada" to StatusTone.DANGER
}
