package com.yourcompany.androidbase.models.baseresponse

sealed class APIResult<out T>(val data: T? = null, val message: String? = null) {
    class Success<out T>(data: T?) : APIResult<T>(data)
    class Error<out T>(data: T?, message: String?) : APIResult<T>(data, message)
    class Loading<out T>(val isLoading: Boolean = true) : APIResult<T>(null)
}
