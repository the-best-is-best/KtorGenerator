package org.github.tbib.core_api_generator

import org.github.tbib.core_api_generator.generators.ActionRepositoryGenerator
import org.github.tbib.core_api_generator.generators.DataRepositoryImplGenerator
import org.github.tbib.core_api_generator.generators.DomainRepositoryGenerator
import org.github.tbib.core_api_generator.generators.RequestClassGenerator
import org.github.tbib.core_api_generator.generators.UseCaseGenerator
import java.io.File

object ServiceFileProcessor {
    internal fun dataSourceDir(projectDir: File, pkg: String, jvmRepositories: Boolean): File {
        val sourceSet = if (jvmRepositories) "jvmMain" else "commonMain"
        return File(projectDir, "src/$sourceSet/kotlin/${pkg.replace('.', '/')}")
    }

    private val parameterType = Regex("""(\w+)\s*:\s*([\w<>]+(?:<[^>]+>)?\??)""")

    private fun parameters(raw: String) = parameterType.findAll(raw).map {
        "${it.groupValues[1]}: ${it.groupValues[2]}"
    }.toList()

    fun processServiceFile(
        serviceFile: File,
        pkg: String,
        projectDir: File,
        rootDirectory: File,
        useCaseScope: String = "single",
        repositoryScope: String = "single",
        hasKoin: Boolean = true,
        methodFilter: String? = null,
        removeMethodFilter: String? = null,
        jvmRepositories: Boolean = false
    ) {
        val mapperMap = MapperMetadataScanner.scan(rootDirectory)

        var serviceContent = serviceFile.readText()
        val srcDir = File(projectDir, "src/commonMain/kotlin/${pkg.replace('.', '/')}")
        val dataDir = dataSourceDir(projectDir, pkg, jvmRepositories)

        val serviceInterfaceMatch = Regex("interface\\s+(\\w+Service)").find(serviceContent)
        val resolvedServiceName = serviceInterfaceMatch?.groupValues?.get(1) ?: "Service"
        val serviceSuspendFunRegex = Regex("suspend\\s+fun\\s+(\\w+)")
        val allSuspendMethods =
            serviceSuspendFunRegex.findAll(serviceContent).map { it.groupValues[1] }.toList()

        if (!methodFilter.isNullOrBlank()) {
            val found = allSuspendMethods.any { it.equals(methodFilter, ignoreCase = true) }
            if (!found) {
                throw org.gradle.api.GradleException("Method '$methodFilter' not found in service '$resolvedServiceName'! Available methods: $allSuspendMethods")
            }
        }

        if (!removeMethodFilter.isNullOrBlank()) {
            val found = allSuspendMethods.any { it.equals(removeMethodFilter, ignoreCase = true) }
            if (!found) {
                throw org.gradle.api.GradleException("Method to remove '$removeMethodFilter' not found in service '$resolvedServiceName'! Available methods: $allSuspendMethods")
            }
        }

        val featureName = serviceFile.name
            .removePrefix("KtorApi")
            .removeSuffix("Service.kt")
            .removeSuffix("Service")

        val featureLower = featureName.lowercase()

        // Handle removal if removeMethodFilter is specified
        if (!removeMethodFilter.isNullOrBlank()) {
            val removeCap = removeMethodFilter.replaceFirstChar { it.uppercase() }
            println("Removing function '$removeMethodFilter' from service and cleaning up generated files...")

            removeFunctionFromService(serviceFile, removeMethodFilter)
            serviceContent = serviceFile.readText()

            // 2. Delete generated files for this method
            File(dataDir, "data/repository/$featureLower/${removeCap}Repository.kt").delete()
            File(srcDir, "domain/usecase/$featureLower/${removeCap}UseCase.kt").delete()
            File(srcDir, "domain/request/$featureLower/${removeCap}Request.kt").delete()
            println("  - Deleted generated files for '$removeMethodFilter'")

            val interfaceMatch = Regex("interface\\s+(\\w+Service)").find(serviceContent) ?: return
            val serviceName = interfaceMatch.groupValues[1]
            val servicePkgMatch = Regex("package\\s+([\\w.]+)").find(serviceContent)
            val servicePkg =
                servicePkgMatch?.groupValues?.get(1) ?: "org.github.tbib.ktor_api_handler.api"
            val featureCapitalized = featureName.replaceFirstChar { it.uppercase() }

            val suspendFunRegex = Regex("suspend\\s+fun\\s+(\\w+)")
            val remainingMatches = suspendFunRegex.findAll(serviceContent).toList()
            val methodInfoList = mutableListOf<MethodInfo>()
            remainingMatches.forEach { match ->
                val methodName = match.groupValues[1]
                val funIndex = match.range.last + 1
                val rawParams = ParameterExtractor.extractParameterList(serviceContent, funIndex)
                val funSignatureMatch =
                    Regex("suspend\\s+fun\\s+$methodName\\s*\\([^)]*\\)\\s*(?::\\s*([\\w<>]+))?").find(
                        serviceContent,
                        match.range.first
                    )
                val returnType =
                    funSignatureMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() } ?: "Unit"
                val resolvedReturn = MapperMetadataScanner.resolveReturnTypeAndMapping(
                    returnType, mapperMap, serviceName, methodName, rootDirectory, null
                )
                val cleanedParams = parameters(rawParams)
                var effectiveParams = cleanedParams.joinToString(", ")
                var requestClassName: String? = null
                val apiCapitalized = methodName.replaceFirstChar { it.uppercase() }
                if (cleanedParams.size > 1) {
                    requestClassName = "${apiCapitalized}Request"
                    effectiveParams = "request: $requestClassName"
                }
                methodInfoList.add(
                    MethodInfo(
                        methodName,
                        effectiveParams,
                        returnType,
                        resolvedReturn.mappedReturnType,
                        requestClassName,
                        cleanedParams.map { it.split(":").first().trim() }.joinToString(", "),
                        resolvedReturn.targetModelImports,
                        resolvedReturn.mappingLambda
                    )
                )
            }

            DomainRepositoryGenerator.generate(
                srcDir,
                pkg,
                featureLower,
                featureCapitalized,
                methodInfoList
            )
            DataRepositoryImplGenerator.generate(
                dataDir,
                pkg,
                featureLower,
                featureCapitalized,
                servicePkg,
                serviceName,
                methodInfoList,
                repositoryScope,
                hasKoin
            )
            println("Successfully removed '$removeMethodFilter' and updated repositories!")
            return
        }

        val interfaceMatch = Regex("interface\\s+(\\w+Service)").find(serviceContent) ?: return
        val serviceName = interfaceMatch.groupValues[1]
        val servicePkgMatch = Regex("package\\s+([\\w.]+)").find(serviceContent)
        val servicePkg =
            servicePkgMatch?.groupValues?.get(1) ?: "org.github.tbib.ktor_api_handler.api"

        val featureCapitalized = featureName.replaceFirstChar { it.uppercase() }

        println("Processing @ApiService: $serviceName for feature: $featureCapitalized")

        val suspendFunRegex = Regex("suspend\\s+fun\\s+(\\w+)")
        val allMatches = suspendFunRegex.findAll(serviceContent).toList()

        val methodInfoList = mutableListOf<MethodInfo>()

        allMatches.forEach { match ->
            val methodName = match.groupValues[1]
            val shouldProcessMethod =
                methodFilter.isNullOrBlank() || methodName.equals(methodFilter, ignoreCase = true)

            val funIndex = match.range.last + 1
            val rawParams = ParameterExtractor.extractParameterList(serviceContent, funIndex)

            val funSignatureMatch =
                Regex("suspend\\s+fun\\s+$methodName\\s*\\([^)]*\\)\\s*(?::\\s*([\\w<>]+))?").find(
                    serviceContent,
                    match.range.first
                )
            val returnType =
                funSignatureMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() } ?: "Unit"

            val precedingText =
                serviceContent.substring(maxOf(0, match.range.first - 400), match.range.first)
            val funcNameMatch =
                Regex("@FunctionName\\s*\\(\\s*\"([^\"]+)\"\\s*\\)").find(precedingText)
                    ?: Regex("@MethodName\\s*\\(\\s*\"([^\"]+)\"\\s*\\)").find(precedingText)
            val customFuncName = funcNameMatch?.groupValues?.get(1)

            val onCatchMatch =
                Regex("@OnCatch\\s*\\(\\s*\"([^\"]+)\"\\s*\\)").find(precedingText)
                    ?: Regex("@OnError\\s*\\(\\s*\"([^\"]+)\"\\s*\\)").find(precedingText)
            val onCatchFunc = onCatchMatch?.groupValues?.get(1)

            val effectiveMethodName = if (!customFuncName.isNullOrBlank()) {
                customFuncName.replaceFirstChar { it.lowercase() }
            } else {
                methodName
            }
            val apiCapitalized = if (!customFuncName.isNullOrBlank()) {
                customFuncName.replaceFirstChar { it.uppercase() }
            } else {
                methodName.replaceFirstChar { it.uppercase() }
            }

            val resolvedReturn = MapperMetadataScanner.resolveReturnTypeAndMapping(
                returnType, mapperMap, serviceName, methodName, rootDirectory, null
            )

            val cleanedParams = parameters(rawParams)
            // A single body is passed directly, without an imported request wrapper.
            val singleType = cleanedParams.singleOrNull()?.substringAfter(": ")?.removeSuffix("?")
            val modelImports = (resolvedReturn.targetModelImports + serviceContent.lineSequence()
                .map { it.trim() }
                .filter { it.startsWith("import ") && it.substringAfterLast('.') == singleType }
                .map { it.removePrefix("import ") }.toList()).distinct()

            var effectiveParams = cleanedParams.joinToString(", ")
            var requestClassName: String? = null
            var passingArgs = cleanedParams.map { it.split(":").first().trim() }.joinToString(", ")
            val originalParamNames = cleanedParams.map { it.split(":").first().trim() }

            if (cleanedParams.size > 1) {
                requestClassName = "${apiCapitalized}Request"
                if (shouldProcessMethod) {
                    val requestFile = RequestClassGenerator.generate(
                        srcDir, pkg, featureLower, requestClassName, cleanedParams,
                        serviceContent.lineSequence().map { it.trim() }.filter { line ->
                            line.startsWith("import ") && cleanedParams.any {
                                it.substringAfter(": ").removeSuffix("?") == line.substringAfterLast('.')
                            }
                        }.toList()
                    )
                    println("  - Generated Domain Request: ${requestFile.absolutePath}")
                }
                effectiveParams = "request: $requestClassName"
                passingArgs = "request"
            }

            methodInfoList.add(
                MethodInfo(
                    effectiveMethodName,
                    effectiveParams,
                    returnType,
                    resolvedReturn.mappedReturnType,
                    requestClassName,
                    passingArgs,
                    modelImports,
                    resolvedReturn.mappingLambda,
                    onCatchFunc
                )
            )

            if (shouldProcessMethod) {
                val requestImport = if (requestClassName != null) {
                    "import $pkg.domain.request.$featureLower.$requestClassName"
                } else {
                    ""
                }

                // 1. Action Repository
                val actionRepoFile = ActionRepositoryGenerator.generate(
                    dataDir,
                    pkg,
                    featureLower,
                    apiCapitalized,
                    methodName,
                    effectiveParams,
                    returnType,
                    resolvedReturn.mappedReturnType,
                    requestClassName,
                    originalParamNames,
                    passingArgs,
                    servicePkg,
                    serviceName,
                    requestImport,
                    modelImports,
                    resolvedReturn.mappingLambda,
                    onCatchFunc
                )
                println("  - Generated Action Repository: ${actionRepoFile.absolutePath}")

                // 2. UseCase
                val useCaseFile = UseCaseGenerator.generate(
                    srcDir,
                    pkg,
                    featureLower,
                    featureCapitalized,
                    apiCapitalized,
                    effectiveMethodName,
                    effectiveParams,
                    resolvedReturn.mappedReturnType,
                    passingArgs,
                    requestImport,
                    modelImports,
                    useCaseScope,
                    hasKoin
                )
                println("  - Generated UseCase: ${useCaseFile.absolutePath}")
            }
        }

        // 3. Domain Repository Interface
        val domainRepoFile = DomainRepositoryGenerator.generate(
            srcDir, pkg, featureLower, featureCapitalized, methodInfoList
        )
        println("  - Generated Domain Repository: ${domainRepoFile.absolutePath}")

        // 4. Data Repository Implementation
        val dataRepoImplFile = DataRepositoryImplGenerator.generate(
            dataDir,
            pkg,
            featureLower,
            featureCapitalized,
            servicePkg,
            serviceName,
            methodInfoList,
            repositoryScope,
            hasKoin
        )
        println("  - Generated Data Repository Impl: ${dataRepoImplFile.absolutePath}")
    }

    private fun removeFunctionFromService(serviceFile: File, methodName: String) {
        val serviceContent = serviceFile.readText()
        val lines = serviceContent.lines().toMutableList()
        var targetLineIndex = -1

        for (i in lines.indices) {
            if (lines[i].contains("suspend fun $methodName")) {
                targetLineIndex = i
                break
            }
        }

        if (targetLineIndex != -1) {
            var annotationStartIndex = targetLineIndex
            var temp = targetLineIndex - 1
            while (temp >= 0) {
                val trimmed = lines[temp].trim()
                if (trimmed.startsWith("@") || trimmed.startsWith("\"") || trimmed.endsWith("\"") || trimmed.startsWith(
                        "//"
                    )
                ) {
                    annotationStartIndex = temp
                    temp--
                } else if (trimmed.isEmpty() || trimmed == ",") {
                    temp--
                } else {
                    break
                }
            }
            val startIndex = annotationStartIndex

            var endIndex = targetLineIndex
            var parenDepth = 0
            var foundOpening = false
            for (i in targetLineIndex until lines.size) {
                val line = lines[i]
                for (c in line) {
                    if (c == '(') {
                        if (!foundOpening) foundOpening = true
                        parenDepth++
                    } else if (c == ')') {
                        parenDepth--
                        if (foundOpening && parenDepth == 0) {
                            endIndex = i
                            break
                        }
                    }
                }
                if (foundOpening && parenDepth == 0) break
            }

            if (endIndex != -1 && endIndex >= startIndex) {
                repeat(endIndex - startIndex + 1) {
                    lines.removeAt(startIndex)
                }

                serviceFile.writeText(lines.joinToString("\n"))
                println("  - Successfully removed function '$methodName' and its annotations from ${serviceFile.name}")
            }
        }
    }
}
