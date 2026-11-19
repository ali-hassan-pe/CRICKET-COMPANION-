package com.yourcompany.androidbase.models.sample

import com.google.gson.annotations.SerializedName

/**
 * Sample DTO for the template's sample API endpoint.
 * Replace with your own API models when building a real feature.
 */
data class SampleResponse(
    @SerializedName("message")
    val message: String = "",
    @SerializedName("timestamp")
    val timestamp: Long = 0L
)
