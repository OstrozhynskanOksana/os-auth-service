package com.onlinestore.auth.web;

import com.onlinestore.auth.service.exceptions.BaseException;
import com.onlinestore.auth.web.dto.ErrorResponse;
import java.time.Instant;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BaseException.class)
    @ResponseBody
    public ResponseEntity<ErrorResponse> ourOwnExceptionHandler(BaseException exception) {
        HttpStatus status = exception.getStatus();
        ErrorResponse body = build(status, exception.getMessage());
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> otherExceptionHandler(Exception exception) {
        if (exception instanceof org.springframework.web.ErrorResponse springErrorResponse) {
            HttpStatus status = HttpStatus.valueOf(springErrorResponse.getStatusCode().value());
            log.warn("Request rejected: {}", exception.getMessage());
            return ResponseEntity.status(status).body(build(status, status.getReasonPhrase()));
        }
        log.error("Unexpected error", exception);
        return ResponseEntity.internalServerError()
                .body(build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    public ErrorResponse handleMalformedBody(
            HttpMessageNotReadableException exception) {
        log.warn("Malformed request body: {}", exception.getMessage());
        return build(HttpStatus.BAD_REQUEST, "Malformed request body");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    public ErrorResponse handleValidation(
            MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("Validation failed: {}", message);
        return build(HttpStatus.BAD_REQUEST, message);
    }

    private ErrorResponse build(HttpStatus status, String message) {
        return new ErrorResponse(status, message, Instant.now());
    }
}
