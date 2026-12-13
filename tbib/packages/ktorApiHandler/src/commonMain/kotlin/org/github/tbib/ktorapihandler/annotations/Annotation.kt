package org.github.tbib.ktorapihandler.annotations

@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
internal expect annotation class MyStable()
