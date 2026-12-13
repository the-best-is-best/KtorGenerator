package org.github.tbib.ktorapihandler.annotations

@Target(allowedTargets = [AnnotationTarget.CLASS, AnnotationTarget.FUNCTION])
@Retention(value = AnnotationRetention.BINARY)
internal actual annotation class MyStable actual constructor()
