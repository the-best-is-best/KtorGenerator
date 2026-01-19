import com.google.devtools.ksp.gradle.KspAATask

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.comGoogleDevToolsKsp)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {
    jvmToolchain(17)

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        androidMain {
            kotlin {
                // حذف مجلدات توليد KSP من androidMain sourceSet عشان ما يتحملوش تلقائي
                setSrcDirs(srcDirs.filterNot { it.path.contains("generated/ksp") })
            }
            dependencies {
                implementation(compose.preview)
                implementation(libs.androidx.activity.compose)
                implementation(libs.ktor.client.okhttp)
            }
        }
        commonMain {
            kotlin.srcDir("build/generated/ksp/metadata/commonMain/kotlin")

            dependencies {
                implementation(libs.runtime)
                implementation(libs.foundation)
                implementation(libs.material3)
                implementation(libs.ui)
//                implementation(libs.components.resources)
                implementation(libs.ui.tooling.preview)
                implementation(libs.androidx.lifecycle.viewmodelCompose)
                implementation(libs.androidx.lifecycle.runtimeCompose)

                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.client.serialization)
                implementation(libs.ktor.client.logging)
                implementation(libs.ktor.client.serialization.json)

                implementation(libs.kotlinx.serialization.json)

                implementation(projects.ktorGeneratorAnnotations)

                implementation(libs.kotlinx.datetime)

                implementation(libs.automapperannotations)

                implementation(libs.filekit.dialogs.compose)
            }
        }
        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
        iosMain {
            kotlin {
                // حذف مجلدات توليد KSP من iosMain sourceSet
                setSrcDirs(srcDirs.filterNot { it.path.contains("generated/ksp") })
            }
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }
    }

    android {
        namespace = "io.github.tbib.ktorgeneratorapp"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
}

//compose.resources {
//    publicResClass = true
//    packageOfResClass = "io.github.tbib.ktorgeneratorapp.generated.resources"
//}

dependencies {

    add("kspCommonMainMetadata", projects.ktorGeneratorProcessor)
    add("kspCommonMainMetadata", libs.automapper.processor)

}


ksp {
}

project.tasks.withType(KspAATask::class.java).configureEach {
    if (name != "kspCommonMainKotlinMetadata") {
        if (name == "kspDebugKotlinAndroid") {
            enabled = false
        }
        if (name == "kspReleaseKotlinAndroid") {
            enabled = false
        }
        if (name == "kspKotlinIosSimulatorArm64") {
            enabled = false
        }
        if (name == "kspKotlinIosX64") {
            enabled = false
        }
        if (name == "kspKotlinIosArm64") {
            enabled = false
        }
        dependsOn("kspCommonMainKotlinMetadata")
    }
}