package org.github.tbib.core_api_generator.generators

import java.io.File

object RequestClassGenerator {
    fun generate(
        srcDir: File,
        pkg: String,
        featureLower: String,
        requestClassName: String,
        cleanedParams: List<String>,
        typeImports: List<String> = emptyList()
    ): File {
        val requestDir = File(srcDir, "domain/request/$featureLower")
        requestDir.mkdirs()
        val requestFile = File(requestDir, "$requestClassName.kt")

        val propertiesDecl = cleanedParams.map { param ->
            val parts = param.split(":")
            val pName = parts.getOrNull(0)?.trim() ?: "param"
            val pType = parts.getOrNull(1)?.trim() ?: "String"
            "    val $pName: $pType"
        }.joinToString(",\n")

        val extraImport = if (propertiesDecl.contains("PartData")) {
            "import io.ktor.http.content.PartData\n"
        } else {
            ""
        }

        requestFile.writeGenerated(
            """
            package $pkg.domain.request.$featureLower

            import kotlinx.serialization.Serializable
            ${typeImports.joinToString("\n")}
            $extraImport
            @Serializable
            data class $requestClassName(
${propertiesDecl.prependIndent("            ")}
            )
            """
        )
        return requestFile
    }
}
