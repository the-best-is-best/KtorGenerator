package org.github.tbib.ktorapihandler.client

import org.github.tbib.ktorgenerator.annotations.engine.KtorGeneratorClient
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.serialization.kotlinx.json.json
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

class KtorClientHandler {
    fun createClient(
        config: KtorClientConfig = KtorClientConfig(),
        block: (HttpClientConfig<*>.() -> Unit)? = null
    ): HttpClient {
        return HttpClient {
            expectSuccess = true

            if (config.isLoggingEnabled) {
                install(Logging) {
                    logger = object : Logger {
                        override fun log(message: String) {
                            val sanitized =
                                if (message.contains("Authorization", ignoreCase = true)) {
                                    message.replace(
                                        Regex(
                                            "Authorization: .*",
                                            RegexOption.IGNORE_CASE
                                        ), "Authorization: [SANITIZED]"
                                    )
                                } else {
                                    message
                                }
                            println(sanitized)
                        }
                    }
                    level = config.logLevel
                }
            }

            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    useAlternativeNames = false
                })
            }

            install(HttpTimeout) {
                requestTimeoutMillis = config.requestTimeoutMillis
                connectTimeoutMillis = config.connectTimeoutMillis
                socketTimeoutMillis = config.socketTimeoutMillis
            }

            install(HttpRequestRetry) {
                maxRetries = 2
                retryIf { request, response ->
                    val isIdempotent =
                        request.method.value in listOf("GET", "PUT", "DELETE", "HEAD", "OPTIONS")
                    isIdempotent && response.status.value in 500..599
                }
                retryOnExceptionIf { request, cause ->
                    val isIdempotent =
                        request.method.value in listOf("GET", "PUT", "DELETE", "HEAD", "OPTIONS")
                    cause is IOException && isIdempotent
                }
                delayMillis { retry -> retry * 2000L }
            }

            defaultRequest {
                header("Content-Type", "application/json")
            }

            block?.invoke(this)
        }
    }

    fun init(baseUrl: String) {
        KtorGeneratorClient.initKtorClient(createClient(), baseUrl)
    }
}
