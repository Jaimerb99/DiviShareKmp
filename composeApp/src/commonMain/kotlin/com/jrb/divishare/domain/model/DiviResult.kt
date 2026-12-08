package com.jrb.divishare.domain.model

sealed interface DiviResult<out T> {
    data class Success<T>(val data: T) : DiviResult<T>
    data class Error(val error: DiviError) : DiviResult<Nothing>
}

inline fun <T, R> DiviResult<T>.map(transform: (T) -> R): DiviResult<R> = when (this) {
    is DiviResult.Success -> DiviResult.Success(transform(data))
    is DiviResult.Error -> this
}
