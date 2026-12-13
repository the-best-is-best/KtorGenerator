package org.github.tbib.core_api_generator

import org.gradle.api.Plugin
import org.gradle.api.Project

class CoreApiGeneratorPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val typoMap = mapOf(
            "nethod" to "method",
            "fature" to "feature",
            "funcnam" to "funcName",
            "removmethod" to "removeMethod",
            "removfunc" to "removeFunc",
            "usecase" to "useCaseScope",
            "repository" to "repositoryScope",
            "removefature" to "removeFeature",
            "deletefature" to "deleteFeature"
        )
        typoMap.forEach { (typo, correct) ->
            if (project.hasProperty(typo)) {
                throw org.gradle.api.GradleException("Unknown or misspelled Gradle property '-P$typo'. Did you mean '-P$correct'?")
            }
        }

        val taskProvider =
            project.tasks.register("generateCoreApiFiles", CoreApiGeneratorTask::class.java)

        project.afterEvaluate {
            val hasKoin = checkKoinDependencies(project)
            taskProvider.configure {
                it.hasKoinAnnotations.set(hasKoin)
                it.projectName.set(project.name)
            }
        }

        taskProvider.configure {
            it.group = "ktor"
            it.description =
                "Generates Clean Architecture domain and data repository files for Ktor API calls"
            it.projectDirectory.set(project.layout.projectDirectory)
            it.rootDir.set(project.rootProject.layout.projectDirectory)

            if (project.hasProperty("feature")) {
                it.feature.set(project.property("feature").toString())
            }
            if (project.hasProperty("method")) {
                it.method.set(project.property("method").toString())
            } else if (project.hasProperty("funcName")) {
                it.method.set(project.property("funcName").toString())
            }
            if (project.hasProperty("removeMethod")) {
                it.removeMethod.set(project.property("removeMethod").toString())
            } else if (project.hasProperty("removeFunc")) {
                it.removeMethod.set(project.property("removeFunc").toString())
            }
            if (project.hasProperty("removeFeature")) {
                it.removeFeature.set(project.property("removeFeature").toString())
            } else if (project.hasProperty("deleteFeature")) {
                it.removeFeature.set(project.property("deleteFeature").toString())
            }
            if (project.hasProperty("useCaseScope")) {
                it.useCaseScope.set(project.property("useCaseScope").toString())
            }
            if (project.hasProperty("repositoryScope")) {
                it.repositoryScope.set(project.property("repositoryScope").toString())
            }
        }
    }

    private fun checkKoinDependencies(project: Project): Boolean {
        var hasKoinCore = false
        var hasKoinAnnotations = false

        project.configurations.forEach { configuration ->
            try {
                configuration.dependencies.forEach { dep ->
                    val name = dep.name.lowercase()
                    val group = dep.group?.lowercase() ?: ""
                    if (name.contains("koin-core") || (group.contains("insert-koin") && name.contains(
                            "core"
                        ))
                    ) {
                        hasKoinCore = true
                    }
                    if (name.contains("koin-annotations") || (group.contains("insert-koin") && name.contains(
                            "annotations"
                        ))
                    ) {
                        hasKoinAnnotations = true
                    }
                }
            } catch (_: Exception) {
                // Ignore resolution errors
            }
        }

        val hasKoin = hasKoinCore && hasKoinAnnotations
        if (hasKoin) {
            println("Koin dependencies detected in module '${project.name}'. Koin annotations will be generated.")
        } else {
            println("Koin dependencies NOT detected in module '${project.name}'. Koin annotations will be omitted.")
        }
        return hasKoin
    }
}
