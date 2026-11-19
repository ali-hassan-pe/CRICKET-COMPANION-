package com.yourcompany.androidbase.domain.repository.sample

import com.yourcompany.androidbase.models.baseresponse.APIResult
import com.yourcompany.androidbase.models.sample.SampleResponse
import kotlinx.coroutines.flow.Flow

interface SampleRepository {
    fun getSampleData(): Flow<APIResult<SampleResponse>>
}
