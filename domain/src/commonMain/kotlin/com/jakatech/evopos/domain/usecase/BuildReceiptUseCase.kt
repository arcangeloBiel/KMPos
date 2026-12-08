package com.jakatech.evopos.domain.usecase

import com.jakatech.evopos.domain.model.Receipt
import com.jakatech.evopos.domain.model.ReceiptCopy
import com.jakatech.evopos.domain.model.Sale

class BuildReceiptUseCase(private val merchantName: String) {
    operator fun invoke(sale: Sale, copy: ReceiptCopy): Receipt {
        val tx = requireNotNull(sale.payment) { "Venda sem pagamento aprovado" }
        val lines = buildList {
            add(merchantName)
            add(copy.label)
            add("-".repeat(32))
            sale.items.forEach { add("${it.quantity}x ${it.product.name}  ${it.subtotal.format()}") }
            add("-".repeat(32))
            add("TOTAL ${sale.total.format()}")
            add("${tx.method.label.uppercase()} ${if (tx.installments > 1) "${tx.installments}x" else "À VISTA"}")
            tx.cardBrand?.let { brand -> add("$brand ${tx.maskedPan.orEmpty()}") }
            add("NSU ${tx.nsu}  AUT ${tx.authorizationCode}")
            add(tx.acquirer)
            if (copy == ReceiptCopy.MERCHANT && tx.cardBrand != null) add("TRANSAÇÃO AUTORIZADA MEDIANTE SENHA")
        }
        return Receipt(sale.id, copy, lines)
    }
}
