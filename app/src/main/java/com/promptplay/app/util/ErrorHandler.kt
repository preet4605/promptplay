package com.promptplay.app.util

import java.io.IOException

enum class DiagnosticStatus { ATTEMPTED, SKIPPED }

data class ProviderDiagnostic(
    val providerName: String,
    val status: DiagnosticStatus,
    val reason: String
)

sealed class AppError {
    object NetworkError : AppError()
    object ApiKeyMissing : AppError()
    data class UnknownError(val throwable: Throwable) : AppError()
    data class ProviderExhausted(val diagnostics: List<ProviderDiagnostic>) : AppError()

    fun toUserFriendlyMessage(): String = when (this) {
        is NetworkError -> "Network connection issue. Please check your internet connection."
        is ApiKeyMissing -> "API key is missing. Please configure it in Settings."
        is UnknownError -> "An unexpected error occurred. Please try again."
        is ProviderExhausted -> "All AI providers failed or were skipped. Please check your keys and internet connection."
    }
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
