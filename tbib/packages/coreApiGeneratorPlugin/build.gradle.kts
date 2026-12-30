plugins {
    alias(libs.plugins.kotlinJvm)
    `java-gradle-plugin`
}

kotlin { jvmToolchain(21) }

dependencies { testImplementation(kotlin("test-junit")) }

gradlePlugin {
    plugins {
        create("coreApiGeneratorPlugin") {
            id = "org.github.tbib.coreApiGeneratorPlugin"
            implementationClass = "org.github.tbib.core_api_generator.CoreApiGeneratorPlugin"
        }
    }
}
