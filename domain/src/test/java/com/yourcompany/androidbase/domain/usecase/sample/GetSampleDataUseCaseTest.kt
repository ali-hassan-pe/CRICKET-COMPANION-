package com.yourcompany.androidbase.domain.usecase.sample

import com.yourcompany.androidbase.models.baseresponse.APIResult
import com.yourcompany.androidbase.models.sample.SampleResponse
import com.yourcompany.androidbase.domain.repository.sample.SampleRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class GetSampleDataUseCaseTest {

    private val sampleRepository: SampleRepository = mockk()
    private val useCase = GetSampleDataUseCase(sampleRepository)

    @Test
    fun `invoke returns flow from repository`() = runTest {
        val response = SampleResponse(message = "Hello", timestamp = 123L)
        coEvery { sampleRepository.getSampleData() } returns flowOf(
            APIResult.Loading(),
            APIResult.Success(response),
            APIResult.Loading(false)
        )

        val results = mutableListOf<APIResult<SampleResponse>>()
        useCase(Unit).collect { results.add(it) }

        assertTrue(results.size >= 2)
        val success = results.filterIsInstance<APIResult.Success<SampleResponse>>().singleOrNull()
        assertTrue(success != null && success.data?.message == "Hello")
    }
}
