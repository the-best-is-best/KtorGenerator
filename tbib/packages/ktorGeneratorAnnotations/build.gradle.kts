plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

kotlin {
    jvm()
    jvmToolchain(21)
    sourceSets.commonMain.dependencies {
        api(libs.ktor.client.core)
    }
}
