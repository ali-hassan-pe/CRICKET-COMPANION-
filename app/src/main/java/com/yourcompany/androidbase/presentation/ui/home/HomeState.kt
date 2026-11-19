package com.yourcompany.androidbase.presentation.ui.home

import com.yourcompany.androidbase.models.baseresponse.APIResult
import com.yourcompany.androidbase.models.sample.SampleResponse

data class HomeState(
    val result: APIResult<SampleResponse>? = null
)
