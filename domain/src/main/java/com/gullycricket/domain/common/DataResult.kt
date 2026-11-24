package com.gullycricket.domain.common

/**
 * Result of a data operation. Named `DataResult` so it does not clash with Kotlin's `Result`.
 */
sealed interface DataResult<out T> {
    data class Success<T>(val data: T) : DataResult<T>

    data class Error(val error: AppError) : DataResult<Nothing>
}
