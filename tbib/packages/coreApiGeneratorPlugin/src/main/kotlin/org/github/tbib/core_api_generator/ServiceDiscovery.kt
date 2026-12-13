package org.github.tbib.core_api_generator

import java.io.File

object ServiceDiscovery {
    fun scanApiServices(rootDirectory: File): Map<String, File> {
        val apiServiceFiles = mutableListOf<File>()
        rootDirectory.walkTopDown().forEach { file ->
            if (!file.absolutePath.contains("build") && file.isFile && file.extension == "kt") {
                val content = file.readText()
                if (content.contains("@ApiService")) {
                    apiServiceFiles.add(file)
                }
            }
        }

        val discoveredFeatures = mutableMapOf<String, File>()
        apiServiceFiles.forEach { serviceFile ->
            val serviceContent = serviceFile.readText()
            val interfaceMatch = Regex("interface\\s+(\\w+Service)").find(serviceContent)
            if (interfaceMatch != null) {
                val serviceName = interfaceMatch.groupValues[1]
                val featureName = serviceName
                    .removePrefix("KtorApi")
                    .removeSuffix("Service")
                    .removeSuffix("Services")
                discoveredFeatures[featureName.lowercase()] = serviceFile
            }
        }
        return discoveredFeatures
    }
}
