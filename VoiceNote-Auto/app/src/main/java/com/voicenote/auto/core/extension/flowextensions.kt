package com.voicenote.auto.core.extension

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import com.voicenote.auto.domain.model.AppResult

/**
 * Flow extensions for consistent error handling and state management.
 */

/**
 * Convert a Flow<T> into Flow<AppResult<T>> with loading/error states.
 */
fun <T> Flow<T>.asAppResult(): Flow<AppResult<T>> = this
    .map<T, AppResult<T>> { AppResult.Success(it) }
    .onStart { emit(AppResult.Loading) }
    .catch { e -> emit(AppResult.Error(e.toAppError())) }

/**
 * Retry a suspend block with exponential backoff.
 *
 * @param maxRetries maximum number of retries
 * @param initialDelayMs initial delay before first retry
 * @param maxDelayMs maximum delay cap
 * @param predicate only retry if this returns true for the exception
 */
suspend fun <T> retryWithBackoff(
    maxRetries: Int = 3,
    initialDelayMs: Long = 1000L,
    maxDelayMs: Long = 30_000L,
    predicate: (Throwable) -> Boolean = { true },
    block: suspend () -> T
): T {
    var currentDelay = initialDelayMs
    var lastException: Throwable? = null
    repeat(maxRetries) { attempt ->
        try {
            return block()
        } catch (e: Throwable) {
            lastException = e
            if (!predicate(e)) throw e
            if (attempt < maxRetries - 1) {
                kotlinx.coroutines.delay(currentDelay)
                currentDelay = (currentDelay * 2).coerceAtMost(maxDelayMs)
            }
        }
    }
    throw lastException ?: IllegalStateException("Retry failed with no exception")
}

/**
 * Convert Throwable to typed AppError.
 */
fun Throwable.toAppError(): com.voicenote.auto.domain.model.AppError {
    return when (this) {
        is java.io.IOException -> com.voicenote.auto.domain.model.AppError.NetworkError(message ?: "Network error")
        is java.util.concurrent.TimeoutException -> com.voicenote.auto.domain.model.AppError.TimeoutError(message ?: "Request timed out")
        is com.voicenote.auto.domain.model.AppError -> this
        else -> com.voicenote.auto.domain.model.AppError.UnknownError(message ?: "Unknown error", this)
    }
}
