package org.github.tbib.core_api_generator.generators

import java.io.File

object UseCaseGenerator {
    fun generate(
        srcDir: File,
        pkg: String,
        featureLower: String,
        featureCapitalized: String,
        apiCapitalized: String,
        methodName: String,
        effectiveParams: String,
        mappedReturnType: String,
        passingArgs: String,
        requestImport: String,
        targetModelImports: List<String>,
        useCaseScope: String = "single",
        hasKoin: Boolean = true
    ): File {
        val useCaseDir = File(srcDir, "domain/usecase/$featureLower")
        useCaseDir.mkdirs()
        val useCaseFile = File(useCaseDir, "${apiCapitalized}UseCase.kt")

        val targetModelImportsStr = targetModelImports.filterNot { it.endsWith(".*") }.joinToString("\n") { "import $it" }

        val importsBlock = listOfNotNull(
            "import $pkg.domain.repository.$featureLower.${featureCapitalized}Repository",
            requestImport.ifBlank { null },
            targetModelImportsStr.ifBlank { null },
            "import org.github.tbib.ktorapihandler.Either",
            "import org.github.tbib.ktorapihandler.error.Failure",
            if (hasKoin) {
                when (useCaseScope.lowercase()) {
                    "factory" -> "import org.koin.core.annotation.Factory"
                    "single", "singleton" -> "import org.koin.core.annotation.Single"
                    else -> null
                }
            } else {
                null
            }
        ).joinToString("\n")

        val annotation = if (hasKoin) {
            when (useCaseScope.lowercase()) {
                "factory" -> "@Factory\n"
                "single", "singleton" -> "@Single\n"
                else -> ""
            }
        } else {
            ""
        }

        useCaseFile.writeGenerated(
            """
            package $pkg.domain.usecase.$featureLower

            $importsBlock

            ${annotation.trimEnd()}
            class ${apiCapitalized}UseCase(
                private val repository: ${featureCapitalized}Repository
            ) {
                suspend operator fun invoke($effectiveParams): Either<Failure, $mappedReturnType> {
                    return repository.$methodName($passingArgs)
                }
            }
            """
        )
        return useCaseFile
    }
}
