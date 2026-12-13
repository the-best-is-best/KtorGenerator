package org.github.tbib.ktorapihandler.calls

import org.github.tbib.ktorapihandler.Either
import org.github.tbib.ktorapihandler.error.KtorErrorHandler
import org.github.tbib.ktorapihandler.error.Failure

suspend inline fun <reified T> safeApiCall(
    crossinline call: suspend () -> T,
): Either<Failure, T> {
    return try {
        Either.Right(call())
    } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
        throw cancelled
    } catch (e: Exception) {
        Either.Left(KtorErrorHandler.handle(e))
    }
}

suspend inline fun <reified T> safeApiCall(
    crossinline call: suspend () -> T,
    crossinline onError: suspend (Exception) -> Unit,
): Either<Failure, T> {
    return try {
        Either.Right(call())
    } catch (cancelled: kotlin.coroutines.cancellation.CancellationException) {
        throw cancelled
    } catch (e: Exception) {
        onError(e)
        Either.Left(KtorErrorHandler.handle(e))
    }
}
