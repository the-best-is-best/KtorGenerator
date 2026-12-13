@file:OptIn(ExperimentalJsExport::class)

package org.github.tbib.ktorapihandler.error

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

@JsExport
object KtorErrorHandler {

    val mapper = ErrorMapper()

    var jsonConvertError: String
        get() = mapper.jsonConvertError
        set(value) {
            mapper.jsonConvertError = value
        }

    var timeOutError: String
        get() = mapper.timeOutError
        set(value) {
            mapper.timeOutError = value
        }

    var notFound: String
        get() = mapper.notFound
        set(value) {
            mapper.notFound = value
        }

    var unAuthorized: String
        get() = mapper.unAuthorized
        set(value) {
            mapper.unAuthorized = value
        }

    var badRequest: String
        get() = mapper.badRequest
        set(value) {
            mapper.badRequest = value
        }

    var forbiddenRequest: String
        get() = mapper.forbiddenRequest
        set(value) {
            mapper.forbiddenRequest = value
        }

    var internalServerError: String
        get() = mapper.internalServerError
        set(value) {
            mapper.internalServerError = value
        }

    var defaultError: String
        get() = mapper.defaultError
        set(value) {
            mapper.defaultError = value
        }

    var noInternetConnection: String
        get() = mapper.noInternetConnection
        set(value) {
            mapper.noInternetConnection = value
        }

    var unknownError: String
        get() = mapper.unknownError
        set(value) {
            mapper.unknownError = value
        }

    var badGateway: String
        get() = mapper.badGateway
        set(value) {
            mapper.badGateway = value
        }

    var gatewayTimeout: String
        get() = mapper.gatewayTimeout
        set(value) {
            mapper.gatewayTimeout = value
        }

    var serviceUnavailable: String
        get() = mapper.serviceUnavailable
        set(value) {
            mapper.serviceUnavailable = value
        }

    var conflict: String
        get() = mapper.conflict
        set(value) {
            mapper.conflict = value
        }

    var unsupportedMediaType: String
        get() = mapper.unsupportedMediaType
        set(value) {
            mapper.unsupportedMediaType = value
        }

    var notImplementedError: String
        get() = mapper.notImplementedError
        set(value) {
            mapper.notImplementedError = value
        }

    var gone: String
        get() = mapper.gone
        set(value) {
            mapper.gone = value
        }

    var upgradeRequired: String
        get() = mapper.upgradeRequired
        set(value) {
            mapper.upgradeRequired = value
        }

    var tooManyRequests: String
        get() = mapper.tooManyRequests
        set(value) {
            mapper.tooManyRequests = value
        }

    var requestUrlTooLong: String
        get() = mapper.requestUrlTooLong
        set(value) {
            mapper.requestUrlTooLong = value
        }

    // Function to handle exceptions
    suspend fun handle(e: Exception): Failure {
        return mapper.map(e)
    }
}
