package example

import org.github.tbib.ktorgenerator.annotations.annotations.ApiService
import org.github.tbib.ktorgenerator.annotations.annotations.POST
import org.github.tbib.ktorgenerator.annotations.annotations.Query
import org.github.tbib.ktorgenerator.annotations.annotations.Body
import example.model.Change

@ApiService
interface KtorApiSampleService {
    @POST("/sample/save")
    suspend fun save(@Query id: Int, @Query filter: String?, @Body change: Change): String
}
