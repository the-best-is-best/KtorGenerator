plugins {
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
}

// Stable composite-build module coordinates.
subprojects { group = "org.github.tbib" }
