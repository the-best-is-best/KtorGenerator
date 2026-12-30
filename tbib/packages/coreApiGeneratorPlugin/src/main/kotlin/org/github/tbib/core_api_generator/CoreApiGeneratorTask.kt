package org.github.tbib.core_api_generator

import java.io.File
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option

abstract class CoreApiGeneratorTask : DefaultTask() {

    @get:Input
    @get:Option(option = "feature", description = "Feature name (e.g., address, user, or 'all')")
    @get:Optional
    abstract val feature: Property<String>

    @get:Input
    @get:Option(option = "method", description = "Specific method name to generate (optional)")
    @get:Optional
    abstract val method: Property<String>

    @get:Input
    @get:Option(option = "funcName", description = "Specific function name to generate (optional)")
    @get:Optional
    abstract val funcName: Property<String>

    @get:Input
    @get:Option(option = "removeMethod", description = "Specific method name to remove (optional)")
    @get:Optional
    abstract val removeMethod: Property<String>

    @get:Input
    @get:Option(
        option = "removeFeature",
        description = "Specific feature name to delete/remove completely (optional)"
    )
    @get:Optional
    abstract val removeFeature: Property<String>

    @get:Input
    @get:Option(option = "deleteFeature", description = "Alias for removeFeature (optional)")
    @get:Optional
    abstract val deleteFeature: Property<String>

    @get:Input
    @get:Option(
        option = "packageName",
        description = "Base package name (e.g., org.github.tbib.core)"
    )
    abstract val packageName: Property<String>

    @get:Input
    @get:Option(
        option = "useCaseScope",
        description = "UseCase scope: single, factory, or none (default: single)"
    )
    @get:Optional
    abstract val useCaseScope: Property<String>

    @get:Input
    @get:Option(
        option = "repositoryScope",
        description = "Repository scope: single, factory, or none (default: single)"
    )
    @get:Optional
    abstract val repositoryScope: Property<String>

    @get:Input
    abstract val hasKoinAnnotations: Property<Boolean>

    @get:Input
    abstract val projectName: Property<String>

    @get:Input
    abstract val jvmRepositories: Property<Boolean>

    @get:Internal
    abstract val projectDirectory: DirectoryProperty

    @get:Internal
    abstract val rootDir: DirectoryProperty

    init {
        packageName.convention("org.github.tbib.core")
        useCaseScope.convention("single")
        repositoryScope.convention("single")
        hasKoinAnnotations.convention(true)
        projectName.convention("project")
        jvmRepositories.convention(false)
    }

    @TaskAction
    fun generate() {
        val feat = feature.orNull
        val methodVal = method.orNull ?: funcName.orNull
        val removeMethodVal = removeMethod.orNull
        val removeFeatureVal = removeFeature.orNull ?: deleteFeature.orNull

        val pkg = packageName.get()
        val projectDir = projectDirectory.asFile.get()
        val dataDir = ServiceFileProcessor.dataSourceDir(projectDir, pkg, jvmRepositories.get())
        val rootDirectory = rootDir.asFile.get()
        val useCaseScopeVal = useCaseScope.getOrElse("single").lowercase()
        val repositoryScopeVal = repositoryScope.getOrElse("single").lowercase()
        val hasKoin = hasKoinAnnotations.get()
        val projName = projectName.get()

        if (!removeFeatureVal.isNullOrBlank()) {
            println("Removing entire feature: '$removeFeatureVal'...")
            val discoveredFeatures = ServiceDiscovery.scanApiServices(rootDirectory)
            val targetFile = discoveredFeatures[removeFeatureVal.lowercase()]
            if (targetFile == null) {
                val featureListStr =
                    discoveredFeatures.keys.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }
                throw GradleException("Feature '$removeFeatureVal' not found! Available features in workspace: [$featureListStr]")
            }

            val srcDir = File(projectDir, "src/commonMain/kotlin/${pkg.replace('.', '/')}")
            val featureLower = removeFeatureVal.lowercase()

            // 1. Delete service file
            targetFile.delete()
            println("  - Deleted service file: ${targetFile.absolutePath}")

            // 2. Delete generated feature folders/files
            val dirsToDelete = listOf(
                File(dataDir, "data/repository/$featureLower"),
                File(srcDir, "domain/repository/$featureLower"),
                File(srcDir, "domain/usecase/$featureLower"),
                File(srcDir, "domain/request/$featureLower")
            )
            dirsToDelete.forEach { dir ->
                if (dir.exists()) {
                    dir.deleteRecursively()
                    println("  - Deleted directory: ${dir.absolutePath}")
                }
            }

            println("Successfully removed feature '$removeFeatureVal' and all its associated generated files!")
            return
        }

        val requiresKoin = useCaseScopeVal != "none" || repositoryScopeVal != "none"
        if (requiresKoin && !hasKoin) {
            throw GradleException(
                """
                |--------------------------------------------------------------------------------
                | ERROR: Missing Koin dependencies in module '$projName'!
                | Code generation with scopes [useCaseScope=$useCaseScopeVal, repositoryScope=$repositoryScopeVal] requires Koin annotations (@Single, @Factory).
                | Missing required dependencies: libs.koin.core (io.insert-koin:koin-core), libs.koin.annotations (io.insert-koin:koin-annotations)
                |
                | Please either:
                |   1. Add Koin dependencies to your module's build.gradle.kts:
                |      implementation(libs.koin.core)
                |      implementation(libs.koin.annotations)
                |   2. Or run without scopes by setting:
                |      -PuseCaseScope=none -PrepositoryScope=none
                |--------------------------------------------------------------------------------
                """.trimMargin()
            )
        }

        println("Scanning $rootDirectory for @ApiService interfaces...")

        val discoveredFeatures = ServiceDiscovery.scanApiServices(rootDirectory)

        if (feat.isNullOrBlank()) {
            val featureListStr = if (discoveredFeatures.isEmpty()) {
                "None found"
            } else {
                discoveredFeatures.keys.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }
            }

            throw GradleException(
                """
                |
                |--------------------------------------------------------------------------------
                | ERROR: Feature name is missing!
                | Detected @ApiService features across project workspace: [$featureListStr]
                |
                | Please specify a feature to generate using:
                |   ./gradlew generateCoreApiFiles -Pfeature=<featureName>
                | Or generate all features at once using:
                |   ./gradlew generateCoreApiFiles -Pfeature=all
                |--------------------------------------------------------------------------------
                """.trimMargin()
            )
        }

        val featuresToProcess = if (feat.equals("all", ignoreCase = true)) {
            discoveredFeatures.values.toList()
        } else {
            val targetFile = discoveredFeatures[feat.lowercase()]
            if (targetFile == null) {
                val featureListStr =
                    discoveredFeatures.keys.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }
                throw GradleException("Feature '$feat' not found! Available features in workspace: [$featureListStr]")
            }
            listOf(targetFile)
        }

        if (featuresToProcess.isEmpty()) {
            throw GradleException("No @ApiService interfaces found in the project workspace.")
        }

        featuresToProcess.forEach { serviceFile ->
            ServiceFileProcessor.processServiceFile(
                serviceFile,
                pkg,
                projectDir,
                rootDirectory,
                useCaseScopeVal,
                repositoryScopeVal,
                hasKoin,
                methodVal,
                removeMethodVal,
                jvmRepositories.get()
            )
        }

        println("All Clean Architecture API files generated successfully!")
    }
}
