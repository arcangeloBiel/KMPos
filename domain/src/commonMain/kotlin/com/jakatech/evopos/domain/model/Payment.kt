package com.jakatech.evopos.domain.model

enum class PaymentMethod(val label: String, val allowsInstallments: Boolean) {
    CREDIT("Crédito", allowsInstallments = true),
    DEBIT("Débito", allowsInstallments = false),
    PIX("Pix", allowsInstallments = false),
}

data class PaymentRequest(
    val saleId: String,
    val amount: Money,
    val method: PaymentMethod,
    val installments: Int = 1,
    /** UUID por tentativa. O mesmo valor em um retry significa "a mesma cobrança". */
    val idempotencyKey: String,
) {
    init {
        require(amount.cents > 0) { "Valor deve ser positivo" }
        require(installments in 1..MAX_INSTALLMENTS) { "Parcelas fora do intervalo" }
        require(method.allowsInstallments || installments == 1) { "${method.label} não permite parcelamento" }
    }

    companion object {
        const val MAX_INSTALLMENTS = 12
    }
}

/** Resultado aprovado, como a adquirente devolve. O app nunca recebe PAN completo nem PIN. */
data class PaymentTransaction(
    val idempotencyKey: String,
    val method: PaymentMethod,
    val amount: Money,
    val installments: Int,
    /** Número Sequencial Único: chave de cancelamento e conciliação. */
    val nsu: String,
    val authorizationCode: String,
    val acquirer: String,
    val cardBrand: String? = null,
    /** Ex.: "**** **** **** 1234". */
    val maskedPan: String? = null,
    val timestampMillis: Long,
)

enum class PaymentError(val message: String) {
    TIMEOUT("Tempo esgotado. Confirme no terminal antes de cobrar de novo."),
    NETWORK("Sem conexão com a adquirente"),
    CARD_REMOVED("Cartão removido antes do fim"),
    PIX_EXPIRED("Pix expirado"),
    TERMINAL_BUSY("Terminal ocupado"),
    NOT_CONFIGURED("Terminal não configurado"),
    UNKNOWN("Erro desconhecido"),
}

/**
 * Cada passo que o terminal reporta. Approved, Declined, Failed e Canceled são terminais:
 * o Flow termina depois deles.
 */
sealed interface PaymentStep {
    data object Connecting : PaymentStep
    data object WaitingCard : PaymentStep
    data object PinEntry : PaymentStep
    data object Processing : PaymentStep
    data class AwaitingPix(val qrCodePayload: String, val expiresAtMillis: Long) : PaymentStep

    sealed interface Terminal : PaymentStep
    data class Approved(val transaction: PaymentTransaction) : Terminal
    data class Declined(val reason: String, val code: String) : Terminal
    data class Failed(val error: PaymentError) : Terminal
    data object Canceled : Terminal
}
