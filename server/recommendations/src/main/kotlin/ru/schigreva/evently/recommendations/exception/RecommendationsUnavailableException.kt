package ru.schigreva.evently.recommendations.exception

class RecommendationsUnavailableException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
