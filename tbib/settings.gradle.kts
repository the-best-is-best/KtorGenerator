pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "tbib-KtorGenerator"
include(":packages:ktorGeneratorAnnotations", ":packages:ktorGeneratorProcessor", ":packages:ktorApiHandler", ":packages:coreApiGeneratorPlugin")
