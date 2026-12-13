plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

kotlin {
    jvm()
    jvmToolchain(21)
    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
        implementation(libs.kotlinx.coroutinesTest)
    }
    sourceSets.commonMain.dependencies {
        api(project(":packages:ktorGeneratorAnnotations"))
        implementation(libs.ktor.client.logging)
        implementation(libs.ktor.client.content.negotiation)
        implementation(libs.ktor.serialization.kotlinx.json)
        implementation(libs.ktor.client.auth)
        implementation(libs.kotlinx.coroutinesCore)
    }
}
