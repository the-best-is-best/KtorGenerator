package org.github.tbib.core_api_generator.generators

import org.github.tbib.core_api_generator.MethodInfo
import java.io.File

object DataRepositoryImplGenerator {
    fun generate(
        srcDir: File,
        pkg: String,
        featureLower: String,
        featureCapitalized: String,
        servicePkg: String,
        serviceName: String,
        methodInfoList: List<MethodInfo>,
        repositoryScope: String = "single",
        hasKoin: Boolean = true
    ): File {
        val dataRepoDir = File(srcDir, "data/repository/$featureLower")
        dataRepoDir.mkdirs()
        val dataRepoImplFile = File(dataRepoDir, "${featureCapitalized}RepositoryImpl.kt")

        val reqImports =
            methodInfoList.mapNotNull { it.requestClassName }.toSet().joinToString("\n") { req ->
                "import $pkg.domain.request.$featureLower.$req"
            }
        val targetModelImports =
            methodInfoList.flatMap { it.targetModelImports }.filterNot { it.endsWith(".*") }.toSet().joinToString("\n") { imp ->
                "import $imp"
            }

        val methodsImpl =
            methodInfoList.joinToString("\n\n                ") { (mName, params, _, mappedRet, reqClass) ->
                val apiCap = mName.replaceFirstChar { it.uppercase() }
                val paramRegex = Regex("(\\w+)\\s*:\\s*([\\w<>]+(?:<[^>]+>)?)")
                val cleaned = mutableListOf<String>()
                paramRegex.findAll(params).forEach { cleaned.add(it.groupValues[1]) }
                val pName = if (reqClass != null) "request" else cleaned.joinToString(", ")
                val paramDef = if (reqClass != null) "request: $reqClass" else params
                """override suspend fun $mName($paramDef): Either<Failure, $mappedRet> {
                    return ${apiCap}Repository(ktorApiService).invoke($pName)
                }"""
            }

        val importsBlock = listOfNotNull(
            "import $servicePkg.$serviceName",
            reqImports.ifBlank { null },
            targetModelImports.ifBlank { null },
            "import $pkg.domain.repository.$featureLower.${featureCapitalized}Repository",
            "import org.github.tbib.ktorapihandler.Either",
            "import org.github.tbib.ktorapihandler.error.Failure",
            if (hasKoin) {
                when (repositoryScope.lowercase()) {
                    "factory" -> "import org.koin.core.annotation.Factory"
                    "single", "singleton" -> "import org.koin.core.annotation.Single"
                    else -> null
                }
            } else {
                null
            }
        ).joinToString("\n")

        val annotation = if (hasKoin) {
            when (repositoryScope.lowercase()) {
                "factory" -> "@Factory\n"
                "single", "singleton" -> "@Single\n"
                else -> ""
            }
        } else {
            ""
        }

        dataRepoImplFile.writeGenerated(
            """
            package $pkg.data.repository.$featureLower

            $importsBlock

            ${annotation.trimEnd()}
            internal class ${featureCapitalized}RepositoryImpl(
                private val ktorApiService: $serviceName,
            ) : ${featureCapitalized}Repository {
                $methodsImpl
            }
            """
        )
        return dataRepoImplFile
    }
}
