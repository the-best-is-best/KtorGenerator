@file:OptIn(ExperimentalJsExport::class)

package org.github.tbib.ktorapihandler

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

@JsExport
sealed class Either<out L, out R> {
    class Left<out L>(val value: L) : Either<L, Nothing>()
    class Right<out R>(val value: R) : Either<Nothing, R>()

    inline fun <T> fold(left: (L) -> T, right: (R) -> T): T =
        when (this) {
            is Left -> left(value)
            is Right -> right(value)
        }
}
