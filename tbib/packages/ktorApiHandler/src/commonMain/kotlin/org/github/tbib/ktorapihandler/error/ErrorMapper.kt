@file:OptIn(ExperimentalJsExport::class)

package org.github.tbib.ktorapihandler.error

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.statement.bodyAsText
import io.ktor.serialization.JsonConvertException
import io.ktor.util.network.UnresolvedAddressException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@JsExport

class ErrorMapper(
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true }
) {

    // Customizable error messages
    var jsonConvertError = "Error please contact support"
    var timeOutError = "Request time out, try again later"
    var notFound = "The requested resource was not found."
    var unAuthorized = "Please re-login again"
    var badRequest = "Bad request. Try again later"
    var forbiddenRequest = "Forbidden request. Try again later"
    var internalServerError = "Something went wrong on the server side."
    var defaultError = "An unknown error occurred."
    var noInternetConnection = "No internet connection."
    var unknownError = "An unknown error occurred."
    var badGateway = "Bad Gateway."
    var gatewayTimeout = "Gateway Timeout."
    var serviceUnavailable = "Service unavailable."
    var conflict = "Conflict."
    var unsupportedMediaType = "Unsupported media type."
    var notImplementedError = "Not implemented."
    var gone = "The requested resource is no longer available."
    var upgradeRequired = "Upgrade required."
    var tooManyRequests = "Too many requests."
    var requestUrlTooLong = "Request URI too long."
    var requestCancelled = "Request was cancelled."

    suspend fun map(t: Throwable): Failure = when (t) {
        is CancellationException -> Failure(
            kind = ErrorKind.Cancelled,
            statusCode = -2,
            messageError = t.message ?: requestCancelled
        )

        is ResponseException -> fromResponse(t)
        is HttpRequestTimeoutException,
        is ConnectTimeoutException,
        is SocketTimeoutException -> Failure(
            kind = ErrorKind.Timeout,
            statusCode = -5,
            messageError = timeOutError
        )

        is UnresolvedAddressException -> Failure(
            kind = ErrorKind.NoConnection,
            statusCode = -1,
            messageError = noInternetConnection
        )

        is SerializationException,
        is JsonConvertException -> Failure(
            kind = ErrorKind.Serialization,
            statusCode = -3,
            messageError = jsonConvertError
        )

        is NoTransformationFoundException -> {
            val status = Regex("""\b(\d{3})\b""").find(t.message)?.value?.toIntOrNull() ?: -1
            val statusCodeValue = if (status > 0) status else 500
            Failure(
                kind = if (statusCodeValue in 500..599) ErrorKind.Server else ErrorKind.Unknown,
                statusCode = status,
                messageError = t.message
            )
        }

        is IOException -> Failure(
            kind = ErrorKind.NoConnection,
            statusCode = -1,
            messageError = noInternetConnection
        )

        else -> Failure(
            kind = ErrorKind.Unknown,
            statusCode = -6,
            messageError = t.message ?: unknownError
        )
    }

    private suspend fun fromResponse(e: ResponseException): Failure {
        val status = e.response.status.value
        val bodyText = runCatching { e.response.bodyAsText() }.getOrNull() ?: ""

        val bodyMap = runCatching {
            json.decodeFromString<Map<String, JsonElement>>(bodyText)
        }.getOrNull() ?: emptyMap()

        val errorMessage = bodyMap["errorMessage"]?.jsonPrimitive?.contentOrNull
            ?: bodyMap["message"]?.jsonPrimitive?.contentOrNull

        val invalidFields = extractInvalidFields(bodyMap)

        val kind = when (status) {
            401 -> ErrorKind.Unauthorized
            403 -> ErrorKind.Forbidden
            404 -> ErrorKind.NotFound
            400, 409, 422 -> ErrorKind.Validation
            in 500..599 -> ErrorKind.Server
            else -> ErrorKind.Unknown
        }

        val defaultMsg = when (kind) {
            ErrorKind.Unauthorized -> unAuthorized
            ErrorKind.Forbidden -> forbiddenRequest
            ErrorKind.NotFound -> notFound
            ErrorKind.Validation -> badRequest
            ErrorKind.Server -> internalServerError
            else -> defaultError
        }

        return Failure(
            kind = kind,
            statusCode = status,
            messageError = errorMessage ?: invalidFields?.values?.firstOrNull() ?: defaultMsg,
            invalidFields = invalidFields
        )
    }

    private fun extractInvalidFields(body: Map<String, JsonElement>?): Map<String, String>? {
        val result = mutableMapOf<String, String>()
        val invalidFields =
            body?.get("invalidFields") as? JsonArray ?: body?.get("fieldErrors") as? JsonArray

        invalidFields?.forEach { field ->
            val fieldObj = field as? JsonObject ?: return@forEach
            val fieldName = fieldObj["fieldName"]?.jsonPrimitive?.contentOrNull
                ?: fieldObj["field"]?.jsonPrimitive?.contentOrNull

            if (fieldName.isNullOrEmpty()) return@forEach

            val errors = fieldObj["errors"] as? JsonArray ?: fieldObj["messages"] as? JsonArray
            errors?.forEach { error ->
                val errorObj = error as? JsonObject
                val message = errorObj?.get("message")?.jsonPrimitive?.contentOrNull
                    ?: error.jsonPrimitive.contentOrNull
                if (!message.isNullOrEmpty()) {
                    result[fieldName] = message
                }
            }
        }

        return result.ifEmpty { null }
    }
}
