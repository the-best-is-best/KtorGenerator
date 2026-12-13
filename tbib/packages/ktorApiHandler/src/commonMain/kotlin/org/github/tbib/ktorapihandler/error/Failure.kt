@file:OptIn(ExperimentalJsExport::class)

package org.github.tbib.ktorapihandler.error

import org.github.tbib.ktorapihandler.annotations.MyStable
import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport


@MyStable
@JsExport
data class Failure(
    val kind: ErrorKind = ErrorKind.Unknown,
    val statusCode: Int? = null,
    val messageError: String? = null,
    val invalidFields: Map<String, String>? = null,
)
