package com.jakatech.evopos.core

import com.jakatech.evopos.core.network.BackofficeApi
import com.jakatech.evopos.core.network.PixChargeApi
import com.jakatech.evopos.core.network.SaleDto
import com.jakatech.evopos.core.network.createHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NetworkTest {
    private val json = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun pushSaleSendsIdempotencyKey() = runTest {
        var header: String? = null
        val engine = MockEngine { request ->
            header = request.headers[BackofficeApi.IDEMPOTENCY_HEADER]
            respond("", HttpStatusCode.Created)
        }
        val api = BackofficeApi(createHttpClient("http://test/", engine))
        assertTrue(api.pushSale(SaleDto("sale-42", "PAID", 100, 0, emptyList())))
        assertEquals("sale-42", header)
    }

    @Test
    fun pixPollingStopsWhenPaid() = runTest {
        var calls = 0
        val engine = MockEngine {
            calls++
            val status = if (calls < 3) "PENDING" else "PAID"
            respond("""{"id":"c1","qrCodePayload":"000201","status":"$status","expiresAtMillis":0}""", HttpStatusCode.OK, json)
        }
        val api = PixChargeApi(createHttpClient("http://test/", engine))
        assertEquals("PAID", api.awaitFinalStatus("c1").status)
        assertEquals(3, calls)
    }
}
