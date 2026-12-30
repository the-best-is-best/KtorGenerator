package org.github.tbib.core_api_generator.generators

import org.github.tbib.core_api_generator.MethodInfo
import java.io.File

object DomainRepositoryGenerator {
    fun generate(
        srcDir: File,
        pkg: String,
        featureLower: String,
        featureCapitalized: String,
        methodInfoList: List<MethodInfo>
    ): File {
        val domainRepoDir = File(srcDir, "domain/repository/$featureLower")
        domainRepoDir.mkdirs()
        val domainRepoFile = File(domainRepoDir, "${featureCapitalized}Repository.kt")
        val reqImports =
            methodInfoList.mapNotNull { it.requestClassName }.toSet().joinToString("\n") { req ->
                "import $pkg.domain.request.$featureLower.$req"
            }
        val targetModelImports =
            methodInfoList.flatMap { it.targetModelImports }.filterNot { it.endsWith(".*") }.toSet().joinToString("\n") { imp ->
                "import $imp"
            }
        val methodsDecl =
            methodInfoList.joinToString("\n") { (mName, params, _, mappedRet, _, _, _) ->
                "    suspend fun $mName($params): Either<Failure, $mappedRet>"
            }
        domainRepoFile.writeGenerated(
            """
            package $pkg.domain.repository.$featureLower

            $reqImports
            $targetModelImports
            import org.github.tbib.ktorapihandler.Either
            import org.github.tbib.ktorapihandler.error.Failure

            interface ${featureCapitalized}Repository {
${methodsDecl.prependIndent("            ")}
            }
            """
        )
        return domainRepoFile
    }
}
