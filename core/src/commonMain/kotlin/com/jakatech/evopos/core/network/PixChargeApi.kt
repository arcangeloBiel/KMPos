package com.jakatech.evopos.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.delay

/**
 * Pix dinâmico via retaguarda/PSP: cria a cobrança e acompanha por polling.
 * (Webhook é o caminho do servidor; o app pergunta ao servidor.)
 */
class PixChargeApi(private val client: HttpClient) {
    suspend fun create(request: PixChargeRequestDto, idempotencyKey: String): PixChargeDto =
        client.post("pix/charges") {
            header(BackofficeApi.IDEMPOTENCY_HEADER, idempotencyKey)
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun get(chargeId: String): PixChargeDto = client.get("pix/charges/$chargeId").body()

    /** Polling com backoff até sair de PENDING. Cancelar o escopo da coroutine para o polling. */
    suspend fun awaitFinalStatus(
        chargeId: String,
        initialDelayMillis: Long = 1_000,
        maxDelayMillis: Long = 8_000,
    ): PixChargeDto {
        var wait = initialDelayMillis
        while (true) {
            val charge = get(chargeId)
            if (charge.status != "PENDING") return charge
            delay(wait)
            wait = (wait * 2).coerceAtMost(maxDelayMillis)
        }
    }
}
