package com.rubp.whattoeat.server.feature.moderation.exception

import com.rubp.whattoeat.server.core.error.ErrorResponse
import com.rubp.whattoeat.server.core.error.ErrorResponseFactory
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
@Order(0)
class ModerationExceptionHandler(
    private val errorResponseFactory: ErrorResponseFactory
) {
    @ExceptionHandler(ModerationNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleModerationNotFound(): ErrorResponse {
        return errorResponseFactory.create("MODERATION_NOT_FOUND", "moderation.not_found")
    }

    @ExceptionHandler(ModerationNotPendingException::class)
    @ResponseStatus(HttpStatus.CONFLICT)
    fun handleModerationNotPending(): ErrorResponse {
        return errorResponseFactory.create("MODERATION_NOT_PENDING", "moderation.not_pending")
    }
}
