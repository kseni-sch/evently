package ru.schigreva.evently.api.error

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import ru.schigreva.evently.events.exception.CatalogUnavailableException
import ru.schigreva.evently.events.exception.EventNotFoundException
import ru.schigreva.evently.recommendations.exception.RecommendationsUnavailableException

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(RecommendationsUnavailableException::class, CatalogUnavailableException::class)
    fun handleUnavailable(exception: RuntimeException): ResponseEntity<ApiError> =
        ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiError.ServiceUnavailable(exception.message!!))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(exception: MethodArgumentNotValidException): ResponseEntity<ApiError> {
        val message =
            exception.bindingResult.fieldErrors
                .firstOrNull()
                ?.defaultMessage ?: "Некорректные данные"
        return ResponseEntity.badRequest().body(ApiError.Validation(message))
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleInvalidBody(): ResponseEntity<ApiError> = ResponseEntity.badRequest().body(ApiError.Validation("Некорректное тело запроса"))

    @ExceptionHandler(EventNotFoundException::class)
    fun handleNotFound(exception: EventNotFoundException): ResponseEntity<ApiError> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError.NotFound(exception.message!!))

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleInvalidType(exception: MethodArgumentTypeMismatchException): ResponseEntity<ApiError> =
        ResponseEntity.badRequest().body(ApiError.Validation("Некорректный параметр: ${exception.name}"))

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleInvalidArgument(exception: IllegalArgumentException): ResponseEntity<ApiError> =
        ResponseEntity.badRequest().body(ApiError.Validation(exception.message ?: "Некорректные параметры запроса"))
}
