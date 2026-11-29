package com.example.campusfix.util

/** Result wrapper used by all repositories. Named AppResult to avoid clashing with kotlin.Result. */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : AppResult<Nothing>
}

inline fun <T> AppResult<T>.onSuccess(block: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) block(data)
    return this
}

inline fun <T> AppResult<T>.onError(block: (String) -> Unit): AppResult<T> {
    if (this is AppResult.Error) block(message)
    return this
}

/** Runs a suspend block and converts exceptions into AppResult.Error. */
suspend inline fun <T> safeCall(crossinline block: suspend () -> T): AppResult<T> =
    try {
        AppResult.Success(block())
    } catch (e: Exception) {
        AppResult.Error(e.message ?: "Something went wrong", e)
    }