package org.github.tbib.ktorgenerator.annotations

import org.github.tbib.ktorgenerator.annotations.annotations.ApiService
import org.github.tbib.ktorgenerator.annotations.annotations.GET
import org.github.tbib.ktorgenerator.annotations.annotations.Path
import kotlin.test.Test
import kotlin.test.assertEquals

class AnnotationTest {
    @ApiService
    private interface Service {
        @GET("/items/{id}")
        suspend fun item(@Path("id") id: String): String
    }

    @Test
    fun endpointArgumentsArePortable() {
        assertEquals("/items/{id}", GET("/items/{id}").path)
        assertEquals("id", Path("id").value)
    }
}