# TBIB - KtorGenerator

Ktor HTTP annotations, a KSP processor, API generation tasks and typed failure handling. Register an HTTP engine in the consuming application. Cancellation propagates and request logging defaults to off.

This standalone Kotlin 2.4.21 build supplies JVM 21, Windows x64 (mingwX64), Linux x64/arm64 and macOS arm64 for the multiplatform runtime modules. Build-time processors and Gradle plugins remain JVM 21 only. Intel macOS consumers can use the JVM artifacts. The source packages use `org.github.tbib`. Existing platform targets in the parent project retain their original APIs.

`NetworkChecker` reports local active interfaces, not Internet reachability. Native adapters query the OS directly without pinging external services; an active interface of ambiguous type is reported as `UNKNOWN`. On macOS, interface names alone do not reliably distinguish Wi-Fi from Ethernet, so an active interface may be `UNKNOWN`.

The explicit `posixMain` and `posixTest` source sets reuse the interface traversal and its tests across Linux and macOS. An `expect class` defines the shared C struct contract; each leaf maps it to the native `ifaddrs` using `actual typealias`. Only acquire/release bindings, the address-family width conversion, and OS-specific network-type classification remain in the leaf source sets. The Kotlin 2.4.21 compiler reports expect/actual classes as Beta; no warning suppression is used.

## Build

Run `gradle build` from this directory with Gradle 9.5.1 and JDK 21. Gradle resolves dependencies from Maven Central and Google Maven.

## Generate a feature from one API contract

Define the endpoint in a `KtorApi<Feature>Service` interface annotated with `@ApiService`. In the consumer module, apply `org.github.tbib.coreApiGeneratorPlugin`, set the package and source root, and run:

```sh
./gradlew :core:generateCoreApiFiles -Pfeature=sample -Pmethod=save
```

Omit `method` to generate the whole feature. The generator creates request models (when needed), repository interfaces/implementations and use cases from the endpoint definition. KSP generates the HTTP implementation. Existing generated files are regenerated from the same contract; keep custom business rules outside generated files. Use `jvmRepositories` only when the data implementation depends on JVM-only mappers. See [the CLI fixture](validation/core-generator/README.md) for an isolated example.

## Modules

- [ktorGeneratorAnnotations](packages/ktorGeneratorAnnotations)
- [ktorGeneratorProcessor](packages/ktorGeneratorProcessor)
- [ktorApiHandler](packages/ktorApiHandler)
- [coreApiGeneratorPlugin](packages/coreApiGeneratorPlugin)

The code in this directory is available under the [MIT license](LICENSE).
