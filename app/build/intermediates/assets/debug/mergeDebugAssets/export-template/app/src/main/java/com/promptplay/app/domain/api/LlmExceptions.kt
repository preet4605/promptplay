package com.promptplay.app.domain.api

class UnauthorizedException(message: String = "Invalid API key") : Exception(message)
class RateLimitException(message: String = "Rate limit exceeded") : Exception(message)
class ServerErrorException(message: String = "Server error") : Exception(message)
class UnknownLlmException(message: String = "Unknown LLM error") : Exception(message)
