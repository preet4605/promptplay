package com.promptplay.app.domain.api

class UnauthorizedException(message: String = "Invalid API key") : Exception(message)
class RateLimitException(message: String = "Rate limit exceeded", val retryAfterSeconds: Int? = null) : Exception(message)
class ServerErrorException(message: String = "Server error") : Exception(message)
class UnknownLlmException(message: String = "Unknown LLM error") : Exception(message)
class PaymentRequiredException(message: String = "Payment required / insufficient quota") : Exception(message)
class ModelNotFoundException(message: String = "Model not found") : Exception(message)
class ModelAccessForbiddenException(message: String = "Model access forbidden on this tier") : Exception(message)
class PayloadTooLargeException(message: String = "Payload too large") : Exception(message)
class EmptyCompletionException(message: String = "Empty completion from provider") : Exception(message)
class TimeoutException(message: String = "Request timeout") : Exception(message)
