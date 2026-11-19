package com.yourcompany.androidbase.data.remote.service

import com.yourcompany.androidbase.models.sample.SampleResponse
import retrofit2.http.GET

interface SampleApiService {
    @GET("sample")
    suspend fun getSample(): SampleResponse
}
