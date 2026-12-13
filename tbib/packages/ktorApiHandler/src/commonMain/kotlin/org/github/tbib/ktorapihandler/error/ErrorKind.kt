@file:OptIn(ExperimentalJsExport::class)

package org.github.tbib.ktorapihandler.error

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

@JsExport
enum class ErrorKind {
    Timeout,
    NoConnection,
    Unauthorized,
    Forbidden,
    NotFound,
    Validation,
    Server,
    Serialization,
    Cancelled,
    Unknown
}
