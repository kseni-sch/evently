package ru.schigreva.evently.api.error

sealed interface ApiError {
    val message: String

    data class Validation(
        override val message: String,
    ) : ApiError

    data class NotFound(
        override val message: String,
    ) : ApiError

    data class Unauthorized(
        override val message: String,
    ) : ApiError

    data class ServiceUnavailable(
        override val message: String,
    ) : ApiError
}
