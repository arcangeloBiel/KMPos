package com.jakatech.evopos.shared.presentation.checkout

import com.jakatech.evopos.domain.gateway.PrintResult
import com.jakatech.evopos.domain.model.CartItem
import com.jakatech.evopos.domain.model.Money
import com.jakatech.evopos.domain.model.PaymentMethod
import com.jakatech.evopos.domain.model.PaymentStep
import com.jakatech.evopos.domain.model.Product

data class CheckoutState(
    val products: List<Product> = emptyList(),
    val cart: List<CartItem> = emptyList(),
    val total: Money = Money.ZERO,
    val choosingPayment: Boolean = false,
    val payment: PaymentUiState? = null,
)

data class PaymentUiState(
    val saleId: String,
    val method: PaymentMethod,
    val installments: Int,
    val amount: Money,
    val step: PaymentStep? = null,
    val printResult: PrintResult? = null,
    val rejection: String? = null,
    /** Timeout: resultado desconhecido até consultar o terminal. */
    val unknownResult: Boolean = false,
    val resolving: Boolean = false,
) {
    val finished: Boolean get() = step is PaymentStep.Terminal || rejection != null
    val approved: Boolean get() = step is PaymentStep.Approved
}

sealed interface CheckoutIntent {
    data class AddProduct(val product: Product) : CheckoutIntent
    data class RemoveOne(val productId: String) : CheckoutIntent
    data object ClearCart : CheckoutIntent
    data class Scan(val barcode: String) : CheckoutIntent
    data object OpenPaymentOptions : CheckoutIntent
    data object ClosePaymentOptions : CheckoutIntent
    data class Pay(val method: PaymentMethod, val installments: Int = 1) : CheckoutIntent
    data object AbortPayment : CheckoutIntent
    data object ResolveUnknownPayment : CheckoutIntent
    data object PrintCustomerCopy : CheckoutIntent
    data object DismissPayment : CheckoutIntent
}

/** Eventos de uma vez só (não fazem parte do estado). */
sealed interface CheckoutEffect {
    data object Beep : CheckoutEffect
    data class Message(val text: String) : CheckoutEffect
}
