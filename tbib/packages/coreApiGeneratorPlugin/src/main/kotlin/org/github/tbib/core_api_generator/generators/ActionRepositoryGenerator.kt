package org.github.tbib.core_api_generator.generators

import java.io.File

object ActionRepositoryGenerator {
    fun generate(
        srcDir: File,
        pkg: String,
        featureLower: String,
        apiCapitalized: String,
        methodName: String,
        effectiveParams: String,
        returnType: String,
        mappedReturnType: String,
        requestClassName: String?,
        originalParamNames: List<String>,
        passingArgs: String,
        servicePkg: String,
        serviceName: String,
        requestImport: String,
        targetModelImports: List<String>,
        mappingLambda: (String) -> String,
        onCatchFunc: String? = null
    ): File {
        val dataRepoDir = File(srcDir, "data/repository/$featureLower")
        dataRepoDir.mkdirs()
        val actionRepoFile = File(dataRepoDir, "${apiCapitalized}Repository.kt")

        val serviceCallArgs = if (requestClassName != null) {
            originalParamNames.map { "$it = request.$it" }.joinToString(", ")
        } else {
            passingArgs
        }

        val onCatchImport = if (!onCatchFunc.isNullOrBlank() && onCatchFunc.contains(".")) {
            "import $onCatchFunc"
        } else {
            ""
        }
        val callName = if (!onCatchFunc.isNullOrBlank()) {
            if (onCatchFunc.contains(".")) onCatchFunc.substringAfterLast('.') else onCatchFunc
        } else {
            ""
        }

        val invocationLogic = if (!onCatchFunc.isNullOrBlank()) {
            if (returnType == "Unit") {
                """safeApiCall(
                            call = {
                                ktorServices.$methodName($serviceCallArgs)
                                Unit
                            },
                            onError = { e ->
                                $callName(e)
                            }
                        )"""
            } else {
                val mappedCall = mappingLambda("res")
                """safeApiCall(
                            call = {
                                val res = ktorServices.$methodName($serviceCallArgs)
                                $mappedCall
                            },
                            onError = { e ->
                                $callName(e)
                            }
                        )"""
            }
        } else {
            if (returnType == "Unit") {
                """safeApiCall {
                                ktorServices.$methodName($serviceCallArgs)
                                Unit
                            }"""
            } else {
                val mappedCall = mappingLambda("res")
                """safeApiCall {
                                val res = ktorServices.$methodName($serviceCallArgs)
                                $mappedCall
                            }"""
            }
        }

        val targetModelImportsStr = targetModelImports.joinToString("\n") { "import $it" }

        actionRepoFile.writeText(
            """
            package $pkg.data.repository.$featureLower

            import $servicePkg.$serviceName
            $requestImport
            $targetModelImportsStr
            $onCatchImport
            import org.github.tbib.ktorapihandler.Either
            import org.github.tbib.ktorapihandler.error.Failure
            import org.github.tbib.ktorapihandler.calls.safeApiCall

            internal class ${apiCapitalized}Repository(
                private val ktorServices: $serviceName,
            ) {
                suspend fun invoke($effectiveParams): Either<Failure, $mappedReturnType> {
                    return $invocationLogic
                }
            }
            """.trimIndent()
        )
        return actionRepoFile
    }
}
