package com.poscmp.domain.gateway

import com.poscmp.domain.model.Receipt

interface ReceiptPrinter {
    suspend fun print(receipt: Receipt): PrintResult
}

enum class PrintResult { PRINTED, OUT_OF_PAPER, UNAVAILABLE }
