package com.poscmp.shared.presentation.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poscmp.domain.gateway.PosTerminalGateway
import com.poscmp.domain.gateway.PrintResult
import com.poscmp.domain.gateway.ReceiptPrinter
import com.poscmp.domain.gateway.Scanner
import com.poscmp.domain.model.CartItem
import com.poscmp.domain.model.PaymentError
import com.poscmp.domain.model.PaymentRequest
import com.poscmp.domain.model.PaymentStep
import com.poscmp.domain.model.Product
import com.poscmp.domain.model.ReceiptCopy
import com.poscmp.domain.model.SaleStatus
import com.poscmp.domain.repository.CatalogRepository
import com.poscmp.domain.repository.SalesRepository
import com.poscmp.domain.usecase.BuildReceiptUseCase
import com.poscmp.domain.usecase.CalculateTotalUseCase
import com.poscmp.domain.usecase.CreateSaleUseCase
import com.poscmp.domain.usecase.IdGenerator
import com.poscmp.domain.usecase.ProcessPaymentUseCase
import com.poscmp.domain.usecase.ResolveUnknownPaymentUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CheckoutViewModel(
    private val catalog: CatalogRepository,
    private val scanner: Scanner,
    private val salesRepository: SalesRepository,
    private val gateway: PosTerminalGateway,
    private val printer: ReceiptPrinter,
    private val calculateTotal: CalculateTotalUseCase,
    private val createSale: CreateSaleUseCase,
    private val processPayment: ProcessPaymentUseCase,
    private val resolveUnknown: ResolveUnknownPaymentUseCase,
    private val buildReceipt: BuildReceiptUseCase,
    private val ids: IdGenerator,
) : ViewModel() {

    private val _state = MutableStateFlow(CheckoutState())
    val state: StateFlow<CheckoutState> = _state.asStateFlow()

    private val _effects = Channel<CheckoutEffect>(Channel.BUFFERED)
    val effects: Flow<CheckoutEffect> = _effects.receiveAsFlow()

    /** Venda já criada para o carrinho atual (reaproveitada após uma recusa). */
    private var openSaleId: String? = null
    private var paymentJob: Job? = null

    init {
        viewModelScope.launch { catalog.observeProducts().collect { p -> _state.update { it.copy(products = p) } } }
        viewModelScope.launch { scanner.scans.collect { onIntent(CheckoutIntent.Scan(it)) } }
    }

    fun onIntent(intent: CheckoutIntent) {
        when (intent) {
            is CheckoutIntent.AddProduct -> editCart { cart -> cart.add(intent.product) }
            is CheckoutIntent.RemoveOne -> editCart { cart -> cart.removeOne(intent.productId) }
            CheckoutIntent.ClearCart -> editCart { emptyList() }
            is CheckoutIntent.Scan -> scan(intent.barcode)
            CheckoutIntent.OpenPaymentOptions ->
                if (_state.value.cart.isNotEmpty() && _state.value.payment == null) {
                    _state.update { it.copy(choosingPayment = true) }
                }
            CheckoutIntent.ClosePaymentOptions -> _state.update { it.copy(choosingPayment = false) }
            is CheckoutIntent.Pay -> pay(intent)
            CheckoutIntent.AbortPayment -> viewModelScope.launch { gateway.abort() }
            CheckoutIntent.ResolveUnknownPayment -> resolve()
            CheckoutIntent.PrintCustomerCopy -> printCustomerCopy()
            CheckoutIntent.DismissPayment -> dismiss()
        }
    }

    private fun editCart(block: (List<CartItem>) -> List<CartItem>) {
        // Carrinho travado durante a cobrança: o valor não pode mudar com o cartão na máquina.
        if (_state.value.payment != null) return
        openSaleId = null
        _state.update { s ->
            val cart = block(s.cart)
            s.copy(cart = cart, total = calculateTotal(cart))
        }
    }

    private fun scan(barcode: String) = viewModelScope.launch {
        val product = catalog.findByBarcode(barcode)
        if (product == null) {
            _effects.send(CheckoutEffect.Message("Código $barcode não encontrado"))
        } else {
            onIntent(CheckoutIntent.AddProduct(product))
            _effects.send(CheckoutEffect.Beep)
        }
    }

    private fun pay(intent: CheckoutIntent.Pay) {
        val current = _state.value
        if (current.cart.isEmpty() || paymentJob?.isActive == true) return
        paymentJob = viewModelScope.launch {
            val saleId = openSaleId?.takeIf { salesRepository.get(it)?.status == SaleStatus.OPEN }
                ?: createSale(current.cart).id.also { openSaleId = it }

            // Nova chave a cada tentativa; um retry da MESMA tentativa reusaria a chave.
            val request = PaymentRequest(
                saleId = saleId,
                amount = current.total,
                method = intent.method,
                installments = intent.installments,
                idempotencyKey = ids.newId(),
            )
            _state.update {
                it.copy(
                    choosingPayment = false,
                    payment = PaymentUiState(saleId, intent.method, intent.installments, current.total),
                )
            }
            processPayment(request).catch { error ->
                // Erro do SDK/banco não pode derrubar o app. O use case já gravou o status certo
                // (PAYMENT_UNKNOWN se o terminal pode ter cobrado); a UI só reflete o que ficou salvo.
                if (error is CancellationException) throw error
                val unknown = salesRepository.get(saleId)?.status == SaleStatus.PAYMENT_UNKNOWN
                updatePayment {
                    if (unknown) it.copy(step = PaymentStep.Failed(PaymentError.UNKNOWN), unknownResult = true)
                    else it.copy(rejection = "Falha ao cobrar: ${error.message ?: "erro desconhecido"}")
                }
            }.collect { event ->
                when (event) {
                    is ProcessPaymentUseCase.Event.Step -> {
                        updatePayment {
                            it.copy(
                                step = event.step,
                                unknownResult = (event.step as? PaymentStep.Failed)?.error == PaymentError.TIMEOUT,
                            )
                        }
                        if (event.step is PaymentStep.Approved) _effects.send(CheckoutEffect.Beep)
                    }
                    is ProcessPaymentUseCase.Event.Printed -> updatePayment { it.copy(printResult = event.result) }
                    is ProcessPaymentUseCase.Event.Rejected -> updatePayment { it.copy(rejection = event.reason) }
                }
            }
        }
    }

    private fun resolve() {
        val payment = _state.value.payment ?: return
        if (!payment.unknownResult) return
        viewModelScope.launch {
            updatePayment { it.copy(resolving = true) }
            when (resolveUnknown(payment.saleId)) {
                SaleStatus.PAID -> {
                    val tx = requireNotNull(salesRepository.get(payment.saleId)?.payment)
                    updatePayment { it.copy(step = PaymentStep.Approved(tx), unknownResult = false, resolving = false) }
                    _effects.send(CheckoutEffect.Beep)
                    _effects.send(CheckoutEffect.Message("Pagamento confirmado no terminal"))
                }
                else -> {
                    updatePayment { it.copy(unknownResult = false, resolving = false) }
                    _effects.send(CheckoutEffect.Message("O terminal não registrou a cobrança: pode cobrar de novo"))
                }
            }
        }
    }

    private fun printCustomerCopy() {
        val payment = _state.value.payment ?: return
        viewModelScope.launch {
            val sale = salesRepository.get(payment.saleId) ?: return@launch
            if (sale.payment == null) return@launch
            val result = printer.print(buildReceipt(sale, ReceiptCopy.CUSTOMER))
            updatePayment { it.copy(printResult = result) }
            if (result != PrintResult.PRINTED) _effects.send(CheckoutEffect.Message("Impressora: $result"))
        }
    }

    private fun dismiss() {
        val payment = _state.value.payment ?: return
        if (!payment.finished || payment.unknownResult) return
        if (payment.approved) {
            openSaleId = null
            _state.update { CheckoutState(products = it.products) }
        } else {
            _state.update { it.copy(payment = null) }
        }
    }

    private fun updatePayment(block: (PaymentUiState) -> PaymentUiState) =
        _state.update { s -> s.copy(payment = s.payment?.let(block)) }
}

private fun List<CartItem>.add(product: Product): List<CartItem> {
    val index = indexOfFirst { it.product.id == product.id }
    return if (index < 0) this + CartItem(product, 1)
    else toMutableList().also { it[index] = it[index].copy(quantity = it[index].quantity + 1) }
}

private fun List<CartItem>.removeOne(productId: String): List<CartItem> = mapNotNull {
    when {
        it.product.id != productId -> it
        it.quantity > 1 -> it.copy(quantity = it.quantity - 1)
        else -> null
    }
}
