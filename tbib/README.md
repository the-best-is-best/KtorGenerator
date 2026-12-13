# TBIB - KtorGenerator

Ktor HTTP annotations, a KSP processor, API generation tasks and typed failure handling. Register an HTTP engine in the consuming application. Cancellation propagates and request logging defaults to off.

This standalone Kotlin 2.5.0 build targets JVM 21. The source packages use `org.github.tbib`. Existing platform targets in the parent project retain their original APIs.

## Build

Run `gradle build` from this directory with Gradle 9.5.1 and JDK 21. Gradle resolves dependencies from Maven Central and Google Maven.

## Modules

- [ktorGeneratorAnnotations](packages/ktorGeneratorAnnotations)
- [ktorGeneratorProcessor](packages/ktorGeneratorProcessor)
- [ktorApiHandler](packages/ktorApiHandler)
- [coreApiGeneratorPlugin](packages/coreApiGeneratorPlugin)

The code in this directory is available under the [MIT license](LICENSE).
