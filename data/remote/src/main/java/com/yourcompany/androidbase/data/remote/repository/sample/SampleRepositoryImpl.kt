package com.yourcompany.androidbase.data.remote.repository.sample

import com.yourcompany.androidbase.data.remote.service.SampleApiService
import com.yourcompany.androidbase.domain.repository.sample.SampleRepository
import com.yourcompany.androidbase.models.baseresponse.APIResult
import com.yourcompany.androidbase.models.sample.SampleResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SampleRepositoryImpl @Inject constructor(
    private val api: SampleApiService
) : SampleRepository {

    override fun getSampleData(): Flow<APIResult<SampleResponse>> = flow {
        emit(APIResult.Loading())
        try {
            val response = api.getSample()
            emit(APIResult.Success(response))
        } catch (e: Exception) {
            emit(APIResult.Error(null, e.message ?: "Unknown error"))
        }
    }
}
