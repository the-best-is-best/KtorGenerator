plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

kotlin {
    jvm()
    mingwX64 {
        compilations.getByName("main").cinterops.create("networkAdapter") {
            definitionFile.set(project.file("src/nativeInterop/cinterop/networkAdapter.def"))
            includeDirs(project.file("src/nativeInterop/cinterop"))
        }
    }
    linuxX64()
    linuxArm64()
    macosArm64()
    applyDefaultHierarchyTemplate()

    sourceSets {
        val nativeMain by getting
        val nativeTest by getting
        val posixMain by creating { dependsOn(nativeMain) }
        val posixTest by creating { dependsOn(nativeTest) }

        // Linux and macOS share the getifaddrs traversal, but their
        // generated platform libraries use different typed ifaddrs bindings.
        getByName("linuxMain").dependsOn(posixMain)
        getByName("macosArm64Main").dependsOn(posixMain)
        getByName("linuxTest").dependsOn(posixTest)
        getByName("macosArm64Test").dependsOn(posixTest)
    }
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
