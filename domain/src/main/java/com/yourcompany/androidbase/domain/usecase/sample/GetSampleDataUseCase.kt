package com.yourcompany.androidbase.domain.usecase.sample

import com.yourcompany.androidbase.domain.base.BaseUseCase
import com.yourcompany.androidbase.domain.repository.sample.SampleRepository
import com.yourcompany.androidbase.models.baseresponse.APIResult
import com.yourcompany.androidbase.models.sample.SampleResponse
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Sample UseCase following Clean Architecture.
 * ViewModels depend only on UseCases, not on repositories.
 */
class GetSampleDataUseCase @Inject constructor(
    private val sampleRepository: SampleRepository
) : BaseUseCase<Unit, APIResult<SampleResponse>> {

    override suspend fun invoke(param: Unit?): Flow<APIResult<SampleResponse>> {
        return sampleRepository.getSampleData()
    }
}
