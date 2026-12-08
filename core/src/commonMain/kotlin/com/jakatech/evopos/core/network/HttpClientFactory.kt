package com.jakatech.evopos.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Sem [engine], o Ktor usa o do classpath de cada plataforma (OkHttp no Android/Desktop,
 * Darwin no iOS). Testes passam um MockEngine.
 */
fun createHttpClient(baseUrl: String, engine: HttpClientEngine? = null): HttpClient {
    val config: HttpClientConfig<*>.() -> Unit = {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) { requestTimeoutMillis = 15_000 }
        defaultRequest { url(baseUrl) }
    }
    return if (engine != null) HttpClient(engine, config) else HttpClient(config)
}
