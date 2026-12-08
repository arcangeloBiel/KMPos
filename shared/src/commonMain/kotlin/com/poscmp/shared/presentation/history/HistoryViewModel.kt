package com.poscmp.shared.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poscmp.domain.gateway.PrintResult
import com.poscmp.domain.gateway.ReceiptPrinter
import com.poscmp.domain.model.ReceiptCopy
import com.poscmp.domain.model.Sale
import com.poscmp.domain.repository.SalesRepository
import com.poscmp.domain.usecase.BuildReceiptUseCase
import com.poscmp.domain.usecase.CancelSaleUseCase
import com.poscmp.domain.usecase.ResolveUnknownPaymentUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryState(val sales: List<Sale> = emptyList())

sealed interface HistoryIntent {
    data class CancelOrRefund(val saleId: String) : HistoryIntent
    data class Reprint(val saleId: String) : HistoryIntent
    data class Resolve(val saleId: String) : HistoryIntent
}

class HistoryViewModel(
    private val salesRepository: SalesRepository,
    private val cancelSale: CancelSaleUseCase,
    private val resolveUnknown: ResolveUnknownPaymentUseCase,
    private val printer: ReceiptPrinter,
    private val buildReceipt: BuildReceiptUseCase,
) : ViewModel() {

    val state: StateFlow<HistoryState> = salesRepository.observeHistory()
        .map { HistoryState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryState())

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    fun onIntent(intent: HistoryIntent) {
        viewModelScope.launch {
            val message = when (intent) {
                is HistoryIntent.CancelOrRefund -> when (val r = cancelSale(intent.saleId)) {
                    CancelSaleUseCase.Result.Canceled -> "Venda cancelada"
                    is CancelSaleUseCase.Result.Refunded -> "Estorno aprovado (NSU ${r.refundNsu})"
                    is CancelSaleUseCase.Result.Failure -> r.reason
                }
                is HistoryIntent.Reprint -> {
                    val sale = salesRepository.get(intent.saleId)
                    if (sale?.payment == null) "Venda sem pagamento"
                    else when (printer.print(buildReceipt(sale, ReceiptCopy.CUSTOMER))) {
                        PrintResult.PRINTED -> "Via do cliente impressa"
                        PrintResult.OUT_OF_PAPER -> "Impressora sem papel"
                        PrintResult.UNAVAILABLE -> "Impressora indisponível"
                    }
                }
                is HistoryIntent.Resolve -> "Status: ${resolveUnknown(intent.saleId)}"
            }
            _messages.send(message)
        }
    }
}
