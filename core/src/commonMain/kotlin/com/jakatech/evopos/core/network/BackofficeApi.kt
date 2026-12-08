package com.jakatech.evopos.core.network

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess

/**
 * Envia vendas para a retaguarda. O header Idempotency-Key (id da venda) deixa o servidor
 * descartar reenvios: a fila de sincronização pode repetir sem duplicar.
 */
class BackofficeApi(private val client: HttpClient) {
    suspend fun pushSale(sale: SaleDto): Boolean =
        client.post("sales") {
            header(IDEMPOTENCY_HEADER, sale.id)
            contentType(ContentType.Application.Json)
            setBody(sale)
        }.status.isSuccess()

    companion object {
        const val IDEMPOTENCY_HEADER = "Idempotency-Key"
    }
}
