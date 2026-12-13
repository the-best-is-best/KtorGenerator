package org.github.tbib.ktorapihandler.client

import io.ktor.client.plugins.logging.LogLevel

data class KtorClientConfig(
    val requestTimeoutMillis: Long = 30_000L,
    val connectTimeoutMillis: Long = 15_000L,
    val socketTimeoutMillis: Long = 30_000L,
    val isLoggingEnabled: Boolean = false,
    val logLevel: LogLevel = LogLevel.ALL
)
