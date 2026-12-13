package org.github.tbib.ktorapihandler

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.github.tbib.ktorapihandler.calls.safeApiCall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class ApiCallTest {
    @Test
    fun successAndFailureAreDistinct() = runTest {
        assertEquals(42, assertIs<Either.Right<Int>>(safeApiCall { 42 }).value)
        assertIs<Either.Left<*>>(safeApiCall<Int> { error("test failure") })
    }

    @Test
    fun cancellationEscapesBothOverloads() = runTest {
        assertFailsWith<CancellationException> {
            safeApiCall<Int> { throw CancellationException() }
        }
        assertFailsWith<CancellationException> {
            safeApiCall<Int>({ throw CancellationException() }, { error("Unexpected callback") })
        }
    }
}
