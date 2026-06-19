package com.promptplay.app.util

import java.io.IOException

sealed class AppError {
    object NetworkError : AppError()
    object ApiKeyMissing : AppError()
    data class UnknownError(val throwable: Throwable) : AppError()
}

class AppErrorException(val error: AppError) : Exception()

suspend fun <T> runCatchingAppError(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: Exception) {
        val appError = when (e) {
            is IOException -> AppError.NetworkError
            is SecurityException -> AppError.ApiKeyMissing // Simplification for ApiKeyMissing
            else -> AppError.UnknownError(e)
        }
        DebugLogger.log(DebugEvent.ScriptError(message = "Operation failed: ${e.message}", throwable = e))
        Result.failure(AppErrorException(appError))
    }
}
