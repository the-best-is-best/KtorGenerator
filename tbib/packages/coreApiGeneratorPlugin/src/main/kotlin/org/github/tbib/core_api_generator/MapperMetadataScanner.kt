package org.github.tbib.core_api_generator

import java.io.File
import org.gradle.api.GradleException

object MapperMetadataScanner {
    fun scan(rootDirectory: File): Map<String, AutoMapperInfo> {
        val mapperInfoMap = mutableMapOf<String, AutoMapperInfo>()
        val classFqnMap = mutableMapOf<String, String>() // className -> FQN

        val kotlinFiles = mutableListOf<File>()
        rootDirectory.walkTopDown().forEach { file ->
            if (!file.absolutePath.contains("build") && file.isFile && file.extension == "kt") {
                kotlinFiles.add(file)
            }
        }

        // First pass: collect all class FQNs
        kotlinFiles.forEach { file ->
            val content = file.readText()
            val pkgMatch = Regex("package\\s+([\\w.]+)").find(content)
            val pkg = pkgMatch?.groupValues?.get(1) ?: ""

            val classRegex = Regex("(?:data\\s+class|class|interface|object)\\s+(\\w+)")
            classRegex.findAll(content).forEach { match ->
                val className = match.groupValues[1]
                if (pkg.isNotEmpty()) {
                    classFqnMap[className] = "$pkg.$className"
                }
            }
        }

        // Second pass: parse @AutoMapper
        kotlinFiles.forEach { file ->
            val content = file.readText()
            val pkgMatch = Regex("package\\s+([\\w.]+)").find(content)
            val pkg = pkgMatch?.groupValues?.get(1) ?: ""

            val lines = content.lines()
            for (i in lines.indices) {
                val line = lines[i].trim()
                if (line.startsWith("@AutoMapper")) {
                    var targetClassSimple: String? = null
                    var useClassName = false
                    val annotationArgs = line.substringAfter("@AutoMapper", "")

                    val toMatch = Regex("to\\s*=\\s*([\\w.]+)::class").find(annotationArgs)
                    if (toMatch != null) {
                        targetClassSimple = toMatch.groupValues[1]
                    }
                    val useClassMatch =
                        Regex("useClassNameInMapperFunc\\s*=\\s*(true|false)").find(annotationArgs)
                    if (useClassMatch != null) {
                        useClassName = useClassMatch.groupValues[1].toBoolean()
                    }

                    for (j in (i + 1) until minOf(i + 5, lines.size)) {
                        val nextLine = lines[j].trim()
                        val classMatch = Regex("(?:data\\s+class|class)\\s+(\\w+)").find(nextLine)
                        if (classMatch != null) {
                            val responseClassName = classMatch.groupValues[1]
                            val responseClassFqn =
                                if (pkg.isNotEmpty()) "$pkg.$responseClassName" else responseClassName
                            if (targetClassSimple != null) {
                                val targetClassFqn =
                                    classFqnMap[targetClassSimple] ?: targetClassSimple
                                mapperInfoMap[responseClassName] = AutoMapperInfo(
                                    responseClassName = responseClassName,
                                    responseClassFqn = responseClassFqn,
                                    targetClassName = targetClassSimple,
                                    targetClassFqn = targetClassFqn,
                                    useClassNameInMapperFunc = useClassName
                                )
                            }
                            break
                        }
                    }
                }
            }
        }

        return mapperInfoMap
    }

    data class ResolvedReturn(
        val originalReturnType: String,
        val mappedReturnType: String,
        val allImports: List<String>,
        val targetModelImports: List<String>,
        val mappingLambda: (String) -> String
    )

    fun resolveReturnTypeAndMapping(
        rawReturnType: String,
        mapperMap: Map<String, AutoMapperInfo>,
        serviceName: String,
        methodName: String,
        rootDirectory: File? = null,
        mapToTarget: String? = null
    ): ResolvedReturn {
        val trimmed = rawReturnType.trim()
        val builtIns = setOf(
            "Unit",
            "String",
            "Int",
            "Boolean",
            "Long",
            "Double",
            "Float",
            "Any",
            "Boolean?",
            "String?",
            "Int?"
        )
        if (trimmed in builtIns || trimmed.startsWith("Either<")) {
            return ResolvedReturn(trimmed, trimmed, emptyList(), emptyList(), { res -> res })
        }

        if (!mapToTarget.isNullOrBlank()) {
            val targetClassName = mapToTarget.substringAfterLast('.')
            val collectionRegex = Regex("^([A-Za-z]+)<(.+)>$")
            val colMatch = collectionRegex.find(trimmed)
            if (colMatch != null) {
                val container = colMatch.groupValues[1]
                val innerType = colMatch.groupValues[2].trim()
                val info = mapperMap[innerType]
                if (info != null) {
                    val newRetType = "$container<$targetClassName>"
                    val mappingExpr = when (container) {
                        "List", "ArrayList", "Set" -> "res.map { it.${info.mapperFuncName}() }"
                        "Array" -> "res.map { it.${info.mapperFuncName}() }.toTypedArray()"
                        else -> "res.map { it.${info.mapperFuncName}() }"
                    }
                    return ResolvedReturn(
                        trimmed,
                        newRetType,
                        listOf(info.targetClassFqn, info.responseClassFqn),
                        listOf(info.targetClassFqn, "org.github.tbib.automapper.*"),
                        { res -> mappingExpr.replace("res", res) })
                }
            } else {
                val info = mapperMap[trimmed]
                if (info != null) {
                    val newRetType = targetClassName
                    val mappingExpr = "res.${info.mapperFuncName}()"
                    return ResolvedReturn(
                        trimmed,
                        newRetType,
                        listOf(info.targetClassFqn, info.responseClassFqn),
                        listOf(info.targetClassFqn, "org.github.tbib.automapper.*"),
                        { res -> mappingExpr.replace("res", res) })
                }
            }
        }

        val collectionRegex = Regex("^([A-Za-z]+)<(.+)>$")
        val colMatch = collectionRegex.find(trimmed)
        if (colMatch != null) {
            val container = colMatch.groupValues[1]
            val innerType = colMatch.groupValues[2].trim()
            val info = mapperMap[innerType]
            if (info != null) {
                val newInner = info.targetClassName
                val newRetType = "$container<$newInner>"
                val imports = listOf(info.targetClassFqn, info.responseClassFqn)
                val mappingExpr = when (container) {
                    "List", "ArrayList", "Set" -> "res.map { it.${info.mapperFuncName}() }"
                    "Array" -> "res.map { it.${info.mapperFuncName}() }.toTypedArray()"
                    else -> "res.map { it.${info.mapperFuncName}() }"
                }
                return ResolvedReturn(
                    trimmed,
                    newRetType,
                    imports,
                    listOf(info.targetClassFqn, "org.github.tbib.automapper.*"),
                    { res -> mappingExpr.replace("res", res) })
            } else if (innerType !in builtIns) {
                throw GradleException("ERROR: Response class '$innerType' used in $serviceName.$methodName must be annotated with @AutoMapper!")
            }
            return ResolvedReturn(trimmed, trimmed, emptyList(), emptyList(), { res -> res })
        }

        val info = mapperMap[trimmed]
        if (info != null) {
            val newRetType = info.targetClassName
            val imports = listOf(info.targetClassFqn, info.responseClassFqn)
            val mappingExpr = "res.${info.mapperFuncName}()"
            return ResolvedReturn(
                trimmed,
                newRetType,
                imports,
                listOf(info.targetClassFqn, "org.github.tbib.automapper.*"),
                { res -> mappingExpr.replace("res", res) })
        }

        if (rootDirectory != null) {
            val wrapperResolved = resolveWrapperClassMapping(trimmed, mapperMap, rootDirectory)
            if (wrapperResolved != null) {
                return wrapperResolved
            }
        }

        if (trimmed !in builtIns) {
            throw GradleException("ERROR: Response class '$trimmed' used in $serviceName.$methodName must be annotated with @AutoMapper or contain a mapped property!")
        }

        return ResolvedReturn(trimmed, trimmed, emptyList(), emptyList(), { res -> res })
    }

    private fun resolveWrapperClassMapping(
        className: String,
        mapperMap: Map<String, AutoMapperInfo>,
        rootDirectory: File
    ): ResolvedReturn? {
        rootDirectory.walkTopDown().forEach { file ->
            if (!file.absolutePath.contains("build") && file.isFile && file.extension == "kt") {
                val content = file.readText()
                val classDeclRegex = Regex("(?:data\\s+class|class)\\s+$className\\b")
                if (classDeclRegex.containsMatchIn(content)) {
                    val pkgMatch = Regex("package\\s+([\\w.]+)").find(content)
                    val pkg = pkgMatch?.groupValues?.get(1) ?: ""
                    val classFqn = if (pkg.isNotEmpty()) "$pkg.$className" else className

                    val classIndex = content.indexOf(className)
                    val paramString = ParameterExtractor.extractParameterList(
                        content,
                        classIndex + className.length
                    )
                    val paramRegex = Regex("(\\w+)\\s*:\\s*([\\w<>]+(?:<[^>]+>)?)")
                    paramRegex.findAll(paramString).forEach { pMatch ->
                        val propName = pMatch.groupValues[1]
                        val propType = pMatch.groupValues[2].trim()

                        val colMatch = Regex("^([A-Za-z]+)<(.+)>$").find(propType)
                        if (colMatch != null) {
                            val container = colMatch.groupValues[1]
                            val innerType = colMatch.groupValues[2].trim()
                            val info = mapperMap[innerType]
                            if (info != null) {
                                val newInner = info.targetClassName
                                val newRetType = "$container<$newInner>"
                                val mappingExpr = when (container) {
                                    "List", "ArrayList", "Set" -> "res.$propName.map { it.${info.mapperFuncName}() }"
                                    "Array" -> "res.$propName.map { it.${info.mapperFuncName}() }.toTypedArray()"
                                    else -> "res.$propName.map { it.${info.mapperFuncName}() }"
                                }
                                return ResolvedReturn(
                                    originalReturnType = className,
                                    mappedReturnType = newRetType,
                                    allImports = listOf(
                                        info.targetClassFqn,
                                        classFqn,
                                        "org.github.tbib.automapper.*"
                                    ),
                                    targetModelImports = listOf(
                                        info.targetClassFqn,
                                        "org.github.tbib.automapper.*"
                                    ),
                                    mappingLambda = { res -> mappingExpr.replace("res", res) }
                                )
                            }
                        } else {
                            val info = mapperMap[propType]
                            if (info != null) {
                                val newRetType = info.targetClassName
                                val mappingExpr = "res.$propName.${info.mapperFuncName}()"
                                return ResolvedReturn(
                                    originalReturnType = className,
                                    mappedReturnType = newRetType,
                                    allImports = listOf(
                                        info.targetClassFqn,
                                        classFqn,
                                        "org.github.tbib.automapper.*"
                                    ),
                                    targetModelImports = listOf(
                                        info.targetClassFqn,
                                        "org.github.tbib.automapper.*"
                                    ),
                                    mappingLambda = { res -> mappingExpr.replace("res", res) }
                                )
                            }
                        }
                    }
                }
            }
        }
        return null
    }
}
