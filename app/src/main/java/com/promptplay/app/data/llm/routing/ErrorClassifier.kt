package com.promptplay.app.data.llm.routing

import com.promptplay.app.domain.api.*

object ErrorClassifier {
    fun isRetryableError(error: Throwable): Boolean {
        return when (error) {
            is RateLimitException,
            is ServerErrorException,
            is TimeoutException,
            is EmptyCompletionException,
            is ModelNotFoundException,
            is PaymentRequiredException,
            is PayloadTooLargeException -> true
            is java.net.SocketTimeoutException,
            is java.net.ConnectException,
            is java.io.IOException -> true
            else -> {
                val className = error::class.simpleName ?: ""
                className.contains("Timeout") || className.contains("Connect")
            }
        }
    }

    fun isPaymentRequiredError(error: Throwable): Boolean {
        return error is PaymentRequiredException || 
            (error is UnknownLlmException && error.message?.contains("insufficient_quota", ignoreCase = true) == true) ||
            (error is UnknownLlmException && error.message?.contains("insufficient credit", ignoreCase = true) == true)
    }

    fun isModelNotFoundError(error: Throwable): Boolean {
        return error is ModelNotFoundException ||
            (error is UnknownLlmException && error.message?.contains("not found", ignoreCase = true) == true)
    }

    fun isModelAccessForbiddenError(error: Throwable): Boolean {
        return error is ModelAccessForbiddenException
    }

    fun isInvalidKeyError(error: Throwable): Boolean {
        return error is UnauthorizedException ||
            (error is UnknownLlmException && error.message?.contains("invalid_api_key", ignoreCase = true) == true)
    }

    fun isTransportError(error: Throwable): Boolean {
        return error is java.net.SocketTimeoutException ||
               error is java.net.ConnectException ||
               error is java.io.IOException ||
               error is TimeoutException ||
               (error::class.simpleName?.contains("Timeout") == true)
    }
}
