package org.github.tbib.core_api_generator

import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServiceFileProcessorTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test
    fun jvmRepositoriesKeepOnlyImplementationsWithJvmMappers() {
        val project = temporary.newFolder("jvm")
        val common = project.resolve("src/commonMain/kotlin/example").apply { mkdirs() }
        val service = common.resolve("KtorApiSampleService.kt")
        service.writeText(
            """
            package example
            @ApiService
            interface KtorApiSampleService {
                suspend fun fetch(): String
            }
            """.trimIndent()
        )
        ServiceFileProcessor.processServiceFile(service, "example", project, common, jvmRepositories = true)
        val jvm = project.resolve("src/jvmMain/kotlin/example")
        assertTrue(jvm.resolve("data/repository/sample/FetchRepository.kt").isFile)
        assertTrue(jvm.resolve("data/repository/sample/SampleRepositoryImpl.kt").isFile)
        assertFalse(common.resolve("data/repository").exists())
        assertTrue(common.resolve("domain/repository/sample/SampleRepository.kt").isFile)
        assertTrue(common.resolve("domain/usecase/sample/FetchUseCase.kt").isFile)
    }

    @Test
    fun regenerationPreservesNullableQueriesAndImportedBodies() {
        val project = temporary.newFolder("fixture")
        val source = project.resolve("src/commonMain/kotlin/example").apply { mkdirs() }
        val service = source.resolve("KtorApiSampleService.kt")
        service.writeText(
            """
            package example
            import example.model.Change
            @ApiService
            interface KtorApiSampleService {
                suspend fun save(@Query id: Int, @Query filter: String?, @Body change: Change): String
            }
            """.trimIndent()
        )
        fun generate() = ServiceFileProcessor.processServiceFile(service, "example", project, source)
        fun snapshot() = source.walkTopDown().filter { it.isFile }
            .associate { it.relativeTo(source).path to it.readText() }

        generate()
        assertTrue(source.resolve("data/repository/sample/SampleRepositoryImpl.kt").isFile)
        val request = source.resolve("domain/request/sample/SaveRequest.kt").readText()
        assertContains(request, "import example.model.Change")
        assertContains(request, "    val id: Int,")
        assertContains(request, "    val filter: String?,")
        val original = snapshot()
        generate()
        assertEquals(original, snapshot())
    }
}
