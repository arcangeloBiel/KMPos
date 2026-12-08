package com.jakatech.evopos.domain.gateway

import com.jakatech.evopos.domain.model.Receipt

interface ReceiptPrinter {
    suspend fun print(receipt: Receipt): PrintResult
}

enum class PrintResult { PRINTED, OUT_OF_PAPER, UNAVAILABLE }
